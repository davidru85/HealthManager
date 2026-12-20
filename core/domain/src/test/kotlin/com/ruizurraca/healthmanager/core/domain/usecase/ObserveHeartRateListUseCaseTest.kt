package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The list's data: the 365-day window, newest first, and no card for a zero-sample day. */
class ObserveHeartRateListUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val zone = ZoneId.of("UTC")
    private val sync = FakeSyncRepository()
    private val repository = FakeHeartRateRepository()
    private val useCase = ObserveHeartRateListUseCase(ObserveTodayUseCase(clock) { zone }, sync, repository)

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
}
