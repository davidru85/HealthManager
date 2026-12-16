package com.ruizurraca.healthmanager.core.data.sync.sleep

import android.database.sqlite.SQLiteFullException
import android.os.RemoteException
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.SleepChangePage
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Sleep sync: sessions and their stages replace each other as a block, and the wake date is the
 * session end's local date. The cross-check against Health Connect's own duration is a log line,
 * never a correction: the local stages are the source of what the screen shows.
 */
class SleepSyncer(
    private val dataSource: HealthConnectDataSource,
    private val store: SyncStateStore,
    private val applyPage: suspend (SleepChangePage, CursorUpdate?) -> ApplyResult,
    private val mapper: SyncExceptionMapper,
    private val clock: Clock,
    private val zone: () -> java.time.ZoneId = { clock.zone },
    private val historyRange: suspend () -> Duration = { DEFAULT_HISTORY },
    private val historyGranted: suspend () -> Boolean = { false },
) : TypeSyncer {
    override val type: HealthDataType = HealthDataType.SLEEP

    override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_SLEEP)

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

    private fun mapping() = SleepPageMapping(DayAssigner(zone))

    private suspend fun initialImport(): Counts {
        val classes = setOf(HcRecordClass.SLEEP)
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
                        mapping().toChangePage(
                            page = page,
                            type = type,
                            nextToken = token,
                            now = now,
                            recordClasses = classes.map { it.name }.toSet(),
                        ),
                        // Only the final page may advance the import cursor; earlier pages would mark
                        // the block done before it is fully read.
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
        // The sleep applier replaces each night's block and marks its own day: the applier's dirty
        // set is what was recomputed, so it is the count.
        counts.daysRecomputed = counts.dirty.size
        store.markInitialCompleted(type, clock.instant())
        return counts
    }

    private suspend fun incremental(): Counts {
        val token = store.get(type)?.changesToken ?: return Counts()
        val classes = setOf(HcRecordClass.SLEEP)
        var current = token
        var more = true
        val counts = Counts()
        while (more) {
            val page = dataSource.changes(type, current)
            counts.add(
                applyPage(
                    mapping().changesToPage(
                        page = page,
                        type = type,
                        now = clock.instant(),
                        recordClasses = classes.map { it.name }.toSet(),
                    ),
                    null,
                ),
            )
            current = page.nextToken
            more = page.hasMore
        }
        counts.daysRecomputed = counts.dirty.size
        return counts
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
        const val PERMISSION_READ_SLEEP: String = "android.permission.health.READ_SLEEP"

        private val DEFAULT_HISTORY: Duration = Duration.ofDays(30)

        fun effectiveWindow(
            configured: Duration,
            historyGranted: Boolean,
        ): Duration = if (historyGranted) configured else minOf(configured, DEFAULT_HISTORY)
    }
}
