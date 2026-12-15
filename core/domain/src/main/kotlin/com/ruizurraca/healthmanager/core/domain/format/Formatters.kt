package com.ruizurraca.healthmanager.core.domain.format

import com.ruizurraca.healthmanager.core.model.UnitSystem
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Every user-visible number and date goes through here, so rounding and grouping are decided once.
 *
 * Nothing reads a default locale or zone: the locale comes in, the date comes in. That is what makes
 * these functions testable for `es-ES` and `en-US` in the same run.
 */
class Formatters(
    private val localeProvider: LocaleProvider,
) {
    /** Seconds are dropped: a steps count is whole, and `1,234` is easier to scan than `1,234.0`. */
    fun formatSteps(value: Long): String = number().format(value)

    /** Rounded to a whole kcal: a burned-calories figure with a decimal is noise, not precision. */
    fun formatKcal(value: Double): String = number().format(Math.round(value))

    fun formatBpm(value: Int): String = number().format(value)

    /** One decimal in both systems; the unit differs, the precision does not. */
    fun formatWeight(
        kg: Double,
        unitSystem: UnitSystem,
    ): String =
        when (unitSystem) {
            UnitSystem.METRIC -> "${oneDecimal(kg)} kg"
            UnitSystem.IMPERIAL -> "${oneDecimal(Conversions.kgToLb(kg))} lb"
        }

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

    /** `Mon`, in the injected locale; the pattern is fixed so the label cannot drift by region. */
    fun dayLabel(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEE", localeProvider.locale()))

    /** `4 Dec` — short, unambiguous with the day label beside it, and localized. */
    fun shortDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMM", localeProvider.locale()))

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
