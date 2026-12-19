package com.ruizurraca.healthmanager.core.database

import com.ruizurraca.healthmanager.core.database.dao.CaloriesDao
import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CaloriesChangePage
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/**
 * Applies one page of calories changes in a single transaction. Both SDK classes live in one table
 * and are told apart by `kind`; a record is never summed locally, the daily row comes from the
 * aggregate call.
 */
class CaloriesChangeApplier(
    private val transactionRunner: TransactionRunner,
    private val caloriesDao: CaloriesDao,
    private val dirtyDayDao: DirtyDayDao,
    private val syncStateDao: SyncStateDao,
    private val nowEpochMs: () -> Long,
) {
    suspend fun apply(
        page: CaloriesChangePage,
        type: HealthDataType = HealthDataType.CALORIES,
        cursor: CursorUpdate? = null,
        extraDirtyDays: Set<LocalDate> = emptySet(),
    ): ApplyResult =
        transactionRunner.run {
            val incoming = collapseDuplicateIds(page.upserts)
            val stored = caloriesDao.findVersionsChunked(incoming.map { it.hcId }).associateBy { it.hcId }
            val dirty = extraDirtyDays.toMutableSet()
            val (toWrite, skipped) = partitionStale(incoming, stored, dirty)
            caloriesDao.upsertRecords(toWrite)

            // Orphans: ids inside the re-read window the SDK did not return. A page without a window
            // reconciles nothing, so a normal sync never deletes beyond what it was told to.
            val orphans =
                page.reconciliationWindow
                    ?.let { window ->
                        caloriesDao
                            .idsInWindow(window.startEpochMs, window.endEpochMs)
                            .filterNot { it in page.seenIds }
                    }.orEmpty()
            val deleted = (page.deletedIds + orphans).distinct()
            val deletedDates = caloriesDao.findDatesChunked(deleted)
            deletedDates.forEach { dirty += daysBetween(it.localDateStart, it.localDateEnd) }
            caloriesDao.deleteByIdsChunked(deleted)

            dirtyDayDao.enqueue(dirty.map { DirtyDayEntity(type, it, nowEpochMs()) })
            saveSyncState(page, type, cursor)

            ApplyResult(
                written = toWrite.size,
                skippedStale = skipped,
                deleted = deletedDates.size,
                dirtyDays = dirty,
            )
        }

    /** Two entries for one id in a page: the newest `last_modified` wins, not the first one read. */
    private fun collapseDuplicateIds(
        records: List<com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity>,
    ): List<com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity> {
        val byId = LinkedHashMap<String, com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity>()
        records.forEach { incoming ->
            val existing = byId[incoming.hcId]
            if (existing == null || incoming.lastModifiedEpochMs >= existing.lastModifiedEpochMs) {
                byId[incoming.hcId] = incoming
            }
        }
        return byId.values.toList()
    }

    private fun partitionStale(
        incoming: List<com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity>,
        stored: Map<String, com.ruizurraca.healthmanager.core.database.model.RecordVersion>,
        dirty: MutableSet<LocalDate>,
    ): Pair<List<com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity>, Int> {
        val toWrite = mutableListOf<com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity>()
        var skipped = 0
        incoming.forEach { record ->
            val previous = stored[record.hcId]
            if (previous != null && record.lastModifiedEpochMs < previous.lastModifiedEpochMs) {
                skipped += 1
            } else {
                toWrite += record
                dirty += daysBetween(record.localDateStart, record.localDateEnd)
                previous?.let { dirty += daysBetween(it.localDateStart, it.localDateEnd) }
            }
        }
        return toWrite to skipped
    }

    private suspend fun saveSyncState(
        page: CaloriesChangePage,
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
    ): Set<LocalDate> =
        generateSequence(start) { it.plusDays(1) }
            .takeWhile { it <= end }
            .toSet()
}
