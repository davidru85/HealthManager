package com.ruizurraca.healthmanager.core.data.sync.steps

import com.ruizurraca.healthmanager.core.database.model.EpochWindow
import java.time.LocalDate

/** Pure day and reconciliation rules for steps: no I/O, so every boundary is unit-testable. */
object StepsDays {
    /**
     * Days that must be recomputed when a record's local dates are known. A record spanning midnight
     * dirties both days, never only the one its start falls on.
     */
    fun dirtyDays(
        start: LocalDate,
        end: LocalDate,
    ): Set<LocalDate> {
        val days = linkedSetOf<LocalDate>()
        var day = start
        while (!day.isAfter(end)) {
            days += day
            day = day.plusDays(1)
        }
        return days
    }

    /**
     * Ids worth reconciling for a stored window: a record counts when it actually overlaps the
     * window. An id whose start is after the window end is not a candidate even on the same date,
     * and a record beginning before the window but ending inside it is.
     */
    fun reconcileCandidates(
        records: List<Span>,
        window: EpochWindow,
    ): List<String> =
        records
            .filter { it.startEpochMs < window.endEpochMs && it.endEpochMs > window.startEpochMs }
            .map { it.hcId }

    /**
     * Days whose stored aggregate has no bucket in the incoming result: they are deleted, never
     * written as zero, because "no data" and "0 steps" are different states.
     */
    fun daysWithoutBucket(
        pending: List<LocalDate>,
        buckets: Set<LocalDate>,
    ): List<LocalDate> = pending.filterNot { it in buckets }

    data class Span(
        val hcId: String,
        val startEpochMs: Long,
        val endEpochMs: Long,
    )
}
