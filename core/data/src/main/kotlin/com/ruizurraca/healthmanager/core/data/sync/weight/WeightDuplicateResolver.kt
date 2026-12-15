package com.ruizurraca.healthmanager.core.data.sync.weight

import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
import com.ruizurraca.healthmanager.core.database.dao.WeightDao
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import com.ruizurraca.healthmanager.core.domain.SourcePriority
import com.ruizurraca.healthmanager.core.domain.WeightDeduplicator
import com.ruizurraca.healthmanager.core.domain.WeightPoint
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.LocalDate

/**
 * Resolves weight duplicates over the union of the requested days plus one day either side. Both
 * flags and days are settled in one transaction: a flag that no longer applies must disappear, and a
 * cross-midnight pair is only visible when the candidate set spans the boundary.
 */
class WeightDuplicateResolver(
    private val weightDao: WeightDao,
    private val sourcePriorityDao: SourcePriorityDao,
    private val transactionRunner: com.ruizurraca.healthmanager.core.database.TransactionRunner,
) {
    suspend fun resolve(requested: Set<LocalDate>) {
        if (requested.isEmpty()) return
        val priority = SourcePriority(sourcePriorityDao.ordered(HealthDataType.WEIGHT.name))
        val from = requested.minOf { it }.minusDays(1)
        val to = requested.maxOf { it }.plusDays(1)
        transactionRunner.run {
            val candidates = weightDao.recordsBetween(from, to)
            val flags =
                WeightDeduplicator(priority).resolve(
                    candidates.map {
                        WeightPoint(
                            id = it.hcId,
                            origin = it.originPackage,
                            time = Instant.ofEpochMilli(it.timeEpochMs),
                        )
                    },
                )
            // Clear then reapply the whole candidate set: a partial update would leave a stale flag
            // when a deletion promoted another row to winner.
            weightDao.clearAllDuplicates()
            flags.forEach { (id, winner) -> weightDao.markDuplicate(id, winner) }
        }
    }
}
