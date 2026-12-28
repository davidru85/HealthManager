package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.HourlyCalories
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

/** The list's data: the 30-day window, date then hour descending, and null when there is no row. */
class ObserveCaloriesListUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val zone = ZoneId.of("UTC")
    private val sync = FakeSyncRepository()
    private val depths =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeHistoryDepthStore()
    private val repository = FakeCaloriesRepository()
    private val useCase = ObserveCaloriesListUseCase(ObserveTodayUseCase(clock) { zone }, sync, repository, depths)

    private fun hour(
        date: String,
        hour: Int,
        total: Double? = 100.0,
    ) = HourlyCalories(
        bucketStartEpochMs =
            java.time.LocalDate
                .parse(date)
                .atTime(hour, 0)
                .toInstant(java.time.ZoneOffset.UTC)
                .toEpochMilli(),
        date = java.time.LocalDate.parse(date),
        hour = hour,
        utcOffsetSeconds = 0,
        totalKcal = total,
        activeKcal = null,
    )

    @Test
    fun `given several hours when listing then date then hour descend`() =
        runTest {
            repository.hourly.value =
                listOf(
                    hour("2026-12-14", 23),
                    hour("2026-12-15", 9),
                    hour("2026-12-15", 17),
                )

            useCase().test {
                assertEquals(
                    listOf("2026-12-15T17" to 17, "2026-12-15T9" to 9, "2026-12-14T23" to 23),
                    awaitItem().content?.map { it.date.toString() + "T" + it.hour to it.hour },
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a repeated local hour then the later instant is first`() =
        runTest {
            val first = hour("2026-12-14", 2).copy(utcOffsetSeconds = 7200)
            val second = first.copy(bucketStartEpochMs = first.bucketStartEpochMs + 3_600_000, utcOffsetSeconds = 3600)
            repository.hourly.value = listOf(first, second)

            useCase().test {
                assertEquals(listOf(second, first), awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given no hourly row then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the calories list then it reads the default depth`() =
        runTest {
            useCase().test {
                assertEquals(TestDates.day(15).minusDays(30), repository.observedHourly?.start)
                assertEquals(TestDates.day(15), repository.observedHourly?.endInclusive)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given loaded three months when observed then the request starts eighty nine days before today`() =
        runTest {
            depths.setLoaded(
                com.ruizurraca.healthmanager.core.model.HealthDataType.CALORIES,
                com.ruizurraca.healthmanager.core.model.HistoryDepth.THREE_MONTHS,
            )
            repository.observedHourly = null

            useCase().test {
                assertEquals(TestDates.day(15).minusDays(90), repository.observedHourly?.start)
                assertEquals(TestDates.day(15), repository.observedHourly?.endInclusive)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
