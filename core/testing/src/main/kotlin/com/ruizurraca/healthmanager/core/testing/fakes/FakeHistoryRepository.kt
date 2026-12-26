package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.HistoryRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType

class FakeHistoryRepository : HistoryRepository {
    val requests = mutableListOf<HealthDataType>()

    override fun requestFullHistory(type: HealthDataType) {
        requests += type
    }
}
