package com.ruizurraca.healthmanager.core.model

import java.time.Instant

/** One heart-rate reading, detail sample or bucket average. */
data class HeartRatePoint(
    val time: Instant,
    val bpm: Double,
)

/**
 * One interval's readings, chronological. A gap longer than the chart gap is represented by the
 * chart, never by a fabricated point: [points] holds only what was measured.
 */
data class HeartRateRange(
    val start: Instant,
    val end: Instant,
    val points: List<HeartRatePoint>,
    val minBpm: Int,
    val avgBpm: Int,
    val maxBpm: Int,
    val fromBuckets: Boolean,
) {
    init {
        require(points.isNotEmpty()) { "a range with no points is null, not an empty range" }
        require(minBpm <= avgBpm && avgBpm <= maxBpm) {
            "expected min <= avg <= max, was $minBpm/$avgBpm/$maxBpm"
        }
    }
}
