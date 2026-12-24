package com.ruizurraca.healthmanager.feature.metrics.weight

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.metrics.WeightChartMath
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.feature.metrics.ui.ChartGeometry
import com.ruizurraca.healthmanager.feature.metrics.ui.LinePoint

/** One statistics slot: a resource id and its already-formatted value. */
data class WeightStat(
    val nameKey: Int,
    val value: String,
)

/** One list row: clickable (`[Q5]=B`), with its value already formatted in the chosen unit system. */
data class WeightRow(
    val id: String,
    val value: String,
    val date: String,
)

/** The trend's three Y labels and both X labels. */
data class WeightAxisUi(
    val min: String,
    val mid: String,
    val max: String,
    val xStart: String,
    val xEnd: String,
    /** The same three stops as numbers, for the chart's scale: the labels are rounded for display. */
    val minKg: Double,
    val midKg: Double,
    val maxKg: Double,
)

data class WeightListUi(
    val axis: WeightAxisUi,
    /** Every entry placed across the window: x a time fraction, y its kilograms (DESIGN §12). */
    val points: List<LinePoint>,
    /** The latest weight in kilograms: where the dashed "latest" line is drawn. */
    val dashedAt: Double,
    val stats: List<WeightStat>,
    val rows: List<WeightRow>,
)

/**
 * The weight list's pure mapping: every figure goes through [Formatters] with the resolved unit
 * system, so the metric/imperial switch is one decision taken outside this class.
 */
class WeightListMapper(
    private val formatters: Formatters,
    private val dates: DateFormatters,
    private val stats: WeightStatLabels,
) {
    fun map(
        entries: List<WeightEntry>,
        unitSystem: UnitSystem,
    ): WeightListUi {
        val axis = WeightChartMath.axis(entries) ?: error("the screen composes only with entries")
        val latest = entries.maxBy { it.time }
        val values = entries.map { it.kg }
        val change = WeightChartMath.change(entries)
        val first = entries.minOf { it.time }.toEpochMilli()
        val last = entries.maxOf { it.time }.toEpochMilli()
        return WeightListUi(
            axis =
                WeightAxisUi(
                    min = formatters.formatWeightValue(axis.minLabel, unitSystem),
                    mid = formatters.formatWeightValue(axis.midLabel, unitSystem),
                    max = formatters.formatWeightValue(axis.maxLabel, unitSystem),
                    xStart = dates.shortDate(axis.xStart),
                    xEnd = dates.shortDate(axis.xEnd),
                    minKg = axis.minLabel,
                    midKg = axis.midLabel,
                    maxKg = axis.maxLabel,
                ),
            points =
                entries.sortedBy { it.time }.map { entry ->
                    LinePoint(
                        x = ChartGeometry.windowFraction(entry.time.toEpochMilli(), first, last),
                        y = entry.kg,
                    )
                },
            dashedAt = latest.kg,
            stats =
                listOf(
                    WeightStat(stats.current(), formatters.formatWeight(latest.kg, unitSystem)),
                    WeightStat(stats.min(), formatters.formatWeight(values.min(), unitSystem)),
                    WeightStat(stats.max(), formatters.formatWeight(values.max(), unitSystem)),
                    WeightStat(stats.change(), formatters.formatSignedWeight(change, unitSystem)),
                ),
            rows =
                entries.sortedByDescending { it.time }.map { entry ->
                    WeightRow(
                        id = entry.id,
                        value = formatters.formatWeight(entry.kg, unitSystem),
                        date = dates.shortDateTime(entry.time, entry.offsetSeconds),
                    )
                },
        )
    }
}
