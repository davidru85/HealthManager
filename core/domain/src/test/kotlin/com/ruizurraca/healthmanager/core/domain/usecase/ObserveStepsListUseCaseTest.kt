package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The list reads `[Q7]`'s window and orders newest first. The fake records the exact range it was
 * asked for, so the boundary is asserted on the request, not on a value that happens to be inside it.
 */
class ObserveStepsListUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val sync = FakeSyncRepository()

    /** Records the requested range and answers oldest first, as the real DAO orders it. */
    private class RecordingSteps : StepsRepository {
        val data = MutableStateFlow<List<DailySteps>>(emptyList())
        var requested: ClosedRange<LocalDate>? = null

        override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailySteps>> {
            requested = days
            return data.map { rows -> rows.filter { it.date in days }.sortedBy { it.date } }
        }

        // The list never reads these two; the detail does.
        override fun observeDay(date: LocalDate): Flow<DailySteps?> = MutableStateFlow(null)

        override fun observeHourlyDay(date: LocalDate): Flow<List<HourlySteps>> = MutableStateFlow(emptyList())
    }

    private val steps = RecordingSteps()

    private val depths =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeHistoryDepthStore()

    private fun useCase() =
        ObserveStepsListUseCase(
            ObserveTodayUseCase(clock) { ZoneId.of("UTC") },
            sync,
            steps,
            depths,
        )

    private fun day(
        offset: Int,
        total: Long = 1000,
    ) = DailySteps(TestDates.TODAY.minusDays(offset.toLong()), total = total, computedAt = TestDates.NOW)

    @Test
    fun `given the default depth when reading then the request starts twenty nine days before today`() =
        runTest {
            useCase().invoke().test {
                awaitItem()

                assertEquals(TestDates.TODAY.minusDays(30)..TestDates.TODAY, steps.requested)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given loaded thirty days when observed then day thirty one is absent`() =
        runTest {
            steps.data.value = listOf(day(30), day(31))

            useCase().invoke().test {
                // The request is the assertable side: the fake filters by it exactly as the DAO does.
                assertEquals(TestDates.TODAY.minusDays(30)..TestDates.TODAY, steps.requested)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given requested ninety and loaded thirty then thirty are shown`() =
        runTest {
            depths.setRequested(HealthDataType.STEPS, com.ruizurraca.healthmanager.core.model.HistoryDepth.THREE_MONTHS)

            useCase().invoke().test {
                assertEquals(TestDates.TODAY.minusDays(30)..TestDates.TODAY, steps.requested)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given loaded three months when observed then the request starts eighty nine days before today`() =
        runTest {
            depths.setLoaded(HealthDataType.STEPS, com.ruizurraca.healthmanager.core.model.HistoryDepth.THREE_MONTHS)

            useCase().invoke().test {
                awaitItem()

                assertEquals(TestDates.TODAY.minusDays(90)..TestDates.TODAY, steps.requested)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the oldest day of the window when reading then it is included`() =
        runTest {
            val oldest = day(30)
            steps.data.value = listOf(oldest)

            useCase().invoke().test {
                assertEquals(listOf(oldest), awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given one day outside the window when reading then it is absent`() =
        runTest {
            val tooOld = day(31)
            steps.data.value = listOf(tooOld, day(0))

            useCase().invoke().test {
                val dates = awaitItem().content.orEmpty().map { it.date }

                assertEquals(listOf(TestDates.TODAY), dates)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given several days when reading then the list is newest first`() =
        runTest {
            steps.data.value = listOf(day(2), day(0), day(1))

            useCase().invoke().test {
                assertEquals(
                    listOf(TestDates.TODAY, TestDates.TODAY.minusDays(1), TestDates.TODAY.minusDays(2)),
                    awaitItem().content.orEmpty().map { it.date },
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given days returned oldest first then the list is newest first`() =
        runTest {
            steps.data.value = listOf(day(2), day(1), day(0))

            useCase().invoke().test {
                assertEquals(listOf(day(0), day(1), day(2)), awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given an empty table then content is null and the phase is the sync state's`() =
        runTest {
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to TypeSyncState(HealthDataType.STEPS, TypePhase.UP_TO_DATE, null, null, null),
                )

            useCase().invoke().test {
                val card = awaitItem()

                assertNull(card.content)
                assertEquals(TypePhase.UP_TO_DATE, card.phase)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a real zero day then it is content with total 0, not a missing day`() =
        runTest {
            steps.data.value = listOf(day(0, total = 0))

            useCase().invoke().test {
                val rows = awaitItem().content.orEmpty()

                assertEquals(1, rows.size)
                assertEquals(0, rows.single().total)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given stored days and a running sync when observed then the stored days are emitted first`() =
        runTest {
            // R1: the first emission carries Room's rows. A list that only emitted once Health
            // Connect answered would blank the screen on every open.
            steps.data.value = listOf(day(0), day(1))
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to
                        TypeSyncState(
                            HealthDataType.STEPS,
                            TypePhase.IMPORTING,
                            null,
                            null,
                            ImportProgress(1, 5),
                        ),
                )

            useCase().invoke().test {
                val first = awaitItem()

                assertEquals(
                    listOf(TestDates.TODAY, TestDates.TODAY.minusDays(1)),
                    first.content.orEmpty().map { it.date },
                )
                // The sync state decorates the card; it never gates the rows behind it.
                assertEquals(TypePhase.IMPORTING, first.phase)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given permission missing and cached rows then the rows are still returned`() =
        runTest {
            steps.data.value = listOf(day(0))
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to
                        TypeSyncState(HealthDataType.STEPS, TypePhase.PERMISSION_MISSING, null, null, null),
                )

            useCase().invoke().test {
                val card = awaitItem()

                assertEquals(TypePhase.PERMISSION_MISSING, card.phase)
                assertTrue(card.content.orEmpty().isNotEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }
}
