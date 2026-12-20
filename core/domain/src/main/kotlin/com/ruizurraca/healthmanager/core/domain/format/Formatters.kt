package com.ruizurraca.healthmanager.core.domain.format

import com.ruizurraca.healthmanager.core.model.UnitSystem
import java.text.NumberFormat
import java.time.Duration
import java.time.ZoneId
import java.util.Locale

/**
 * Every user-visible number goes through here, so rounding and grouping are decided once; dates live in
 * [DateFormatters], reached through [dates].
 *
 * Nothing reads a default locale or zone: the locale comes in. That is what makes these functions
 * testable for `es-ES` and `en-US` in the same run.
 *
 * [deviceZone] is required rather than defaulted: a default would let any caller silently fall back to
 * the system zone, which is exactly what the injected-clock rule forbids.
 */
class Formatters(
    private val localeProvider: LocaleProvider,
    deviceZone: () -> ZoneId,
) {
    /** Dates and times, sharing this object's locale and zone. */
    val dates: DateFormatters = DateFormatters(localeProvider, deviceZone)

    /** Seconds are dropped: a steps count is whole, and `1,234` is easier to scan than `1,234.0`. */
    fun formatSteps(value: Long): String = number().format(value)

    /** Rounded to a whole kcal: a burned-calories figure with a decimal is noise, not precision. */
    fun formatKcal(value: Double): String = number().format(Math.round(value))

    fun formatBpm(value: Int): String = number().format(value)

    /** One decimal in both systems; the unit differs, the precision does not. */
    fun formatWeight(
        kg: Double,
        unitSystem: UnitSystem,
    ): String = "${formatWeightValue(kg, unitSystem)} ${weightUnit(unitSystem)}"

    fun formatWeightValue(
        kg: Double,
        unitSystem: UnitSystem,
    ): String =
        when (unitSystem) {
            UnitSystem.METRIC -> oneDecimal(kg)
            UnitSystem.IMPERIAL -> oneDecimal(Conversions.kgToLb(kg))
        }

    fun weightUnit(unitSystem: UnitSystem): String =
        when (unitSystem) {
            UnitSystem.METRIC -> "kg"
            UnitSystem.IMPERIAL -> "lb"
        }

    fun formatDistance(
        meters: Double,
        unitSystem: UnitSystem,
    ): String =
        when (unitSystem) {
            UnitSystem.METRIC -> "$ONE_DECIMAL km".format(localeProvider.locale(), meters / METERS_PER_KM)
            UnitSystem.IMPERIAL -> "$ONE_DECIMAL mi".format(localeProvider.locale(), Conversions.metersToMiles(meters))
        }

    /**
     * `7 h 12 min`, `45 min`, `0 min`, and `1 h 0 min` — the last one on purpose: a whole hour that
     * dropped its minutes would read as if it were missing.
     */
    fun formatDuration(duration: Duration): String {
        val totalMinutes = duration.toMinutes()
        val hours = totalMinutes / MINUTES_PER_HOUR
        val minutes = totalMinutes % MINUTES_PER_HOUR
        return if (hours > 0) "$hours h $minutes min" else "$minutes min"
    }

    /** `8.6h`, one decimal and no space: the unit is part of the figure on the sleep chart. */
    fun formatHourlyDuration(duration: Duration): String {
        val hours = duration.toMinutes() / MINUTES_PER_HOUR.toDouble()
        return "${oneDecimal(hours)}h"
    }

    /**
     * `38 %`: the integer, a space, the sign, in that order for every locale.
     *
     * The space is written here rather than taken from the percent formatter because that one drops it
     * in `en-US` and uses a non-breaking space in `es-ES`, which would make the same column of a card
     * misalign between languages.
     */
    fun formatPercent(percent: Int): String = "${number().format(percent)} %"

    /**
     * `+0.3 kg`, `−0.3 kg`, `0.0 kg`. A negative sign is U+2212, not a hyphen: in a value column a
     * hyphen reads as a separator. Zero keeps its sign slot filled with a plain value, so the column
     * does not jump.
     */
    fun formatSignedWeight(
        kg: Double,
        unitSystem: UnitSystem,
    ): String {
        val value = if (unitSystem == UnitSystem.IMPERIAL) Conversions.kgToLb(kg) else kg
        val magnitude = oneDecimal(kotlin.math.abs(value))
        val sign =
            when {
                value > ZERO_THRESHOLD -> "+"
                value < -ZERO_THRESHOLD -> "\u2212"
                else -> ""
            }
        return "$sign$magnitude ${weightUnit(unitSystem)}"
    }

    private fun oneDecimal(value: Double): String = ONE_DECIMAL.format(localeProvider.locale(), value)

    private fun number(): NumberFormat = NumberFormat.getNumberInstance(localeProvider.locale())
}

/** The production adapter. This is the only place a real locale is read. */
class DefaultLocaleProvider : LocaleProvider {
    override fun locale(): Locale = Locale.getDefault()

    override fun region(): String? = Locale.getDefault().country
}

private const val MINUTES_PER_HOUR = 60L
private const val METERS_PER_KM = 1000.0
private const val ONE_DECIMAL = "%.1f"
private const val ZERO_THRESHOLD = 0.05
