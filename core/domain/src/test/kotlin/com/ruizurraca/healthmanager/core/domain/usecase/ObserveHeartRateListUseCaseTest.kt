package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The list's data: the 365-day window, newest first, and no card for a zero-sample day. */
class ObserveHeartRateListUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val zone = ZoneId.of("UTC")
    private val sync = FakeSyncRepository()
    private val depths =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeHistoryDepthStore()
    private val repository = FakeHeartRateRepository()
    private val useCase = ObserveHeartRateListUseCase(ObserveTodayUseCase(clock) { zone }, sync, repository, depths)

    private fun day(
        date: String,
        samples: Int = 10,
        avg: Int = 72,
    ) = HeartRateDaily(
        date = java.time.LocalDate.parse(date),
        minBpm = if (samples == 0) null else avg - 5,
        avgBpm = if (samples == 0) null else avg,
        maxBpm = if (samples == 0) null else avg + 5,
        restingBpm = null,
        samplesCount = samples,
        computedAt = TestDates.NOW,
    )

    @Test
    fun `given three daily rows when listing then the newest date is first`() =
        runTest {
            repository.data.value =
                listOf(day("2026-12-13"), day("2026-12-15"), day("2026-12-14"))

            useCase().test {
                assertEquals(
                    listOf("2026-12-15", "2026-12-14", "2026-12-13"),
                    awaitItem().content?.map { it.date.toString() },
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a day with zero samples when listing then no card is drawn`() =
        runTest {
            repository.data.value = listOf(day("2026-12-15", samples = 0), day("2026-12-14"))

            useCase().test {
                assertEquals(listOf("2026-12-14"), awaitItem().content?.map { it.date.toString() })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given no daily row then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given loaded three months when observed then the request starts eighty nine days before today`() =
        runTest {
            val recording = RecordingHeartRate()
            depths.setLoaded(
                com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE,
                com.ruizurraca.healthmanager.core.model.HistoryDepth.THREE_MONTHS,
            )
            val list =
                ObserveHeartRateListUseCase(ObserveTodayUseCase(clock) { zone }, sync, recording, depths)

            list().test {
                assertEquals(TestDates.day(15).minusDays(90), recording.observed?.start)
                assertEquals(TestDates.day(15), recording.observed?.endInclusive)
                cancelAndIgnoreRemainingEvents()
            }
        }
}

private class RecordingHeartRate : com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository {
    var observed: ClosedRange<LocalDate>? = null

    override fun observeDaily(days: ClosedRange<LocalDate>): kotlinx.coroutines.flow.Flow<List<HeartRateDaily>> {
        observed = days
        return kotlinx.coroutines.flow.flowOf(emptyList())
    }

    override fun observeRange(
        start: Instant,
        end: Instant,
    ): kotlinx.coroutines.flow.Flow<com.ruizurraca.healthmanager.core.model.HeartRateRange?> =
        kotlinx.coroutines.flow.flowOf(null)
}
