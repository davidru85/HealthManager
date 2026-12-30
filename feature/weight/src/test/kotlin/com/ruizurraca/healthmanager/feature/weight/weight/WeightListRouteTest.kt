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
        override fun current(): Int = com.ruizurraca.healthmanager.feature.weight.R.string.weight_current

        override fun min(): Int = com.ruizurraca.healthmanager.feature.weight.R.string.weight_min

        override fun max(): Int = com.ruizurraca.healthmanager.feature.weight.R.string.weight_max

        override fun change(): Int = com.ruizurraca.healthmanager.feature.weight.R.string.weight_change
    }

    private fun viewModel(
        sync: FakeSyncRepository,
        weight: FakeWeightRepository = FakeWeightRepository(),
    ): WeightListViewModel {
        val zone = { ZoneId.of("UTC") }
        val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)
        val history = FakeHistoryRepository()
        return WeightListViewModel(
            loadOlderDeps =
                LoadOlderDeps(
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
            observeList = ObserveWeightListUseCase(observeToday, sync, weight, FakeHistoryDepthStore()),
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

    // P17-01: the running visual follows the seven-day quiet-refresh rule over this type's cache.
    private fun typeState(lastSuccessAt: java.time.Instant?) =
        mapOf(
            com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT to
                com.ruizurraca.healthmanager.core.model.TypeSyncState(
                    com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT,
                    com.ruizurraca.healthmanager.core.model.TypePhase.UP_TO_DATE,
                    lastSuccessAt = lastSuccessAt,
                    lastError = null,
                    importProgress = null,
                ),
        )

    private fun render(
        sync: FakeSyncRepository,
        weight: FakeWeightRepository = FakeWeightRepository(),
    ) {
        composeRule.setContent {
            HmTheme {
                WeightListRoute(
                    viewModel = viewModel(sync, weight),
                    onBack = {},
                    onOpenEntry = {},
                    onGrant = {},
                    onRequestHistory = {},
                )
            }
        }
    }

    @Test
    fun `given a running sync with cached rows under seven days old then no running visual appears`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(6))
        sync.typeStates.value = typeState(lastSuccess)
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet())
        val weight = FakeWeightRepository()
        weight.data.value =
            listOf(
                com.ruizurraca.healthmanager.core.model.WeightEntry(
                    id = "w1",
                    time = java.time.Instant.parse("2026-12-15T07:00:00Z"),
                    offsetSeconds = 0,
                    kg = 72.5,
                    originPackage = "pkg",
                    localDate = TestDates.TODAY,
                ),
            )
        render(sync, weight)

        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }

    @Test
    fun `given a running sync with cached rows exactly seven days old then the indicator appears`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(7))
        sync.typeStates.value = typeState(lastSuccess)
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet())
        val weight = FakeWeightRepository()
        weight.data.value =
            listOf(
                com.ruizurraca.healthmanager.core.model.WeightEntry(
                    id = "w1",
                    time = java.time.Instant.parse("2026-12-15T07:00:00Z"),
                    offsetSeconds = 0,
                    kg = 72.5,
                    originPackage = "pkg",
                    localDate = TestDates.TODAY,
                ),
            )
        render(sync, weight)

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }

    @Test
    fun `given a running sync with a recent timestamp but no cached rows then the indicator appears`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(1))
        sync.typeStates.value = typeState(lastSuccess)
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet())
        render(sync)

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }

    @Test
    fun `given a user requested run over a recent cache then the route shows the indicator`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(1))
        sync.typeStates.value = typeState(lastSuccess)
        // P17-02: a sync the user started is always shown, also over a recent cache.
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet(), userRequested = true)
        render(sync)

        composeRule.onNodeWithTag("metrics.progress").assertExists()
    }
}
