package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepNight
import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.model.SleepStageType
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Sleep's card data: only the night that ended today becomes the headline, and naps stay separate.
 */
class ObserveSleepCardUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-16T12:00:00Z"))
    private val repository = FakeSleepRepository()
    private val useCase =
        ObserveSleepCardUseCase(
            ObserveTodayUseCase(clock) { ZoneId.of("UTC") },
            FakeSyncRepository(),
            repository,
        )

    private fun night(date: java.time.LocalDate = TestDates.day(16)) =
        SleepNight(
            wakeDate = date,
            start = Instant.parse("2026-12-15T23:00:00Z"),
            end = Instant.parse("2026-12-16T07:00:00Z"),
            inBed = Duration.ofHours(8),
            asleep = Duration.ofHours(7),
            awake = Duration.ofHours(1),
            stageTotals = mapOf(SleepStageType.DEEP to Duration.ofMinutes(90)),
            hasStages = true,
            sessionIds = listOf("s1"),
        )

    private fun nap(id: String) =
        SleepSession(
            id = id,
            title = null,
            start = Instant.parse("2026-12-16T14:00:00Z"),
            startOffsetSeconds = 0,
            end = Instant.parse("2026-12-16T14:30:00Z"),
            endOffsetSeconds = 0,
            originPackage = "com.test",
            wakeDate = TestDates.day(16),
            stages = emptyList(),
        )

    @Test
    fun `given a night that ends today then it is the headline`() =
        runTest {
            repository.data.value = listOf(SleepDay(TestDates.day(16), night(), emptyList()))

            useCase().test {
                assertEquals(Duration.ofHours(7), awaitItem().content?.lastNight?.asleep)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given only an earlier night then there is no headline for today`() =
        runTest {
            repository.data.value = listOf(SleepDay(TestDates.day(15), night(TestDates.day(15)), emptyList()))

            useCase().test {
                // Showing yesterday's night as tonight's is the lie this pins against.
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given naps today then they are separate from the night`() =
        runTest {
            repository.data.value = listOf(SleepDay(TestDates.day(16), night(), listOf(nap("n1"))))

            useCase().test {
                val content = awaitItem().content
                assertEquals(Duration.ofHours(7), content?.lastNight?.asleep)
                assertEquals(1, content?.napsToday?.size)
                assertEquals(Duration.ofMinutes(30), content?.napsToday?.first()?.duration)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a day with neither a night nor naps then content is null`() =
        runTest {
            repository.data.value = listOf(SleepDay(TestDates.day(16), null, emptyList()))

            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given no day rows then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
