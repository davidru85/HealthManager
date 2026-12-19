package com.ruizurraca.healthmanager.core.database

import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.SleepDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.SleepChangePage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/**
 * Applies one page of sleep changes. Stages are replaced as a block: a session that loses its
 * stages must not keep the old ones, because the block is the unit Health Connect reports.
 */
class SleepChangeApplier(
    private val transactionRunner: TransactionRunner,
    private val sleepDao: SleepDao,
    private val dirtyDayDao: DirtyDayDao,
    private val syncStateDao: SyncStateDao,
    private val nowEpochMs: () -> Long,
) {
    suspend fun apply(
        page: SleepChangePage,
        type: HealthDataType = HealthDataType.SLEEP,
        cursor: CursorUpdate? = null,
        extraDirtyDays: Set<LocalDate> = emptySet(),
    ): ApplyResult =
        transactionRunner.run {
            val dirty = extraDirtyDays.toMutableSet()
            val incoming = collapseDuplicateIds(page.upserts)
            val stored = sleepDao.findVersionsChunked(incoming.map { it.hcId }).associateBy { it.hcId }
            val (toWrite, skipped) = partitionStale(incoming, stored, dirty)
            sleepDao.upsertSessions(toWrite)
            replaceStages(toWrite.map { it.hcId }, page.stages)

            // Orphans: ids inside the re-read window the SDK did not return. A page without a
            // window reconciles nothing, so a normal sync never deletes beyond what it was told to.
            val orphans =
                page.reconciliationWindow
                    ?.let { window ->
                        sleepDao
                            .idsInWindow(window.startEpochMs, window.endEpochMs)
                            .filterNot { it in page.seenIds }
                    }.orEmpty()
            val deletedIds = (page.deletedIds + orphans).distinct()
            val deleted = sleepDao.findDatesChunked(deletedIds)
            deleted.forEach { dirty += it.localDateStart }
            sleepDao.deleteByIdsChunked(deletedIds)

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
    private fun collapseDuplicateIds(
        sessions: List<com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity>,
    ): List<com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity> {
        val byId = LinkedHashMap<String, com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity>()
        sessions.forEach { incoming ->
            val existing = byId[incoming.hcId]
            if (existing == null || incoming.lastModifiedEpochMs >= existing.lastModifiedEpochMs) {
                byId[incoming.hcId] = incoming
            }
        }
        return byId.values.toList()
    }

    private fun partitionStale(
        incoming: List<com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity>,
        stored: Map<String, com.ruizurraca.healthmanager.core.database.model.RecordVersion>,
        dirty: MutableSet<LocalDate>,
    ): Pair<List<com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity>, Int> {
        val toWrite = mutableListOf<com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity>()
        var skipped = 0
        incoming.forEach { session ->
            val previous = stored[session.hcId]
            if (previous != null && session.lastModifiedEpochMs < previous.lastModifiedEpochMs) {
                skipped += 1
            } else {
                toWrite += session
                dirty += session.wakeDate
                previous?.let { dirty += it.localDateStart }
            }
        }
        return toWrite to skipped
    }

    /**
     * The stages come with the session: delete then insert, never merge, so a shorter stage list
     * actually shortens the stored block.
     */
    private suspend fun replaceStages(
        sessionIds: List<String>,
        stages: Map<String, List<com.ruizurraca.healthmanager.core.database.entity.SleepStageEntity>>,
    ) {
        sessionIds.forEach { id ->
            sleepDao.deleteStages(id)
            val block = stages[id].orEmpty()
            if (block.isNotEmpty()) sleepDao.insertStages(block)
        }
    }

    private suspend fun saveSyncState(
        page: SleepChangePage,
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
}
