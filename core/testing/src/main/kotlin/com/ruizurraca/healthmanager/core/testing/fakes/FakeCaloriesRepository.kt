package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.HourlyCalories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeCaloriesRepository : CaloriesRepository {
    val data = MutableStateFlow<List<DailyCalories>>(emptyList())

    val hourly = MutableStateFlow<List<HourlyCalories>>(emptyList())
    var observedHourly: ClosedRange<LocalDate>? = null

    override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailyCalories>> = data

    override fun observeHourly(days: ClosedRange<LocalDate>): Flow<List<HourlyCalories>> {
        observedHourly = days
        return hourly
    }
}
