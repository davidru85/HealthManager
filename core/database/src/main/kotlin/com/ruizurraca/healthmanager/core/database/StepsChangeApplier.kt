package com.ruizurraca.healthmanager.core.database

import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.StepsDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import com.ruizurraca.healthmanager.core.database.model.StepsChangePage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/**
 * Applies one page of steps changes in a single transaction: conditional upsert keyed by `hc_id`,
 * deletions, dirty-day bookkeeping and the token/cursor updates commit together or not at all.
 */
class StepsChangeApplier(
    private val transactionRunner: TransactionRunner,
    private val stepsDao: StepsDao,
    private val dirtyDayDao: DirtyDayDao,
    private val syncStateDao: SyncStateDao,
    private val nowEpochMs: () -> Long,
) {
    suspend fun apply(
        page: StepsChangePage,
        type: HealthDataType = HealthDataType.STEPS,
        cursor: CursorUpdate? = null,
        extraDirtyDays: Set<LocalDate> = emptySet(),
    ): ApplyResult =
        transactionRunner.run {
            val incoming = collapseDuplicateIds(page.upserts)
            val storedVersions = stepsDao.findVersionsChunked(incoming.map { it.hcId }).associateBy { it.hcId }
            val dirty = extraDirtyDays.toMutableSet()
            val (toWrite, skippedStale) = partitionStale(incoming, storedVersions, dirty)
            stepsDao.upsertRecords(toWrite)

            val deletionIds = deletionIds(page)
            val deletedDates = stepsDao.findDatesChunked(deletionIds)
            deletedDates.forEach { dirty.addAll(daysBetween(it.localDateStart, it.localDateEnd)) }
            stepsDao.deleteByIdsChunked(deletionIds)

            dirtyDayDao.enqueue(dirty.map { DirtyDayEntity(type, it, nowEpochMs()) })
            saveSyncState(page, type, cursor)

            ApplyResult(
                written = toWrite.size,
                skippedStale = skippedStale,
                deleted = deletedDates.size,
                dirtyDays = dirty,
            )
        }

    private fun partitionStale(
        incoming: List<StepsRecordEntity>,
        storedVersions: Map<String, RecordVersion>,
        dirty: MutableSet<LocalDate>,
    ): Pair<List<StepsRecordEntity>, Int> {
        val toWrite = mutableListOf<StepsRecordEntity>()
        var skippedStale = 0
        incoming.forEach { record ->
            val stored = storedVersions[record.hcId]
            if (stored != null && record.lastModifiedEpochMs < stored.lastModifiedEpochMs) {
                skippedStale += 1
            } else {
                toWrite += record
                dirty.addAll(daysBetween(record.localDateStart, record.localDateEnd))
                if (stored != null) dirty.addAll(daysBetween(stored.localDateStart, stored.localDateEnd))
            }
        }
        return toWrite to skippedStale
    }

    private fun daysBetween(
        start: LocalDate,
        end: LocalDate,
    ): Set<LocalDate> =
        buildSet {
            var day = start
            while (day <= end) {
                add(day)
                day = day.plusDays(1)
            }
        }

    private fun collapseDuplicateIds(records: List<StepsRecordEntity>): List<StepsRecordEntity> {
        val byId = LinkedHashMap<String, StepsRecordEntity>()
        records.forEach { incoming ->
            val existing = byId[incoming.hcId]
            if (existing == null || incoming.lastModifiedEpochMs >= existing.lastModifiedEpochMs) {
                byId[incoming.hcId] = incoming
            }
        }
        return byId.values.toList()
    }

    private suspend fun deletionIds(page: StepsChangePage): List<String> {
        val explicit = page.deletedIds
        val window = page.reconciliationWindow ?: return explicit.distinct()
        val orphans =
            stepsDao
                .idsInWindow(window.startEpochMs, window.endEpochMs)
                .filterNot { it in page.seenIds }
        return (explicit + orphans).distinct()
    }

    private suspend fun saveSyncState(
        page: StepsChangePage,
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
