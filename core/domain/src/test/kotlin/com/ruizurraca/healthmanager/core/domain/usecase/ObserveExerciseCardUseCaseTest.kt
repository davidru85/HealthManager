package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveExerciseCardUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val repository = FakeExerciseRepository()
    private val useCase =
        ObserveExerciseCardUseCase(
            ObserveTodayUseCase(clock) { ZoneId.of("UTC") },
            FakeSyncRepository(),
            repository,
        )

    private fun session(
        id: String,
        day: Int,
        hour: Int,
    ) = ExerciseSession(
        id = id,
        exerciseTypeCode = 79,
        title = null,
        notes = null,
        start = Instant.parse("2026-12-${day}T0$hour:00:00Z"),
        startOffsetSeconds = 0,
        end = Instant.parse("2026-12-${day}T0$hour:45:00Z"),
        endOffsetSeconds = 0,
        originPackage = "com.test.watch",
        localDate = TestDates.day(day),
    )

    @Test
    fun `given no sessions then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given sessions today and earlier then today holds only today's and recent is newest first`() =
        runTest {
            repository.data.value = listOf(session("old", 13, 9), session("new", 15, 8))

            useCase().test {
                val content = awaitItem().content
                assertEquals(listOf("new"), content?.today?.map { it.id })
                assertEquals(listOf("new", "old"), content?.recent?.map { it.id })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a real zero sessions day then today is empty but recent is present`() =
        runTest {
            repository.data.value = listOf(session("old", 13, 9))

            useCase().test {
                assertEquals(emptyList(), awaitItem().content?.today)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
