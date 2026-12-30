package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsDayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTypeStateUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * P16-26: a detail with no rows is "not synced" or "failed" when that is the truth, never "no
 * records", and a failure keeps whatever was cached.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class StepsDetailHonestStatesTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = { ZoneId.of("UTC") }

    private object UsLocale : LocaleProvider {
        override fun locale(): Locale = Locale.US

        override fun region(): String = "US"
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(state: TypeSyncState?): StepsDetailViewModel =
        vm(
            FakeSyncRepository().apply {
                if (state != null) typeStates.value = mapOf(HealthDataType.STEPS to state)
            },
        )

    private fun vm(sync: FakeSyncRepository): StepsDetailViewModel =
        StepsDetailViewModel(
            observeDay = ObserveStepsDayUseCase(FakeStepsRepository()),
            formatters = Formatters(UsLocale, deviceZone = zone),
            savedState = SavedStateHandle(mapOf("date" to TestDates.TODAY.toString())),
            clock = FakeClock(TestDates.NOW),
            deviceZone = zone,
            labels =
                object : StepsDayLabels {
                    override fun repeatedHour(range: String): String = range
                },
            syncDeps =
                com.ruizurraca.healthmanager.core.ui.DetailSyncDeps(
                    ObserveTypeStateUseCase(sync),
                    com.ruizurraca.healthmanager.core.ui.SurfaceRunning(
                        sync,
                        FakeClock(TestDates.NOW),
                        kotlinx.coroutines.flow.emptyFlow(),
                    ),
                ),
            requestSync = RequestSyncUseCase(sync),
        )

    @Test
    fun `given an automatic run over a recent cache then the detail shows no running line`() =
        runTest(dispatcher) {
            val recent = TestDates.NOW.minusSeconds(3_600)
            val sync =
                FakeSyncRepository().apply {
                    typeStates.value =
                        mapOf(
                            HealthDataType.STEPS to
                                TypeSyncState(HealthDataType.STEPS, TypePhase.UP_TO_DATE, recent, null, null),
                        )
                    status.value = SyncStatus.Running(recent, setOf(HealthDataType.STEPS))
                }

            val progress = withTimeout(2_000) { vm(sync).progress.first { !it } }

            // P17-01 on the detail: the automatic run stays quiet while the cache is recent.
            assertFalse(progress)
        }

    @Test
    fun `given a user requested run over a recent cache then the detail shows the running line`() =
        runTest(dispatcher) {
            val recent = TestDates.NOW.minusSeconds(3_600)
            val sync =
                FakeSyncRepository().apply {
                    typeStates.value =
                        mapOf(
                            HealthDataType.STEPS to
                                TypeSyncState(HealthDataType.STEPS, TypePhase.UP_TO_DATE, recent, null, null),
                        )
                    // P17-02: the run the user started is always shown, whatever the cache age.
                    status.value = SyncStatus.Running(recent, setOf(HealthDataType.STEPS), userRequested = true)
                }

            val progress = withTimeout(2_000) { vm(sync).progress.first { it } }

            assertTrue(progress)
        }

    @Test
    fun `given an automatic run over an exactly seven day old cache then the detail shows the line`() =
        runTest(dispatcher) {
            val atSevenDays = TestDates.NOW.minus(java.time.Duration.ofDays(7))
            val sync =
                FakeSyncRepository().apply {
                    typeStates.value =
                        mapOf(
                            HealthDataType.STEPS to
                                TypeSyncState(HealthDataType.STEPS, TypePhase.UP_TO_DATE, atSevenDays, null, null),
                        )
                    status.value = SyncStatus.Running(atSevenDays, setOf(HealthDataType.STEPS))
                }

            val progress = withTimeout(2_000) { vm(sync).progress.first { it } }

            assertTrue(progress)
        }

    @Test
    fun `given permission missing then the state is PermissionMissing`() =
        runTest(dispatcher) {
            val state =
                withTimeout(2_000) {
                    viewModel(TypeSyncState(HealthDataType.STEPS, TypePhase.PERMISSION_MISSING, null, null, null))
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
                        TypeSyncState(HealthDataType.STEPS, TypePhase.FAILED, null, SyncFailure.Transient, null),
                    ).state.first { it !is MetricsUiState.Loading }
                }

            assertTrue(state is MetricsUiState.Failed)
            assertTrue((state as MetricsUiState.Failed).reason == SyncFailure.Transient)
        }
}
