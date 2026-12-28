package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.HistoryRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** One state shared by every type, plus the calls the ViewModel made, so a test asserts the request. */
class FakeHistoryRepository : HistoryRepository {
    val state = MutableStateFlow(LoadOlderState.HIDDEN)
    val loads = mutableListOf<HealthDataType>()
    val accessResults = mutableListOf<HealthDataType>()

    override fun observeLoadOlder(type: HealthDataType): Flow<LoadOlderState> = state

    override fun loadOlder(type: HealthDataType) {
        loads += type
    }

    override fun onAccessResult(type: HealthDataType) {
        accessResults += type
    }
}
