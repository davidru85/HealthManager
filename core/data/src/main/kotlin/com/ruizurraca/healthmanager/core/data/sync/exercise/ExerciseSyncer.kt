package com.ruizurraca.healthmanager.core.data.sync.exercise

import com.ruizurraca.healthmanager.core.data.sync.ResyncPlan
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.guardSync
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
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

    /**
     * ADR-031: read a window as upserts only. Token stored only when the type has none; no cursor,
     * no reconciliation, no deletion. The days it dirtied are resolved.
     */
    override suspend fun readWindow(window: TimeWindow) {
        val classes = setOf(HcRecordClass.EXERCISE)
        val token =
            store.get(type)?.changesToken ?: dataSource.changesToken(type, classes).also {
                store.saveToken(type, it, clock.instant(), classes)
            }
        val now = clock.instant()
        val dirty = mutableSetOf<java.time.LocalDate>()
        dataSource.readAll(type, window, classes) { page ->
            val applied =
                applyPage(
                    toPage(page.records, now, classes).copy(nextToken = null),
                    null,
                )
            dirty += applied.dirtyDays
        }
        resolveAndClear(dirty)
    }

    private fun toPage(
        records: List<com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord>,
        now: Instant,
        classes: Set<HcRecordClass>,
    ) = ExerciseChangePage(
        upserts = records.filterIsInstance<HcExerciseRecord>().map { it.toEntity() },
        deletedIds = emptyList(),
        nextToken = null,
        tokenObtainedAtEpochMs = now.toEpochMilli(),
        tokenRecordClasses = classes.map { it.name }.toSet(),
    )

    private fun assigner() = DayAssigner(zone)

    private suspend fun initialImport(): Counts {
        val classes = setOf(HcRecordClass.EXERCISE)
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
            // Each block is resolved before the next one is read (ADR-030).
            counts.daysRecomputed += resolveAndClear(counts.dirty)
            counts.dirty.clear()
        }
        // Days left queued by a run that died after its last block.
        counts.daysRecomputed += resolveAndClear(counts.dirty)
        store.markInitialCompleted(type, clock.instant())
        return counts
    }

    private suspend fun incremental(): Counts {
        // A completed type with no token read nothing forever and reported success; restart the
        // import instead of pretending to be up to date.
        val token = store.get(type)?.changesToken ?: return restartImport()
        val classes = setOf(HcRecordClass.EXERCISE)
        var current = token
        var more = true
        val counts = Counts()
        while (more) {
            val page = dataSource.changes(type, current)
            // The page said the token is dead: the recovery re-reads a window. Previously this was
            // ignored here, so the new token was stored and every change in between was lost.
            if (page.tokenExpired) throw TokenExpiredException("$type changes token expired")
            counts.add(
                applyPage(
                    ExerciseChangePage(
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

    /**
     * The expired-token path: a new token first, every page of the bounded re-read as upserts only,
     * then one final page that deletes what disappeared and stores the token. Storing the token last
     * makes an interruption safe: the expired token stays and the next run repeats the recovery.
     */
    private suspend fun resync(): Counts {
        val classes = setOf(HcRecordClass.EXERCISE)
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
            // A record page never carries deletions; the upserts are all this pass writes.
            counts.add(
                applyPage(
                    toPage(
                        page.records,
                        freshToken,
                        now,
                        classes
                            .map {
                                it.name
                            }.toSet(),
                    ).copy(nextToken = null),
                    null,
                ),
            )
        }
        counts.add(
            applyPage(
                ExerciseChangePage(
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
        counts.daysRecomputed = resolveAndClear(counts.dirty)
        return counts
    }

    private suspend fun restartImport(): Counts {
        store.resetImport(type)
        return initialImport()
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
