package com.ruizurraca.healthmanager.core.model.ai

import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import java.time.LocalDate
import java.time.LocalTime

data class AiPeriod(
    val from: LocalDate,
    val to: LocalDate,
)

data class AiSteps(
    val date: LocalDate,
    val total: Long,
)

data class AiHourlySteps(
    val hour: Int,
    val count: Long,
)

data class AiCalories(
    val date: LocalDate,
    val totalKcal: Double?,
    val activeKcal: Double?,
)

/** [value] is in the unit of the payload's unit system. */
data class AiWeight(
    val date: LocalDate,
    val time: LocalTime,
    val value: Double,
)

data class AiHeartRateDay(
    val date: LocalDate,
    val minBpm: Int?,
    val avgBpm: Int?,
    val maxBpm: Int?,
    val restingBpm: Int?,
)

data class AiHeartRateHour(
    val hour: Int,
    val minBpm: Int,
    val avgBpm: Int,
    val maxBpm: Int,
)

/** A day with only naps has no night: the night fields are null. */
data class AiSleep(
    val wakeDate: LocalDate,
    val bedTime: LocalTime?,
    val wakeTime: LocalTime?,
    val inBedMinutes: Long?,
    val asleepMinutes: Long?,
    val stageMinutes: Map<SleepStageGroup, Long>,
    val napMinutes: Long,
    /** The four below describe one sleep on the detail screen only. */
    val isNap: Boolean = false,
    val asleepPct: Int? = null,
    val stagePct: Map<SleepStageGroup, Int> = emptyMap(),
    val awakeBlocks: Int? = null,
)

data class AiSleepStageBlock(
    val group: SleepStageGroup,
    val start: LocalTime,
    val minutes: Long,
)

data class AiExercise(
    val date: LocalDate,
    val start: LocalTime,
    val type: String,
    val minutes: Long,
)

data class AiHeartRateWindow(
    val minBpm: Int,
    val avgBpm: Int,
    val maxBpm: Int,
    val minAt: LocalTime,
    val maxAt: LocalTime,
    val segments: List<AiHeartRateSegment>,
)

data class AiHeartRateSegment(
    val start: LocalTime,
    val minBpm: Int,
    val avgBpm: Int,
    val maxBpm: Int,
)

/** A week older than the daily window: the mean of the per-day value over the days that have one. */
data class AiWeek(
    val weekStart: LocalDate,
    val daysWithData: Int,
    val average: Double,
)
