package com.ruizurraca.healthmanager.core.data.sync.heartrate

/**
 * The daily heart-rate summary, computed from the non-duplicate samples only. The mean is integer
 * arithmetic on purpose: `(2*sum + n) / (2*n)` is half-up with no floating point drift, which a
 * Double division would introduce for values like 72.5.
 */
data class HeartRateSummary(
    val minBpm: Int,
    val avgBpm: Int,
    val maxBpm: Int,
    val samplesCount: Int,
) {
    companion object {
        fun of(bpms: List<Int>): HeartRateSummary? {
            if (bpms.isEmpty()) return null
            val sum = bpms.sumOf { it.toLong() }
            val n = bpms.size.toLong()
            val halfUpMean = ((2 * sum + n) / (2 * n)).toInt()
            return HeartRateSummary(
                minBpm = bpms.min(),
                avgBpm = halfUpMean,
                maxBpm = bpms.max(),
                samplesCount = bpms.size,
            )
        }
    }
}
