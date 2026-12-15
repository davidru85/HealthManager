package com.ruizurraca.healthmanager.core.domain.format

/**
 * Raw unit conversions, unrounded. Rounding belongs to the formatter, so a caller that needs the
 * exact value (a test, a future chart axis) is not fighting a premature `round`.
 */
object Conversions {
    private const val KG_TO_LB = 2.2046226218487757
    private const val METERS_TO_MILES = 0.000621371192237334

    fun kgToLb(kg: Double): Double = kg * KG_TO_LB

    fun metersToMiles(meters: Double): Double = meters * METERS_TO_MILES
}
