package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateDayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateRangeUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTypeStateUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardMapper
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertTrue

/** P16-26: a heart-rate day with no readings says why. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HeartRateDayHonestStatesTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("UTC")

    private object UkLocale : LocaleProvider {
        override fun locale(): Locale = Locale.UK

        override fun region(): String = "GB"
    }

    private object Labels : HeartRateListLabels {
        override fun unit(): String = "bpm"

        override fun range(
            min: String,
            max: String,
        ): String = "$min-$max"

        override fun samples(count: String): String = count
    }

    private object ChartLabels : com.ruizurraca.healthmanager.core.ui.HeartRateChartCardLabels {
        override fun description(
            min: Int,
            average: Int,
            max: Int,
        ): String = ""
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(state: TypeSyncState?): HeartRateDayViewModel {
        val sync =
            FakeSyncRepository().apply {
                if (state !=
                    null
                ) {
                    typeStates.value = mapOf(HealthDataType.HEART_RATE to state)
                }
            }
        val zoneFn = { zone }
        return HeartRateDayViewModel(
            observeDay = ObserveHeartRateDayUseCase(FakeHeartRateRepository(), zoneFn),
            observeRange = ObserveHeartRateRangeUseCase(FakeHeartRateRepository()),
            requestSync = RequestSyncUseCase(sync),
            formatters = Formatters(UkLocale, deviceZone = zoneFn),
            dates = DateFormatters(UkLocale, deviceZone = zoneFn),
            labels = Labels,
            heartRateMapper = HeartRateChartCardMapper(DateFormatters(UkLocale, deviceZone = zoneFn), ChartLabels),
            savedState = SavedStateHandle(mapOf("date" to TestDates.TODAY.toString())),
            syncDeps =
                com.ruizurraca.healthmanager.core.ui.DetailSyncDeps(
                    com.ruizurraca.healthmanager.core.domain.usecase
                        .ObserveTypeStateUseCase(sync),
                    com.ruizurraca.healthmanager.core.ui.SurfaceRunning(
                        sync,
                        FakeClock(TestDates.NOW),
                        kotlinx.coroutines.flow.emptyFlow(),
                    ),
                ),
        )
    }

    @Test
    fun `given permission missing then the state is PermissionMissing`() =
        runTest(dispatcher) {
            val state =
                withTimeout(2_000) {
                    viewModel(TypeSyncState(HealthDataType.HEART_RATE, TypePhase.PERMISSION_MISSING, null, null, null))
                        .state
                        .first { it !is MetricsUiState.Loading }
                }

            assertTrue(state is MetricsUiState.PermissionMissing)
        }

    @Test
    fun `given a failed type then the state is Failed with the reason`() =
        runTest(dispatcher) {
            val state =
                withTimeout(2_000) {
                    viewModel(
                        TypeSyncState(HealthDataType.HEART_RATE, TypePhase.FAILED, null, SyncFailure.Transient, null),
                    ).state
                        .first { it !is MetricsUiState.Loading }
                }

            assertTrue(state is MetricsUiState.Failed)
            assertTrue((state as MetricsUiState.Failed).reason == SyncFailure.Transient)
        }
}
