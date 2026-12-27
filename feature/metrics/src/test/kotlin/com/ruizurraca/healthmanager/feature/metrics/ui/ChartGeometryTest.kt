package com.ruizurraca.healthmanager.feature.metrics.ui

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * DESIGN §12 as arithmetic. A chart on a `Canvas` cannot be asserted by capturing pixels — a Robolectric
 * capture comes back transparent — so the geometry is pure and the numbers are the evidence.
 */
class ChartGeometryTest {
    private val height = 100f
    private val width = 240f

    @Test
    fun `given a value at the maximum then it sits at the top of the plot`() {
        assertEquals(0f, ChartGeometry.y(value = 10.0, min = 0.0, max = 10.0, height = height))
    }

    @Test
    fun `given a value at the minimum then it sits on the baseline`() {
        assertEquals(height, ChartGeometry.y(value = 0.0, min = 0.0, max = 10.0, height = height))
    }

    @Test
    fun `given a value between the ends then it is placed proportionally`() {
        assertEquals(50f, ChartGeometry.y(value = 5.0, min = 0.0, max = 10.0, height = height))
    }

    @Test
    fun `given a value beyond either end then it is clamped`() {
        assertEquals(0f, ChartGeometry.y(value = 40.0, min = 0.0, max = 10.0, height = height))
        assertEquals(height, ChartGeometry.y(value = -40.0, min = 0.0, max = 10.0, height = height))
    }

    @Test
    fun `given an inverted or empty range then the value bottoms out instead of dividing by zero`() {
        assertEquals(height, ChartGeometry.y(value = 5.0, min = 10.0, max = 10.0, height = height))
        assertEquals(height, ChartGeometry.y(value = 5.0, min = 10.0, max = 0.0, height = height))
    }

    @Test
    fun `given a slot then its centre is the middle of the slot`() {
        assertEquals(5f, ChartGeometry.slotCentre(slot = 0, slots = 24, width = width))
        assertEquals(115f, ChartGeometry.slotCentre(slot = 11, slots = 24, width = width))
        assertEquals(235f, ChartGeometry.slotCentre(slot = 23, slots = 24, width = width))
    }

    @Test
    fun `given no slots then the centre falls on the origin`() {
        assertEquals(0f, ChartGeometry.slotCentre(slot = 0, slots = 0, width = width))
    }

    @Test
    fun `given one bar per hour then each bar occupies its own hour slot`() {
        val hours = listOf(0, 6, 12, 23)

        val bars = ChartGeometry.hourBars(hours, width = width, widthFraction = 0.56f)

        assertEquals(4, bars.size)
        // Each bar is 56 % of a 10 px slot and centred in it: hour 0 spans 2.2..7.8.
        assertEquals(2.2f, bars[0].start, 0.01f)
        assertEquals(7.8f, bars[0].endInclusive, 0.01f)
        // Hour 23 is the last slot: centre 235, so 232.2..237.8.
        assertEquals(232.2f, bars[3].start, 0.01f)
        assertEquals(237.8f, bars[3].endInclusive, 0.01f)
    }

    @Test
    fun `given a repeated hour then its slot is split into equal halves in order`() {
        // A DST day has 25 buckets: two of them share local hour 2.
        val hours = listOf(1, 2, 2, 3)

        val bars = ChartGeometry.hourBars(hours, width = width, widthFraction = 0.56f)

        // Hour 2 owns the third slot (20..30 at 10 px per slot) and is split in halves of 5 px: the first
        // occurrence is centred at 22.5, the second at 27.5, each with a 2.8 px bar.
        assertEquals(21.1f, bars[1].start, 0.01f)
        assertEquals(23.9f, bars[1].endInclusive, 0.01f)
        assertEquals(26.1f, bars[2].start, 0.01f)
        assertEquals(28.9f, bars[2].endInclusive, 0.01f)
        assertTrue(bars[2].start >= bars[1].endInclusive, "the second occurrence follows the first")
    }

    @Test
    fun `given an hour outside the day then no bar is produced for it`() {
        val bars = ChartGeometry.hourBars(listOf(-1, 24, 5), width = width, widthFraction = 0.56f)

        assertEquals(1, bars.size)
    }

    @Test
    fun `given no record then the bar has no extent at all`() {
        assertEquals(null, ChartGeometry.bar(value = null, max = 10.0, height = 100f))
    }

    @Test
    fun `given a real zero then the bar keeps a one pixel stub`() {
        val stub = ChartGeometry.bar(value = 0.0, max = 10.0, height = 100f)!!

        assertEquals(99f, stub.start, 0.01f)
        assertEquals(100f, stub.endInclusive, 0.01f)
    }

    @Test
    fun `given a full bar then it runs from the top to the baseline`() {
        val full = ChartGeometry.bar(value = 10.0, max = 10.0, height = 100f)!!

        assertEquals(0f, full.start, 0.01f)
        assertEquals(100f, full.endInclusive, 0.01f)
    }

    @Test
    fun `given value labels inside their slots then they are kept`() {
        assertTrue(ChartGeometry.valueLabelsFit(labelWidths = listOf(10f, 12f), slotWidth = 20f))
    }

    @Test
    fun `given one label wider than its slot then every label is dropped`() {
        // DESIGN §12: the labels are *all* hidden if any is too wide, so the row stays even.
        assertFalse(ChartGeometry.valueLabelsFit(labelWidths = listOf(10f, 25f), slotWidth = 20f))
    }

    @Test
    fun `given no labels then there is nothing to hide`() {
        assertTrue(ChartGeometry.valueLabelsFit(labelWidths = emptyList(), slotWidth = 20f))
    }

    @Test
    fun `given the min mid max labels then min sits on the baseline and max at the top`() {
        assertEquals(height, ChartGeometry.gridlineY(index = 0, height = height))
        assertEquals(50f, ChartGeometry.gridlineY(index = 1, height = height))
        assertEquals(0f, ChartGeometry.gridlineY(index = 2, height = height))
    }

    @Test
    fun `given the tallest labeled bar then it starts below the value label band`() {
        val extent = ChartGeometry.labeledBar(value = 8.0, max = 8.0, height = height, band = 20f)

        assertEquals(20f, extent?.start)
        assertEquals(20f + height, extent?.endInclusive)
    }

}
