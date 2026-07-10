package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.domain.analytics.HeartRateAnalytics
import com.ruizurraca.healthmanager.domain.analytics.SleepAnalytics
import com.ruizurraca.healthmanager.domain.analytics.SleepPhaseSlice
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Backs [com.ruizurraca.healthmanager.presentation.ui.SleepDayScreen]. Resolves the
 * tapped sleep session by id and derives its phase distribution.
 */
@HiltViewModel
class SleepDayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getHealthDataUseCase: GetHealthDataUseCase
) : ViewModel() {

    private val sessionId: String = savedStateHandle.get<String>("sessionId")
        ?: throw IllegalArgumentException("sessionId required")

    val state: StateFlow<SleepDayState> = combine(
        getHealthDataUseCase.getSleep(),
        getHealthDataUseCase.getHeartRate()
    ) { sessions, heartRate ->
        val session = sessions.firstOrNull { it.id == sessionId }
            ?: return@combine SleepDayState()
        SleepDayState(
            session = session,
            slices = SleepAnalytics.phaseDurations(session.stages),
            totalStageMinutes = SleepAnalytics.totalStageMinutes(session.stages),
            heartRateSamples = HeartRateAnalytics.samplesInRange(
                heartRate, session.startTime, session.endTime
            )
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SleepDayState())
}

data class SleepDayState(
    val session: HealthRecord.Sleep? = null,
    val slices: List<SleepPhaseSlice> = emptyList(),
    val totalStageMinutes: Long = 0,
    val heartRateSamples: List<HealthRecord.HeartRateSample> = emptyList()
)
