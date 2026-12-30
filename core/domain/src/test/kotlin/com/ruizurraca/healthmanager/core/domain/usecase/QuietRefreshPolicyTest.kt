package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * P17-01: a running sync on a surface whose cached Room data was refreshed less than seven elapsed
 * days ago shows no running visual. The boundary is strict (`< 7 days`): exactly seven days is stale.
 * The policy answers only whether the running presentation is shown; it never converts the status.
 */
class QuietRefreshPolicyTest {
    private val now = Instant.parse("2026-12-30T12:00:00Z")
    private val clock = FakeClock(now)

    private fun at(age: Duration): Instant = now.minus(age)

    private fun cache(
        exists: Boolean = true,
        lastSuccessAt: Instant? = at(Duration.ofHours(1)),
    ): SurfaceCache = SurfaceCache(exists, lastSuccessAt)

    private fun showRunning(status: SyncStatus): Boolean = QuietRefreshPolicy.showRunning(status, cache(), clock)

    @Test
    fun `given no cached content then a running status stays visible`() {
        assertTrue(QuietRefreshPolicy.showRunning(SyncStatus.Running(now, emptySet()), cache(exists = false), clock))
    }

    @Test
    fun `given cached content with no successful timestamp then a running status stays visible`() {
        assertTrue(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(null, emptySet()),
                SurfaceCache(exists = true, lastSuccessAt = null),
                clock,
            ),
        )
    }

    @Test
    fun `given cached content refreshed 6 days 23 hours 59 minutes 59 seconds ago then running is hidden`() {
        val age =
            Duration
                .ofDays(6)
                .plusHours(23)
                .plusMinutes(59)
                .plusSeconds(59)
        assertFalse(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(at(age), emptySet()),
                cache(lastSuccessAt = at(age)),
                clock,
            ),
        )
    }

    @Test
    fun `given cached content refreshed exactly 7 days ago then running stays visible`() {
        val atSevenDays = at(Duration.ofDays(7))
        assertTrue(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(atSevenDays, emptySet()),
                cache(lastSuccessAt = atSevenDays),
                clock,
            ),
        )
    }

    @Test
    fun `given cached content refreshed 7 days and 1 second ago then running stays visible`() {
        val atSevenDaysAndOne = at(Duration.ofDays(7).plusSeconds(1))
        assertTrue(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(atSevenDaysAndOne, emptySet()),
                cache(lastSuccessAt = atSevenDaysAndOne),
                clock,
            ),
        )
    }

    @Test
    fun `given a future timestamp then it counts as recent and running is hidden`() {
        val future = now.plus(Duration.ofHours(3))
        assertFalse(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(future, emptySet()),
                cache(lastSuccessAt = future),
                clock,
            ),
        )
    }

    @Test
    fun `given recent cached content then an idle status is still idle`() {
        assertFalse(showRunning(SyncStatus.Idle(now)))
    }

    @Test
    fun `given recent cached content then a failed status is not a running state`() {
        assertFalse(showRunning(SyncStatus.Failed(now, SyncFailure.Transient)))
    }

    // P17-02: a user-started sync is always shown; the cache age cannot hide the control's answer.
    @Test
    fun `given a user requested run over a recent cache then running is shown`() {
        assertTrue(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(now, emptySet(), userRequested = true),
                cache(),
                clock,
            ),
        )
    }

    @Test
    fun `given a user requested run with no cache then running is shown`() {
        assertTrue(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(null, emptySet(), userRequested = true),
                SurfaceCache(exists = false, lastSuccessAt = null),
                clock,
            ),
        )
    }

    @Test
    fun `given a user requested run over a future timestamp then running is shown`() {
        val future = now.plus(Duration.ofHours(3))
        assertTrue(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(future, emptySet(), userRequested = true),
                cache(lastSuccessAt = future),
                clock,
            ),
        )
    }

    @Test
    fun `given a user requested run exactly seven days old then running is shown`() {
        val atSevenDays = at(Duration.ofDays(7))
        assertTrue(
            QuietRefreshPolicy.showRunning(
                SyncStatus.Running(atSevenDays, emptySet(), userRequested = true),
                cache(lastSuccessAt = atSevenDays),
                clock,
            ),
        )
    }

    @Test
    fun `given a status that is not running then userRequested stays false`() {
        // Only Running carries the flag; the other states are not a running presentation at all.
        assertFalse(showRunning(SyncStatus.Idle(now)))
        assertFalse(showRunning(SyncStatus.Failed(now, SyncFailure.Transient)))
    }

    // The dashboard aggregates: it is recent only when every permitted type it represents is recent.
    @Test
    fun `given the dashboard with one recent and one exactly 7 day old type then running stays visible`() {
        val states =
            mapOf(
                HealthDataType.STEPS to state(at(Duration.ofHours(1))),
                HealthDataType.SLEEP to state(at(Duration.ofDays(7))),
            )
        val cache = QuietRefreshPolicy.dashboardCache(states, permitted = ALL_TYPES)

        assertTrue(QuietRefreshPolicy.showRunning(SyncStatus.Running(now, emptySet()), cache, clock))
    }

    @Test
    fun `given the dashboard with every permitted type recent then running is hidden`() {
        val states = ALL_TYPES.associateWithTo(mutableMapOf()) { state(at(Duration.ofDays(1))) }
        val cache = QuietRefreshPolicy.dashboardCache(states, permitted = ALL_TYPES)

        assertFalse(QuietRefreshPolicy.showRunning(SyncStatus.Running(now, emptySet()), cache, clock))
    }

    @Test
    fun `given the dashboard where a permitted type never synced then running stays visible`() {
        val states = ALL_TYPES.associateWithTo(mutableMapOf()) { state(at(Duration.ofHours(1))) }
        states.remove(HealthDataType.STEPS)
        val cache = QuietRefreshPolicy.dashboardCache(states, permitted = ALL_TYPES)

        assertTrue(QuietRefreshPolicy.showRunning(SyncStatus.Running(now, emptySet()), cache, clock))
    }

    @Test
    fun `given the dashboard where a permitted type has no timestamp then running stays visible`() {
        val states = ALL_TYPES.associateWithTo(mutableMapOf()) { state(at(Duration.ofHours(1))) }
        states[HealthDataType.CALORIES] = state(lastSuccessAt = null)
        val cache = QuietRefreshPolicy.dashboardCache(states, permitted = ALL_TYPES)

        assertTrue(QuietRefreshPolicy.showRunning(SyncStatus.Running(now, emptySet()), cache, clock))
    }

    @Test
    fun `given the dashboard where a permitted type is permission missing then it is not a cache block`() {
        val states = ALL_TYPES.associateWithTo(mutableMapOf()) { state(at(Duration.ofHours(1))) }
        states[HealthDataType.WEIGHT] = state(at(Duration.ofDays(30)), phase = TypePhase.PERMISSION_MISSING)
        val cache = QuietRefreshPolicy.dashboardCache(states, permitted = ALL_TYPES)

        assertFalse(QuietRefreshPolicy.showRunning(SyncStatus.Running(now, emptySet()), cache, clock))
    }

    @Test
    fun `given the dashboard then a non-permitted type cannot make it stale`() {
        val states = ALL_TYPES.associateWithTo(mutableMapOf()) { state(at(Duration.ofHours(1))) }
        states[HealthDataType.WEIGHT] = state(at(Duration.ofDays(30)))
        val cache = QuietRefreshPolicy.dashboardCache(states, permitted = ALL_TYPES - HealthDataType.WEIGHT)

        assertFalse(QuietRefreshPolicy.showRunning(SyncStatus.Running(now, emptySet()), cache, clock))
    }

    @Test
    fun `given the dashboard then its timestamp is the oldest permitted success`() {
        val oldest = at(Duration.ofDays(3))
        val states = ALL_TYPES.associateWithTo(mutableMapOf()) { state(at(Duration.ofHours(1))) }
        states[HealthDataType.WEIGHT] = state(oldest)

        val cache = QuietRefreshPolicy.dashboardCache(states, permitted = ALL_TYPES)

        assertTrue(cache.exists)
        assertEquals(oldest, cache.lastSuccessAt)
    }

    @Test
    fun `given no permitted type then the dashboard is not cached`() {
        val states = mapOf(HealthDataType.SLEEP to state(at(Duration.ofHours(1))))

        val cache = QuietRefreshPolicy.dashboardCache(states, permitted = emptySet())

        assertFalse(cache.exists)
        assertTrue(QuietRefreshPolicy.showRunning(SyncStatus.Running(now, emptySet()), cache, clock))
    }

    private fun state(
        lastSuccessAt: Instant?,
        phase: TypePhase = TypePhase.UP_TO_DATE,
    ) = TypeSyncState(
        type = HealthDataType.STEPS,
        phase = phase,
        lastSuccessAt = lastSuccessAt,
        lastError = null,
        importProgress = null,
    )

    private companion object {
        val ALL_TYPES: Set<HealthDataType> = DATA_TYPE_ORDER.toSet()
    }
}
