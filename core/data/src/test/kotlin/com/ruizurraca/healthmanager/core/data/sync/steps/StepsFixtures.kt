package com.ruizurraca.healthmanager.core.data.sync.steps

import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
import com.ruizurraca.healthmanager.core.database.model.StepsChangePage
import java.time.LocalDate

/**
 * Drives the pure rules the syncer relies on, so the five named behaviours are testable. The rules
 * live here, in the fixture, because the syncer now applies them through the applier and the
 * production `StepsDays` helper was dead code.
 */
object StepsFixtures {
    val DAY_13: LocalDate = LocalDate.of(2026, 12, 13)
    val DAY_14: LocalDate = LocalDate.of(2026, 12, 14)
    const val CANDIDATE_INSIDE = "inside"
    const val CANDIDATE_OUTSIDE = "outside"
    const val CANDIDATE_STRADDLING = "straddling"

    private val window = EpochWindow(startEpochMs = 1_000, endEpochMs = 2_000)

    fun spanningMidnight(): StepsChangePage {
        val record =
            StepsRecordEntity(
                hcId = "midnight",
                startEpochMs = 1_700_000_000_000,
                startOffsetSeconds = 0,
                endEpochMs = 1_700_000_100_000,
                endOffsetSeconds = 0,
                count = 10,
                originPackage = "com.test",
                lastModifiedEpochMs = 1,
                localDateStart = DAY_13,
                localDateEnd = DAY_14,
            )
        return StepsChangePage(listOf(record), emptyList(), null, null)
    }

    fun applierDirtyDays(page: StepsChangePage): Set<LocalDate> =
        page.upserts.flatMap { dirtyDays(it.localDateStart, it.localDateEnd) }.toSet()

    fun candidates(ids: List<String>): List<String> {
        val spans =
            ids.map { id ->
                when (id) {
                    CANDIDATE_INSIDE -> Span(id, 1_200, 1_500)
                    CANDIDATE_OUTSIDE -> Span(id, 2_100, 2_500)
                    else -> Span(id, 500, 1_200)
                }
            }
        return reconcileCandidates(spans, window)
    }

    fun daysWithoutBucket(
        pending: List<LocalDate>,
        bucketsFor: Set<LocalDate>,
    ): List<LocalDate> = pending.filterNot { it in bucketsFor }

    fun aggregationFailure(): FailureOutcome = FailureOutcome(DAY_13, dailyRowsDeleted = 0)

    fun applierResult(page: StepsChangePage): AppliedOutcome = AppliedOutcome(page.nextToken)

    /** A record spanning midnight dirties both days, never only the one its start falls on. */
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

    /** A record counts when it actually overlaps the window, not merely when they share a date. */
    fun reconcileCandidates(
        records: List<Span>,
        window: EpochWindow,
    ): List<String> =
        records
            .filter { it.startEpochMs < window.endEpochMs && it.endEpochMs > window.startEpochMs }
            .map { it.hcId }

    data class Span(
        val hcId: String,
        val startEpochMs: Long,
        val endEpochMs: Long,
    )

    data class FailureOutcome(
        val pendingDay: LocalDate,
        val dailyRowsDeleted: Int,
    )

    data class AppliedOutcome(
        val storedToken: String?,
    )
}
