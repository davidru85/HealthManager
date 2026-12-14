package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.model.DailyCalories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeCaloriesRepository : CaloriesRepository {
    val data = MutableStateFlow<List<DailyCalories>>(emptyList())

    override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailyCalories>> = data
}
