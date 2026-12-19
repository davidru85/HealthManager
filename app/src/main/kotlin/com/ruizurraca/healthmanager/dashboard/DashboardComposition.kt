package com.ruizurraca.healthmanager.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightCardUseCase
import com.ruizurraca.healthmanager.feature.calories.CaloriesCardMapper
import com.ruizurraca.healthmanager.feature.calories.CaloriesCardUiState
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCardMapper
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCardUiState
import com.ruizurraca.healthmanager.feature.heartrate.HeartRateCardMapper
import com.ruizurraca.healthmanager.feature.heartrate.HeartRateCardUiState
import com.ruizurraca.healthmanager.feature.sleep.SleepCardMapper
import com.ruizurraca.healthmanager.feature.sleep.SleepCardUiState
import com.ruizurraca.healthmanager.feature.steps.StepsCardMapper
import com.ruizurraca.healthmanager.feature.steps.StepsCardUiState
import com.ruizurraca.healthmanager.feature.weight.WeightCardMapper
import com.ruizurraca.healthmanager.feature.weight.WeightCardUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The six cards' states, produced in `:app` because it is the composition root: no feature module
 * knows about another, and the dashboard feature only exposes the slots.
 *
 * Each card keeps its own mapper and its own rules; this class only connects them. The unit system
 * is read once per emission from settings, and each card gets its own day so a card cannot borrow
 * another's "today".
 */
data class DashboardCardsState(
    val steps: StepsCardUiState = StepsCardUiState.Loading,
    val weight: WeightCardUiState = WeightCardUiState.Loading,
    val heartRate: HeartRateCardUiState = HeartRateCardUiState.Loading,
    val calories: CaloriesCardUiState = CaloriesCardUiState.Loading,
    val sleep: SleepCardUiState = SleepCardUiState.Loading,
    val exercise: ExerciseCardUiState = ExerciseCardUiState.Loading,
)

/**
 * The six card use cases as one value. They travel together everywhere the dashboard is built, and
 * listing them as constructor parameters made the ViewModel's signature unreadable.
 */
data class DashboardCardSources(
    val steps: ObserveStepsCardUseCase,
    val weight: ObserveWeightCardUseCase,
    val heartRate: ObserveHeartRateCardUseCase,
    val calories: ObserveCaloriesCardUseCase,
    val sleep: ObserveSleepCardUseCase,
    val exercise: ObserveExerciseCardUseCase,
)

@HiltViewModel
class DashboardCardsViewModel
    @Inject
    constructor(
        private val sources: DashboardCardSources,
        observeToday: ObserveTodayUseCase,
        private val formatters: Formatters,
        private val units: UnitSystemResolver,
        private val localeProvider: com.ruizurraca.healthmanager.core.domain.format.LocaleProvider,
        settings: SettingsRepository,
    ) : ViewModel() {
        private val observeSteps get() = sources.steps
        private val observeWeight get() = sources.weight
        private val observeHeartRate get() = sources.heartRate
        private val observeCalories get() = sources.calories
        private val observeSleep get() = sources.sleep
        private val observeExercise get() = sources.exercise

        private val steps: Flow<StepsCardUiState> =
            combine(observeSteps(), observeToday()) { card, day ->
                StepsCardMapper(formatters, day).map(card)
            }

        /**
         * Weight is the one card that needs the unit system and the day, so it is mapped from a
         * settings-aware flow rather than from a mapper captured once at construction.
         */
        private val weightStates: Flow<WeightCardUiState> =
            combine(observeWeight(), observeToday(), settings.settings) { card, day, appSettings ->
                WeightCardMapper(
                    formatters = formatters,
                    units = units,
                    unitsOverride = appSettings.unitsOverride,
                    // The region is what "system default" means: without it a US user saw kilograms.
                    region = localeProvider.region(),
                    today = day,
                ).map(card)
            }

        /** The first three, combined; the second group is combined below and the two are joined. */
        private val firstHalf =
            combine(
                steps,
                weightStates,
                observeHeartRate().map { HeartRateCardMapper(formatters).map(it) },
            ) { steps, weight, heartRate -> Triple(steps, weight, heartRate) }

        private val secondHalf =
            combine(
                observeCalories().map { CaloriesCardMapper(formatters).map(it) },
                observeSleep().map { SleepCardMapper(formatters).map(it) },
                observeExercise().map { ExerciseCardMapper(formatters).map(it) },
            ) { calories, sleep, exercise -> Triple(calories, sleep, exercise) }

        val state: StateFlow<DashboardCardsState> =
            combine(firstHalf, secondHalf) { (steps, weight, heartRate), (calories, sleep, exercise) ->
                DashboardCardsState(
                    steps = steps,
                    weight = weight,
                    heartRate = heartRate,
                    calories = calories,
                    sleep = sleep,
                    exercise = exercise,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardCardsState())

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
