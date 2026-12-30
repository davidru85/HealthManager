package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryDepthStore
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId
import java.util.Locale

/**
 * P16-23: the real route, over the real ViewModel, shows the sync indicator while a sync runs. The
 * screens already accepted `progress`; nothing passed it, so the indicator never appeared.
 */
@RunWith(RobolectricTestRunner::class)
class StepsListRouteTest {
    @get:Rule
    val composeRule = createComposeRule()

    private object UsLocale : LocaleProvider {
        override fun locale(): Locale = Locale.US

        override fun region(): String = "US"
    }

    private fun viewModel(
        sync: FakeSyncRepository,
        steps: FakeStepsRepository = FakeStepsRepository(),
    ): StepsListViewModel {
        val zone = { ZoneId.of("UTC") }
        val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)
        val history = FakeHistoryRepository()
        return StepsListViewModel(
            loadOlderDeps =
                com.ruizurraca.healthmanager.core.ui.LoadOlderDeps(
                    ObserveLoadOlderUseCase(history),
                    LoadOlderHistoryUseCase(history),
                    HistoryAccessResultUseCase(history),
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
                    observeToday,
                    sync,
                    steps,
                    FakeHistoryDepthStore(),
                ),
            requestSync = RequestSyncUseCase(sync),
            formatters = Formatters(UsLocale, deviceZone = zone),
            mapperToday = { TestDates.TODAY },
        )
    }

    @Test
    fun `given a running sync then the route shows the indicator`() {
        val sync = FakeSyncRepository()
        sync.status.value = SyncStatus.Running(lastSuccessAt = null, pending = emptySet())

        composeRule.setContent {
            HmTheme {
                StepsListRoute(
                    viewModel = viewModel(sync),
                    onBack = {},
                    onOpenDay = {},
                    onGrant = {},
                    onRequestHistory = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }

    @Test
    fun `given an idle sync then the route shows no indicator`() {
        val sync = FakeSyncRepository()
        sync.status.value = SyncStatus.Idle(lastSuccessAt = null)

        composeRule.setContent {
            HmTheme {
                StepsListRoute(
                    viewModel = viewModel(sync),
                    onBack = {},
                    onOpenDay = {},
                    onGrant = {},
                    onRequestHistory = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }

    @Test
    fun `given a success 3 hours ago then the line says so without warning`() {
        val sync = FakeSyncRepository()
        sync.typeStates.value =
            mapOf(
                com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS to
                    com.ruizurraca.healthmanager.core.model.TypeSyncState(
                        com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
                        com.ruizurraca.healthmanager.core.model.TypePhase.UP_TO_DATE,
                        lastSuccessAt = TestDates.NOW.minusSeconds(3 * 3_600),
                        lastError = null,
                        importProgress = null,
                    ),
            )

        composeRule.setContent {
            HmTheme {
                StepsListRoute(
                    viewModel = viewModel(sync),
                    onBack = {},
                    onOpenDay = {},
                    onGrant = {},
                    onRequestHistory = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.freshness").assertExists()
        composeRule.onNodeWithTag("metrics.freshness.warning").assertDoesNotExist()
    }

    @Test
    fun `given 25 hours ago then the line warns`() {
        val sync = FakeSyncRepository()
        sync.typeStates.value =
            mapOf(
                com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS to
                    com.ruizurraca.healthmanager.core.model.TypeSyncState(
                        com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
                        com.ruizurraca.healthmanager.core.model.TypePhase.UP_TO_DATE,
                        lastSuccessAt = TestDates.NOW.minusSeconds(25 * 3_600),
                        lastError = null,
                        importProgress = null,
                    ),
            )

        composeRule.setContent {
            HmTheme {
                StepsListRoute(
                    viewModel = viewModel(sync),
                    onBack = {},
                    onOpenDay = {},
                    onGrant = {},
                    onRequestHistory = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.freshness.warning").assertExists()
    }

    // P17-01: the running visual follows the seven-day quiet-refresh rule over this type's cache.
    private fun stepsState(lastSuccessAt: java.time.Instant?) =
        mapOf(
            com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS to
                com.ruizurraca.healthmanager.core.model.TypeSyncState(
                    com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
                    com.ruizurraca.healthmanager.core.model.TypePhase.UP_TO_DATE,
                    lastSuccessAt = lastSuccessAt,
                    lastError = null,
                    importProgress = null,
                ),
        )

    private fun render(
        sync: FakeSyncRepository,
        steps: FakeStepsRepository = FakeStepsRepository(),
    ) {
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
    }

    @Test
    fun `given a running sync with cached rows under seven days old then no running visual appears`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minusSeconds(6 * 24 * 3_600)
        sync.typeStates.value = stepsState(lastSuccess)
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet())
        val steps = FakeStepsRepository()
        steps.data.value =
            listOf(
                com.ruizurraca.healthmanager.core.model.DailySteps(
                    TestDates.TODAY.minusDays(1),
                    total = 1200,
                    computedAt = TestDates.NOW,
                ),
            )
        render(sync, steps)

        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }

    @Test
    fun `given a running sync with cached rows exactly seven days old then the indicator appears`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minusSeconds(7 * 24 * 3_600)
        sync.typeStates.value = stepsState(lastSuccess)
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet())
        render(sync)

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }

    @Test
    fun `given a running sync with no cached rows then the indicator appears`() {
        val sync = FakeSyncRepository()
        sync.typeStates.value = stepsState(null)
        sync.status.value = SyncStatus.Running(null, emptySet())
        render(sync)

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }

    @Test
    fun `given a recent cache then a later success replaces it and the indicator stays hidden`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(2))
        sync.typeStates.value = stepsState(lastSuccess)
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet())
        val steps = FakeStepsRepository()
        steps.data.value =
            listOf(
                com.ruizurraca.healthmanager.core.model.DailySteps(
                    TestDates.TODAY,
                    total = 100,
                    computedAt = TestDates.NOW,
                ),
            )
        render(sync, steps)

        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()

        steps.data.value =
            listOf(
                com.ruizurraca.healthmanager.core.model.DailySteps(
                    TestDates.TODAY,
                    total = 4321,
                    computedAt = TestDates.NOW,
                ),
            )
        composeRule.waitForIdle()

        composeRule.onNodeWithText("4,321 steps").assertExists()
        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }

    @Test
    fun `given a failed sync over a recent cache then the cached row stays and no running visual appears`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(2))
        sync.typeStates.value =
            mapOf(
                com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS to
                    com.ruizurraca.healthmanager.core.model.TypeSyncState(
                        com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
                        com.ruizurraca.healthmanager.core.model.TypePhase.FAILED,
                        lastSuccessAt = lastSuccess,
                        lastError = com.ruizurraca.healthmanager.core.model.SyncFailure.Transient,
                        importProgress = null,
                    ),
            )
        sync.status.value =
            SyncStatus.Failed(lastSuccess, com.ruizurraca.healthmanager.core.model.SyncFailure.Transient)
        val steps = FakeStepsRepository()
        steps.data.value =
            listOf(
                com.ruizurraca.healthmanager.core.model.DailySteps(
                    TestDates.TODAY,
                    total = 1500,
                    computedAt = TestDates.NOW,
                ),
            )
        render(sync, steps)

        // The steps list renders cached rows for a failed type and owns no banner (P16-25 keeps the
        // error on the dashboard); P17 only owns the running visual, which stays hidden.
        composeRule.onNodeWithText("1,500 steps").assertExists()
        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }

    @Test
    fun `given another type synced now then this stale type still shows its indicator`() {
        val sync = FakeSyncRepository()
        val stale = TestDates.NOW.minus(java.time.Duration.ofDays(9))
        // Another type's freshness must never decide this list's presentation.
        sync.typeStates.value = stepsState(stale)
        sync.status.value =
            SyncStatus.Running(
                stale,
                setOf(com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE),
            )
        render(sync)

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }

    @Test
    fun `given a user requested run over a recent cache then the route shows the indicator`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(1))
        sync.typeStates.value = stepsState(lastSuccess)
        // P17-02: a sync the user started is always shown, also over a recent cache.
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet(), userRequested = true)
        render(sync)

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }
}
