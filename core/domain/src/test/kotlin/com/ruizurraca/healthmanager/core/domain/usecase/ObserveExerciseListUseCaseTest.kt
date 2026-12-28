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

/** The exercise list's data: the `[Q7]` window, newest start first, dedup already applied by the DAO. */
class ObserveExerciseListUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val zone = ZoneId.of("UTC")
    private val sync = FakeSyncRepository()
    private val depths =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeHistoryDepthStore()
    private val repository = FakeExerciseRepository()
    private val useCase = ObserveExerciseListUseCase(ObserveTodayUseCase(clock) { zone }, sync, repository, depths)

    private fun session(
        id: String,
        start: String,
        end: String = start,
    ) = ExerciseSession(
        id = id,
        exerciseTypeCode = 56,
        title = null,
        notes = null,
        start = Instant.parse(start),
        startOffsetSeconds = 0,
        end = Instant.parse(end),
        endOffsetSeconds = 0,
        originPackage = "com.test",
        localDate = TestDates.day(15),
    )

    @Test
    fun `given two sessions when listing then the later start is first`() =
        runTest {
            repository.data.value =
                listOf(
                    session("early", "2026-12-15T09:00:00Z"),
                    session("late", "2026-12-15T17:00:00Z"),
                )

            useCase().test {
                assertEquals(listOf("late", "early"), awaitItem().content?.map { it.id })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given no session then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the list then it reads the Q7 window`() =
        runTest {
            repository.observed = null

            useCase().test {
                assertEquals(TestDates.day(15).minusDays(30), repository.observed?.start)
                assertEquals(TestDates.day(15), repository.observed?.endInclusive)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the phase from the sync state then the card carries it`() =
        runTest {
            useCase().test {
                assertEquals(com.ruizurraca.healthmanager.core.model.TypePhase.NEVER_SYNCED, awaitItem().phase)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given loaded three months when observed then the request starts eighty nine days before today`() =
        runTest {
            depths.setLoaded(
                com.ruizurraca.healthmanager.core.model.HealthDataType.EXERCISE,
                com.ruizurraca.healthmanager.core.model.HistoryDepth.THREE_MONTHS,
            )
            repository.observed = null

            useCase().test {
                assertEquals(TestDates.day(15).minusDays(90), repository.observed?.start)
                assertEquals(TestDates.day(15), repository.observed?.endInclusive)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
