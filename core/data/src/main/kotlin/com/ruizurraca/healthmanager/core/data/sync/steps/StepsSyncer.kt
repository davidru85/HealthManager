package com.ruizurraca.healthmanager.core.data.sync.steps

import com.ruizurraca.healthmanager.core.data.sync.StepsPageMapping
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.guardSync
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.model.StepsChangePage
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Steps sync: token before the first read, newest-first fixed blocks, cursor committed only after a
 * block's drain succeeds. Records are never summed; daily totals come from the aggregate call.
 */
class StepsSyncer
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
            guardSync(
                mapper = mapper,
                onFailure = { failure -> store.markFailure(type, failure) },
                onPermissionMissing = { missing -> store.markPermissionMissing(type, missing) },
            ) {
                store.reopenImportIfWindowWidened(type, effectiveWindow(historyRange(), historyGranted()))
                val stored = store.get(type)
                try {
                    val counts = if (stored?.initialSyncCompletedAtEpochMs == null) initialImport() else incremental()
                    store.markSuccess(type, clock.instant())
                    counts.toResult()
                } catch (expired: TokenExpiredException) {
                    // Recoverable: re-read a window instead of failing this type forever. The
                    // exception goes to the log by class; its message can name a date.
                    mapper.map(expired)
                    resyncAfterExpiry()
                }
            }

        /**
         * The expired-token path: a **new** token first, then the bounded re-read, then the orphan
         * reconciliation, then every day the window touched is recomputed.
         *
         * A new token first is what makes a crash mid-recovery safe: the stored token is valid even
         * if the re-read never finishes, so the next run resumes instead of failing again.
         *
         * Orphans are deleted only inside the window and only for a class the SDK still returned in
         * the same page set; a class whose permission was revoked keeps its cache, because its
         * absence is not evidence that the user deleted the data.
         */
        private suspend fun resyncAfterExpiry(): TypeSyncResult {
            val stored = store.get(type)
            val at = clock.instant()
            // New token before any read: a crash here leaves a usable token, not a dead one.
            val freshToken = dataSource.changesToken(type, CLASSES)
            val plan =
                com.ruizurraca.healthmanager.core.data.sync.ResyncPlan.window(
                    lastSuccessAt = stored?.lastSuccessAtEpochMs?.let { java.time.Instant.ofEpochMilli(it) },
                    now = at,
                    historyGranted = historyGranted(),
                    capDays = effectiveWindow(historyRange(), historyGranted()).toDays().toInt(),
                )
            val window =
                com.ruizurraca.healthmanager.core.healthconnect.dto
                    .TimeWindow(plan.start, plan.end)
            val seen = mutableSetOf<String>()
            val counts = Counts()
            val windowSpan =
                com.ruizurraca.healthmanager.core.database.model.EpochWindow(
                    startEpochMs = plan.start.toEpochMilli(),
                    endEpochMs = plan.end.toEpochMilli(),
                )
            var token: String? = null
            do {
                val page = dataSource.read(type, window, token, CLASSES)
                seen += page.records.map { it.id }
                // No reconciliation window and no token per page: page 1 would delete every row that
                // only page 2 returns, and storing the token on page 1 makes that loss permanent if
                // the run is interrupted. Both are the final page's job, once everything was read.
                counts.add(
                    applyPage(
                        StepsPageMapping
                            .toChangePage(
                                page = page,
                                type = type,
                                nextToken = freshToken,
                                now = at,
                                zone = zone(),
                            ).copy(nextToken = null),
                        null,
                    ),
                )
                token = page.nextPageToken
            } while (token != null)
            // One final, atomic page: delete what disappeared inside the window and store the token.
            counts.add(
                applyPage(
                    com.ruizurraca.healthmanager.core.database.model.StepsChangePage(
                        upserts = emptyList(),
                        deletedIds = emptyList(),
                        nextToken = freshToken,
                        tokenObtainedAtEpochMs = at.toEpochMilli(),
                        tokenRecordClasses = CLASSES.map { it.name }.toSet(),
                        reconciliationWindow = windowSpan,
                        seenIds = seen,
                    ),
                    null,
                ),
            )
            // Every day of the window is dirty: the reconciliation may have changed any of them.
            counts.dirty += plan.dirtyDays(zone())
            counts.daysRecomputed = drainPendingDays(counts.dirty.toList())
            store.markSuccess(type, clock.instant())
            return counts.toResult()
        }

        /**
         * ADR-031: read a window as upserts only. The token is stored only when the type has none
         * (a read before any token would be lost to the next change page), never advanced by this
         * pass, and no import cursor is written. Days the applier marked dirty are recomputed.
         */
        override suspend fun readWindow(window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow) {
            val token =
                store.get(type)?.changesToken ?: dataSource.changesToken(type, CLASSES).also {
                    store.saveToken(type, it, clock.instant(), CLASSES)
                }
            val now = clock.instant()
            val dirty = mutableSetOf<java.time.LocalDate>()
            dataSource.readAll(type, window, CLASSES) { page ->
                val applied =
                    applyPage(
                        StepsPageMapping
                            .toChangePage(page, type, token, now, zone())
                            .copy(nextToken = null),
                        null,
                    )
                dirty += applied.dirtyDays
            }
            drainPendingDays(dirty.toList())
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
            // A reopened import has no window yet, so a stored total would not match the new one.
            val resumedTotal =
                stored?.importTotalBlocks?.takeIf { stored.importWindowStartEpochMs != null } ?: total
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
                // Each block is aggregated before the next one is read (ADR-030), so the lists fill
                // block by block instead of at the end of the whole range.
                counts.daysRecomputed += drainPendingDays(counts.dirty.toList())
                counts.dirty.clear()
            }
            // Days left queued by a run that died after its last block.
            counts.daysRecomputed += drainPendingDays(counts.dirty.toList())
            store.markInitialCompleted(type, clock.instant())
            return counts
        }

        private suspend fun incremental(): Counts {
            // A completed type with no token read nothing forever and reported success; restart the
            // import instead of pretending to be up to date.
            val stored = store.get(type)?.changesToken ?: return restartImport()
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

        private suspend fun restartImport(): Counts {
            store.resetImport(type)
            return initialImport()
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
