package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.domain.analytics.StepsAnalytics
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Backs [com.ruizurraca.healthmanager.presentation.ui.StepDayScreen]. Reads the
 * locally cached step records and derives the 24-hour hourly + cumulative series
 * for the selected day (passed as an epoch-day argument).
 */
@HiltViewModel
class StepDayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getHealthDataUseCase: GetHealthDataUseCase
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()

    val date: LocalDate = LocalDate.ofEpochDay(
        savedStateHandle.get<String>("epochDay")?.toLongOrNull()
            ?: throw IllegalArgumentException("epochDay required")
    )

    val state: StateFlow<StepDayState> = getHealthDataUseCase.getSteps()
        .map { allSteps ->
            // Include any record that overlaps the day (e.g. a session that started the
            // previous night). hourlyBuckets clips each record's count to this day.
            val dayStart = date.atStartOfDay(zone).toInstant()
            val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()
            val dayRecords = allSteps.filter {
                it.endTime.isAfter(dayStart) && it.startTime.isBefore(dayEnd)
            }
            val hourly = StepsAnalytics.hourlyBuckets(dayRecords, date, zone)
            val cumulative = StepsAnalytics.cumulative(hourly)
            StepDayState(
                hourly = hourly,
                cumulative = cumulative,
                totalSteps = hourly.sum(),
                peakHour = hourly.indices.maxByOrNull { hourly[it] }?.takeIf { hourly[it] > 0 }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StepDayState())
}

data class StepDayState(
    val hourly: LongArray = LongArray(24),
    val cumulative: LongArray = LongArray(24),
    val totalSteps: Long = 0,
    val peakHour: Int? = null
)
