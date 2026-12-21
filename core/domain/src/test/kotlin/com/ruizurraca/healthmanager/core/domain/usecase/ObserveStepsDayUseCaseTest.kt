package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

/** The detail reads one date only, and a date with no row is a value, not an error. */
class ObserveStepsDayUseCaseTest {
    private val day: LocalDate = TestDates.day(14)

    private class Repository : StepsRepository {
        val daily = MutableStateFlow<DailySteps?>(null)
        val hours = MutableStateFlow<List<HourlySteps>>(emptyList())
        var requestedDay: LocalDate? = null
        var requestedDate: LocalDate? = null

        override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailySteps>> = MutableStateFlow(emptyList())

        override fun observeDay(date: LocalDate): Flow<DailySteps?> {
            requestedDate = date
            return daily
        }

        override fun observeHourlyDay(date: LocalDate): Flow<List<HourlySteps>> {
            requestedDay = date
            return hours
        }
    }

    private val repository = Repository()
    private val useCase = ObserveStepsDayUseCase(repository)

    @Test
    fun `given a stored row when reading then the day and its hours are returned`() =
        runTest {
            val row = DailySteps(day, total = 4321, computedAt = TestDates.NOW)
            repository.daily.value = row
            repository.hours.value = listOf(stepsAt(9, 1200), stepsAt(10, 800))

            useCase(day).test {
                val detail = awaitItem()

                assertThat(detail.day).isEqualTo(row)
                assertThat(detail.hours.map { it.hour }).isEqualTo(listOf(9, 10))
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a date with no row then the day is null and the hours are empty`() =
        runTest {
            useCase(day).test {
                val detail = awaitItem()

                assertThat(detail.day).isNull()
                assertThat(detail.hours).isEmpty()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the requested date when reading then both queries use it`() =
        runTest {
            useCase(day).test {
                awaitItem()

                assertThat(repository.requestedDate).isEqualTo(day)
                assertThat(repository.requestedDay).isEqualTo(day)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given hours that arrive later then a new detail is emitted`() =
        runTest {
            useCase(day).test {
                awaitItem()
                repository.hours.value = listOf(stepsAt(12, 500))

                assertThat(awaitItem().hours.single().hour).isEqualTo(12)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a day with a total and no hours then the detail still carries the day`() =
        runTest {
            repository.daily.value = DailySteps(day, total = 10, computedAt = TestDates.NOW)

            useCase(day).test {
                val detail = awaitItem()

                assertThat(detail.day?.total).isEqualTo(10)
                assertThat(detail.hours).isEmpty()
                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun stepsAt(
        hour: Int,
        total: Long,
    ) = HourlySteps(
        bucketStartEpochMs = day.atTime(hour, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli(),
        date = day,
        hour = hour,
        utcOffsetSeconds = 0,
        total = total,
    )
}
