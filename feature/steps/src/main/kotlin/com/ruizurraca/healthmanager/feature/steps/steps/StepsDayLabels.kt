package com.ruizurraca.healthmanager.feature.steps.steps

/**
 * The repeated-hour marker as a port: `:feature:steps` owns the string, and the mapper stays a pure
 * function, so `:app` binds this to `R.string` (P16-21).
 */
interface StepsDayLabels {
    fun repeatedHour(range: String): String
}
