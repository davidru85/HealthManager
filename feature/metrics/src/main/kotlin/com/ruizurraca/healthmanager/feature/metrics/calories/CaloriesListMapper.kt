package com.ruizurraca.healthmanager.feature.metrics.calories

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.model.HourlyCalories
import java.time.format.DateTimeFormatter

/** One hour row: `[Q3]=A` makes the total the main figure and the active one secondary. */
data class CaloriesHourRow(
    val key: String,
    val titleKey: Int,
    val main: String,
    val secondary: String?,
    val caption: String,
)

/**
 * The calories list's mapping. The main figure is the total (`[Q3]=A`); when the hour has no total
 * but does have an active value, the main prints `--` and the active one goes to the secondary
 * line, so a value is never silently promoted. The last hour's caption ends at `24:00`.
 */
class CaloriesListMapper(
    private val formatters: Formatters,
    private val dates: DateFormatters,
    private val labels: CaloriesLabels,
) {
    fun rows(hours: List<HourlyCalories>): List<CaloriesHourRow> =
        hours.map { hour ->
            val total = hour.totalKcal
            val active = hour.activeKcal
            CaloriesHourRow(
                key = hour.bucketStartEpochMs.toString(),
                titleKey = labels.totalHour(),
                main = total?.let { "${formatters.formatKcal(it)} kcal" } ?: DASH,
                secondary =
                    when {
                        total != null && active != null -> labels.activeHour() to active
                        total == null && active != null -> labels.activeHour() to active
                        else -> null
                    }?.let { (key, value) -> "${labelText(key)} ${formatters.formatKcal(value)} kcal" },
                caption = "${hour.date.format(DATE)} ${dates.hourRange(hour.hour, hour.hour + 1)}",
            )
        }

    private fun labelText(key: Int): String = labels.text(key)

    private companion object {
        const val DASH = "--"
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    }
}

/** The row captions and the one text lookup a resource id needs. */
interface CaloriesLabels {
    fun totalHour(): Int

    fun activeHour(): Int

    fun text(key: Int): String
}
