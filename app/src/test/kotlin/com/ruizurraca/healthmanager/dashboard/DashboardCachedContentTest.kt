package com.ruizurraca.healthmanager.dashboard

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightCardUseCase
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeCaloriesRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import com.ruizurraca.healthmanager.feature.steps.StepsCardUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * P10-01's full-display signal: `hasCachedContent` is true only once a granted type has actually
 * rendered cached rows. A card still loading, an empty table and a "no data" emission do not count,
 * because reporting fully drawn on them would make the startup number meaningless.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardCachedContentTest {
    private val dispatcher = StandardTestDispatcher()
    private val now = Instant.parse("2026-12-15T12:00:00Z")
    private val store = androidx.lifecycle.ViewModelStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private class Settings : SettingsRepository {
        override val settings: Flow<AppSettings> = MutableStateFlow(AppSettings())

        override suspend fun setSyncInterval(interval: Duration) = Unit

        override suspend fun setHistoryRange(range: Duration) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

        override suspend fun addPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun clearPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun setLastReminderAt(at: Instant?) = Unit

        override suspend fun setUnitsOverride(units: UnitSystem?) = Unit

        override suspend fun setLastGrantedTypes(types: Set<HealthDataType>) = Unit

        override suspend fun lastGrantedTypes(): Set<HealthDataType> = emptySet()

        override suspend fun hourlyBackfillCursor(type: HealthDataType): LocalDate? = null

        override suspend fun setHourlyBackfillCursor(
            type: HealthDataType,
            date: LocalDate?,
        ) = Unit

        override suspend fun hourlyBackfillDone(): Boolean = false

        override suspend fun setHourlyBackfillDone(done: Boolean) = Unit

        override suspend fun resetToDefaults() = Unit
    }

    private val locale =
        object : LocaleProvider {
            override fun locale(): Locale = Locale.US

            override fun region(): String = "US"
        }

    private fun viewModel(
        steps: FakeStepsRepository = FakeStepsRepository(),
        sync: FakeSyncRepository = FakeSyncRepository(),
    ): DashboardCardsViewModel {
        val zone = { ZoneId.of("UTC") }
        val observeToday = ObserveTodayUseCase(FakeClock(now), zone)
        val vm =
            DashboardCardsViewModel(
                sources =
                    DashboardCardSources(
                        steps = ObserveStepsCardUseCase(observeToday, sync, steps),
                        weight = ObserveWeightCardUseCase(observeToday, sync, FakeWeightRepository()),
                        heartRate = ObserveHeartRateCardUseCase(observeToday, sync, FakeHeartRateRepository()),
                        calories = ObserveCaloriesCardUseCase(observeToday, sync, FakeCaloriesRepository()),
                        sleep = ObserveSleepCardUseCase(observeToday, sync, FakeSleepRepository()),
                        exercise = ObserveExerciseCardUseCase(observeToday, sync, FakeExerciseRepository()),
                    ),
                observeToday = observeToday,
                formatters = Formatters(locale, deviceZone = zone),
                units = UnitSystemResolver(),
                localeProvider = locale,
                settings = Settings(),
            )
        store.put("cards", vm)
        return vm
    }

    @Test
    fun `given the cards still loading then there is no cached content`() =
        runTest(dispatcher) {
            val vm = viewModel()

            val state = withTimeout(2_000) { vm.state.first() }

            assertFalse(state.hasCachedContent)
        }

    @Test
    fun `given a cached steps day then the dashboard reports cached content`() =
        runTest(dispatcher) {
            val steps = FakeStepsRepository()
            steps.data.value = listOf(DailySteps(TestDates.TODAY, total = 4_040, computedAt = TestDates.NOW))
            val vm = viewModel(steps = steps)

            val state = withTimeout(2_000) { vm.state.first { it.hasCachedContent } }

            assertTrue(state.hasCachedContent)
        }

    @Test
    fun `given a permission missing card with cached rows then it still reports cached content`() =
        runTest(dispatcher) {
            val steps = FakeStepsRepository()
            steps.data.value = listOf(DailySteps(TestDates.TODAY, total = 4_040, computedAt = TestDates.NOW))
            val sync = FakeSyncRepository()
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to
                        TypeSyncState(HealthDataType.STEPS, TypePhase.PERMISSION_MISSING, null, null, null),
                )
            val vm = viewModel(steps = steps, sync = sync)

            val state = withTimeout(2_000) { vm.state.first { it.hasCachedContent } }

            assertTrue(state.hasCachedContent)
        }

    @Test
    fun `given stored data and a gated sync when the dashboard opens then the stored values are shown`() =
        runTest(dispatcher) {
            // R1: the dashboard reads Room, never Health Connect. A sync held open must not delay,
            // blank or gate the stored number.
            val steps = FakeStepsRepository()
            steps.data.value = listOf(DailySteps(TestDates.TODAY, total = 4_040, computedAt = TestDates.NOW))
            val sync = FakeSyncRepository()
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to TypeSyncState(HealthDataType.STEPS, TypePhase.UP_TO_DATE, now, null, null),
                )
            val vm = viewModel(steps = steps, sync = sync)

            val state = withTimeout(2_000) { vm.state.first { it.steps is StepsCardUiState.Content } }

            assertEquals("4,040", (state.steps as StepsCardUiState.Content).content.value)
            assertTrue(state.hasCachedContent)
        }

    @Test
    fun `given every type empty then there is no cached content`() =
        runTest(dispatcher) {
            val vm = viewModel()

            // Any emission is enough: with no rows anywhere, no card can ever report cached content,
            // so it must be false on whatever state arrives.
            val state = withTimeout(2_000) { vm.state.first() }

            assertFalse(state.hasCachedContent)
        }
}
