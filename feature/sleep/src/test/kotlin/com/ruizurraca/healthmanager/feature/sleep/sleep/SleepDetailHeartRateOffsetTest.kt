package com.ruizurraca.healthmanager.feature.sleep.sleep

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateRangeUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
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
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals

/**
 * The night's heart-rate chart uses the night's own clock (P16-20): a session recorded at +09:00 on a
 * device in Madrid must label the hours the writer saw.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SleepDetailHeartRateOffsetTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("Europe/Madrid")

    private object UkLocale : LocaleProvider {
        override fun locale(): Locale = Locale.UK

        override fun region(): String? = "GB"
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a night recorded nine hours ahead then the chart shows the record hours`() =
        runTest(dispatcher) {
            val start = Instant.parse("2026-12-14T14:00:00Z")
            val end = start.plusSeconds(3_600)
            val sleep = FakeSleepRepository()
            sleep.details.value =
                mapOf(
                    "n1" to
                        SleepDetail(
                            wakeDate = TestDates.day(15),
                            start = start,
                            end = end,
                            inBed = Duration.ofHours(1),
                            duration = Duration.ofMinutes(50),
                            segments = emptyList(),
                            breakdown = emptyMap(),
                            startOffsetSeconds = 9 * 3600,
                            endOffsetSeconds = 9 * 3600,
                        ),
                )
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
            val viewModel = viewModel(sleep, ranges)

            val card = withTimeout(2_000) { viewModel.heartRate.first { it != null } }

            // 14:00Z at +09:00 is 23:00 for the writer; Madrid would have said 15:00.
            assertEquals("23:00", card?.startLabel)
            assertEquals("24:00", card?.endLabel)
        }

    private fun viewModel(
        sleep: FakeSleepRepository,
        ranges: FakeHeartRateRepository,
    ): SleepDetailViewModel =
        SleepDetailViewModel(
            observeDetail = ObserveSleepDetailUseCase(sleep),
            requestSync = RequestSyncUseCase(FakeSyncRepository()),
            detailMapper =
                SleepDetailMapper(
                    Formatters(UkLocale, deviceZone = { zone }),
                    DateFormatters(UkLocale, deviceZone = { zone }),
                ),
            observeHeartRateRange = ObserveHeartRateRangeUseCase(ranges),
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
            savedState = SavedStateHandle(mapOf("sessionId" to "n1")),
        )
}
