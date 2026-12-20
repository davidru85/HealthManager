package com.ruizurraca.healthmanager.feature.metrics.weight

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.metrics.WeightChartMath
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry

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
)

data class WeightListUi(
    val axis: WeightAxisUi,
    /** The latest value's position on the Y axis: the dashed line the design asks for. */
    val latestFraction: Float,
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
        val span = (axis.maxLabel - axis.minLabel).takeIf { it > 0.0 } ?: 1.0
        return WeightListUi(
            axis =
                WeightAxisUi(
                    min = formatters.formatWeightValue(axis.minLabel, unitSystem),
                    mid = formatters.formatWeightValue(axis.midLabel, unitSystem),
                    max = formatters.formatWeightValue(axis.maxLabel, unitSystem),
                    xStart = dates.shortDate(axis.xStart),
                    xEnd = dates.shortDate(axis.xEnd),
                ),
            latestFraction = ((latest.kg - axis.minLabel) / span).toFloat().coerceIn(0f, 1f),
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
