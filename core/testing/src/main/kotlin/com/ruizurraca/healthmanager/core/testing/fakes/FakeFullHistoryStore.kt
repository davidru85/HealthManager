package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.FullHistoryStore
import com.ruizurraca.healthmanager.core.model.HealthDataType

class FakeFullHistoryStore : FullHistoryStore {
    val types = mutableSetOf<HealthDataType>()

    override suspend fun fullHistoryTypes(): Set<HealthDataType> = types.toSet()

    override suspend fun addFullHistoryType(type: HealthDataType) {
        types += type
    }

    override suspend fun removeFullHistoryType(type: HealthDataType) {
        types -= type
    }
}
