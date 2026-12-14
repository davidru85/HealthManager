package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.DailyCalories
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface CaloriesRepository {
    fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailyCalories>>
}
