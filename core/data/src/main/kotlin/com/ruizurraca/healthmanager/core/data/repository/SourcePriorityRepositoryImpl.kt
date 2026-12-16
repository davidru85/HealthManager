package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.SourcePriorityRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow

/**
 * The domain port over the stored ranks. Reads are Room flows, so a reorder appears immediately;
 * writes go through [SourcePriorityStore], which validates an exact permutation.
 */
class SourcePriorityRepositoryImpl(
    private val databaseAccess: DatabaseAccess,
    private val store: SourcePriorityStore,
) : SourcePriorityRepository {
    override fun observeOrigins(type: HealthDataType): Flow<List<String>> =
        databaseAccess.observe { it.sourcePriorityDao().observe(type.name) }

    override suspend fun reorder(
        type: HealthDataType,
        ordered: List<String>,
    ) = store.reorder(type, ordered)
}
