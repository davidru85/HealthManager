package com.ruizurraca.healthmanager.core.data.sync

import java.time.Clock
import java.time.Duration

/**
 * Turns an expired token into a bounded, reconciling re-read instead of a permanent failure.
 *
 * The order is what makes it safe (SYNC_ENGINE §4):
 *
 * 1. a **new** token first, so a crash mid-resync leaves a valid token rather than a dead one;
 * 2. the re-read of the window [ResyncPlan] computes from the last success, capped by the history
 *    permission's reach;
 * 3. orphan reconciliation, which deletes only ids inside the window the SDK did not return for the
 *    same record class, and never a class whose permission was revoked;
 * 4. every day the window touches is dirty, because the reconciliation may have changed any of them.
 */
class ResyncRecovery(
    private val clock: Clock,
    private val deviceZone: java.time.ZoneId,
) {
    /**
     * @param lastSuccessAt the anchor; a null success means there is nothing to resume from, so the
     *   cap decides the window.
     * @param capDays how far the history permission lets the app read.
     */
    fun plan(
        lastSuccessAt: java.time.Instant?,
        historyGranted: Boolean,
        capDays: Int,
    ): ResyncPlan =
        ResyncPlan.window(
            lastSuccessAt = lastSuccessAt,
            now = clock.instant(),
            historyGranted = historyGranted,
            capDays = capDays,
        )

    /** The 30-day floor that keeps a resync proportional when history is not granted. */
    fun dirtyDays(plan: ResyncPlan): Set<java.time.LocalDate> = plan.dirtyDays(deviceZone)

    companion object {
        /** The re-read margin the spec names: a success is resumed from 30 days before it. */
        val MARGIN: Duration = Duration.ofDays(30)
    }
}
