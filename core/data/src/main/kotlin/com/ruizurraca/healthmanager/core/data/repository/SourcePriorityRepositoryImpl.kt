package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.SourcePriorityRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow

/**
 * The domain port over the stored ranks. Reads are Room flows, so a reorder appears immediately;
 * writes go through [SourcePriorityStore], which validates an exact permutation.
 *
 * A reorder changes which record is a duplicate, so the stored days of that type are recomputed
 * after it. Without that, the flag moved on paper but the cards kept showing the old winner.
 */
class SourcePriorityRepositoryImpl(
    private val databaseAccess: DatabaseAccess,
    private val store: SourcePriorityStore,
    /** Recompute one type's stored days; the coordinator runs it under its exclusive lock. */
    private val recompute: (suspend (HealthDataType) -> Unit)? = null,
) : SourcePriorityRepository {
    override fun observeOrigins(type: HealthDataType): Flow<List<String>> =
        databaseAccess.observe { it.sourcePriorityDao().observe(type.name) }

    override suspend fun reorder(
        type: HealthDataType,
        ordered: List<String>,
    ) {
        store.reorder(type, ordered)
        recompute?.invoke(type)
    }
}
