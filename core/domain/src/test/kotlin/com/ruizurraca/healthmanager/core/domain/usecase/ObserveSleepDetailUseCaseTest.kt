package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageSegment
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
import kotlinx.coroutines.test.runTest
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The detail reads whatever the repository resolved for the id; it never re-derives the night. */
class ObserveSleepDetailUseCaseTest {
    private val repository = FakeSleepRepository()
    private val useCase = ObserveSleepDetailUseCase(repository)
    private val start = Instant.parse("2026-12-14T23:00:00Z")

    private fun detail() =
        SleepDetail(
            wakeDate = LocalDate.of(2026, 12, 15),
            start = start,
            end = start.plusSeconds(8 * 3600),
            inBed = Duration.ofHours(8),
            duration = Duration.ofHours(7),
            segments = listOf(SleepStageSegment(SleepStageGroup.LIGHT, start, start.plusSeconds(3600))),
            breakdown = mapOf(SleepStageGroup.LIGHT to Duration.ofHours(7)),
        )

    @Test
    fun `given a session id then the repository detail is emitted`() =
        runTest {
            repository.details.value = mapOf("a" to detail())

            useCase("a").test {
                assertEquals(detail(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given an unknown id then null is emitted, never an error`() =
        runTest {
            useCase("missing").test {
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a deleted id between the list and the tap then null arrives after the first value`() =
        runTest {
            repository.details.value = mapOf("a" to detail())

            useCase("a").test {
                assertEquals(detail(), awaitItem())
                repository.details.value = emptyMap()
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given two different ids then each flow reads only its own entry`() =
        runTest {
            repository.details.value = mapOf("a" to detail())

            useCase("b").test {
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }
}
