package com.ruizurraca.healthmanager.core.ui

/**
 * The chart's spoken description as a port: `:core:ui` has no resource table of its own for a
 * sentence with three placeholders, so `:app` binds it to `R.string` (P16-21).
 */
interface HeartRateChartCardLabels {
    fun description(
        min: Int,
        average: Int,
        max: Int,
    ): String
}
