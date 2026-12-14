package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.model.WeightEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveWeightUseCase(
    private val weightRepository: WeightRepository,
) {
    operator fun invoke(days: ClosedRange<LocalDate>): Flow<List<WeightEntry>> = weightRepository.observeEntries(days)
}
