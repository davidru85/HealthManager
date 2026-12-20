package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.HourlySteps
import java.time.LocalDate

/**
 * Every figure the steps day detail draws, extracted so the composable contains no arithmetic.
 *
 * Two properties matter and are easy to get wrong: the peak ties go to the *earliest* hour (so two
 * equal hours cannot flip between runs), and the cumulative line keeps its own scale, because a day
 * whose running sum exceeds the stored daily total (an aggregate that changed after the daily row was
 * written) must still fit inside the plot.
 */
object StepsChartMath {
    /** The largest hour; ties go to the earliest hour. Null when no hour has data. */
    fun peak(hours: List<HourlySteps>): HourlySteps? =
        hours.minWithOrNull(
            compareByDescending<HourlySteps> { it.total }.thenBy { it.hour },
        )

    /**
     * Running sum per hour index 0..23, carrying the previous total forward, up to [lastHour]
     * inclusive. Index `i` is the total reached by the end of hour `i`.
     */
    fun cumulative(
        hours: List<HourlySteps>,
        lastHour: Int,
    ): List<Long> {
        val last = lastHour.coerceIn(0, MAX_HOUR)
        val byHour = hours.associateBy { it.hour }
        var running = 0L
        return (0..last).map { hour ->
            running += byHour[hour]?.total ?: 0L
            running
        }
    }

    /** Full-height value of the cumulative line: max(daily total, final running sum). */
    fun cumulativeScaleMax(
        dailyTotal: Long,
        cumulative: List<Long>,
    ): Long = maxOf(dailyTotal, cumulative.lastOrNull() ?: 0L)

    /** Last hour to draw: the current local hour for today, 23 for any earlier day. */
    fun lastHourFor(
        date: LocalDate,
        today: LocalDate,
        hourOfNow: Int,
    ): Int = if (date == today) hourOfNow.coerceIn(0, MAX_HOUR) else MAX_HOUR

    const val MAX_HOUR = 23
}
