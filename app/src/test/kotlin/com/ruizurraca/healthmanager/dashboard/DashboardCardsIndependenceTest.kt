package com.ruizurraca.healthmanager.dashboard

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightCardUseCase
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.fakes.FakeCaloriesRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCardUiState
import com.ruizurraca.healthmanager.feature.weight.WeightCardUiState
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals

/** One slow query must not hide the cards whose saved data is already there. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardCardsIndependenceTest {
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

    private class NeverAnswers : ExerciseRepository {
        override fun observeSessions(days: ClosedRange<LocalDate>): Flow<List<ExerciseSession>> =
            flow { awaitCancellation() }

        override fun observeSession(id: String): Flow<ExerciseSession?> = flow { awaitCancellation() }
    }

    private object UsLocale : LocaleProvider {
        override fun locale(): Locale = Locale.US

        override fun region(): String? = "US"
    }

    @Test
    fun `given one card query still pending then the other cards show their saved data`() =
        runTest(dispatcher) {
            val zone = { ZoneId.of("UTC") }
            val observeToday = ObserveTodayUseCase(FakeClock(now), zone)
            val sync = FakeSyncRepository()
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
            val viewModel =
                DashboardCardsViewModel(
                    sources =
                        DashboardCardSources(
                            steps = ObserveStepsCardUseCase(observeToday, sync, FakeStepsRepository()),
                            weight = ObserveWeightCardUseCase(observeToday, sync, weight),
                            heartRate = ObserveHeartRateCardUseCase(observeToday, sync, FakeHeartRateRepository()),
                            calories = ObserveCaloriesCardUseCase(observeToday, sync, FakeCaloriesRepository()),
                            sleep = ObserveSleepCardUseCase(observeToday, sync, FakeSleepRepository()),
                            exercise = ObserveExerciseCardUseCase(observeToday, sync, NeverAnswers()),
                        ),
                    observeToday = observeToday,
                    formatters = Formatters(UsLocale, deviceZone = zone),
                    units = UnitSystemResolver(),
                    localeProvider = UsLocale,
                    settings = FakeSettingsRepository(),
                )
            store.put("cards", viewModel)

            val state = withTimeout(2_000) { viewModel.state.first { it.weight is WeightCardUiState.Content } }

            assertEquals(ExerciseCardUiState.Loading, state.exercise)
        }
}
