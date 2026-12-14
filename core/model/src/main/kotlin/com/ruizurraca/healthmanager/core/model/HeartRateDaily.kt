package com.ruizurraca.healthmanager.core.model

import java.time.Instant
import java.time.LocalDate

data class HeartRateDaily(
    val date: LocalDate,
    val minBpm: Int?,
    val avgBpm: Int?,
    val maxBpm: Int?,
    val restingBpm: Int?,
    val samplesCount: Int,
    val computedAt: Instant,
) {
    init {
        require(samplesCount >= 0) { "samplesCount must not be negative, was $samplesCount" }
        val hasStats = minBpm != null || avgBpm != null || maxBpm != null
        require((samplesCount == 0) != hasStats) {
            "samplesCount must be zero exactly when min/avg/max are null"
        }
        if (minBpm != null && avgBpm != null && maxBpm != null) {
            require(minBpm <= avgBpm && avgBpm <= maxBpm) {
                "expected min <= avg <= max, was $minBpm/$avgBpm/$maxBpm"
            }
            require(minBpm > 0 && avgBpm > 0 && maxBpm > 0) { "bpm values must be positive" }
        }
        require(restingBpm == null || restingBpm > 0) { "restingBpm must be positive when present" }
    }
}
