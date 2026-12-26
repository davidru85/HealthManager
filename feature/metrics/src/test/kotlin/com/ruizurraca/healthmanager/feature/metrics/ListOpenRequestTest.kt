package com.ruizurraca.healthmanager.feature.metrics

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestFullHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.MainDispatcherRule
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsListViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * ADR-030 from the screen: opening a list asks for that type's full history, and constructing the
 * ViewModel does not. The route calls [StepsListViewModel.onOpened]; `init` never does.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ListOpenRequestTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val locale =
        object : LocaleProvider {
            override fun locale(): Locale = Locale.US

            override fun region(): String = "US"
        }

    private fun viewModel(
        history: FakeHistoryRepository,
        sync: FakeSyncRepository = FakeSyncRepository(),
    ): StepsListViewModel =
        StepsListViewModel(
            observeList =
                ObserveStepsListUseCase(
                    ObserveTodayUseCase(FakeClock(TestDates.NOW)) { ZoneOffset.UTC },
                    sync,
                    FakeStepsRepository(),
                ),
            observeSyncStatus = ObserveSyncStatusUseCase(sync),
            requestSync = RequestSyncUseCase(sync),
            requestFullHistory = RequestFullHistoryUseCase(history),
            formatters = Formatters(locale) { ZoneOffset.UTC },
            mapperToday = { LocalDate.of(2026, 12, 15) },
        )

    @Test
    fun `given a new list view model then nothing is requested`() =
        runTest(main.dispatcher) {
            val history = FakeHistoryRepository()

            viewModel(history)

            assertTrue(history.requests.isEmpty())
        }

    @Test
    fun `given an importing type then the view model exposes its progress`() =
        runTest(main.dispatcher) {
            val sync = FakeSyncRepository()
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to
                        TypeSyncState(
                            HealthDataType.STEPS,
                            TypePhase.IMPORTING,
                            null,
                            null,
                            ImportProgress(completedBlocks = 3, totalBlocks = 53),
                        ),
                )
            val viewModel = viewModel(FakeHistoryRepository(), sync)

            viewModel.importProgress.test {
                // Nothing is emitted until Room's first state arrives: null is the Loading value.
                assertNull(awaitItem())
                assertEquals(ImportProgress(3, 53), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the list is opened then its type is requested`() =
        runTest(main.dispatcher) {
            val history = FakeHistoryRepository()

            viewModel(history).onOpened()

            assertEquals(listOf(HealthDataType.STEPS), history.requests)
        }
}
