package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

/**
 * How far back one type imports (ADR-032): the depth its list has requested. A stored window longer
 * than 30 days was imported before this phase, so the depth it already covers becomes both the
 * requested and the loaded value; without that, the next read would silently fall back to 30 days.
 *
 * The history permission cap is not applied here: each syncer's `effectiveWindow` already does it.
 */
@Singleton
class HistoryWindowPolicy
    @Inject
    constructor(
        private val depths: HistoryDepthStore,
        private val store: SyncStateStore,
    ) {
        suspend fun rangeFor(type: HealthDataType): Duration {
            val state = depths.get(type)
            val covered = store.get(type)?.coveredRange()
            val inherited = covered != null && covered > DomainConstants.INITIAL_IMPORT_RANGE
            if (state.requested == HistoryDepth.THIRTY_DAYS && inherited) {
                val kept =
                    HistoryDepth.entries.firstOrNull { Duration.ofDays(it.days.toLong()) >= covered }
                        ?: HistoryDepth.ONE_YEAR
                depths.setRequested(type, kept)
                depths.setLoaded(type, kept)
                return Duration.ofDays(kept.days.toLong())
            }
            return Duration.ofDays(state.requested.days.toLong())
        }
    }

/** The span of the stored import window, or null when it has no bounds. */
fun SyncStateEntity.coveredRange(): Duration? {
    val start = importWindowStartEpochMs
    val end = importWindowEndEpochMs
    return if (start == null || end == null) null else Duration.ofMillis(end - start)
}
