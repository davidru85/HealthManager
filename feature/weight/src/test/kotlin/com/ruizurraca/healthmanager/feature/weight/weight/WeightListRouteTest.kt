package com.ruizurraca.healthmanager.feature.weight.weight

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryDepthStore
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import com.ruizurraca.healthmanager.core.ui.LoadOlderDeps
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId
import java.util.Locale

/** P16-23: the real weight route shows the sync indicator while a sync runs. */
@RunWith(RobolectricTestRunner::class)
class WeightListRouteTest {
    @get:Rule
    val composeRule = createComposeRule()

    private object UsLocale : LocaleProvider {
        override fun locale(): Locale = Locale.US

        override fun region(): String = "US"
    }

    private object Labels : WeightStatLabels {
        override fun current(): Int = 1

        override fun min(): Int = 2

        override fun max(): Int = 3

        override fun change(): Int = 4
    }

    private fun viewModel(sync: FakeSyncRepository): WeightListViewModel {
        val zone = { ZoneId.of("UTC") }
        val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)
        val history = FakeHistoryRepository()
        return WeightListViewModel(
            loadOlderDeps =
                LoadOlderDeps(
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
            observeList = ObserveWeightListUseCase(observeToday, sync, FakeWeightRepository(), FakeHistoryDepthStore()),
            requestSync = RequestSyncUseCase(sync),
            formatters = Formatters(UsLocale, deviceZone = zone),
            dates = DateFormatters(UsLocale, deviceZone = zone),
            unitSystem = UnitSystemResolver(),
            localeProvider = UsLocale,
            settings = FakeSettingsRepository(),
            labels = Labels,
        )
    }

    @Test
    fun `given a running sync then the route shows the indicator`() {
        val sync = FakeSyncRepository()
        sync.status.value = SyncStatus.Running(lastSuccessAt = null, pending = emptySet())

        composeRule.setContent {
            HmTheme {
                WeightListRoute(
                    viewModel = viewModel(sync),
                    onBack = {},
                    onOpenEntry = {},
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
                WeightListRoute(
                    viewModel = viewModel(sync),
                    onBack = {},
                    onOpenEntry = {},
                    onGrant = {},
                    onRequestHistory = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }
}
