package com.ruizurraca.healthmanager.feature.metrics.steps

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.model.DailySteps
import java.time.LocalDate

/** The row's day label: today and yesterday get their own copy, everything else its date. */
sealed interface StepDayLabel {
    data object Today : StepDayLabel

    data object Yesterday : StepDayLabel

    data class Weekday(
        val text: String,
    ) : StepDayLabel
}

/**
 * One list row. [value] is already formatted; the unit is printed once by the screen (`[Q13]=A`),
 * never repeated on every row.
 */
data class StepsListRow(
    val date: LocalDate,
    val label: StepDayLabel,
    val value: String,
    val numericDate: String,
)

/**
 * Pure mapping from the domain list to what the screen draws: the label rule and the formatting.
 *
 * The label rule lives here rather than in the composable so "today is not the weekday" is testable
 * without a device, and so the screen cannot drift into two different date styles.
 */
class StepsListMapper(
    private val formatters: Formatters,
    private val today: LocalDate,
) {
    fun rows(days: List<DailySteps>): List<StepsListRow> =
        days.map { day ->
            StepsListRow(
                date = day.date,
                label = label(day.date),
                value = formatters.formatSteps(day.total),
                numericDate = formatters.dates.shortDate(day.date),
            )
        }

    fun label(date: LocalDate): StepDayLabel =
        when (date) {
            today -> StepDayLabel.Today
            today.minusDays(1) -> StepDayLabel.Yesterday
            else -> StepDayLabel.Weekday(formatters.dates.listDayLabel(date))
        }
}
