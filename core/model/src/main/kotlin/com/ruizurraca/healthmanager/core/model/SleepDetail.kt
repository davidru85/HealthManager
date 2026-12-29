package com.ruizurraca.healthmanager.core.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** One contiguous block of a stage group: what the timeline draws as one segment. */
data class SleepStageSegment(
    val group: SleepStageGroup,
    val start: Instant,
    val end: Instant,
) {
    init {
        require(!end.isBefore(start)) { "a segment must not end before it starts" }
    }
}

/**
 * One night as the detail screen needs it: its span, its time in bed, the time asleep (`[Q1]=A`) and
 * the per-group breakdown. [segments] is ordered by start; [breakdown] lists only present groups.
 */
data class SleepDetail(
    val wakeDate: LocalDate,
    val start: Instant,
    val end: Instant,
    val inBed: Duration,
    val duration: Duration,
    val segments: List<SleepStageSegment>,
    val breakdown: Map<SleepStageGroup, Duration>,
    /** The offsets of the records that give [start] and [end]; null means the device zone. */
    val startOffsetSeconds: Int? = null,
    val endOffsetSeconds: Int? = null,
) {
    init {
        require(duration >= Duration.ZERO && inBed >= Duration.ZERO) { "durations must not be negative" }
        require(duration <= inBed) { "asleep ($duration) must not exceed time in bed ($inBed)" }
    }
}
