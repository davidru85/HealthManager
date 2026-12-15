package com.ruizurraca.healthmanager.core.data.sync

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The window a resync must re-read after a token expires (SYNC_ENGINE §4): from
 * `last_success_at - 30 days` to now, capped by the history permission's reach. A null success means
 * there is nothing to anchor to, so the cap is used.
 */
data class ResyncPlan(
    val start: Instant,
    val end: Instant,
) {
    /** Every local day the window touches is dirty; an off-by-one here leaves stale totals. */
    fun dirtyDays(zone: ZoneId): Set<LocalDate> {
        val days = linkedSetOf<LocalDate>()
        var day = start.atZone(zone).toLocalDate()
        val last = end.atZone(zone).toLocalDate()
        while (!day.isAfter(last)) {
            days += day
            day = day.plusDays(1)
        }
        return days
    }

    companion object {
        private val MARGIN: Duration = Duration.ofDays(30)

        fun window(
            lastSuccessAt: Instant?,
            now: Instant,
            historyGranted: Boolean,
            capDays: Int,
        ): ResyncPlan {
            val cap = Duration.ofDays(capDays.toLong())
            val anchor = lastSuccessAt?.minus(MARGIN) ?: now.minus(cap)
            val start = if (anchor.isBefore(now.minus(cap))) now.minus(cap) else anchor
            val reach = if (historyGranted) start else maxOf(start, now.minus(MARGIN))
            return ResyncPlan(start = reach, end = now)
        }
    }
}
