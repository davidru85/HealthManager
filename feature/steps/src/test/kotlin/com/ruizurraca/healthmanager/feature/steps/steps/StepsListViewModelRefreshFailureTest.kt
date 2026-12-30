package com.ruizurraca.healthmanager.feature.steps.steps

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.MainDispatcherRule
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class StepsListViewModelRefreshFailureTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `given the sync throws when the user refreshes then the failure does not escape`() =
        runTest(main.dispatcher) {
            val sync = FakeSyncRepository().apply { failWith = IllegalStateException("run failed") }
            val locale =
                object : LocaleProvider {
                    override fun locale(): Locale = Locale.US

                    override fun region(): String = "US"
                }
            val history =
                com.ruizurraca.healthmanager.core.testing.fakes
                    .FakeHistoryRepository()
            val viewModel =
                StepsListViewModel(
                    loadOlderDeps =
                        com.ruizurraca.healthmanager.core.ui.LoadOlderDeps(
                            com.ruizurraca.healthmanager.core.domain.usecase
                                .ObserveLoadOlderUseCase(history),
                            com.ruizurraca.healthmanager.core.domain.usecase
                                .LoadOlderHistoryUseCase(history),
                            com.ruizurraca.healthmanager.core.domain.usecase
                                .HistoryAccessResultUseCase(history),
                            sync,
                            com.ruizurraca.healthmanager.core.domain.usecase.FreshnessOfListUseCase(
                                sync,
                                FakeClock(TestDates.NOW),
                                kotlinx.coroutines.flow.emptyFlow(),
                            ),
                            FakeClock(TestDates.NOW),
                            kotlinx.coroutines.flow.emptyFlow(),
                        ),
                    observeList =
                        ObserveStepsListUseCase(
                            ObserveTodayUseCase(FakeClock(TestDates.NOW)) { ZoneOffset.UTC },
                            sync,
                            FakeStepsRepository(),
                            com.ruizurraca.healthmanager.core.testing.fakes
                                .FakeHistoryDepthStore(),
                        ),
                    requestSync = RequestSyncUseCase(sync),
                    formatters = Formatters(locale) { ZoneOffset.UTC },
                    mapperToday = { LocalDate.of(2026, 12, 15) },
                )

            viewModel.refresh()
            advanceUntilIdle()

            assertEquals(1, sync.syncCalls.size)
        }
}
