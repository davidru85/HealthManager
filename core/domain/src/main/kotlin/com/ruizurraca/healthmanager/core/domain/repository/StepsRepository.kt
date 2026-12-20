package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HourlySteps
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface StepsRepository {
    /** Emits only days that have data; days without a row are absent (never zero). */
    fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailySteps>>

    /** The day's stored total, or null when Health Connect returned nothing for it. */
    fun observeDay(date: LocalDate): Flow<DailySteps?>

    /** The day's hourly rows, ordered by hour; empty when the day has none (never zeros). */
    fun observeHourlyDay(date: LocalDate): Flow<List<HourlySteps>>
}
