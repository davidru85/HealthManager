package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveDailyStepsUseCase(
    private val stepsRepository: StepsRepository,
) {
    operator fun invoke(days: ClosedRange<LocalDate>): Flow<List<DailySteps>> = stepsRepository.observeDaily(days)
}
