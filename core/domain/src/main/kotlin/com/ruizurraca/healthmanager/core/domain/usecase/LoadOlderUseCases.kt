package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HistoryRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import kotlinx.coroutines.flow.Flow

class ObserveLoadOlderUseCase(
    private val history: HistoryRepository,
) {
    operator fun invoke(type: HealthDataType): Flow<LoadOlderState> = history.observeLoadOlder(type)
}

class LoadOlderHistoryUseCase(
    private val history: HistoryRepository,
) {
    operator fun invoke(type: HealthDataType) = history.loadOlder(type)
}

class HistoryAccessResultUseCase(
    private val history: HistoryRepository,
) {
    operator fun invoke(type: HealthDataType) = history.onAccessResult(type)
}
