package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.RecentReadStore
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

class FakeRecentReadStore : RecentReadStore {
    val readOn = mutableMapOf<HealthDataType, LocalDate>()

    override suspend fun lastReadOn(type: HealthDataType) = readOn[type]

    override suspend fun setLastReadOn(
        type: HealthDataType,
        date: LocalDate,
    ) {
        readOn[type] = date
    }

    override suspend fun clear(type: HealthDataType) {
        readOn.remove(type)
    }
}
