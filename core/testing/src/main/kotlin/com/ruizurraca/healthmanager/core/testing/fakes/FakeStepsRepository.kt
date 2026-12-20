package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HourlySteps
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeStepsRepository : StepsRepository {
    val data = MutableStateFlow<List<DailySteps>>(emptyList())

    /** The day detail reads these two; a test sets them and the flows re-emit. */
    val hourly = MutableStateFlow<List<HourlySteps>>(emptyList())
    val day = MutableStateFlow<DailySteps?>(null)

    override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailySteps>> = data

    override fun observeDay(date: LocalDate): Flow<DailySteps?> = day

    override fun observeHourlyDay(date: LocalDate): Flow<List<HourlySteps>> = hourly
}
