package com.ruizurraca.healthmanager.core.data.sync.steps

import android.database.sqlite.SQLiteFullException
import android.os.RemoteException
import com.ruizurraca.healthmanager.core.data.sync.StepsPageMapping
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.model.StepsChangePage
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Steps sync: token before the first read, newest-first fixed blocks, cursor committed only after a
 * block's drain succeeds. Records are never summed; daily totals come from the aggregate call.
 */
class StepsSyncer
    @Inject
    constructor(
        private val dataSource: HealthConnectDataSource,
        private val store: SyncStateStore,
        private val applyPage: suspend (
            StepsChangePage,
            com.ruizurraca.healthmanager.core.database.model.CursorUpdate?,
        ) -> com.ruizurraca.healthmanager.core.database.model.ApplyResult,
        private val drainDays: suspend (List<java.time.LocalDate>) -> Int,
        private val mapper: SyncExceptionMapper,
        private val clock: Clock,
        private val zone: () -> java.time.ZoneId = { clock.zone },
        private val historyRange: suspend () -> Duration = { HISTORY_WINDOW },
        private val historyGranted: suspend () -> Boolean = { false },
    ) : TypeSyncer {
        override val type: HealthDataType = HealthDataType.STEPS

        override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_STEPS)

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

        private suspend fun initialImport(): Counts {
            // Token first: a read that happens before the token would be lost to the next change page.
            // On a resume the stored token is the one that covers the blocks already imported;
            // requesting a new one would drop every change made between the two requests.
            val token = store.get(type)?.changesToken ?: dataSource.changesToken(type, CLASSES)
            val now = clock.instant()
            val windowEnd = now
            // Read once: the settings snapshot must not change under the import.
            val range = effectiveWindow(historyRange(), historyGranted())
            val windowStart = windowEnd.minus(range)
            val total = ImportPlanner.totalBlocks(range)

            // Reuse the persisted window when a previous run was interrupted: recomputing it from a
            // new clock would shift every boundary and re-read blocks that had already been applied.
            val stored = store.get(type)
            val resumedStart =
                stored?.importWindowStartEpochMs?.let { java.time.Instant.ofEpochMilli(it) } ?: windowStart
            val resumedEnd =
                stored?.importWindowEndEpochMs?.let { java.time.Instant.ofEpochMilli(it) } ?: windowEnd
            val resumedTotal = stored?.importTotalBlocks ?: total
            val completed = stored?.importCompletedBlocks ?: 0

            // Persisting the window happens with the first block's page; the cursor carries the
            // exact bounds, so a resume never recomputes them from a new clock.
            val counts = Counts()
            val remaining =
                ImportPlanner.remaining(resumedStart, resumedEnd, completed, resumedTotal)
            remaining.forEachIndexed { offset, block ->
                // The first block of this run writes the bounds and the token together, in one
                // transaction, so an interruption always leaves a resumable window behind.
                // Every page of the block, cursor only on the last one: advancing the import cursor
                // before the block is fully read would skip the rest of it after an interruption.
                dataSource.readAll(type, TimeWindow(block.start, block.end), CLASSES) { page ->
                    val isLast = page.nextPageToken == null
                    counts.add(
                        applyPage(
                            StepsPageMapping.toChangePage(page, type, token, now, zone()),
                            if (isLast) {
                                com.ruizurraca.healthmanager.core.database.model.CursorUpdate(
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
            // The days the applier marked dirty are the only ones whose totals are recomputed.
            counts.daysRecomputed = drainPendingDays(counts.dirty.toList())
            store.markInitialCompleted(type, clock.instant())
            return counts
        }

        private suspend fun incremental(): Counts {
            val stored = store.get(type)?.changesToken ?: return Counts()
            var token = stored
            var more = true
            val counts = Counts()
            while (more) {
                val page = dataSource.changes(type, token)
                counts.add(
                    applyPage(StepsPageMapping.changesToPage(page, type, clock.instant(), zone()), null),
                )
                token = page.nextToken
                more = page.hasMore
            }
            counts.daysRecomputed = drainPendingDays(counts.dirty.toList())
            return counts
        }

        /**
         * Drains the days the applier marked dirty. The queue is durable and is always the source:
         * a page that committed but whose drain was interrupted still leaves its days enqueued, so
         * reading the queue (not just this page's result) is what makes a deleted day lose its total.
         */
        suspend fun drainPendingDays(pending: List<java.time.LocalDate>): Int {
            val queued = store.pendingDirtyDays(type)
            val days = (pending + queued).distinct().sorted()
            if (days.isEmpty()) return 0
            val done = drainDays(days)
            store.clearDirtyDays(type, days)
            // A day counts once even when it spanned several blocks: the list is already distinct.
            return done
        }

        /** Per-run counters; `dirty` is a set so a day seen in two pages is one recompute. */
        private class Counts {
            var upserted: Int = 0
            var deleted: Int = 0
            var daysRecomputed: Int = 0
            val dirty = mutableSetOf<java.time.LocalDate>()

            fun add(result: com.ruizurraca.healthmanager.core.database.model.ApplyResult) {
                upserted += result.written
                deleted += result.deleted
                dirty += result.dirtyDays
            }

            fun toResult(): TypeSyncResult =
                TypeSyncResult.Synced(upserted = upserted, deleted = deleted, daysRecomputed = daysRecomputed)
        }

        companion object {
            /**
             * The import window the design mandates: the configured range (365 days by default) when
             * history is granted, capped at 30 days otherwise. A narrower configured range always wins.
             */
            fun effectiveWindow(
                configured: Duration,
                historyGranted: Boolean,
            ): Duration = if (historyGranted) configured else minOf(configured, NO_HISTORY_WINDOW)

            const val NO_HISTORY_WINDOW_DAYS: Long = 30

            private val NO_HISTORY_WINDOW: Duration = Duration.ofDays(NO_HISTORY_WINDOW_DAYS)

            const val PERMISSION_READ_STEPS = "android.permission.health.READ_STEPS"
            val CLASSES: Set<HcRecordClass> = setOf(HcRecordClass.STEPS)
            val HISTORY_WINDOW: Duration = Duration.ofDays(30)
        }
    }
