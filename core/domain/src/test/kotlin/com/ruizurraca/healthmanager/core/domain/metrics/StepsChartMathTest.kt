package com.ruizurraca.healthmanager.core.domain.metrics

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.model.HourlySteps
import org.junit.Test
import java.time.LocalDate

/**
 * The four formulas the steps day detail draws. Each is a boundary case that a composable would get
 * wrong silently: the tie, the carry, the scale that can exceed the total, and today's cutoff.
 */
class StepsChartMathTest {
    private val day = LocalDate.of(2026, 12, 15)

    private fun hour(
        hour: Int,
        total: Long,
        date: LocalDate = day,
    ) = HourlySteps(date, hour, total)

    @Test
    fun `given hours 3 9 and 13 when peaking then 13 is chosen`() {
        val peak = StepsChartMath.peak(listOf(hour(3, 100), hour(9, 500), hour(13, 900)))

        assertThat(peak).isEqualTo(hour(13, 900))
    }

    @Test
    fun `given two equal maxima then the earliest hour wins`() {
        val peak = StepsChartMath.peak(listOf(hour(9, 900), hour(17, 900), hour(2, 10)))

        assertThat(peak).isEqualTo(hour(9, 900))
    }

    @Test
    fun `given no hours then peak is null`() {
        assertThat(StepsChartMath.peak(emptyList())).isNull()
    }

    @Test
    fun `given hours at 0 and 23 when cumulative then the running sum is carried to the day total`() {
        val cumulative = StepsChartMath.cumulative(listOf(hour(0, 10), hour(23, 90)), lastHour = 23)

        assertThat(cumulative).isEqualTo(listOf(10L) + List(22) { 10L } + listOf(100L))
    }

    @Test
    fun `given a cumulative line then it has one entry per drawn hour`() {
        val cumulative = StepsChartMath.cumulative(listOf(hour(0, 10)), lastHour = 9)

        assertThat(cumulative.size).isEqualTo(10)
    }

    @Test
    fun `given a running sum above the daily total then the scale uses the running sum`() {
        val scale = StepsChartMath.cumulativeScaleMax(dailyTotal = 100, cumulative = listOf(50L, 150L))

        assertThat(scale).isEqualTo(150L)
    }

    @Test
    fun `given a daily total above the running sum then the scale uses the daily total`() {
        val scale = StepsChartMath.cumulativeScaleMax(dailyTotal = 200, cumulative = listOf(50L, 150L))

        assertThat(scale).isEqualTo(200L)
    }

    @Test
    fun `given today at 09 42 then the last drawn hour is 9`() {
        assertThat(StepsChartMath.lastHourFor(day, today = day, hourOfNow = 9)).isEqualTo(9)
    }

    @Test
    fun `given an earlier day then every hour up to 23 is drawn`() {
        assertThat(StepsChartMath.lastHourFor(day.minusDays(1), today = day, hourOfNow = 9)).isEqualTo(23)
    }

    @Test
    fun `given midnight today then only hour zero is drawn`() {
        assertThat(StepsChartMath.lastHourFor(day, today = day, hourOfNow = 0)).isEqualTo(0)
    }

    @Test
    fun `given a last hour beyond 23 then it is clamped`() {
        assertThat(StepsChartMath.lastHourFor(day, today = day, hourOfNow = 25)).isEqualTo(23)
    }

    @Test
    fun `given a day whose only hour is past the cutoff then the cumulative stops before it`() {
        val cumulative = StepsChartMath.cumulative(listOf(hour(20, 500)), lastHour = 9)

        assertThat(cumulative.last()).isEqualTo(0L)
    }
}
