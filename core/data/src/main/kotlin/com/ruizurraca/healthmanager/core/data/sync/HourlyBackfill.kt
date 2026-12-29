package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/** The port the backfill needs: the hourly writer and nothing else. */
interface HourlyWriter {
    suspend fun drainSteps(pending: List<LocalDate>)

    suspend fun drainCalories(
        pending: List<LocalDate>,
        recordClasses: Set<HcRecordClass>,
    )
}

/** What one `runIfNeeded()` did. */
enum class BackfillResult { SKIPPED_DONE, COMPLETED, RESUMED_CHUNK }

/**
 * Fills the hourly tables once, for the `[Q7]` window (ADR-024): newest chunk first, at most 30
 * calendar days per write, and the cursor stored only after that chunk's transaction returned.
 *
 * It runs inside the sync's exclusive lock (`SyncRunner` calls it after `engine.syncAll`), never on a
 * screen's path and never in a ViewModel. Every chunk is the same write a dirty day does, so the
 * backfilled rows equal a normal drain's; re-running a chunk deletes before inserting, which is what
 * makes an interrupted run safe to resume.
 *
 * A failure leaves the cursor where the last completed chunk left it and the done flag unset: the
 * next sync resumes from there, so a kill between chunks cannot leave a gap. The flag is set only
 * after the oldest chunk's write returned.
 */
class HourlyBackfill(
    private val writer: HourlyWriter,
    private val settings: SettingsRepository,
    private val clock: Clock,
    /** Read per run, so a time-zone change is honoured without restarting the process. */
    private val deviceZone: () -> ZoneId = { clock.zone },
    private val grantedClasses: suspend () -> Set<HcRecordClass>,
    private val logger: SyncLogger = SyncLogger { },
    private val stepsDays: Int = STEPS_DAYS,
) {
    suspend fun runIfNeeded(): BackfillResult {
        if (settings.hourlyBackfillDone()) return BackfillResult.SKIPPED_DONE
        val today = today()
        val granted = grantedClasses()
        val caloriesClasses =
            buildSet {
                add(HcRecordClass.CALORIES_TOTAL)
                if (HcRecordClass.CALORIES_ACTIVE in granted) add(HcRecordClass.CALORIES_ACTIVE)
            }
        // Steps first: it is the longer window and the table the day detail draws.
        val steps =
            runFor(HealthDataType.STEPS, today) { chunk ->
                writer.drainSteps(chunk)
            }
        val calories =
            runFor(HealthDataType.CALORIES, today) { chunk ->
                writer.drainCalories(chunk, caloriesClasses)
            }
        val completed = steps && calories
        // The flag means "every chunk of every type is in Room", not "the last loop iteration ran".
        if (completed) settings.setHourlyBackfillDone(true)
        return when {
            completed -> BackfillResult.COMPLETED
            // An unfinished window is exactly what RESUMED_CHUNK reports: the next run continues.
            else -> BackfillResult.RESUMED_CHUNK
        }
    }

    /** Runs the newest-first chunks of one type. Returns true when the oldest chunk completed. */
    private suspend fun runFor(
        type: HealthDataType,
        today: LocalDate,
        write: suspend (List<LocalDate>) -> Unit,
    ): Boolean {
        val window = windowOf(type, today)
        var cursor = settings.hourlyBackfillCursor(type)
        // Chunks are calendar days, never hours: a DST day is still one date in this list.
        var pending = window.filter { cursor == null || it < cursor }
        var stopped = false
        while (pending.isNotEmpty() && !stopped) {
            val chunk = pending.take(MAX_CHUNK_DAYS)
            // A failed chunk keeps the cursor at the last one that committed and stops this type.
            stopped = !writeChunk(type, chunk, write)
            if (!stopped) {
                cursor = chunk.last()
                pending = pending.drop(chunk.size)
            }
        }
        return cursor != null && cursor <= window.last()
    }

    /** Writes one chunk and stores the cursor only after its transaction returned. */
    private suspend fun writeChunk(
        type: HealthDataType,
        chunk: List<LocalDate>,
        write: suspend (List<LocalDate>) -> Unit,
    ): Boolean =
        try {
            write(chunk)
            // Stored only now: a chunk that threw never reaches this line, so the cursor still
            // points at the last chunk that actually committed.
            settings.setHourlyBackfillCursor(type, chunk.last())
            true
        } catch (error: java.io.IOException) {
            stop(error)
        } catch (error: SecurityException) {
            stop(error)
        } catch (error: android.os.RemoteException) {
            stop(error)
        } catch (error: IllegalStateException) {
            // The platform reports its rate limit this way.
            stop(error)
        } catch (error: android.database.sqlite.SQLiteException) {
            // Room, not the platform: a full or unwritable database. It threw out of `runIfNeeded`
            // and the runner that calls it after every `syncAll` lost the whole run (QA-022).
            stop(error)
        }

    private fun today(): LocalDate = clock.instant().atZone(deviceZone()).toLocalDate()

    /** 30 days for both hourly types (ADR-030); newest date first. */
    private fun windowOf(
        type: HealthDataType,
        today: LocalDate,
    ): List<LocalDate> {
        val days =
            when (type) {
                HealthDataType.CALORIES -> CALORIES_DAYS
                else -> stepsDays
            }
        return (0 until days).map { today.minusDays(it.toLong()) }
    }

    /**
     * A quota, a transient binder failure or a revoked permission leaves the cursor at the last
     * committed chunk; the caller retries on the next sync. Any other exception is a defect and
     * propagates, exactly as `SyncEngine` treats a syncer's unexpected failure.
     */
    private fun stop(error: Exception): Boolean {
        logger.logFailure("hourly backfill failed class=${error::class.java.name}")
        return false
    }

    companion object {
        /** 30 days for both hourly types (ADR-030); the import's own drain covers older days. */
        const val CALORIES_DAYS: Int = 30
        const val STEPS_DAYS: Int = 30

        /** One aggregate range the platform accepts well inside its own limit (P11-06 groups at 31). */
        const val MAX_CHUNK_DAYS: Int = 30
    }
}
