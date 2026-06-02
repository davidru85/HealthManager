package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.domain.analytics.HeartRateAnalytics
import com.ruizurraca.healthmanager.domain.analytics.HourlyHeartRate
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
 * Backs [com.ruizurraca.healthmanager.presentation.ui.HeartRateDayScreen]. Reads
 * the locally cached heart-rate records and derives the 24-hour hourly bpm series
 * (plus day-level avg/min/max) for the selected day (passed as an epoch-day arg).
 */
@HiltViewModel
class HeartRateDayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getHealthDataUseCase: GetHealthDataUseCase
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()

    val date: LocalDate = LocalDate.ofEpochDay(
        savedStateHandle.get<String>("epochDay")?.toLongOrNull()
            ?: throw IllegalArgumentException("epochDay required")
    )

    val state: StateFlow<HeartRateDayState> = getHealthDataUseCase.getHeartRate()
        .map { allHeartRate ->
            // Include any record that overlaps the day (e.g. a session that started the
            // previous night). The analytics clip each sample to this day by timestamp.
            val dayStart = date.atStartOfDay(zone).toInstant()
            val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()
            val dayRecords = allHeartRate.filter {
                it.endTime.isAfter(dayStart) && it.startTime.isBefore(dayEnd)
            }
            val hourly = HeartRateAnalytics.hourlyBuckets(dayRecords, date, zone)
            val summary = HeartRateAnalytics.daySummary(dayRecords, date, zone)
            HeartRateDayState(
                hourly = hourly,
                avgBpm = summary?.avgBpm ?: 0,
                minBpm = summary?.minBpm ?: 0,
                maxBpm = summary?.maxBpm ?: 0,
                sampleCount = summary?.sampleCount ?: 0,
                peakHour = hourly.maxByOrNull { it.maxBpm }?.hour
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HeartRateDayState())
}

data class HeartRateDayState(
    val hourly: List<HourlyHeartRate> = emptyList(),
    val avgBpm: Int = 0,
    val minBpm: Int = 0,
    val maxBpm: Int = 0,
    val sampleCount: Int = 0,
    val peakHour: Int? = null
)
