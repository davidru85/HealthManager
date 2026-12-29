package com.ruizurraca.healthmanager.feature.steps.steps

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.MainDispatcherRule
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryDepthStore
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.test.assertEquals

/**
 * ADR-032 from the ViewModel: the footer's state reaches the screen, a press asks for that type, and
 * the dialog's answer is reported back for the same type.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StepsListViewModelLoadOlderTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val locale =
        object : LocaleProvider {
            override fun locale(): Locale = Locale.US

            override fun region(): String = "US"
        }

    private fun viewModel(history: FakeHistoryRepository) =
        StepsListViewModel(
            loadOlderDeps =
                com.ruizurraca.healthmanager.core.ui.LoadOlderDeps(
                    ObserveLoadOlderUseCase(history),
                    LoadOlderHistoryUseCase(history),
                    HistoryAccessResultUseCase(history),
                    ObserveSyncStatusUseCase(FakeSyncRepository()),
                    com.ruizurraca.healthmanager.core.domain.usecase.FreshnessOfListUseCase(
                        FakeSyncRepository(),
                        FakeClock(TestDates.NOW),
                        kotlinx.coroutines.flow.emptyFlow(),
                    ),
                ),
            observeList =
                ObserveStepsListUseCase(
                    ObserveTodayUseCase(FakeClock(TestDates.NOW)) { ZoneOffset.UTC },
                    FakeSyncRepository(),
                    FakeStepsRepository(),
                    FakeHistoryDepthStore(),
                ),
            requestSync = RequestSyncUseCase(FakeSyncRepository()),
            formatters = Formatters(locale) { ZoneOffset.UTC },
            mapperToday = { LocalDate.of(2026, 12, 15) },
        )

    @Test
    fun `given load older pressed then the type is requested`() =
        runTest(main.dispatcher) {
            val history = FakeHistoryRepository()
            val viewModel = viewModel(history)

            viewModel.onLoadOlder()

            assertEquals(listOf(HealthDataType.STEPS), history.loads)
        }

    @Test
    fun `given the dialog closes then the answer is reported for the type`() =
        runTest(main.dispatcher) {
            val history = FakeHistoryRepository()
            val viewModel = viewModel(history)

            viewModel.onAccessResult()

            assertEquals(listOf(HealthDataType.STEPS), history.accessResults)
        }

    @Test
    fun `given the repository state then the footer carries it`() =
        runTest(main.dispatcher) {
            val history = FakeHistoryRepository()
            history.state.value = LoadOlderState.NEEDS_ACCESS
            val viewModel = viewModel(history)

            viewModel.loadOlder.test {
                // The initial value is HIDDEN; the repository's state arrives once collection starts.
                assertEquals(LoadOlderState.HIDDEN, awaitItem())
                assertEquals(LoadOlderState.NEEDS_ACCESS, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }
}
