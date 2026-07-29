package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import com.ruizurraca.healthmanager.domain.usecase.SyncHealthDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val healthConnectDataSource: HealthConnectDataSource,
    private val syncHealthDataUseCase: SyncHealthDataUseCase,
    getHealthDataUseCase: GetHealthDataUseCase
) : ViewModel() {

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    // null = permission status not yet determined (Health Connect still being queried)
    private val _hasPermissions = MutableStateFlow<Boolean?>(null)
    val hasPermissions: StateFlow<Boolean?> = _hasPermissions

    init {
        checkPermissions()
    }

    fun checkPermissions() {
        viewModelScope.launch {
            val client = healthConnectDataSource.getClient()
            _hasPermissions.value =
                client != null && healthConnectDataSource.hasAllPermissions(client)
        }
    }

    val steps = getHealthDataUseCase.getSteps()
    val weight = getHealthDataUseCase.getWeight()
    val sleep = getHealthDataUseCase.getSleep()
    val heartRate = getHealthDataUseCase.getHeartRate()
    val calories = getHealthDataUseCase.getCalories()
    val exercise = getHealthDataUseCase.getExercise()

    @Suppress("UNCHECKED_CAST")
    val dashboardState: StateFlow<DashboardUiState> = combine(
        steps, weight, sleep, heartRate, calories, exercise, _isSyncing
    ) { flows ->
        val s = flows[0] as List<HealthRecord.Steps>
        val w = flows[1] as List<HealthRecord.Weight>
        val sl = flows[2] as List<HealthRecord.Sleep>
        val h = flows[3] as List<HealthRecord.HeartRate>
        val c = flows[4] as List<HealthRecord.Calories>
        val e = flows[5] as List<HealthRecord.ExerciseActivity>
        val syncing = flows[6] as Boolean

        val zone = ZoneId.systemDefault()
        val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant()

        val latestSleepSession = sl.firstOrNull()
        val effectiveSleepMinutes = latestSleepSession?.stages
            ?.filter {
                it.type == HealthRecord.SleepStageType.SLEEPING ||
                        it.type == HealthRecord.SleepStageType.LIGHT ||
                        it.type == HealthRecord.SleepStageType.DEEP ||
                        it.type == HealthRecord.SleepStageType.REM
            }
            ?.sumOf { it.durationMinutes } ?: 0L

        DashboardUiState(
            stepsToday = s.filter { it.startTime.isAfter(startOfToday) }.sumOf { it.count },
            latestWeight = w.firstOrNull()?.weightKg,
            lastSessionSleepMinutes = effectiveSleepMinutes,
            avgHeartRate = if (h.isNotEmpty()) {
                val todayHr = h.filter { it.startTime.isAfter(startOfToday) }
                if (todayHr.isNotEmpty()) todayHr.map { it.avgBpm }.average().toInt() else 0
            } else 0,
            activeCaloriesToday = c.filter {
                it.type == HealthRecord.Calories.CalorieType.ACTIVE && it.startTime.isAfter(
                    startOfToday
                )
            }.sumOf { it.calories }.toInt(),
            basalCaloriesToday = c.filter {
                it.type == HealthRecord.Calories.CalorieType.BASAL && it.startTime.isAfter(
                    startOfToday
                )
            }.sumOf { it.calories }.toInt(),
            exerciseCount = e.size,
            isSyncing = syncing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    fun syncAllData() {
        viewModelScope.launch {
            _isSyncing.value = true
            val hasHistoryPermission = healthConnectDataSource.hasHistoryPermission()
            val categories =
                listOf("steps", "weight", "sleep", "heart_rate", "calories", "activity")
            categories.forEach { category ->
                syncHealthDataUseCase.syncCategory(
                    category,
                    hasHistoryPermission = hasHistoryPermission
                )
            }
            _isSyncing.value = false
        }
    }
}

data class DashboardUiState(
    val stepsToday: Long = 0,
    val latestWeight: Double? = null,
    val lastSessionSleepMinutes: Long = 0,
    val avgHeartRate: Int = 0,
    val activeCaloriesToday: Int = 0,
    val basalCaloriesToday: Int = 0,
    val exerciseCount: Int = 0,
    val isSyncing: Boolean = false
)
