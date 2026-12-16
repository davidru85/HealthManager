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
        /** How far before the last success the re-read begins. */
        private val MARGIN: Duration = Duration.ofDays(30)

        /** The effective reach when the history permission is absent. */
        const val NO_HISTORY_WINDOW_DAYS: Int = 30

        /**
         * `windowStart = maxOf((lastSuccessAt ?: now) - TOKEN_EXPIRY, now - cap)` (P5 §4).
         *
         * The cap is what the history permission allows, not a second margin: with history the app
         * may look as far back as the desired range, and without it the reach is the 30-day floor.
         * A 10-day-old success therefore starts 40 days back; a 100-day-old one starts at the floor.
         */
        fun window(
            lastSuccessAt: Instant?,
            now: Instant,
            historyGranted: Boolean,
            capDays: Int,
        ): ResyncPlan {
            val cap = Duration.ofDays(capDays.toLong())
            val reach =
                if (historyGranted) {
                    cap
                } else {
                    minOf(cap, Duration.ofDays(NO_HISTORY_WINDOW_DAYS.toLong()))
                }
            // With no previous success there is nothing to resume, so the cap alone decides
            // (`windowEnd - cap`), not the 30-day margin applied to "now".
            val start =
                if (lastSuccessAt == null) {
                    now.minus(reach)
                } else {
                    maxOf(lastSuccessAt.minus(MARGIN), now.minus(reach))
                }
            return ResyncPlan(start = start, end = now)
        }
    }
}
