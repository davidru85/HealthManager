package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The use case is the port: it asks the repository for exactly the interval and nothing wider. */
class ObserveHeartRateRangeUseCaseTest {
    private val repository = FakeHeartRateRepository()
    private val useCase = ObserveHeartRateRangeUseCase(repository)
    private val start = Instant.parse("2026-12-14T23:00:00Z")
    private val end = Instant.parse("2026-12-15T07:00:00Z")

    private fun range(fromBuckets: Boolean) =
        HeartRateRange(
            start = start,
            end = end,
            points = listOf(HeartRatePoint(start, 60.0)),
            minBpm = 60,
            avgBpm = 60,
            maxBpm = 60,
            fromBuckets = fromBuckets,
        )

    @Test
    fun `given a detail range then the samples travel unchanged`() =
        runTest {
            repository.ranges.value = range(fromBuckets = false)

            useCase(start, end).test {
                assertEquals(range(fromBuckets = false), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a bucket range then fromBuckets is preserved`() =
        runTest {
            repository.ranges.value = range(fromBuckets = true)

            useCase(start, end).test {
                assertEquals(true, awaitItem()?.fromBuckets)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given no data then null, never an empty range`() =
        runTest {
            useCase(start, end).test {
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the interval then the repository is asked for exactly it`() =
        runTest {
            useCase(start, end).test {
                awaitItem()
                assertEquals(listOf(start to end), repository.rangeCalls)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
