package com.ruizurraca.healthmanager.core.data.sync.exercise

import android.database.sqlite.SQLiteFullException
import android.os.RemoteException
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.ExerciseChangePage
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcExerciseRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Exercise sync: sessions are stored with both spanned dates and duplicates are flagged by overlap. */
class ExerciseSyncer(
    private val dataSource: HealthConnectDataSource,
    private val store: SyncStateStore,
    private val applyPage: suspend (ExerciseChangePage, CursorUpdate?) -> ApplyResult,
    private val resolveDuplicates: suspend (Set<java.time.LocalDate>) -> Unit,
    private val mapper: SyncExceptionMapper,
    private val clock: Clock,
    private val zone: () -> java.time.ZoneId = { clock.zone },
    private val historyRange: suspend () -> Duration = { DEFAULT_HISTORY },
    private val historyGranted: suspend () -> Boolean = { false },
) : TypeSyncer {
    override val type: HealthDataType = HealthDataType.EXERCISE

    override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_EXERCISE)

    override suspend fun sync(trigger: String): TypeSyncResult =
        try {
            val stored = store.get(type)
            val counts = if (stored?.initialSyncCompletedAtEpochMs == null) initialImport() else incremental()
            store.markSuccess(type, clock.instant())
            counts.toResult()
        } catch (error: SecurityException) {
            store.markPermissionMissing(type, missing = true)
            throw error
        } catch (error: IOException) {
            store.markFailure(type, mapper.map(error))
            throw error
        } catch (error: RemoteException) {
            store.markFailure(type, mapper.map(error))
            throw error
        } catch (error: SQLiteFullException) {
            store.markFailure(type, mapper.map(error))
            throw error
        }

    private fun assigner() = DayAssigner(zone)

    private suspend fun initialImport(): Counts {
        val classes = setOf(HcRecordClass.EXERCISE)
        val token = dataSource.changesToken(type, classes)
        val now = clock.instant()
        val range = effectiveWindow(historyRange(), historyGranted())
        val windowEnd = now
        val windowStart = windowEnd.minus(range)
        val total = ImportPlanner.totalBlocks(range)

        val stored = store.get(type)
        val resumedStart = stored?.importWindowStartEpochMs?.let { Instant.ofEpochMilli(it) } ?: windowStart
        val resumedEnd = stored?.importWindowEndEpochMs?.let { Instant.ofEpochMilli(it) } ?: windowEnd
        val resumedTotal = stored?.importTotalBlocks ?: total
        val completed = stored?.importCompletedBlocks ?: 0

        val counts = Counts()
        ImportPlanner.remaining(resumedStart, resumedEnd, completed, resumedTotal).forEachIndexed { offset, block ->
            dataSource.readAll(type, TimeWindow(block.start, block.end), classes) { page ->
                val isLast = page.nextPageToken == null
                counts.add(
                    applyPage(
                        toPage(page.records, token, now, classes.map { it.name }.toSet()),
                        // Only the final page advances the cursor.
                        if (isLast) {
                            CursorUpdate(
                                cursorStart = block.end,
                                windowStart = resumedStart,
                                windowEnd = resumedEnd,
                                completedBlocks = completed + offset + 1,
                                totalBlocks = resumedTotal,
                            )
                        } else {
                            null
                        },
                    ),
                )
            }
        }
        counts.daysRecomputed = resolveAndClear(counts.dirty)
        store.markInitialCompleted(type, clock.instant())
        return counts
    }

    private suspend fun incremental(): Counts {
        val token = store.get(type)?.changesToken ?: return Counts()
        val classes = setOf(HcRecordClass.EXERCISE)
        var current = token
        var more = true
        val counts = Counts()
        while (more) {
            val page = dataSource.changes(type, current)
            counts.add(
                applyPage(
                    com.ruizurraca.healthmanager.core.database.model.ExerciseChangePage(
                        upserts = page.upserts.filterIsInstance<HcExerciseRecord>().map { it.toEntity() },
                        deletedIds = page.deletedIds,
                        nextToken = page.nextToken,
                        tokenObtainedAtEpochMs = clock.instant().toEpochMilli(),
                        tokenRecordClasses = classes.map { it.name }.toSet(),
                    ),
                    null,
                ),
            )
            current = page.nextToken
            more = page.hasMore
        }
        counts.daysRecomputed = resolveAndClear(counts.dirty)
        return counts
    }

    private fun toPage(
        records: List<HcRecord>,
        token: String,
        now: Instant,
        classes: Set<String>,
    ) = ExerciseChangePage(
        upserts = records.filterIsInstance<HcExerciseRecord>().map { it.toEntity() },
        deletedIds = records.filterNot { it is HcExerciseRecord }.map(HcRecord::id),
        nextToken = token,
        tokenObtainedAtEpochMs = now.toEpochMilli(),
        tokenRecordClasses = classes,
    )

    private fun HcExerciseRecord.toEntity(): ExerciseSessionEntity {
        val spanned = assigner().daysSpanned(start, startOffsetSeconds, end, endOffsetSeconds)
        return ExerciseSessionEntity(
            hcId = id,
            exerciseType = exerciseTypeCode,
            title = title,
            notes = notes,
            startEpochMs = start.toEpochMilli(),
            startOffsetSeconds = startOffsetSeconds,
            endEpochMs = end.toEpochMilli(),
            endOffsetSeconds = endOffsetSeconds,
            originPackage = originPackage,
            lastModifiedEpochMs = lastModified.toEpochMilli(),
            localDateStart = spanned.start,
            localDateEnd = spanned.endInclusive,
            duplicateOf = null,
        )
    }

    private suspend fun resolveAndClear(dirty: Set<java.time.LocalDate>): Int {
        val days = dirty + store.pendingDirtyDays(type)
        if (days.isEmpty()) return 0
        resolveDuplicates(days)
        store.clearDirtyDays(type, days.sorted())
        return days.size
    }

    /** Per-run counters; `dirty` is a set so one day counts one recompute. */
    private class Counts {
        var deleted: Int = 0
        val dirty = mutableSetOf<java.time.LocalDate>()
        var daysRecomputed: Int = 0
        private var upserted: Int = 0

        fun add(result: ApplyResult) {
            upserted += result.written
            deleted += result.deleted
            dirty += result.dirtyDays
        }

        fun toResult(): TypeSyncResult =
            TypeSyncResult.Synced(upserted = upserted, deleted = deleted, daysRecomputed = daysRecomputed)
    }

    companion object {
        const val PERMISSION_READ_EXERCISE: String = "android.permission.health.READ_EXERCISE"

        private val DEFAULT_HISTORY: Duration = Duration.ofDays(30)

        fun effectiveWindow(
            configured: Duration,
            historyGranted: Boolean,
        ): Duration = if (historyGranted) configured else minOf(configured, DEFAULT_HISTORY)
    }
}
