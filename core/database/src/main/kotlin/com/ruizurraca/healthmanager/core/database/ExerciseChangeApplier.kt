package com.ruizurraca.healthmanager.core.database

import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.ExerciseDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.ExerciseChangePage
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/** Applies one page of exercise changes; a session marks both of its spanned days dirty. */
class ExerciseChangeApplier(
    private val transactionRunner: TransactionRunner,
    private val exerciseDao: ExerciseDao,
    private val dirtyDayDao: DirtyDayDao,
    private val syncStateDao: SyncStateDao,
    private val nowEpochMs: () -> Long,
) {
    suspend fun apply(
        page: ExerciseChangePage,
        type: HealthDataType = HealthDataType.EXERCISE,
        cursor: CursorUpdate? = null,
        extraDirtyDays: Set<LocalDate> = emptySet(),
    ): ApplyResult =
        transactionRunner.run {
            val incoming = collapseDuplicateIds(page.upserts)
            val stored = exerciseDao.findVersionsChunked(incoming.map { it.hcId }).associateBy { it.hcId }
            val dirty = extraDirtyDays.toMutableSet()
            val (toWrite, skipped) = partitionStale(incoming, stored, dirty)
            exerciseDao.upsertSessions(toWrite)

            // Orphans: ids inside the re-read window the SDK did not return. A page without a
            // window reconciles nothing, so a normal sync never deletes beyond what it was told to.
            val orphans =
                page.reconciliationWindow
                    ?.let { window ->
                        exerciseDao
                            .idsInWindow(window.startEpochMs, window.endEpochMs)
                            .filterNot { it in page.seenIds }
                    }.orEmpty()
            val deletedIds = (page.deletedIds + orphans).distinct()
            val deleted = exerciseDao.findDatesChunked(deletedIds)
            deleted.forEach { dirty += daysBetween(it.localDateStart, it.localDateEnd) }
            exerciseDao.deleteByIdsChunked(deletedIds)

            dirtyDayDao.enqueue(dirty.map { DirtyDayEntity(type, it, nowEpochMs()) })
            saveSyncState(page, type, cursor)

            ApplyResult(
                written = toWrite.size,
                skippedStale = skipped,
                deleted = deleted.size,
                dirtyDays = dirty,
            )
        }

    /** Two entries for one id in a page: the newest `last_modified` wins, not the first one read. */
    private fun collapseDuplicateIds(sessions: List<ExerciseSessionEntity>): List<ExerciseSessionEntity> {
        val byId = LinkedHashMap<String, ExerciseSessionEntity>()
        sessions.forEach { incoming ->
            val existing = byId[incoming.hcId]
            if (existing == null || incoming.lastModifiedEpochMs >= existing.lastModifiedEpochMs) {
                byId[incoming.hcId] = incoming
            }
        }
        return byId.values.toList()
    }

    private fun partitionStale(
        incoming: List<ExerciseSessionEntity>,
        stored: Map<String, RecordVersion>,
        dirty: MutableSet<LocalDate>,
    ): Pair<List<ExerciseSessionEntity>, Int> {
        val toWrite = mutableListOf<ExerciseSessionEntity>()
        var skipped = 0
        incoming.forEach { session ->
            val previous = stored[session.hcId]
            if (previous != null && session.lastModifiedEpochMs < previous.lastModifiedEpochMs) {
                skipped += 1
            } else {
                toWrite += session
                dirty += daysBetween(session.localDateStart, session.localDateEnd)
                previous?.let { dirty += daysBetween(it.localDateStart, it.localDateEnd) }
            }
        }
        return toWrite to skipped
    }

    private suspend fun saveSyncState(
        page: ExerciseChangePage,
        type: HealthDataType,
        cursor: CursorUpdate?,
    ) {
        val existing = syncStateDao.get(type)
        var state =
            existing ?: SyncStateEntity(
                dataType = type,
                changesToken = null,
                tokenObtainedAtEpochMs = null,
                lastSuccessAtEpochMs = null,
                initialSyncCompletedAtEpochMs = null,
                importCursorEpochMs = null,
                importWindowStartEpochMs = null,
                importWindowEndEpochMs = null,
                importTotalBlocks = null,
                importCompletedBlocks = null,
                tokenRecordClasses = null,
                lastError = null,
            )
        if (page.nextToken != null) {
            val obtainedAt = requireNotNull(page.tokenObtainedAtEpochMs) { "a token needs its timestamp" }
            require(page.tokenRecordClasses.isNotEmpty()) { "a token needs its record-class signature" }
            state =
                state.copy(
                    changesToken = page.nextToken,
                    tokenObtainedAtEpochMs = obtainedAt,
                    tokenRecordClasses = page.tokenRecordClasses.sorted().joinToString(","),
                )
        }
        if (cursor != null) {
            state =
                state.copy(
                    importCursorEpochMs = cursor.cursorStart?.toEpochMilli(),
                    importWindowStartEpochMs = cursor.windowStart.toEpochMilli(),
                    importWindowEndEpochMs = cursor.windowEnd.toEpochMilli(),
                    importCompletedBlocks = cursor.completedBlocks,
                    importTotalBlocks = cursor.totalBlocks,
                )
        }
        if (state != existing) syncStateDao.upsert(state)
    }

    private fun daysBetween(
        start: LocalDate,
        end: LocalDate,
    ): Set<LocalDate> = generateSequence(start) { it.plusDays(1) }.takeWhile { it <= end }.toSet()
}
