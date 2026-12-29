package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.metrics.HeartRateChartMath
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import com.ruizurraca.healthmanager.core.ui.LinePoint

/** What the shared card draws; [description] is its whole semantics for a screen reader. */
data class HeartRateChartCardUi(
    val min: String,
    val avg: String,
    val max: String,
    val yMin: Double,
    val yMax: Double,
    val startLabel: String,
    val endLabel: String,
    /** Chart input already normalised: a null entry breaks the line. */
    val chartPoints: List<com.ruizurraca.healthmanager.core.ui.LinePoint?>,
    /** The chart's three gridline labels: the padded floor, the rounded midpoint and the ceiling. */
    val yLabels: List<String>,
    val description: String,
)

/**
 * The heart-rate card's pure mapping: the numbers, the axis pad and both time labels. `fromBuckets`
 * selects the plotted value (the bucket's average) and the aggregate rule the repository already
 * applied; the mapper only formats.
 */
class HeartRateChartCardMapper(
    private val dates: DateFormatters,
    private val labels: HeartRateChartCardLabels,
) {
    fun map(range: HeartRateRange): HeartRateChartCardUi {
        val min = range.minBpm
        val max = range.maxBpm
        return HeartRateChartCardUi(
            min = "$min",
            avg = "${range.avgBpm}",
            max = "$max",
            // Five bpm of headroom on each side, as the design's Y axis asks.
            yMin = (min - AXIS_PAD).toDouble().coerceAtLeast(0.0),
            yMax = (max + AXIS_PAD).toDouble(),
            // The record's own offset wins over the device zone: a session recorded at +09:00 must
            // show its own clock, which the header already does (P16-20).
            startLabel = dates.time(range.start, range.startOffsetSeconds),
            // An exclusive end at midnight is the end of the day, not its start.
            endLabel = dates.time(range.end, range.endOffsetSeconds).let { if (it == "00:00") "24:00" else it },
            chartPoints =
                HeartRateChartMath.chartPoints(range.points).map { point ->
                    point?.let { LinePoint(fraction(it.time, range), it.bpm) }
                },
            yLabels =
                listOf(
                    (min - AXIS_PAD).coerceAtLeast(0).toString(),
                    midpoint(min.coerceAtLeast(0), max).toString(),
                    (max + AXIS_PAD).toString(),
                ),
            description = labels.description(min, range.avgBpm, max),
        )
    }

    private fun fraction(
        time: java.time.Instant,
        range: HeartRateRange,
    ): Float {
        val span =
            java.time.Duration
                .between(range.start, range.end)
                .toMillis()
                .coerceAtLeast(1L)
        return (
            java.time.Duration
                .between(range.start, time)
                .toMillis()
                .toFloat() / span
        ).coerceIn(0f, 1f)
    }

    /** The padded floor and ceiling are already rounded, so the middle is their rounded mean. */
    private fun midpoint(
        min: Int,
        max: Int,
    ): Int = ((min - AXIS_PAD).coerceAtLeast(0) + max + AXIS_PAD) / HALF_DIVISOR

    private companion object {
        const val AXIS_PAD = 5
        const val HALF_DIVISOR = 2
    }
}
