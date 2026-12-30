package com.ruizurraca.healthmanager.feature.exercise.exercise

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateRangeUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardMapper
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
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals

/**
 * The session's heart-rate chart uses the session's own clock (P16-20): a workout recorded at +09:00
 * on a device in Madrid must label the hours the writer saw, not the device's.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ExerciseDetailHeartRateOffsetTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("Europe/Madrid")

    private object UkLocale : LocaleProvider {
        override fun locale(): Locale = Locale.UK

        override fun region(): String? = "GB"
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

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a session recorded nine hours ahead then the chart shows the record hours`() =
        runTest(dispatcher) {
            val start = Instant.parse("2026-12-15T08:00:00Z")
            val end = Instant.parse("2026-12-15T09:00:00Z")
            val session =
                ExerciseSession(
                    id = "e1",
                    exerciseTypeCode = 8,
                    title = "Run",
                    notes = null,
                    start = start,
                    startOffsetSeconds = 9 * 3600,
                    end = end,
                    endOffsetSeconds = 9 * 3600,
                    originPackage = "com.watch",
                    localDate = TestDates.day(15),
                )
            val exercises = FakeExerciseRepository()
            exercises.sessions.value = mapOf("e1" to session)
            val ranges = FakeHeartRateRepository()
            ranges.ranges.value =
                HeartRateRange(
                    start = start,
                    end = end,
                    points = listOf(HeartRatePoint(start, 60.0)),
                    minBpm = 60,
                    avgBpm = 60,
                    maxBpm = 60,
                    fromBuckets = false,
                )
            val viewModel =
                ExerciseDetailViewModel(
                    observeDetail = ObserveExerciseDetailUseCase(exercises, Sources) { "Run" },
                    observeHeartRateRange = ObserveHeartRateRangeUseCase(ranges),
                    requestSync = RequestSyncUseCase(FakeSyncRepository()),
                    formatters = Formatters(UkLocale, deviceZone = { zone }),
                    dates = DateFormatters(UkLocale, deviceZone = { zone }),
                    rowLabels = Rows,
                    heartRateMapper =
                        HeartRateChartCardMapper(
                            DateFormatters(UkLocale, deviceZone = { zone }),
                            object : com.ruizurraca.healthmanager.core.ui.HeartRateChartCardLabels {
                                override fun description(
                                    min: Int,
                                    average: Int,
                                    max: Int,
                                ): String = ""
                            },
                        ),
                    syncDeps =

                        com.ruizurraca.healthmanager.core.ui.DetailSyncDeps(
                            com.ruizurraca.healthmanager.core.domain.usecase
                                .ObserveTypeStateUseCase(FakeSyncRepository()),
                            com.ruizurraca.healthmanager.core.ui.SurfaceRunning(
                                FakeSyncRepository(),
                                FakeClock(TestDates.NOW),
                                kotlinx.coroutines.flow.emptyFlow(),
                            ),
                        ),
                    savedState = SavedStateHandle(mapOf("sessionId" to "e1")),
                )

            val card = withTimeout(2_000) { viewModel.heartRate.first { it != null } }

            // 08:00Z at +09:00 is 17:00 for the writer; Madrid would have said 09:00.
            assertEquals("17:00", card?.startLabel)
            assertEquals("18:00", card?.endLabel)
        }
}
