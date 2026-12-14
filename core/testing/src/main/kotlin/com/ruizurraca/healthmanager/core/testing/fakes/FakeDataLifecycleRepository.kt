package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult
import com.ruizurraca.healthmanager.core.model.HealthDataType

class FakeDataLifecycleRepository : DataLifecycleRepository {
    var wipeResult: WipeResult = WipeResult.SUCCESS
    val wipeCalls = mutableListOf<Unit>()
    val deletedTypes = mutableListOf<HealthDataType>()

    override suspend fun wipeAllLocalData(): WipeResult {
        wipeCalls += Unit
        return wipeResult
    }

    override suspend fun deleteLocalData(type: HealthDataType) {
        deletedTypes += type
    }
}
