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

class ObserveHeartRateCardUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val repository = FakeHeartRateRepository()
    private val useCase =
        ObserveHeartRateCardUseCase(
            ObserveTodayUseCase(clock) { ZoneId.of("UTC") },
            FakeSyncRepository(),
            repository,
        )

    @Test
    fun `given no rows then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given today and earlier rows then today is present and recent lists both`() =
        runTest {
            repository.data.value =
                listOf(
                    HeartRateDaily(TestDates.day(13), 48, 72, 131, 58, 100, TestDates.NOW),
                    HeartRateDaily(TestDates.day(15), 50, 74, 140, 60, 120, TestDates.NOW),
                )

            useCase().test {
                val content = awaitItem().content
                assertEquals(TestDates.day(15), content?.today?.date)
                assertEquals(2, content?.recent?.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given only a resting measurement then the day is still content`() =
        runTest {
            repository.data.value =
                listOf(
                    HeartRateDaily(TestDates.day(15), null, null, null, 55, 0, TestDates.NOW),
                )

            useCase().test {
                val today = awaitItem().content?.today
                assertNull(today?.avgBpm)
                assertEquals(55, today?.restingBpm)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
