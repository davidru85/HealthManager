package com.ruizurraca.healthmanager.core.data.sync.weight

import com.ruizurraca.healthmanager.core.data.sync.ResyncPlan
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.guardSync
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
import com.ruizurraca.healthmanager.core.database.model.WeightChangePage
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
 * Weight sync. There is no aggregate: the rows are the samples, and duplicates are flagged rather
 * than dropped, so a priority change can promote one later without re-reading Health Connect.
 */
class WeightSyncer(
    private val dataSource: HealthConnectDataSource,
    private val store: SyncStateStore,
    private val applyPage: suspend (WeightChangePage, CursorUpdate?) -> ApplyResult,
    private val resolveDuplicates: suspend (Set<java.time.LocalDate>) -> Unit,
    private val mapper: SyncExceptionMapper,
    private val clock: Clock,
    private val zone: () -> java.time.ZoneId = { clock.zone },
    private val historyRange: suspend () -> Duration = { DEFAULT_HISTORY },
    private val historyGranted: suspend () -> Boolean = { false },
) : TypeSyncer {
    override val type: HealthDataType = HealthDataType.WEIGHT

    override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_WEIGHT)

    override suspend fun sync(trigger: String): TypeSyncResult =
        guardSync(
            mapper = mapper,
            onFailure = { failure -> store.markFailure(type, failure) },
            onPermissionMissing = { missing -> store.markPermissionMissing(type, missing) },
        ) {
            store.reopenImportIfWindowWidened(type, effectiveWindow(historyRange(), historyGranted()))
            val stored = store.get(type)
            val counts =
                if (stored?.initialSyncCompletedAtEpochMs == null) {
                    initialImport()
                } else {
                    try {
                        incremental()
                    } catch (expired: TokenExpiredException) {
                        // Recoverable, and only this type fails: the class goes to the log, the
                        // message can name a date. Without this the type stayed dead forever.
                        mapper.map(expired)
                        resync()
                    }
                }
            store.markSuccess(type, clock.instant())
            counts.toResult()
        }

    private suspend fun initialImport(): Counts {
        val classes = setOf(HcRecordClass.WEIGHT)
        // On a resume the stored token already covers the imported blocks; a new one would silently
        // drop every change made between the two requests.
        val token = store.get(type)?.changesToken ?: dataSource.changesToken(type, classes)
        val now = clock.instant()
        val range = effectiveWindow(historyRange(), historyGranted())
        val windowEnd = now
        val windowStart = windowEnd.minus(range)
        val total = ImportPlanner.totalBlocks(range)

        val stored = store.get(type)
        val resumedStart = stored?.importWindowStartEpochMs?.let { Instant.ofEpochMilli(it) } ?: windowStart
        val resumedEnd = stored?.importWindowEndEpochMs?.let { Instant.ofEpochMilli(it) } ?: windowEnd
        // A reopened import has no window yet, so a stored total would not match the new one.
        val resumedTotal =
            stored?.importTotalBlocks?.takeIf { stored.importWindowStartEpochMs != null } ?: total
        val completed = stored?.importCompletedBlocks ?: 0

        val counts = Counts()
        ImportPlanner.remaining(resumedStart, resumedEnd, completed, resumedTotal).forEachIndexed { offset, block ->
            dataSource.readAll(type, TimeWindow(block.start, block.end), classes) { page ->
                val isLast = page.nextPageToken == null
                counts.add(
                    applyPage(
                        WeightPageMapping.toChangePage(
                            page = page,
                            type = type,
                            nextToken = token,
                            now = now,
                            zone = zone(),
                            recordClasses = classes.map { it.name }.toSet(),
                        ),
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
            // Each block is resolved before the next one is read (ADR-030).
            counts.daysRecomputed += resolveAndDrain(counts.dirty)
            counts.dirty.clear()
        }
        // Days left queued by a run that died after its last block.
        counts.daysRecomputed += resolveAndDrain(counts.dirty)
        store.markInitialCompleted(type, clock.instant())
        return counts
    }

    /**
     * ADR-031: read a window as upserts only. Token stored only when the type has none; no cursor,
     * no reconciliation, no deletion. The days it dirtied are resolved.
     */
    override suspend fun readWindow(window: TimeWindow) {
        val classes = setOf(HcRecordClass.WEIGHT)
        val token =
            store.get(type)?.changesToken ?: dataSource.changesToken(type, classes).also {
                store.saveToken(type, it, clock.instant(), classes)
            }
        val now = clock.instant()
        val dirty = mutableSetOf<java.time.LocalDate>()
        dataSource.readAll(type, window, classes) { page ->
            val applied =
                applyPage(
                    WeightPageMapping
                        .toChangePage(
                            page = page,
                            type = type,
                            nextToken = token,
                            now = now,
                            zone = zone(),
                            recordClasses = classes.map { it.name }.toSet(),
                        ).copy(nextToken = null),
                    null,
                )
            dirty += applied.dirtyDays
        }
        resolveAndDrain(dirty)
    }

    private suspend fun incremental(): Counts {
        // A completed type with no token read nothing forever and reported success; restart the
        // import instead of pretending to be up to date.
        val token = store.get(type)?.changesToken ?: return restartImport()
        val classes = setOf(HcRecordClass.WEIGHT)
        var current = token
        var more = true
        val counts = Counts()
        while (more) {
            val page = dataSource.changes(type, current)
            counts.add(
                applyPage(
                    WeightPageMapping.changesToPage(
                        page = page,
                        type = type,
                        now = clock.instant(),
                        zone = zone(),
                        recordClasses = classes.map { it.name }.toSet(),
                    ),
                    null,
                ),
            )
            current = page.nextToken
            more = page.hasMore
        }
        counts.daysRecomputed = resolveAndDrain(counts.dirty)
        return counts
    }

    /**
     * The expired-token path: a **new** token first, then every page of the bounded re-read, then one
     * final page that deletes what disappeared and stores the token. Applying the window page by page
     * would delete rows that only appear on a later page; the token is stored last so an interruption
     * leaves the expired one in place and the next run repeats the recovery.
     */
    private suspend fun resync(): Counts {
        val classes = setOf(HcRecordClass.WEIGHT)
        val stored = store.get(type)
        val now = clock.instant()
        val freshToken = dataSource.changesToken(type, classes)
        val granted = historyGranted()
        val plan =
            ResyncPlan.window(
                lastSuccessAt = stored?.lastSuccessAtEpochMs?.let(Instant::ofEpochMilli),
                now = now,
                historyGranted = granted,
                capDays = effectiveWindow(historyRange(), granted).toDays().toInt(),
            )
        val seen = mutableSetOf<String>()
        val counts = Counts()
        dataSource.readAll(type, TimeWindow(plan.start, plan.end), classes) { page ->
            seen += page.records.map { it.id }
            val change =
                WeightPageMapping.toChangePage(
                    page = page,
                    type = type,
                    nextToken = freshToken,
                    now = now,
                    zone = zone(),
                    recordClasses = classes.map { it.name }.toSet(),
                )
            // Upsert only: the reconciliation is the final page's job.
            counts.add(applyPage(change.copy(nextToken = null), null))
        }
        counts.add(
            applyPage(
                WeightChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = freshToken,
                    tokenObtainedAtEpochMs = now.toEpochMilli(),
                    tokenRecordClasses = classes.map { it.name }.toSet(),
                    reconciliationWindow = EpochWindow(plan.start.toEpochMilli(), plan.end.toEpochMilli()),
                    seenIds = seen,
                ),
                null,
            ),
        )
        counts.daysRecomputed = resolveAndDrain(counts.dirty)
        return counts
    }

    private suspend fun restartImport(): Counts {
        store.resetImport(type)
        return initialImport()
    }

    private suspend fun resolveAndDrain(pending: Set<java.time.LocalDate>): Int {
        val queued = store.pendingDirtyDays(type)
        val days = (pending + queued)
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
        const val PERMISSION_READ_WEIGHT: String = "android.permission.health.READ_WEIGHT"

        private val DEFAULT_HISTORY: Duration = Duration.ofDays(30)

        /** The configured range, capped at 30 days only when history is not granted. */
        fun effectiveWindow(
            configured: Duration,
            historyGranted: Boolean,
        ): Duration = if (historyGranted) configured else minOf(configured, DEFAULT_HISTORY)
    }
}
