package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeCaloriesRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveCaloriesCardUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val repository = FakeCaloriesRepository()
    private val sync = FakeSyncRepository()
    private val useCase = ObserveCaloriesCardUseCase(ObserveTodayUseCase(clock) { ZoneId.of("UTC") }, sync, repository)

    @Test
    fun `given no rows then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a day with only active calories then the content is present with a null total`() =
        runTest {
            val day = DailyCalories(TestDates.day(15), totalKcal = null, activeKcal = 480.0, computedAt = TestDates.NOW)
            repository.data.value = listOf(day)

            useCase().test {
                val content = awaitItem().content!!
                assertNull(content.today?.totalKcal)
                assertEquals(480.0, content.today?.activeKcal)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given permission missing and cached data then the content remains`() =
        runTest {
            repository.data.value =
                listOf(
                    DailyCalories(TestDates.day(15), 2000.0, 500.0, TestDates.NOW),
                )
            sync.typeStates.value =
                mapOf(
                    HealthDataType.CALORIES to
                        TypeSyncState(
                            HealthDataType.CALORIES,
                            TypePhase.PERMISSION_MISSING,
                            null,
                            null,
                            null,
                        ),
                )

            useCase().test {
                val card = awaitItem()
                assertEquals(TypePhase.PERMISSION_MISSING, card.phase)
                assertEquals(2000.0, card.content?.today?.totalKcal)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
