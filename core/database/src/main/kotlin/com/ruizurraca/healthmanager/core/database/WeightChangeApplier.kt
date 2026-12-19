package com.ruizurraca.healthmanager.core.database

import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import com.ruizurraca.healthmanager.core.database.dao.WeightDao
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import com.ruizurraca.healthmanager.core.database.model.WeightChangePage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.LocalDate

/**
 * Applies one page of weight changes and records the days that must be re-resolved. The duplicate
 * flags themselves are computed one layer up (`:core:data`), because the deduplicator lives in
 * `:core:domain` and this module must not depend on it.
 */
class WeightChangeApplier(
    private val transactionRunner: TransactionRunner,
    private val weightDao: WeightDao,
    private val dirtyDayDao: DirtyDayDao,
    private val syncStateDao: SyncStateDao,
    private val nowEpochMs: () -> Long,
) {
    suspend fun apply(
        page: WeightChangePage,
        type: HealthDataType = HealthDataType.WEIGHT,
        cursor: CursorUpdate? = null,
        extraDirtyDays: Set<LocalDate> = emptySet(),
    ): ApplyResult =
        transactionRunner.run {
            val incoming = collapseDuplicateIds(page.upserts)
            val stored = weightDao.findVersionsChunked(incoming.map { it.hcId }).associateBy { it.hcId }
            val dirty = extraDirtyDays.toMutableSet()
            val (toWrite, skipped) = partitionStale(incoming, stored, dirty)
            weightDao.upsertRecords(toWrite)

            // Orphans: ids inside the re-read window the SDK did not return. Only a window the caller
            // set is reconciled, so a normal page never deletes anything it was not told to.
            val orphans =
                page.reconciliationWindow
                    ?.let { window ->
                        weightDao
                            .idsInWindow(window.startEpochMs, window.endEpochMs)
                            .filterNot { it in page.seenIds }
                    }.orEmpty()
            val deleted = (page.deletedIds + orphans).distinct()
            val deletedDates = weightDao.findDatesChunked(deleted)
            deletedDates.forEach { dirty += it.localDateStart }
            weightDao.deleteByIdsChunked(deleted)

            // A deletion can promote a duplicate to winner, so its day is dirty too even though the
            // remaining row was not touched by this page.
            dirtyDayDao.enqueue(dirty.map { DirtyDayEntity(type, it, nowEpochMs()) })
            saveSyncState(page, type, cursor)

            ApplyResult(
                written = toWrite.size,
                skippedStale = skipped,
                deleted = deletedDates.size,
                dirtyDays = dirty,
            )
        }

    /** The union of the days to resolve plus one day either side, so adjacent pairs are seen. */
    suspend fun candidateWindow(requested: Set<LocalDate>): List<WeightRecordEntity> {
        if (requested.isEmpty()) return emptyList()
        val from = requested.minOf { it }.minusDays(1)
        val to = requested.maxOf { it }.plusDays(1)
        return weightDao.recordsBetween(from, to)
    }

    /** Two entries for one id in a page: the newest `last_modified` wins, not the first one read. */
    private fun collapseDuplicateIds(records: List<WeightRecordEntity>): List<WeightRecordEntity> {
        val byId = LinkedHashMap<String, WeightRecordEntity>()
        records.forEach { incoming ->
            val existing = byId[incoming.hcId]
            if (existing == null || incoming.lastModifiedEpochMs >= existing.lastModifiedEpochMs) {
                byId[incoming.hcId] = incoming
            }
        }
        return byId.values.toList()
    }

    private fun partitionStale(
        incoming: List<WeightRecordEntity>,
        stored: Map<String, RecordVersion>,
        dirty: MutableSet<LocalDate>,
    ): Pair<List<WeightRecordEntity>, Int> {
        val toWrite = mutableListOf<WeightRecordEntity>()
        var skipped = 0
        incoming.forEach { record ->
            val previous = stored[record.hcId]
            if (previous != null && record.lastModifiedEpochMs < previous.lastModifiedEpochMs) {
                skipped += 1
            } else {
                toWrite += record
                dirty += record.localDate
                previous?.let { dirty += it.localDateStart }
            }
        }
        return toWrite to skipped
    }

    private suspend fun saveSyncState(
        page: WeightChangePage,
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
