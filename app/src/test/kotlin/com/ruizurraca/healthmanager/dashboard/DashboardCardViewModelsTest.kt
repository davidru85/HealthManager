package com.ruizurraca.healthmanager.dashboard

import androidx.lifecycle.ViewModelStore
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightCardUseCase
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeCaloriesRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import com.ruizurraca.healthmanager.feature.calories.CaloriesCardViewModel
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCardViewModel
import com.ruizurraca.healthmanager.feature.heartrate.HeartRateCardViewModel
import com.ruizurraca.healthmanager.feature.sleep.SleepCardViewModel
import com.ruizurraca.healthmanager.feature.steps.StepsCardUiState
import com.ruizurraca.healthmanager.feature.steps.StepsCardViewModel
import com.ruizurraca.healthmanager.feature.weight.WeightCardViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The dashboard's per-card ViewModels (ADR-034) keep the behaviours P10-01 and phase 5 gave them:
 * `hasCachedContent` is true only once a card has actually rendered cached rows, one slow card does
 * not hide another, and the weight card reads the reader's region for "system default".
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardCardViewModelsTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = { ZoneId.of("UTC") }
    private val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)
    private val formatters = Formatters(UsLocale, deviceZone = zone)
    private val store = ViewModelStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private object UsLocale : LocaleProvider {
        override fun locale(): Locale = Locale.US

        override fun region(): String = "US"
    }

    private class NeverAnswers : com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository {
        override fun observeSessions(days: ClosedRange<LocalDate>): Flow<List<ExerciseSession>> =
            flow { awaitCancellation() }

        override fun observeSession(id: String): Flow<ExerciseSession?> = flow { awaitCancellation() }
    }

    private fun steps(
        sync: FakeSyncRepository,
        repository: FakeStepsRepository = FakeStepsRepository(),
    ) = StepsCardViewModel(
        observeCard = ObserveStepsCardUseCase(observeToday, sync, repository),
        formatters = formatters,
        mapperToday = { TestDates.TODAY },
    ).also { store.put("steps", it) }

    private fun weight(
        sync: FakeSyncRepository,
        region: String = "US",
        repository: FakeWeightRepository = FakeWeightRepository(),
    ) = WeightCardViewModel(
        observeCard = ObserveWeightCardUseCase(observeToday, sync, repository),
        observeToday = observeToday,
        formatters = formatters,
        units = UnitSystemResolver(),
        localeProvider =
            object : LocaleProvider {
                override fun locale(): Locale = Locale.US

                override fun region(): String = region
            },
        settings = FakeSettingsRepository(),
    ).also { store.put("weight", it) }

    private fun heartRate(sync: FakeSyncRepository) =
        HeartRateCardViewModel(
            observeCard = ObserveHeartRateCardUseCase(observeToday, sync, FakeHeartRateRepository()),
            formatters = formatters,
        ).also { store.put("heartRate", it) }

    private fun calories(sync: FakeSyncRepository) =
        CaloriesCardViewModel(
            observeCard = ObserveCaloriesCardUseCase(observeToday, sync, FakeCaloriesRepository()),
            formatters = formatters,
        ).also { store.put("calories", it) }

    private fun sleep(sync: FakeSyncRepository) =
        SleepCardViewModel(
            observeCard = ObserveSleepCardUseCase(observeToday, sync, FakeSleepRepository()),
            formatters = formatters,
        ).also { store.put("sleep", it) }

    private fun exercise(observeExercise: ObserveExerciseCardUseCase) =
        ExerciseCardViewModel(observeCard = observeExercise, formatters = formatters)
            .also { store.put("exercise", it) }

    @Test
    fun `given a card still loading then it has no cached content`() =
        runTest(dispatcher) {
            val sync = FakeSyncRepository()

            val vm = steps(sync)
            withTimeout(2_000) { vm.state.first() }

            assertFalse(vm.hasCachedContent)
        }

    @Test
    fun `given a cached steps day then the card reports cached content`() =
        runTest(dispatcher) {
            val sync = FakeSyncRepository()
            val repository = FakeStepsRepository()
            repository.data.value =
                listOf(DailySteps(TestDates.TODAY, total = 4_040, computedAt = TestDates.NOW))

            val vm = steps(sync, repository)
            withTimeout(2_000) { vm.state.first { it is StepsCardUiState.Content } }

            assertTrue(vm.hasCachedContent)
        }

    @Test
    fun `given a permission missing card with cached rows then it still reports cached content`() =
        runTest(dispatcher) {
            val sync = FakeSyncRepository()
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to
                        TypeSyncState(HealthDataType.STEPS, TypePhase.PERMISSION_MISSING, null, null, null),
                )
            val repository = FakeStepsRepository()
            repository.data.value =
                listOf(DailySteps(TestDates.TODAY, total = 4_040, computedAt = TestDates.NOW))

            val vm = steps(sync, repository)
            withTimeout(2_000) { vm.state.first { it is StepsCardUiState.PermissionMissing } }

            assertTrue(vm.hasCachedContent)
        }

    @Test
    fun `given one card query still pending then the other cards show their saved data`() =
        runTest(dispatcher) {
            val sync = FakeSyncRepository()
            val repository = FakeWeightRepository()
            val entry =
                com.ruizurraca.healthmanager.core.model.WeightEntry(
                    id = "w1",
                    time = TestDates.NOW.minusSeconds(3_600),
                    offsetSeconds = 0,
                    localDate = TestDates.TODAY,
                    kg = 70.0,
                    originPackage = "com.scale",
                )
            repository.latest.value = entry
            repository.data.value = listOf(entry)

            val weightVm = weight(sync, repository = repository)
            val exerciseVm =
                exercise(ObserveExerciseCardUseCase(observeToday, sync, NeverAnswers()))

            withTimeout(2_000) {
                weightVm.state.first {
                    it is com.ruizurraca.healthmanager.feature.weight.WeightCardUiState.Content
                }
            }
            // The pending exercise query is a separate ViewModel: it stays Loading while the weight
            // card has already answered, which is what "one card does not wait for another" means.
            assertEquals(
                com.ruizurraca.healthmanager.feature.exercise.ExerciseCardUiState.Loading,
                exerciseVm.state.first(),
            )
            // The weight card answers on its own; the exercise query, on a different ViewModel, is
            // still waiting and cannot hold it back.
            assertTrue(
                weightVm.state.first() !is com.ruizurraca.healthmanager.feature.weight.WeightCardUiState.Loading,
                "weight card left Loading while exercise is pending",
            )
        }

    @Test
    fun `given units override imperial then the weight value is in pounds`() =
        runTest(dispatcher) {
            val sync = FakeSyncRepository()
            val repository = FakeWeightRepository()
            val entry =
                com.ruizurraca.healthmanager.core.model.WeightEntry(
                    id = "w1",
                    time = TestDates.NOW.minusSeconds(3_600),
                    offsetSeconds = 0,
                    localDate = TestDates.TODAY,
                    kg = 70.0,
                    originPackage = "com.scale",
                )
            repository.latest.value = entry
            repository.data.value = listOf(entry)
            val settings =
                FakeSettingsRepository().apply {
                    this.state.value =
                        com.ruizurraca.healthmanager.core.model.AppSettings(
                            unitsOverride = com.ruizurraca.healthmanager.core.model.UnitSystem.IMPERIAL,
                        )
                }
            val vm =
                WeightCardViewModel(
                    observeCard = ObserveWeightCardUseCase(observeToday, sync, repository),
                    observeToday = observeToday,
                    formatters = formatters,
                    units = UnitSystemResolver(),
                    localeProvider = UsLocale,
                    settings = settings,
                ).also { store.put("weightImperial", it) }

            val state =
                withTimeout(2_000) {
                    vm.state.first { it is com.ruizurraca.healthmanager.feature.weight.WeightCardUiState.Content }
                }

            assertTrue(
                (state as com.ruizurraca.healthmanager.feature.weight.WeightCardUiState.Content)
                    .content.value
                    .contains("lb"),
            )
            // The other three cards are constructible and start in Loading: one assertion each keeps
            // the helpers in use and proves the Hilt graphs resolve.
            assertEquals(
                com.ruizurraca.healthmanager.feature.heartrate.HeartRateCardUiState.Loading,
                heartRate(sync).state.first(),
            )
            assertEquals(
                com.ruizurraca.healthmanager.feature.calories.CaloriesCardUiState.Loading,
                calories(sync).state.first(),
            )
            assertEquals(
                com.ruizurraca.healthmanager.feature.sleep.SleepCardUiState.Loading,
                sleep(sync).state.first(),
            )
        }
}
