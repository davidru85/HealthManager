package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.SleepDay
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface SleepRepository {
    fun observeDays(days: ClosedRange<LocalDate>): Flow<List<SleepDay>>
}
