package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import kotlinx.coroutines.test.runTest
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The day's range covers exactly the local day, DST included, and an empty day is null. */
class ObserveHeartRateDayUseCaseTest {
    private val repository = FakeHeartRateRepository()
    private val zone = ZoneId.of("Europe/Madrid")
    private val useCase = ObserveHeartRateDayUseCase(repository) { zone }
    private val date = LocalDate.of(2026, 12, 15)

    private fun range() =
        HeartRateRange(
            start = Instant.parse("2026-12-14T23:00:00Z"),
            end = Instant.parse("2026-12-15T23:00:00Z"),
            points = listOf(HeartRatePoint(Instant.parse("2026-12-15T09:00:00Z"), 70.0)),
            minBpm = 70,
            avgBpm = 70,
            maxBpm = 70,
            fromBuckets = false,
        )

    @Test
    fun `given a day when opening the detail then the range covers 00 00 to the next local midnight`() =
        runTest {
            repository.rangeCalls.clear()

            useCase(date).test {
                awaitItem()
                assertEquals(Instant.parse("2026-12-14T23:00:00Z"), repository.rangeCalls.single().first)
                assertEquals(Instant.parse("2026-12-15T23:00:00Z"), repository.rangeCalls.single().second)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a spring forward day then the range still covers the whole local day`() =
        runTest {
            val dst = LocalDate.of(2026, 3, 29)
            repository.rangeCalls.clear()

            useCase(dst).test {
                awaitItem()
                val (from, to) = repository.rangeCalls.single()
                // 23 real hours on the day the clocks move forward.
                assertEquals(23L, Duration.between(from, to).toHours())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a day with no points then the range is null`() =
        runTest {
            repository.ranges.value = null

            useCase(date).test {
                assertNull(awaitItem().range)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a stored range then it is handed through unchanged`() =
        runTest {
            repository.ranges.value = range()

            useCase(date).test {
                assertEquals(range(), awaitItem().range)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
