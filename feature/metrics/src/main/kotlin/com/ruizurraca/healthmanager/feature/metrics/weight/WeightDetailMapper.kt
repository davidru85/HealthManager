package com.ruizurraca.healthmanager.feature.metrics.weight

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.metrics.WeightChartMath
import com.ruizurraca.healthmanager.core.domain.usecase.WeightDetail
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.feature.metrics.ui.ChartGeometry

/** One label/value row of the detail's second card. */
data class WeightDetailRow(
    val labelKey: Int,
    val value: String,
)

data class WeightDetailUi(
    val eyebrow: String,
    val date: String,
    val value: String,
    val unit: String,
    val change: String?,
    /** Null when the window has one entry: one dot is not a trend. */
    val chart: WeightDetailChart?,
    val rows: List<WeightDetailRow>,
)

/** The chart input: normalised points and this entry's own value as a fraction of the axis. */
data class WeightDetailChart(
    val points: List<com.ruizurraca.healthmanager.feature.metrics.ui.LinePoint>,
    val yMin: Double,
    val yMax: Double,
    /** The trend chart's three gridline labels and its two date labels (DESIGN §12). */
    val yLabels: List<String>,
    val xLabels: List<String>,
    /** This entry's weight: the dashed line the design draws at the entry, not at the latest. */
    val dashedAt: Double,
)

/**
 * The detail's pure mapping. The change is `entry - previous entry` (never a daily aggregate), the
 * dashed line sits at **this** entry rather than the latest, and the chart reuses P11-16's
 * `WeightChartMath.axis` instead of a second implementation.
 */
class WeightDetailMapper(
    private val formatters: Formatters,
    private val dates: DateFormatters,
    private val labels: WeightDetailLabels,
) {
    fun map(
        detail: WeightDetail,
        unitSystem: UnitSystem,
    ): WeightDetailUi {
        val entry = detail.entry
        val axis = WeightChartMath.axis(detail.trend)
        val chart =
            if (detail.trend.size < 2 || axis == null) {
                null
            } else {
                WeightDetailChart(
                    points =
                        detail.trend.map { e ->
                            com.ruizurraca.healthmanager.feature.metrics.ui.LinePoint(
                                fraction(e, detail.trend),
                                e.kg,
                            )
                        },
                    yMin = axis.minLabel,
                    yMax = axis.maxLabel,
                    yLabels =
                        listOf(
                            formatters.formatWeightValue(axis.minLabel, unitSystem),
                            formatters.formatWeightValue(axis.midLabel, unitSystem),
                            formatters.formatWeightValue(axis.maxLabel, unitSystem),
                        ),
                    xLabels = listOf(dates.shortDate(axis.xStart), dates.shortDate(axis.xEnd)),
                    dashedAt = entry.kg,
                )
            }
        val change = detail.change
        return WeightDetailUi(
            eyebrow = dates.longDate(entry.time, entry.offsetSeconds).uppercase(java.util.Locale.ROOT),
            date = dates.shortDateTime(entry.time, entry.offsetSeconds),
            value = formatters.formatWeightValue(entry.kg, unitSystem),
            unit = formatters.weightUnit(unitSystem),
            change = change?.let { formatters.formatSignedWeight(it, unitSystem) },
            chart = chart,
            rows =
                listOf(
                    WeightDetailRow(labels.date(), dates.shortDateTime(entry.time, entry.offsetSeconds)),
                    WeightDetailRow(
                        labels.change(),
                        change?.let { formatters.formatSignedWeight(it, unitSystem) } ?: labels.noPreviousText(),
                    ),
                    WeightDetailRow(labels.source(), detail.sourceLabel),
                    WeightDetailRow(labels.weight(), formatters.formatWeight(entry.kg, unitSystem)),
                ),
        )
    }

    /** The same fraction the list uses: one function, so an entry sits at one x on both screens. */
    private fun fraction(
        e: WeightEntry,
        trend: List<WeightEntry>,
    ): Float =
        ChartGeometry.windowFraction(
            time = e.time.toEpochMilli(),
            first = trend.minOf { it.time }.toEpochMilli(),
            last = trend.maxOf { it.time }.toEpochMilli(),
        )
}
