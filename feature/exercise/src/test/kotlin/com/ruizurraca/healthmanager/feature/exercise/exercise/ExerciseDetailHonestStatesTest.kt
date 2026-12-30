package com.ruizurraca.healthmanager.feature.exercise.exercise

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateRangeUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTypeStateUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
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

/** P16-26: an exercise detail with no session says why. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ExerciseDetailHonestStatesTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("UTC")

    private object UkLocale : LocaleProvider {
        override fun locale(): Locale = Locale.UK

        override fun region(): String = "GB"
    }

    private object Sources : AppLabelRepository {
        override fun labelFor(packageName: String): String = packageName
    }

    private object Rows : ExerciseDetailRowLabels {
        override fun type(): Int = 1

        override fun duration(): Int = 2

        override fun start(): Int = 3

        override fun end(): Int = 4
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

    private fun viewModel(state: TypeSyncState?): ExerciseDetailViewModel {
        val sync =
            FakeSyncRepository().apply {
                if (state !=
                    null
                ) {
                    typeStates.value = mapOf(HealthDataType.EXERCISE to state)
                }
            }
        val zoneFn = { zone }
        return ExerciseDetailViewModel(
            observeDetail = ObserveExerciseDetailUseCase(FakeExerciseRepository(), Sources) { "Run" },
            observeHeartRateRange = ObserveHeartRateRangeUseCase(FakeHeartRateRepository()),
            requestSync = RequestSyncUseCase(sync),
            formatters = Formatters(UkLocale, deviceZone = zoneFn),
            dates = DateFormatters(UkLocale, deviceZone = zoneFn),
            rowLabels = Rows,
            heartRateMapper = HeartRateChartCardMapper(DateFormatters(UkLocale, deviceZone = zoneFn), ChartLabels),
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
            savedState = SavedStateHandle(mapOf("sessionId" to "e1")),
        )
    }

    @Test
    fun `given permission missing then the state is PermissionMissing`() =
        runTest(dispatcher) {
            val state =
                withTimeout(2_000) {
                    viewModel(TypeSyncState(HealthDataType.EXERCISE, TypePhase.PERMISSION_MISSING, null, null, null))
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
                        TypeSyncState(HealthDataType.EXERCISE, TypePhase.FAILED, null, SyncFailure.Transient, null),
                    ).state
                        .first { it !is MetricsUiState.Loading }
                }

            assertTrue(state is MetricsUiState.Failed)
            assertTrue((state as MetricsUiState.Failed).reason == SyncFailure.Transient)
        }
}
