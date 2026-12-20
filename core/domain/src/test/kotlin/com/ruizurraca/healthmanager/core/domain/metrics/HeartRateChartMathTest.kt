package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** The half-up mean and the gap rule, both at their boundary. */
class HeartRateChartMathTest {
    private val base = Instant.parse("2026-12-15T09:00:00Z")

    @Test
    fun `given one point when averaging then it is itself`() {
        assertEquals(72, HeartRateChartMath.average(listOf(72)))
    }

    @Test
    fun `given 60 and 61 when averaging then the mean is half-up 61`() {
        assertEquals(61, HeartRateChartMath.average(listOf(60, 61)))
    }

    @Test
    fun `given an empty list when averaging then zero`() {
        assertEquals(0, HeartRateChartMath.average(emptyList()))
    }

    @Test
    fun `given two points 10 min apart then the line connects them`() {
        val points =
            listOf(
                HeartRatePoint(base, 60.0),
                HeartRatePoint(base.plusSeconds(600), 80.0),
            )

        assertEquals(2, HeartRateChartMath.chartPoints(points).size)
        assertEquals(listOf(null, null), HeartRateChartMath.chartPoints(points).map { it?.let { null } })
    }

    @Test
    fun `given 10 min 1 s apart then the chart has a gap`() {
        val points =
            listOf(
                HeartRatePoint(base, 60.0),
                HeartRatePoint(base.plusSeconds(601), 80.0),
            )

        val withGap = HeartRateChartMath.chartPoints(points)
        assertEquals(3, withGap.size)
        assertEquals(null, withGap[1])
    }

    @Test
    fun `given the gap constant then it is the ten minutes the item names`() {
        assertEquals(
            Duration.ofMinutes(10),
            com.ruizurraca.healthmanager.core.domain.DomainConstants.HEART_RATE_CHART_GAP,
        )
    }
}
