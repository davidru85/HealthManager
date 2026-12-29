package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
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

    private fun viewModel(sync: FakeSyncRepository): StepsListViewModel {
        val zone = { ZoneId.of("UTC") }
        val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)
        val history = FakeHistoryRepository()
        return StepsListViewModel(
            loadOlderDeps =
                com.ruizurraca.healthmanager.core.ui.LoadOlderDeps(
                    ObserveLoadOlderUseCase(history),
                    LoadOlderHistoryUseCase(history),
                    HistoryAccessResultUseCase(history),
                    ObserveSyncStatusUseCase(sync),
                    com.ruizurraca.healthmanager.core.domain.usecase.FreshnessOfListUseCase(
                        sync,
                        FakeClock(TestDates.NOW),
                        kotlinx.coroutines.flow.emptyFlow(),
                    ),
                ),
            observeList =
                ObserveStepsListUseCase(
                    observeToday,
                    sync,
                    FakeStepsRepository(),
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
}
