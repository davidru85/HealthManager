package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveHeartRateUseCase(
    private val heartRateRepository: HeartRateRepository,
) {
    operator fun invoke(days: ClosedRange<LocalDate>): Flow<List<HeartRateDaily>> =
        heartRateRepository.observeDaily(days)
}
