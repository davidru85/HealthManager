package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.testing.FakeClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveTodayUseCaseTest {
    @Test
    fun `given the clock crosses midnight when time advances then a new date is emitted once`() =
        runTest {
            val clock = FakeClock(Instant.parse("2026-12-15T23:00:00Z"))
            val useCase = ObserveTodayUseCase(clock) { ZoneId.of("UTC") }

            useCase().test {
                assertEquals("2026-12-15", awaitItem().toString())

                val advance = Duration.ofHours(2)
                clock.advanceBy(advance)
                advanceTimeBy(advance.toMillis())
                assertEquals("2026-12-16", awaitItem().toString())
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }
}
