package com.ruizurraca.healthmanager.core.data.sync.calories

import com.ruizurraca.healthmanager.core.data.sync.ResyncPlan
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.guardSync
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CaloriesChangePage
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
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
 * Calories sync. Total is the primary metric and active is optional: the class set follows the
 * grants, so a revoked optional permission never fails the whole type or erases the active rows.
 *
 * Two conditions are recoverable and both end in the same resync: an expired token, and a stored
 * token whose class signature no longer matches the grants (a revoked or newly granted optional
 * permission changes which classes the token covers).
 */
class CaloriesSyncer(
    private val dataSource: HealthConnectDataSource,
    private val store: SyncStateStore,
    private val applyPage: suspend (CaloriesChangePage, CursorUpdate?) -> ApplyResult,
    private val drainDays: suspend (List<java.time.LocalDate>) -> Int,
    private val mapper: SyncExceptionMapper,
    private val clock: Clock,
    private val zone: () -> java.time.ZoneId = { clock.zone },
    private val historyRange: suspend () -> Duration = { DEFAULT_HISTORY },
    private val historyGranted: suspend () -> Boolean = { false },
    private val grantedPermissions: suspend () -> Set<String> = { emptySet() },
    /**
     * The ids of the stored active-calories rows. The resync's orphan reconciliation looks at every
     * row in the window, so when the active class is not being read its rows have to be reported as
     * still present, or the reconciliation would delete cached data it never had a chance to see.
     */
    private val storedActiveIds: suspend () -> List<String> = { emptyList() },
) : TypeSyncer {
    override val type: HealthDataType = HealthDataType.CALORIES

    override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_TOTAL)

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
                        // A newly granted class has no history in the old token, so the re-read must
                        // cover the full configured range; an expired token re-reads from the last
                        // success. A null anchor is exactly "full range" for `ResyncPlan`.
                        val anchor =
                            if (expired.newClassGranted) {
                                null
                            } else {
                                stored.lastSuccessAtEpochMs?.let(Instant::ofEpochMilli)
                            }
                        resync(lastSuccessAt = anchor)
                    }
                }
            store.markSuccess(type, clock.instant())
            counts.toResult()
        }

    /** The classes to ask for: total is required, active only when granted. */
    internal suspend fun classesToRead(): Set<HcRecordClass> {
        val granted = grantedPermissions()
        return buildSet {
            add(HcRecordClass.CALORIES_TOTAL)
            if (PERMISSION_READ_ACTIVE in granted) add(HcRecordClass.CALORIES_ACTIVE)
        }
    }

    private fun signature(classes: Set<HcRecordClass>): String = classes.map { it.name }.sorted().joinToString(",")

    private suspend fun initialImport(): Counts {
        val classes = classesToRead()
        // On a resume the stored token already covers the imported blocks; a new one would silently
        // drop every change made between the two requests. A token only delivers the classes it was
        // issued for, though: if they differ, request a new one and start over, so the blocks already
        // imported are read again with the new class.
        val previous = store.get(type)
        val reusable = previous?.takeIf { it.tokenRecordClasses == signature(classes) }?.changesToken
        if (reusable == null && previous?.changesToken != null) store.resetImport(type)
        val token = reusable ?: dataSource.changesToken(type, classes)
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
                        CaloriesPageMapping.toChangePage(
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
            // Each block is aggregated before the next one is read (ADR-030).
            counts.daysRecomputed += drainPendingDays(counts.dirty.toList())
            counts.dirty.clear()
        }
        // Days left queued by a run that died after its last block.
        counts.daysRecomputed += drainPendingDays(counts.dirty.toList())
        store.markInitialCompleted(type, clock.instant())
        return counts
    }

    /**
     * ADR-031: read a window as upserts only. Token stored only when the type has none; no cursor,
     * no reconciliation, no deletion. The days it dirtied are recomputed.
     */
    override suspend fun readWindow(window: TimeWindow) {
        val classes = classesToRead()
        val token =
            store.get(type)?.changesToken ?: dataSource.changesToken(type, classes).also {
                store.saveToken(type, it, clock.instant(), classes)
            }
        val now = clock.instant()
        val dirty = mutableSetOf<java.time.LocalDate>()
        dataSource.readAll(type, window, classes) { page ->
            val applied =
                applyPage(
                    CaloriesPageMapping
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
        drainPendingDays(dirty.toList())
    }

    private suspend fun incremental(): Counts {
        // A completed type with no token read nothing forever and reported success; restart the
        // import instead of pretending to be up to date.
        val stored = store.get(type)?.changesToken ?: return restartImport()
        val classes = classesToRead()
        // The token only delivers the classes it was issued for. A revocation makes `changes` throw
        // forever, and a later grant never appears; both are handled by reissuing the token.
        if (store.get(type)?.tokenRecordClasses != signature(classes)) {
            throw TokenExpiredException("$type record classes changed", newClassGranted = wasClassAdded(classes))
        }
        var current = stored
        var more = true
        val counts = Counts()
        while (more) {
            val page = dataSource.changes(type, current)
            counts.add(
                applyPage(
                    CaloriesPageMapping.changesToPage(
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
        counts.daysRecomputed = drainPendingDays(counts.dirty.toList())
        return counts
    }

    /** True when the current grants ask for more classes than the stored token covers. */
    private suspend fun wasClassAdded(classes: Set<HcRecordClass>): Boolean {
        val stored =
            store
                .get(type)
                ?.tokenRecordClasses
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty()
        return (classes.map { it.name }.toSet() - stored).isNotEmpty()
    }

    /**
     * The expired-token path, identical in shape to every other type: a new token first, every page
     * of the bounded re-read applied as upserts only, and one final page that deletes the ids that
     * disappeared and stores the token.
     */
    private suspend fun resync(lastSuccessAt: Instant?): Counts {
        val classes = classesToRead()
        val now = clock.instant()
        val freshToken = dataSource.changesToken(type, classes)
        val granted = historyGranted()
        val plan =
            ResyncPlan.window(
                lastSuccessAt = lastSuccessAt,
                now = now,
                historyGranted = granted,
                capDays = effectiveWindow(historyRange(), granted).toDays().toInt(),
            )
        val seen = mutableSetOf<String>()
        val counts = Counts()
        dataSource.readAll(type, TimeWindow(plan.start, plan.end), classes) { page ->
            seen += page.records.map { it.id }
            val change =
                CaloriesPageMapping.toChangePage(
                    page = page,
                    type = type,
                    nextToken = freshToken,
                    now = now,
                    zone = zone(),
                    recordClasses = classes.map { it.name }.toSet(),
                )
            counts.add(applyPage(change.copy(nextToken = null), null))
        }
        if (HcRecordClass.CALORIES_ACTIVE !in classes) {
            // Not read this run: its rows are cached, not orphans.
            seen += storedActiveIds()
        }
        counts.add(
            applyPage(
                CaloriesChangePage(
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
        counts.daysRecomputed = drainPendingDays(counts.dirty.toList())
        return counts
    }

    private suspend fun restartImport(): Counts {
        store.resetImport(type)
        return initialImport()
    }

    private suspend fun drainPendingDays(pending: List<java.time.LocalDate>): Int {
        val queued = store.pendingDirtyDays(type)
        val days = (pending + queued).distinct().sorted()
        if (days.isEmpty()) return 0
        val done = drainDays(days)
        store.clearDirtyDays(type, days)
        return done
    }

    /** Per-run counters; `dirty` is a set so a day spanning two pages counts one recompute. */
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
        const val PERMISSION_READ_TOTAL: String = "android.permission.health.READ_TOTAL_CALORIES_BURNED"
        const val PERMISSION_READ_ACTIVE: String = "android.permission.health.READ_ACTIVE_CALORIES_BURNED"

        /** The stored `kind` of an active-calories row (the enum's name, as the mapping writes it). */
        const val ACTIVE_KIND: String = "ACTIVE"

        private val DEFAULT_HISTORY: Duration = Duration.ofDays(30)

        /** The configured range, capped at 30 days only when history is not granted. */
        fun effectiveWindow(
            configured: Duration,
            historyGranted: Boolean,
        ): Duration = if (historyGranted) configured else minOf(configured, DEFAULT_HISTORY)
    }
}
