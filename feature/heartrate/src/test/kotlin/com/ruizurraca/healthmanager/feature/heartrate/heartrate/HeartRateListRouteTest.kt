package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryDepthStore
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId
import java.util.Locale

/** P16-23: the real heart-rate route shows the sync indicator while a sync runs. */
@RunWith(RobolectricTestRunner::class)
class HeartRateListRouteTest {
    @get:Rule
    val composeRule = createComposeRule()

    private object UsLocale : LocaleProvider {
        override fun locale(): Locale = Locale.US

        override fun region(): String = "US"
    }

    private object Labels : HeartRateListLabels {
        override fun unit(): String = "bpm"

        override fun range(
            min: String,
            max: String,
        ): String = "$min-$max"

        override fun samples(count: String): String = "$count readings"
    }

    private fun viewModel(
        sync: FakeSyncRepository,
        heartRate: FakeHeartRateRepository = FakeHeartRateRepository(),
    ): HeartRateListViewModel {
        val zone = { ZoneId.of("UTC") }
        val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)
        val history = FakeHistoryRepository()
        return HeartRateListViewModel(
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
                ObserveHeartRateListUseCase(observeToday, sync, heartRate, FakeHistoryDepthStore()),
            requestSync = RequestSyncUseCase(sync),
            formatters = Formatters(UsLocale, deviceZone = zone),
            dates = DateFormatters(UsLocale, deviceZone = zone),
            labels = Labels,
        )
    }

    @Test
    fun `given a running sync then the route shows the indicator`() {
        val sync = FakeSyncRepository()
        sync.status.value = SyncStatus.Running(lastSuccessAt = null, pending = emptySet())

        composeRule.setContent {
            HmTheme {
                HeartRateListRoute(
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
                HeartRateListRoute(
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

    // P17-01: the running visual follows the seven-day quiet-refresh rule over this type's cache.
    private fun typeState(lastSuccessAt: java.time.Instant?) =
        mapOf(
            com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE to
                com.ruizurraca.healthmanager.core.model.TypeSyncState(
                    com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE,
                    com.ruizurraca.healthmanager.core.model.TypePhase.UP_TO_DATE,
                    lastSuccessAt = lastSuccessAt,
                    lastError = null,
                    importProgress = null,
                ),
        )

    private fun render(
        sync: FakeSyncRepository,
        heartRate: FakeHeartRateRepository = FakeHeartRateRepository(),
    ) {
        composeRule.setContent {
            HmTheme {
                HeartRateListRoute(
                    viewModel = viewModel(sync, heartRate),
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
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(6))
        sync.typeStates.value = typeState(lastSuccess)
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet())
        val heartRate = FakeHeartRateRepository()
        heartRate.data.value =
            listOf(
                com.ruizurraca.healthmanager.core.model.HeartRateDaily(
                    date = TestDates.TODAY,
                    minBpm = 55,
                    avgBpm = 68,
                    maxBpm = 120,
                    restingBpm = null,
                    samplesCount = 500,
                    computedAt = TestDates.NOW,
                ),
            )
        render(sync, heartRate)

        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }

    @Test
    fun `given a running sync with cached rows exactly seven days old then the indicator appears`() {
        val sync = FakeSyncRepository()
        val lastSuccess = TestDates.NOW.minus(java.time.Duration.ofDays(7))
        sync.typeStates.value = typeState(lastSuccess)
        sync.status.value = SyncStatus.Running(lastSuccess, emptySet())
        val heartRate = FakeHeartRateRepository()
        heartRate.data.value =
            listOf(
                com.ruizurraca.healthmanager.core.model.HeartRateDaily(
                    date = TestDates.TODAY,
                    minBpm = 55,
                    avgBpm = 68,
                    maxBpm = 120,
                    restingBpm = null,
                    samplesCount = 500,
                    computedAt = TestDates.NOW,
                ),
            )
        render(sync, heartRate)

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
