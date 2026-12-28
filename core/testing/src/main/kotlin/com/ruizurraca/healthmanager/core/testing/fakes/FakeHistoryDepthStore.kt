package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import com.ruizurraca.healthmanager.core.model.HistoryDepthState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** One `MutableStateFlow` per type, so a test can watch exactly what the screen would see. */
open class FakeHistoryDepthStore : HistoryDepthStore {
    private val states = mutableMapOf<HealthDataType, MutableStateFlow<HistoryDepthState>>()
    val declined = MutableStateFlow(false)

    private fun flow(type: HealthDataType) =
        states.getOrPut(
            type,
        ) { MutableStateFlow(HistoryDepthState(HistoryDepth.THIRTY_DAYS, HistoryDepth.THIRTY_DAYS)) }

    override fun observe(type: HealthDataType): Flow<HistoryDepthState> = flow(type).map { it }

    override suspend fun get(type: HealthDataType): HistoryDepthState = flow(type).value

    override suspend fun setRequested(
        type: HealthDataType,
        depth: HistoryDepth,
    ) {
        flow(type).value = flow(type).value.copy(requested = depth)
    }

    override suspend fun setLoaded(
        type: HealthDataType,
        depth: HistoryDepth,
    ) {
        flow(type).value = flow(type).value.copy(loaded = depth)
    }

    override fun observeAccessDeclined(): Flow<Boolean> = declined

    override suspend fun setAccessDeclined() {
        declined.value = true
    }

    override suspend fun clear(type: HealthDataType) {
        states.remove(type)
    }
}
