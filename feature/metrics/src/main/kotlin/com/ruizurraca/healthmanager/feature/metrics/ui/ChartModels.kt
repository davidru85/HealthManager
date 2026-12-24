package com.ruizurraca.healthmanager.feature.metrics.ui

/** One bar. A `null` where a slot may be empty is "no data for this slot" and is not drawn at all. */
data class BarValue(
    val value: Double,
    val highlighted: Boolean = false,
)

/**
 * One point of a line. `x` is `0f..1f` across the plot, so a mapper normalises its own window and the
 * chart never needs to know it; a null entry in the list breaks the stroke.
 */
data class LinePoint(
    val x: Float,
    val y: Double,
)
