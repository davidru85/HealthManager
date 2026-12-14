package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeStepsRepository : StepsRepository {
    val data = MutableStateFlow<List<DailySteps>>(emptyList())

    override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailySteps>> = data
}
