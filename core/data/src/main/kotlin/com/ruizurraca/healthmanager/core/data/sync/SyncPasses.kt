package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.domain.repository.RecentReadStore
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import java.time.Clock
import java.time.ZoneId

/**
 * The read-only passes that wrap every run (ADR-031).
 *
 * They use [SyncEngine.readWindow], which applies records as upserts only: no changes token is
 * advanced and no import cursor is written, so a pass can never absorb the changes the import that
 * follows it must see, and it can never make a resumed import skip a block.
 */
class SyncPasses(
    private val engine: SyncEngine,
    private val clock: Clock,
    private val zone: () -> ZoneId,
    private val recentReads: RecentReadStore,
    private val syncState: SyncStateStore,
    private val historyGranted: suspend () -> Boolean,
) {
    /** From the start of the local day to now, for every permitted type. */
    suspend fun today() {
        val now = clock.instant()
        val start =
            now
                .atZone(zone())
                .toLocalDate()
                .atStartOfDay(zone())
                .toInstant()
        engine.readWindow(TimeWindow(start, now)) { true }
    }

    /**
     * The previous 30 days, **today excluded**, at most once per local day and per type (ADR-031).
     *
     * A type is included only when its initial import completed and it was not already read today; a
     * failed read leaves it included, so the next run the same day retries. Without the history
     * permission the start is never older than the 30 days Health Connect exposes.
     */
    suspend fun recent() {
        val today = clock.instant().atZone(zone()).toLocalDate()
        val dayStart = today.atStartOfDay(zone()).toInstant()
        val requestedStart = today.minusDays(RECENT_DAYS).atStartOfDay(zone()).toInstant()
        val start =
            if (historyGranted()) {
                requestedStart
            } else {
                maxOf(requestedStart, clock.instant().minus(DomainConstants.NO_HISTORY_WINDOW))
            }
        val done =
            engine.readWindow(TimeWindow(start, dayStart)) { type ->
                syncState.get(type)?.initialSyncCompletedAtEpochMs != null &&
                    recentReads.lastReadOn(type) != today
            }
        done.forEach { type -> recentReads.setLastReadOn(type, today) }
    }

    companion object {
        /** "The previous 30 days" is exactly that: 30 days, not a month. */
        const val RECENT_DAYS = 30L
    }
}
