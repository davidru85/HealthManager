package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import java.time.Duration
import java.time.Instant

/** One retained five-minute bucket, before selection: the raw materials of a bucket range. */
data class PreferredBucket(
    val originPackage: String,
    val bucketStart: Instant,
    val minBpm: Int,
    val bpmSum: Long,
    val avgBpm: Int,
    val maxBpm: Int,
    val samplesCount: Int,
)

/**
 * Heart-rate chart arithmetic. The gap constant lives once in `DomainConstants`; this object reads it
 * so the chart, the retention selection and the tests cannot disagree about "a gap".
 */
object HeartRateChartMath {
    /** Average of samples: half-up integer mean, the same rule as `HeartRateSummary.of`. */
    fun average(bpm: List<Int>): Int {
        if (bpm.isEmpty()) return 0
        val sum = bpm.sumOf { it.toLong() }
        return ((2 * sum + bpm.size) / (2L * bpm.size)).toInt()
    }

    /**
     * One entry per point, with a null separator where the next point is more than the gap later.
     * The line then breaks; nothing is interpolated across the gap.
     */
    fun chartPoints(
        points: List<HeartRatePoint>,
        gap: Duration = DomainConstants.HEART_RATE_CHART_GAP,
    ): List<HeartRatePoint?> =
        points.flatMapIndexed { index, point ->
            val next = points.getOrNull(index + 1)
            if (next != null && Duration.between(point.time, next.time) > gap) {
                listOf(point, null)
            } else {
                listOf(point)
            }
        }
}
