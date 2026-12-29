package com.ruizurraca.healthmanager.core.data.sync.heartrate

import com.ruizurraca.healthmanager.core.data.sync.ResyncPlan
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.guardSync
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Heart-rate sync: the series header and its samples are stored as one block, then each dirty day
 * gets the per-minute dedup and its summary.
 *
 * The changes token is **persisted**, not thrown away: without it the type could only ever re-read
 * the last 24 hours, so deletions were invisible, anything older than a day was lost, and a run
 * returning more than one page was truncated. The initial import also stores its progress, so an
 * interrupted import resumes instead of starting from zero with no progress shown.
 *
 * Resting heart rate is an optional class: it is requested only when its permission is granted, so a
 * denied optional grant never marks the whole type as "permission missing".
 */
class HeartRateSyncer(
    private val dataSource: HealthConnectDataSource,
    private val store: SyncStateStore,
    private val applySamples: suspend (HcRecordsPage) -> ApplyResult,
    private val applyChanges: suspend (HcChangesPage) -> ApplyResult = { ApplyResult(0, 0, 0, emptySet()) },
    private val resolveDays: suspend (Set<java.time.LocalDate>) -> Unit,
    /** The local ids inside the resync window, for the orphan reconciliation. */
    private val idsInWindow: suspend (Long, Long) -> List<String> = { _, _ -> emptyList() },
    private val mapper: SyncExceptionMapper,
    private val clock: Clock,
    private val historyRange: suspend () -> Duration = { DEFAULT_HISTORY },
    private val historyGranted: suspend () -> Boolean = { false },
    private val grantedPermissions: suspend () -> Set<String> = { emptySet() },
    /**
     * Rebuilds the buckets of a condensed day the page touches, before the page is applied
     * (P16-11). An empty set means the day kept its summary.
     */
    private val refreshCondensed: suspend (List<HcRecord>, List<String>) -> Set<java.time.LocalDate> =
        { _, _ -> emptySet() },
) : TypeSyncer {
    override val type: HealthDataType = HealthDataType.HEART_RATE

    override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_HEART_RATE)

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
                        mapper.map(expired)
                        resync()
                    }
                }
            store.markSuccess(type, clock.instant())
            counts.toResult()
        }

    private fun signature(classes: Set<HcRecordClass>): String = classes.map { it.name }.sorted().joinToString(",")

    /** Heart rate is required; resting is optional and its grant decides whether it is asked for. */
    internal suspend fun classesToRead(): Set<HcRecordClass> {
        val granted = grantedPermissions()
        return buildSet {
            add(HcRecordClass.HEART_RATE)
            if (PERMISSION_READ_RESTING in granted) add(HcRecordClass.RESTING_HEART_RATE)
        }
    }

    private suspend fun initialImport(): Counts {
        val classes = classesToRead()
        // On a resume the stored token already covers the imported blocks; a new one would silently
        // drop every change made between the two requests.
        // A token only delivers the classes it was issued for: if they differ, start over.
        val previous = store.get(type)
        val storedToken = previous?.takeIf { it.tokenRecordClasses == signature(classes) }?.changesToken
        if (storedToken == null && previous?.changesToken != null) store.resetImport(type)
        val token = storedToken ?: dataSource.changesToken(type, classes)
        val now = clock.instant()
        // Stored before the first block: a resumed import must replay changes from this token.
        if (storedToken == null) store.saveToken(type, token, now, classes)
        val range = effectiveWindow(historyRange(), historyGranted())
        val windowEnd = now
        val windowStart = windowEnd.minus(range)
        val total = ImportPlanner.totalBlocks(range)

        val stored = store.get(type)
        val resumedStart = stored?.importWindowStartEpochMs?.let(Instant::ofEpochMilli) ?: windowStart
        val resumedEnd = stored?.importWindowEndEpochMs?.let(Instant::ofEpochMilli) ?: windowEnd
        // A reopened import has no window yet, so a stored total would not match the new one.
        val resumedTotal =
            stored?.importTotalBlocks?.takeIf { stored.importWindowStartEpochMs != null } ?: total
        val completed = stored?.importCompletedBlocks ?: 0

        val counts = Counts()
        ImportPlanner.remaining(resumedStart, resumedEnd, completed, resumedTotal).forEachIndexed { offset, block ->
            dataSource.readAll(type, TimeWindow(block.start, block.end), classes) { page ->
                counts.add(applyPage(page))
                // Progress is saved only after the block's last page, so a resume never skips records.
                if (page.nextPageToken == null) {
                    store.saveImportProgress(
                        type = type,
                        windowStart = resumedStart,
                        windowEnd = resumedEnd,
                        completed = completed + offset + 1,
                        total = resumedTotal,
                        cursorStart = block.end,
                    )
                }
            }
            // Each block is resolved before the next one is read (ADR-030).
            counts.daysRecomputed += resolveAndClear(counts.dirty)
            counts.dirty.clear()
        }
        // Days left queued by a run that died after its last block.
        counts.daysRecomputed += resolveAndClear(counts.dirty)
        store.saveToken(type, token, now, classes)
        store.markInitialCompleted(type, clock.instant())
        return counts
    }

    private suspend fun incremental(): Counts {
        val classes = classesToRead()
        val covered = store.get(type)?.tokenRecordClasses.orEmpty()
        val resting = HcRecordClass.RESTING_HEART_RATE
        // A new grant: the whole window has to be read again, with a token that covers it.
        val newlyGranted = resting.name !in covered && resting in classes
        // A completed type with no token read nothing forever and reported success; restart the
        // import instead of pretending to be up to date.
        val stored = store.get(type)?.changesToken?.takeUnless { newlyGranted } ?: return restartImport()
        // A token issued with resting heart rate may throw once that grant is revoked.
        if (resting.name in covered && resting !in classes) {
            throw TokenExpiredException("$type record classes changed")
        }
        var current = stored
        var more = true
        val counts = Counts()
        while (more) {
            val page = dataSource.changes(type, current)
            if (page.tokenExpired) throw TokenExpiredException("$type changes token expired")
            counts.add(applyChangePage(page))
            // The apply is idempotent, so the token may be stored after it: an interruption here
            // repeats one page, never skips one.
            store.saveToken(type, page.nextToken, clock.instant(), classes)
            current = page.nextToken
            more = page.hasMore
        }
        counts.daysRecomputed = resolveAndClear(counts.dirty)
        return counts
    }

    /**
     * ADR-031: read a window as upserts only. Token stored only when the type has none; no cursor,
     * no reconciliation, no deletion. The days it dirtied are resolved.
     */
    override suspend fun readWindow(window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow) {
        val classes = classesToRead()
        val token =
            store.get(type)?.changesToken ?: dataSource.changesToken(type, classes).also {
                store.saveToken(type, it, clock.instant(), classes)
            }
        val now = clock.instant()
        val dirty = mutableSetOf<java.time.LocalDate>()
        dataSource.readAll(type, window, classes) { page ->
            dirty += applyPage(page).dirtyDays
        }
        resolveAndClear(dirty)
    }

    /**
     * The expired-token path. One extra step the other types do not need: heart rate stores series
     * whose ids only the re-read can prove still exist, so after every page is read, the ids inside
     * the window that were **not** seen are deleted as orphans.
     */
    private suspend fun resync(): Counts {
        val classes = classesToRead()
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
            counts.add(applyPage(page))
        }
        val orphans =
            idsInWindow(plan.start.toEpochMilli(), plan.end.toEpochMilli())
                .filterNot { it in seen }
                .chunked(RECONCILE_CHUNK)
        orphans.forEach { chunk ->
            // The applier reports the days it used to occupy, so the summary clears them.
            counts.add(applyChangePage(HcChangesPage(emptyList(), chunk, freshToken, false, false)))
        }
        store.saveToken(type, freshToken, now, classes)
        counts.daysRecomputed = resolveAndClear(counts.dirty)
        return counts
    }

    /**
     * The refresh must precede the apply (P16-11): while the page is unapplied, the deleted series
     * and the old version of an edited one are still stored, so a crash re-derives the same days.
     */
    private suspend fun applyPage(page: HcRecordsPage): ApplyResult {
        val refreshed = refreshCondensed(page.records, emptyList())
        val result = applySamples(page)
        return if (refreshed.isEmpty()) result else result.copy(dirtyDays = result.dirtyDays + refreshed)
    }

    private suspend fun applyChangePage(page: HcChangesPage): ApplyResult {
        val refreshed = refreshCondensed(page.upserts, page.deletedIds)
        val result = applyChanges(page)
        return if (refreshed.isEmpty()) result else result.copy(dirtyDays = result.dirtyDays + refreshed)
    }

    private suspend fun restartImport(): Counts {
        store.resetImport(type)
        return initialImport()
    }

    private suspend fun resolveAndClear(dirty: Set<java.time.LocalDate>): Int {
        val queued = store.pendingDirtyDays(type)
        val days = dirty + queued
        if (days.isEmpty()) return 0
        // The resolver loads every sample of the days it is given, so it is given one day at a time.
        days.sorted().chunked(RESOLVE_DAYS_PER_PASS).forEach { resolveDays(it.toSet()) }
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
        private const val RESOLVE_DAYS_PER_PASS = 1

        const val PERMISSION_READ_HEART_RATE: String = "android.permission.health.READ_HEART_RATE"
        const val PERMISSION_READ_RESTING: String = "android.permission.health.READ_RESTING_HEART_RATE"

        /** The applier's `IN (:ids)` deletes are chunked; the coordinator must not build a huge list. */
        private const val RECONCILE_CHUNK = 500

        private val DEFAULT_HISTORY: Duration = Duration.ofDays(30)

        fun effectiveWindow(
            configured: Duration,
            historyGranted: Boolean,
        ): Duration = if (historyGranted) configured else minOf(configured, DEFAULT_HISTORY)
    }
}
