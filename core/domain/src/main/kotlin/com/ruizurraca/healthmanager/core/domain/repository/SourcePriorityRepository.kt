package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow

interface SourcePriorityRepository {
    /** Ordered best-first. */
    fun observeOrigins(type: HealthDataType): Flow<List<String>>

    suspend fun reorder(
        type: HealthDataType,
        ordered: List<String>,
    )
}
