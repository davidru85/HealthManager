package com.ruizurraca.healthmanager.core.model.ai

import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import java.time.LocalTime

/** What is usual for the user, from the 30 days before the item; the item itself never counts (ADR-042). */
sealed interface AiUsual {
    data class Steps(
        val averageTotal: Long,
        val lowestTotal: Long,
        val highestTotal: Long,
        /** The usual total by the current time, only while the day is in progress. */
        val averageByAsOf: Long?,
        val peakHour: Int?,
    ) : AiUsual

    data class Night(
        val averageAsleepMinutes: Long,
        val bedTime: LocalTime,
        val wakeTime: LocalTime,
        val stagePct: Map<SleepStageGroup, Int>,
        val restingBpm: Int?,
    ) : AiUsual

    /** Sessions of the same exercise type. */
    data class Exercise(
        val sessions: Int,
        val averageMinutes: Long,
        val longestMinutes: Long,
        val averageBpm: Int?,
        val maxBpm: Int?,
    ) : AiUsual

    data class HeartRate(
        val minBpm: Int?,
        val avgBpm: Int?,
        val maxBpm: Int?,
        val restingBpm: Int?,
    ) : AiUsual
}
