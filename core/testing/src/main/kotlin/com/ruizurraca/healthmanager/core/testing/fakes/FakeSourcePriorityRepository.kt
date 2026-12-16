package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.SourcePriorityRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeSourcePriorityRepository : SourcePriorityRepository {
    val origins = MutableStateFlow<Map<HealthDataType, List<String>>>(emptyMap())
    val reorders = mutableListOf<Pair<HealthDataType, List<String>>>()

    override fun observeOrigins(type: HealthDataType): Flow<List<String>> =
        // Derived from the shared state, so a reorder is observable: a fresh MutableStateFlow per
        // call would freeze the screen on its first value.
        origins.map { it[type].orEmpty() }

    override suspend fun reorder(
        type: HealthDataType,
        ordered: List<String>,
    ) {
        reorders += type to ordered
        origins.value = origins.value + (type to ordered)
    }
}
