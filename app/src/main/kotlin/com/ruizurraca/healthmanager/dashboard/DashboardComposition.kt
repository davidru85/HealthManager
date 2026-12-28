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
import kotlinx.coroutines.flow.onStart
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
) {
    /**
     * P10-01: true only once a card has actually rendered cached rows, which is the moment the
     * startup budget is about. A card still loading does not count, and neither does an empty table:
     * there is no cached content to have drawn, so no startup score is claimed.
     */
    val hasCachedContent: Boolean =
        steps.hasCached ||
            weight.hasCached ||
            heartRate.hasCached ||
            calories.hasCached ||
            sleep.hasCached ||
            exercise.hasCached

    /** True while any card is in its initial loading state; the tests wait for this to clear. */
    val hasAnyLoading: Boolean =
        steps is StepsCardUiState.Loading ||
            weight is WeightCardUiState.Loading ||
            heartRate is HeartRateCardUiState.Loading ||
            calories is CaloriesCardUiState.Loading ||
            sleep is SleepCardUiState.Loading ||
            exercise is ExerciseCardUiState.Loading
}

/** Cached content per card, as the four `PermissionMissing`/`Importing`/`Content` forms carry it. */
private val StepsCardUiState.hasCached: Boolean
    get() =
        when (this) {
            is StepsCardUiState.Content -> true
            is StepsCardUiState.PermissionMissing -> cached != null
            is StepsCardUiState.Importing -> content != null
            StepsCardUiState.Loading, StepsCardUiState.NoData -> false
        }

private val WeightCardUiState.hasCached: Boolean
    get() =
        when (this) {
            is WeightCardUiState.Content -> true
            is WeightCardUiState.PermissionMissing -> cached != null
            is WeightCardUiState.Importing -> content != null
            WeightCardUiState.Loading, WeightCardUiState.NoData -> false
        }

private val HeartRateCardUiState.hasCached: Boolean
    get() =
        when (this) {
            is HeartRateCardUiState.Content -> true
            is HeartRateCardUiState.PermissionMissing -> cached != null
            is HeartRateCardUiState.Importing -> content != null
            HeartRateCardUiState.Loading, HeartRateCardUiState.NoData -> false
        }

private val CaloriesCardUiState.hasCached: Boolean
    get() =
        when (this) {
            is CaloriesCardUiState.Content -> true
            is CaloriesCardUiState.PermissionMissing -> cached != null
            is CaloriesCardUiState.Importing -> content != null
            CaloriesCardUiState.Loading, CaloriesCardUiState.NoData -> false
        }

private val SleepCardUiState.hasCached: Boolean
    get() =
        when (this) {
            is SleepCardUiState.Content -> true
            is SleepCardUiState.PermissionMissing -> cached != null
            is SleepCardUiState.Importing -> content != null
            SleepCardUiState.Loading, SleepCardUiState.NoData -> false
        }

private val ExerciseCardUiState.hasCached: Boolean
    get() =
        when (this) {
            is ExerciseCardUiState.Content -> true
            is ExerciseCardUiState.PermissionMissing -> cached != null
            is ExerciseCardUiState.Importing -> content != null
            ExerciseCardUiState.Loading, ExerciseCardUiState.NoData -> false
        }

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
            }.onStart { emit(StepsCardUiState.Loading) }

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
            }.onStart { emit(WeightCardUiState.Loading) }

        /** The first three, combined; the second group is combined below and the two are joined. */
        private val firstHalf =
            combine(
                steps,
                weightStates,
                observeHeartRate()
                    .map { HeartRateCardMapper(formatters).map(it) }
                    .onStart { emit(HeartRateCardUiState.Loading) },
            ) { steps, weight, heartRate -> Triple(steps, weight, heartRate) }

        private val secondHalf =
            combine(
                observeCalories()
                    .map { CaloriesCardMapper(formatters).map(it) }
                    .onStart { emit(CaloriesCardUiState.Loading) },
                observeSleep()
                    .map { SleepCardMapper(formatters).map(it) }
                    .onStart { emit(SleepCardUiState.Loading) },
                observeExercise()
                    .map { ExerciseCardMapper(formatters).map(it) }
                    .onStart { emit(ExerciseCardUiState.Loading) },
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
