package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.FullHistoryStore
import com.ruizurraca.healthmanager.core.model.HealthDataType

class FakeRecentReadStore : com.ruizurraca.healthmanager.core.domain.repository.RecentReadStore {
    val readOn = mutableMapOf<com.ruizurraca.healthmanager.core.model.HealthDataType, java.time.LocalDate>()

    override suspend fun lastReadOn(type: com.ruizurraca.healthmanager.core.model.HealthDataType) = readOn[type]

    override suspend fun setLastReadOn(
        type: com.ruizurraca.healthmanager.core.model.HealthDataType,
        date: java.time.LocalDate,
    ) {
        readOn[type] = date
    }

    override suspend fun clear(type: com.ruizurraca.healthmanager.core.model.HealthDataType) {
        readOn.remove(type)
    }
}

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
