package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType

/**
 * Source priority: new origins append in first-appearance order, and a reorder is validated as an
 * exact permutation before it is written. Writing ranks never calls Health Connect.
 */
class SourcePriorityStore(
    private val sourcePriorityDao: SourcePriorityDao,
    private val transactionRunner: TransactionRunner,
) {
    /** Appends any origin not yet ranked; existing ranks are never touched. */
    suspend fun appendNewOrigins(
        type: HealthDataType,
        origins: List<String>,
    ) {
        if (origins.isEmpty()) return
        val existing = sourcePriorityDao.ordered(type.name)
        val known = existing.toSet()
        val fresh = origins.filterNot { it in known }.distinct()
        if (fresh.isEmpty()) return
        var next = (sourcePriorityDao.maxRank(type.name) ?: -1) + 1
        sourcePriorityDao.upsert(
            fresh.map { SourcePriorityEntity(type.name, it, next++) },
        )
    }

    /**
     * Rewrites the ranks of [ordered], which must be an exact permutation of the stored origins:
     * a partial list would silently drop the ranking of the origins it omits.
     */
    suspend fun reorder(
        type: HealthDataType,
        ordered: List<String>,
    ) {
        val current = sourcePriorityDao.ordered(type.name)
        require(ordered.size == current.size && ordered.toSet() == current.toSet()) {
            "reorder must be a permutation of the stored origins for $type"
        }
        transactionRunner.run {
            sourcePriorityDao.upsert(
                ordered.mapIndexed { index, origin -> SourcePriorityEntity(type.name, origin, index) },
            )
        }
    }

    suspend fun ordered(type: HealthDataType): List<String> = sourcePriorityDao.ordered(type.name)
}
