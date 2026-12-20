package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.HourlyCalories
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface CaloriesRepository {
    fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailyCalories>>

    /** The hourly table for a window (ADR-024); an hour with neither figure has no row. */
    fun observeHourly(days: ClosedRange<LocalDate>): Flow<List<HourlyCalories>>
}
