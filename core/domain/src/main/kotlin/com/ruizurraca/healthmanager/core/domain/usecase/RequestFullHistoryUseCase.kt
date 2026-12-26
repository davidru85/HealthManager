package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HistoryRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType

class RequestFullHistoryUseCase(
    private val history: HistoryRepository,
) {
    operator fun invoke(type: HealthDataType) = history.requestFullHistory(type)
}
