package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.model.SleepDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeSleepRepository : SleepRepository {
    val data = MutableStateFlow<List<SleepDay>>(emptyList())

    override fun observeDays(days: ClosedRange<LocalDate>): Flow<List<SleepDay>> = data
}
