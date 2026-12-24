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
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.fakes.FakeCaloriesRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import com.ruizurraca.healthmanager.feature.weight.WeightCardUiState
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
import kotlin.test.assertTrue

/**
 * "System default" means "the device's region": a US user must not be shown kilograms. The old
 * composition passed `region = null`, so the unit resolver could not tell and defaulted to metric.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardCardsRegionTest {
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

    private fun localeProvider(region: String?) =
        object : LocaleProvider {
            override fun locale(): Locale = Locale.US

            override fun region(): String? = region
        }

    private fun viewModel(
        region: String?,
        weight: FakeWeightRepository,
    ): DashboardCardsViewModel {
        val today = LocalDate.of(2026, 12, 15)
        val clock = FakeClock(now)
        val sync = FakeSyncRepository()
        val zone = { ZoneId.of("UTC") }
        val observeToday = ObserveTodayUseCase(clock, zone)
        val formatters = Formatters(localeProvider(region), deviceZone = zone)
        val vm =
            DashboardCardsViewModel(
                sources =
                    DashboardCardSources(
                        steps = ObserveStepsCardUseCase(observeToday, sync, FakeStepsRepository()),
                        weight = ObserveWeightCardUseCase(observeToday, sync, weight),
                        heartRate = ObserveHeartRateCardUseCase(observeToday, sync, FakeHeartRateRepository()),
                        calories = ObserveCaloriesCardUseCase(observeToday, sync, FakeCaloriesRepository()),
                        sleep = ObserveSleepCardUseCase(observeToday, sync, FakeSleepRepository()),
                        exercise = ObserveExerciseCardUseCase(observeToday, sync, FakeExerciseRepository()),
                    ),
                observeToday = observeToday,
                formatters = formatters,
                units = UnitSystemResolver(),
                localeProvider = localeProvider(region),
                settings = Settings(),
            )
        store.put("cards", vm)
        assertTrue(today.year == 2026)
        return vm
    }

    @Test
    fun `given system default and a US region then the weight card uses pounds`() =
        runTest(dispatcher) {
            val weight = FakeWeightRepository()
            val entry =
                WeightEntry(
                    id = "w1",
                    time = now.minusSeconds(3_600),
                    offsetSeconds = 0,
                    localDate = LocalDate.of(2026, 12, 15),
                    kg = 70.0,
                    originPackage = "com.scale",
                )
            weight.data.value = listOf(entry)
            weight.latest.value = entry
            val vm = viewModel(region = "US", weight = weight)

            val state =
                withTimeout(2_000) {
                    vm.state.first { it.weight is WeightCardUiState.Content }
                }
            // 70 kg is 154.3 lb; kilograms here would be the bug this closes.
            val content = (state.weight as WeightCardUiState.Content).content
            assertTrue(content.value.contains("lb"), "value was ${content.value}")
        }
}
