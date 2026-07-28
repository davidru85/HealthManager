package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.domain.analytics.HeartRateAnalytics
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Duration
import javax.inject.Inject

/**
 * Backs [com.ruizurraca.healthmanager.presentation.ui.ActivityDetailScreen]. Resolves the
 * tapped exercise activity by id and derives its duration. Optional fields (title, notes)
 * are surfaced as-is so the screen can render whatever data the activity happens to carry.
 */
@HiltViewModel
class ActivityDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getHealthDataUseCase: GetHealthDataUseCase
) : ViewModel() {

    private val activityId: String = savedStateHandle.get<String>("activityId")
        ?: throw IllegalArgumentException("activityId required")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state: StateFlow<ActivityDetailState> = getHealthDataUseCase.getExercise()
        .map { activities -> activities.firstOrNull { it.id == activityId } }
        .flatMapLatest { activity ->
            if (activity == null) {
                flowOf(ActivityDetailState())
            } else {
                getHealthDataUseCase.getHeartRate(activity.startTime, activity.endTime)
                    .map { heartRate ->
                        ActivityDetailState(
                            activity = activity,
                            durationMinutes = Duration.between(
                                activity.startTime,
                                activity.endTime
                            ).toMinutes(),
                            heartRateSamples = HeartRateAnalytics.samplesInRange(
                                heartRate, activity.startTime, activity.endTime
                            )
                        )
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ActivityDetailState())
}

data class ActivityDetailState(
    val activity: HealthRecord.ExerciseActivity? = null,
    val durationMinutes: Long = 0,
    val heartRateSamples: List<HealthRecord.HeartRateSample> = emptyList()
)
