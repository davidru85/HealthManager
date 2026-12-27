package com.ruizurraca.healthmanager.feature.metrics.ui

/**
 * DESIGN §12 as arithmetic. A chart's plot is a `Canvas`, and a Robolectric capture of one comes back
 * transparent, so the placement rules live here as pure functions and the tests assert numbers.
 *
 * The `x` coordinates are plot pixels; the `y` coordinates run **down** from the top of the plot, which
 * is the direction a `Canvas` draws in.
 */
object ChartGeometry {
    /** Gridlines for labels given as `[min, mid, max]`: the minimum sits on the baseline. */
    fun gridlineY(
        index: Int,
        height: Float,
    ): Float =
        when (index) {
            0 -> height
            1 -> height / 2f
            else -> 0f
        }

    /** A labeled bar's vertical extent, moved below the band the value labels are drawn in. */
    fun labeledBar(
        value: Double,
        max: Double,
        height: Float,
        band: Float,
    ): ClosedFloatingPointRange<Float>? =
        bar(value, max = max, height = height)?.let { it.start + band..it.endInclusive + band }

    /**
     * The y of [value] between [min] at the bottom and [max] at the top, clamped to the plot. A range
     * that is empty or inverted has no scale to divide by: every point then sits on the baseline
     * instead of producing `NaN`, which a `Canvas` silently drops.
     */
    fun y(
        value: Double,
        min: Double,
        max: Double,
        height: Float,
    ): Float {
        val span = max - min
        if (span <= 0.0) return height
        val fraction = ((value - min) / span).coerceIn(0.0, 1.0)
        return (height - fraction * height).toFloat()
    }

    /** The centre of slot [slot] when the plot is divided into [slots] equal slots. */
    fun slotCentre(
        slot: Int,
        slots: Int,
        width: Float,
    ): Float {
        if (slots <= 0) return 0f
        val slotWidth = width / slots
        return slot * slotWidth + slotWidth / 2f
    }

    /**
     * The horizontal extent of one bar per entry of [hours], in order.
     *
     * Each bar sits in the slot of its **local hour** (DESIGN §12: "placed by local hour on a 24-slot
     * axis"), and is [widthFraction] of the slot wide and centred in it. A repeated hour — the 25th
     * bucket of a DST day — splits its slot into equal halves, so both bars are drawn and neither is
     * lost. An hour outside `0..23` produces no bar.
     */
    fun hourBars(
        hours: List<Int>,
        width: Float,
        widthFraction: Float,
    ): List<ClosedFloatingPointRange<Float>> {
        val slotWidth = width / HOUR_SLOTS
        val occurrences = hours.filter { it in HOURS }.groupingBy { it }.eachCount()
        val seen = mutableMapOf<Int, Int>()
        return hours.mapNotNull { hour ->
            if (hour !in HOURS) return@mapNotNull null
            val repeats = occurrences.getValue(hour)
            val index = seen.getOrDefault(hour, 0)
            seen[hour] = index + 1
            val sliceWidth = slotWidth / repeats
            val left = hour * slotWidth + index * sliceWidth
            val barWidth = sliceWidth * widthFraction
            val centre = left + sliceWidth / 2f
            (centre - barWidth / 2f)..(centre + barWidth / 2f)
        }
    }

    /**
     * The top and bottom of a bar, in plot pixels, or `null` when the slot holds no record.
     *
     * DESIGN §12: "a missing bar draws nothing, a real zero draws a 1 px stub". A `0.0` therefore keeps
     * a visible mark that says "measured, and it was zero", while `null` says "no record".
     */
    fun bar(
        value: Double?,
        max: Double,
        height: Float,
    ): ClosedFloatingPointRange<Float>? {
        if (value == null) return null
        val top = if (value <= 0.0) height - ZERO_STUB else y(value, min = 0.0, max = max, height = height)
        return top..height
    }

    /**
     * Where an instant falls across a window, as a fraction in `0..1`: the horizontal position of a
     * trend point. One shared function, so the list and the detail cannot place the same entry at two
     * different x values.
     */
    fun windowFraction(
        time: Long,
        first: Long,
        last: Long,
    ): Float {
        val span = last - first
        if (span <= 0L) return 0f
        return ((time - first).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Whether every value label fits above its bar. DESIGN §12 drops **all** of them when any is wider
     * than the slot: a row with four of seven labels reads as four hours, not as seven.
     */
    fun valueLabelsFit(
        labelWidths: List<Float>,
        slotWidth: Float,
    ): Boolean = labelWidths.all { it <= slotWidth }

    private val HOURS = 0..23
    private const val HOUR_SLOTS = 24
    private const val ZERO_STUB = 1f
}
