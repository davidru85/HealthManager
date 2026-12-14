package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveStepsCardUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val steps = FakeStepsRepository()
    private val sync = FakeSyncRepository()
    private val useCase = ObserveStepsCardUseCase(ObserveTodayUseCase(clock) { ZoneId.of("UTC") }, sync, steps)

    private fun state(
        phase: TypePhase,
        progress: ImportProgress?,
    ) = TypeSyncState(HealthDataType.STEPS, phase, null, null, progress)

    private val day13 = DailySteps(TestDates.day(13), total = 1200, computedAt = TestDates.NOW)
    private val day15 = DailySteps(TestDates.day(15), total = 0, computedAt = TestDates.NOW)

    @Test
    fun `given cached steps when observing then card has today and recent days`() =
        runTest {
            steps.data.value = listOf(day13, day15)

            useCase().test {
                val card = awaitItem()

                assertEquals(day15, card.content?.today)
                assertEquals(listOf(day13, day15), card.content?.recent)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given no rows then content is null and phase comes from the sync state`() =
        runTest {
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to state(TypePhase.NEVER_SYNCED, null),
                )

            useCase().test {
                val card = awaitItem()

                assertNull(card.content)
                assertEquals(TypePhase.NEVER_SYNCED, card.phase)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given steps permission missing and cached rows then content is still present`() =
        runTest {
            steps.data.value = listOf(day15)
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to state(TypePhase.PERMISSION_MISSING, null),
                )

            useCase().test {
                val card = awaitItem()

                assertEquals(day15, card.content?.today)
                assertEquals(TypePhase.PERMISSION_MISSING, card.phase)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given repository emits new data then a new card is emitted`() =
        runTest {
            useCase().test {
                awaitItem()
                steps.data.value = listOf(day15)
                assertEquals(day15, awaitItem().content?.today)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given import progress in the sync state then the card carries it`() =
        runTest {
            val progress = ImportProgress(2, 5)
            sync.typeStates.value = mapOf(HealthDataType.STEPS to state(TypePhase.IMPORTING, progress))

            useCase().test {
                assertEquals(progress, awaitItem().importProgress)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a day with zero steps then it is present and a missing day is absent`() =
        runTest {
            steps.data.value = listOf(day15)

            useCase().test {
                val recent = awaitItem().content?.recent.orEmpty()

                assertEquals(0, recent.single().total)
                assertEquals(listOf(TestDates.day(15)), recent.map { it.date })
                cancelAndIgnoreRemainingEvents()
            }
        }
}
