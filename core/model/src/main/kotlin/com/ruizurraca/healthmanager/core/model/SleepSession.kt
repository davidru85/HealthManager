package com.ruizurraca.healthmanager.core.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

enum class SleepStageType { UNKNOWN, AWAKE, SLEEPING, OUT_OF_BED, LIGHT, DEEP, REM, AWAKE_IN_BED }

data class SleepStage(
    val start: Instant,
    val end: Instant,
    val type: SleepStageType,
) {
    init {
        require(!end.isBefore(start)) { "a stage must not end before it starts" }
    }
}

/** One session assigned to the day it ends (ADR-012). */
data class SleepSession(
    val id: String,
    val title: String?,
    val start: Instant,
    val startOffsetSeconds: Int?,
    val end: Instant,
    val endOffsetSeconds: Int?,
    val originPackage: String,
    val wakeDate: LocalDate,
    val stages: List<SleepStage>,
) {
    init {
        require(!end.isBefore(start)) { "end must not precede start" }
    }
}

/** One merged night; [stageTotals] is present only when every session reported stages. */
data class SleepNight(
    val wakeDate: LocalDate,
    val start: Instant,
    val end: Instant,
    val inBed: Duration,
    val asleep: Duration,
    val awake: Duration,
    val stageTotals: Map<SleepStageType, Duration>,
    val hasStages: Boolean,
    val sessionIds: List<String>,
) {
    init {
        require(!inBed.isNegative && !asleep.isNegative && !awake.isNegative) {
            "durations must not be negative"
        }
    }
}

data class SleepDay(
    val date: LocalDate,
    val night: SleepNight?,
    val naps: List<SleepSession>,
)
