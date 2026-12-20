package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.WeightEntry
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** `[Q6]=A`: the axis spans the first to the last entry, and the change is latest minus oldest. */
class WeightChartMathTest {
    private fun entry(
        date: LocalDate,
        kg: Double,
        id: String = date.toString(),
    ) = WeightEntry(
        id = id,
        time = date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant(),
        offsetSeconds = 0,
        kg = kg,
        originPackage = "com.test",
        localDate = date,
    )

    private val march = LocalDate.of(2026, 3, 15)
    private val december = LocalDate.of(2026, 12, 15)

    @Test
    fun `given 72_4 and 73_2 when computing the axis then 71_0 the midpoint and 75_0 are the labels`() {
        val axis =
            WeightChartMath.axis(
                listOf(
                    entry(december, 72.4),
                    entry(march, 73.2),
                ),
            )!!

        // floor(72.4 - 1) = 71; ceil(73.2 + 1) = 75; the midpoint of 71 and 75 is 73.0.
        assertEquals(71.0, axis.minLabel)
        assertEquals(75.0, axis.maxLabel)
        assertEquals(73.0, axis.midLabel)
    }

    @Test
    fun `given an exact integer when computing the axis then floor and ceil still pad by one`() {
        val axis = WeightChartMath.axis(listOf(entry(march, 72.0), entry(december, 73.0)))!!

        assertEquals(71.0, axis.minLabel)
        assertEquals(74.0, axis.maxLabel)
    }

    @Test
    fun `given a first entry in March and a last in December then both short months label the ends`() {
        val axis = WeightChartMath.axis(listOf(entry(march, 72.4), entry(december, 73.2)))!!

        assertEquals(march, axis.xStart)
        assertEquals(december, axis.xEnd)
    }

    @Test
    fun `given one entry then the axis is a point and the change is zero`() {
        val entries = listOf(entry(march, 72.4))

        assertEquals(march, WeightChartMath.axis(entries)!!.xStart)
        assertEquals(0.0, WeightChartMath.change(entries))
    }

    @Test
    fun `given a loss then the change is negative`() {
        val change = WeightChartMath.change(listOf(entry(march, 80.0), entry(december, 75.0)))

        assertEquals(-5.0, change)
    }

    @Test
    fun `given a gain then the change is positive`() {
        assertEquals(2.0, WeightChartMath.change(listOf(entry(march, 70.0), entry(december, 72.0))))
    }

    @Test
    fun `given no entry then the axis is null`() {
        assertNull(WeightChartMath.axis(emptyList()))
    }

    @Test
    fun `given entries out of order then the axis still starts at the older date`() {
        val axis = WeightChartMath.axis(listOf(entry(december, 70.0), entry(march, 72.0)))!!

        assertEquals(march, axis.xStart)
        assertEquals(december, axis.xEnd)
    }
}
