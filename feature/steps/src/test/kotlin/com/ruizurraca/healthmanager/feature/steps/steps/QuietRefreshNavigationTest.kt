package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.FreshnessOfListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryDepthStore
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.ui.LoadOlderDeps
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.ZoneId
import java.util.Locale

/**
 * P17-01: each destination applies **its own** cache and age rule while one sync runs. Navigating
 * from a recent type to a stale one shows the stale one's indicator immediately, so no global
 * suppression flag leaks one screen's freshness into another.
 */
@RunWith(RobolectricTestRunner::class)
class QuietRefreshNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private object UsLocale : LocaleProvider {
        override fun locale(): Locale = Locale.US

        override fun region(): String = "US"
    }

    private fun viewModel(
        sync: FakeSyncRepository,
        steps: FakeStepsRepository,
    ): StepsListViewModel {
        val zone = { ZoneId.of("UTC") }
        val history = FakeHistoryRepository()
        return StepsListViewModel(
            loadOlderDeps =
                LoadOlderDeps(
                    ObserveLoadOlderUseCase(history),
                    LoadOlderHistoryUseCase(history),
                    HistoryAccessResultUseCase(history),
                    sync,
                    FreshnessOfListUseCase(sync, FakeClock(TestDates.NOW), kotlinx.coroutines.flow.emptyFlow()),
                    FakeClock(TestDates.NOW),
                    kotlinx.coroutines.flow.emptyFlow(),
                ),
            observeList =
                ObserveStepsListUseCase(
                    ObserveTodayUseCase(FakeClock(TestDates.NOW), zone),
                    sync,
                    steps,
                    FakeHistoryDepthStore(),
                ),
            requestSync = RequestSyncUseCase(sync),
            formatters = Formatters(UsLocale, deviceZone = zone),
            mapperToday = { TestDates.TODAY },
        )
    }

    private fun state(lastSuccessAt: java.time.Instant?): Map<HealthDataType, TypeSyncState> =
        mapOf(
            HealthDataType.STEPS to
                TypeSyncState(
                    HealthDataType.STEPS,
                    TypePhase.UP_TO_DATE,
                    lastSuccessAt = lastSuccessAt,
                    lastError = null,
                    importProgress = null,
                ),
        )

    @Test
    fun `given a recent then a stale steps cache during one run then the indicator appears on the stale screen`() {
        val sync = FakeSyncRepository()
        val recent = TestDates.NOW.minus(Duration.ofDays(1))
        val stale = TestDates.NOW.minus(Duration.ofDays(10))
        sync.typeStates.value = state(recent)
        sync.status.value = SyncStatus.Running(recent, setOf(HealthDataType.STEPS))
        val steps =
            FakeStepsRepository().apply {
                data.value =
                    listOf(
                        com.ruizurraca.healthmanager.core.model.DailySteps(
                            TestDates.TODAY,
                            total = 1234,
                            computedAt = TestDates.NOW,
                        ),
                    )
            }
        val recentViewModel = viewModel(sync, steps)

        val showStale = androidx.compose.runtime.mutableStateOf(false)
        composeRule.setContent {
            HmTheme {
                if (!showStale.value) {
                    // Same production route, same ViewModel wiring: the recent surface.
                    StepsListRoute(
                        viewModel = recentViewModel,
                        onBack = {},
                        onOpenDay = {},
                        onGrant = {},
                        onRequestHistory = {},
                    )
                } else {
                    // A second destination, built over a stale cache while the same run is in flight.
                    StepsListRoute(
                        viewModel = viewModel(sync, steps),
                        onBack = {},
                        onOpenDay = {},
                        onGrant = {},
                        onRequestHistory = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()

        // The run is still going; only the destination and its cache changed.
        sync.typeStates.value = state(stale)
        showStale.value = true
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }

    @Test
    fun `given an automatic run hidden then a user request joining it shows the indicator everywhere`() {
        val sync = FakeSyncRepository()
        val recent = TestDates.NOW.minus(Duration.ofDays(1))
        sync.typeStates.value = state(recent)
        sync.status.value = SyncStatus.Running(recent, setOf(HealthDataType.STEPS))
        val steps =
            FakeStepsRepository().apply {
                data.value =
                    listOf(
                        com.ruizurraca.healthmanager.core.model.DailySteps(
                            TestDates.TODAY,
                            total = 1234,
                            computedAt = TestDates.NOW,
                        ),
                    )
            }
        composeRule.setContent {
            HmTheme {
                StepsListRoute(
                    viewModel = viewModel(sync, steps),
                    onBack = {},
                    onOpenDay = {},
                    onGrant = {},
                    onRequestHistory = {},
                )
            }
        }

        // An automatic run over a recent cache is quiet.
        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()

        // The user taps a control: the coordinator republishes the same run with the flag, and the
        // screen that was quiet shows it (P17-02). The process-wide status is the one that changed.
        sync.status.value = SyncStatus.Running(recent, setOf(HealthDataType.STEPS), userRequested = true)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }
}
