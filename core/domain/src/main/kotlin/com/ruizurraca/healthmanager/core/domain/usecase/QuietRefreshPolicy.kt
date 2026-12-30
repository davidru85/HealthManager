package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * What a surface has on disk, as far as the quiet-refresh rule is concerned: whether Room holds a
 * result for it, and when that surface's cache was last refreshed successfully.
 */
data class SurfaceCache(
    val exists: Boolean,
    val lastSuccessAt: Instant?,
)

/**
 * P17-01/P17-02: whether a running sync is shown on a surface.
 *
 * A running sync the user started from a control (`SyncStatus.Running.userRequested`) is **always**
 * shown, on every surface and whatever the age of that surface's cache: the user must feel in
 * control. For an automatic run, a surface whose Room-backed cache was refreshed less than seven
 * elapsed days ago shows the cached content and no running visual at all: no progress indicator, no
 * rotating icon, no `Updating…` copy, no progress semantics or live announcement. Age is measured with
 * the injected [Clock] and compared strictly (`< 7 days`), so exactly seven days is stale and visible;
 * a future timestamp is recent. A missing cache or a missing success timestamp keeps the surface's
 * existing visible running behaviour. The policy is a presentation decision only: it never converts
 * [SyncStatus.Running] into another status, so errors, completions and timestamps keep reaching their
 * existing consumers.
 */
object QuietRefreshPolicy {
    /** The strict age boundary: strictly less than this is a recent cache. */
    val RECENT_CACHE_MAX_AGE: Duration = DomainConstants.QUIET_REFRESH_AFTER

    fun showRunning(
        status: SyncStatus,
        cache: SurfaceCache,
        clock: Clock,
    ): Boolean =
        status is SyncStatus.Running &&
            (status.userRequested || !isRecent(cache, clock))

    fun isRecent(
        cache: SurfaceCache,
        clock: Clock,
    ): Boolean =
        cache.exists &&
            cache.lastSuccessAt?.let { lastSuccessAt ->
                // A future timestamp yields a negative age, which is recent: never clamped, never stale.
                Duration.between(lastSuccessAt, clock.instant()) < RECENT_CACHE_MAX_AGE
            } == true

    /**
     * The dashboard is one surface over six types: it is cached only when **every permitted type
     * represented by the summary** has a persisted sync state, and it is as recent as the oldest of
     * their successes. A permitted type with no row, or with a row but no success, makes the
     * dashboard not cached, so the running visual stays. A type outside [permitted] (not granted)
     * can neither make the dashboard stale nor hide its running state, and a type the engine marked
     * `PERMISSION_MISSING` is not represented by the summary — the same filter the dashboard's own
     * freshness line applies.
     */
    fun dashboardCache(
        states: Map<HealthDataType, TypeSyncState>,
        permitted: Set<HealthDataType>,
    ): SurfaceCache {
        val represented =
            permitted.filter { type ->
                states[type]?.phase !=
                    com.ruizurraca.healthmanager.core.model.TypePhase.PERMISSION_MISSING
            }
        if (represented.isEmpty()) return SurfaceCache(exists = false, lastSuccessAt = null)
        val timestamps = represented.map { states[it]?.lastSuccessAt }
        return SurfaceCache(
            exists = timestamps.none { it == null },
            lastSuccessAt = timestamps.filterNotNull().minOrNull(),
        )
    }
}
