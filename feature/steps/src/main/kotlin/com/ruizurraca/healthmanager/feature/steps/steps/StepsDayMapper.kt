package com.ruizurraca.healthmanager.feature.steps.steps

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.metrics.StepsChartMath
import com.ruizurraca.healthmanager.core.domain.usecase.StepsDayDetail
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.core.ui.BarValue
import com.ruizurraca.healthmanager.core.ui.LinePoint
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import java.time.LocalDate

/** The chart as the composable needs it: bars, the cumulative line and every string already formatted. */
data class StepsDayChart(
    val bars: List<BarValue>,
    /** The local hour of each bar, in the same order: the chart places each bar on its own slot. */
    val hours: List<Int>,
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
    private val labels: StepsDayLabels,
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

    /**
     * The chart is **positional over the day's real buckets**, never one slot per wall-clock hour:
     * a DST day has 23 or 25 buckets, and two of the 25 share local hour 2. The bucket's own local
     * label is what the axis prints, and a repeated hour is disambiguated, so no bar is lost and
     * none is doubled.
     */
    private fun chartOf(
        date: LocalDate,
        hours: List<HourlySteps>,
        dayTotal: Long,
    ): StepsDayChart? {
        if (hours.isEmpty()) return null
        val lastHour = StepsChartMath.lastHourFor(date, today, hourOfNow)
        // Ordered by instant; the last-hour cutoff still applies to the local hour it reads.
        val visible = hours.filter { it.hour <= lastHour }.sortedBy { it.bucketStartEpochMs }
        val bars = visible.map { BarValue(it.total.toDouble()) }
        val cumulative = StepsChartMath.cumulativeOf(visible)
        val cumulativeScale = StepsChartMath.cumulativeScaleMax(dayTotal, cumulative)
        val barsMax = visible.maxOfOrNull { it.total }?.toDouble() ?: 0.0
        val totalLabel = formatters.formatSteps(dayTotal)
        val peak = StepsChartMath.peak(visible)
        return StepsDayChart(
            bars = bars,
            hours = visible.map { it.hour },
            cumulative =
                cumulative.mapIndexed { index, value ->
                    LinePoint(
                        x = if (bars.size <= 1) 0f else index.toFloat() / (bars.size - 1).toFloat(),
                        y = if (cumulativeScale == 0L) 0.0 else value.toDouble() / cumulativeScale.toDouble(),
                    )
                },
            barsMax = barsMax,
            cumulativeMax = cumulativeScale.toDouble(),
            totalLabel = totalLabel,
            peakHour = peak?.let { label(it, visible) },
            peakValue = peak?.let { formatters.formatSteps(it.total) },
        )
    }

    /** The bucket's own hour, and a marker when the same local hour appears twice in the day. */
    private fun label(
        bucket: HourlySteps,
        visible: List<HourlySteps>,
    ): String {
        val repeats = visible.count { it.date == bucket.date && it.hour == bucket.hour }
        val range = formatters.dates.hourRange(bucket.hour, bucket.hour + 1)
        return if (repeats > 1) labels.repeatedHour(range) else range
    }
}
