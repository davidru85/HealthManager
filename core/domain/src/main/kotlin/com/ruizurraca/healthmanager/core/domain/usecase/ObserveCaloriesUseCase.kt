package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.model.DailyCalories
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveCaloriesUseCase(
    private val caloriesRepository: CaloriesRepository,
) {
    operator fun invoke(days: ClosedRange<LocalDate>): Flow<List<DailyCalories>> = caloriesRepository.observeDaily(days)
}
