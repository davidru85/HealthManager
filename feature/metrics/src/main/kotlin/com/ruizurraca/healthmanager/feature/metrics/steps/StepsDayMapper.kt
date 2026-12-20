package com.ruizurraca.healthmanager.feature.metrics.steps

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.metrics.StepsChartMath
import com.ruizurraca.healthmanager.core.domain.usecase.StepsDayDetail
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.feature.metrics.ui.BarValue
import com.ruizurraca.healthmanager.feature.metrics.ui.LinePoint
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import java.time.LocalDate

/** The chart as the composable needs it: bars, the cumulative line and every string already formatted. */
data class StepsDayChart(
    val bars: List<BarValue?>,
    val cumulative: List<LinePoint>,
    val barsMax: Double,
    val cumulativeMax: Double,
    val totalLabel: String,
    val peakHour: String?,
    val peakValue: String?,
)

/** Everything the day detail draws. [hasHours] is false when the chart must be hidden entirely. */
data class StepsDayContent(
    val date: LocalDate,
    val longDate: String,
    val total: String?,
    val chart: StepsDayChart?,
)

/**
 * Pure mapping of the day detail. The chart is omitted when the day has no hourly rows: drawing 24
 * zero bars would claim the user walked nothing, when the truth is that nothing was recorded.
 */
class StepsDayMapper(
    private val formatters: Formatters,
    private val today: LocalDate,
    private val hourOfNow: Int,
) {
    fun map(detail: StepsDayDetail): MetricsUiState<StepsDayContent> {
        val day = detail.day
        val hours = detail.hours
        if (day == null && hours.isEmpty()) return MetricsUiState.NoData
        val date = day?.date ?: hours.first().date
        val content =
            StepsDayContent(
                date = date,
                longDate = formatters.dates.longDate(date),
                total = day?.let { formatters.formatSteps(it.total) },
                chart = chartOf(date, hours, dayTotal = day?.total ?: 0L),
            )
        return MetricsUiState.Content(content)
    }

    private fun chartOf(
        date: LocalDate,
        hours: List<HourlySteps>,
        dayTotal: Long,
    ): StepsDayChart? {
        if (hours.isEmpty()) return null
        val lastHour = StepsChartMath.lastHourFor(date, today, hourOfNow)
        val byHour = hours.filter { it.hour <= lastHour }.associateBy { it.hour }
        val bars =
            (0..lastHour).map { hour ->
                byHour[hour]?.let { BarValue(it.total.toDouble()) }
            }
        val cumulative = StepsChartMath.cumulative(hours, lastHour)
        val cumulativeScale = StepsChartMath.cumulativeScaleMax(dayTotal, cumulative)
        val barsMax = hours.filter { it.hour <= lastHour }.maxOfOrNull { it.total }?.toDouble() ?: 0.0
        val totalLabel = formatters.formatSteps(dayTotal)
        val peak = StepsChartMath.peak(hours)
        return StepsDayChart(
            bars = bars,
            cumulative =
                cumulative.mapIndexed { index, value ->
                    LinePoint(
                        x = if (lastHour == 0) 0f else index.toFloat() / lastHour.toFloat(),
                        y = if (cumulativeScale == 0L) 0.0 else value.toDouble() / cumulativeScale.toDouble(),
                    )
                },
            barsMax = barsMax,
            cumulativeMax = cumulativeScale.toDouble(),
            totalLabel = totalLabel,
            peakHour = peak?.let { formatters.dates.hourRange(it.hour, it.hour + 1) },
            peakValue = peak?.let { formatters.formatSteps(it.total) },
        )
    }
}
