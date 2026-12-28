package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.coveredRange
import com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Duration
import javax.inject.Inject

/**
 * Decides when a load has finished (ADR-032): the requested depth is loaded only once the type's
 * import has completed and the stored window covers at least that many days. Anything else leaves
 * [HistoryDepthState.loaded][com.ruizurraca.healthmanager.core.model.HistoryDepthState] where it was,
 * so a failed load keeps the rows the list already had and the button comes back.
 */
class HistorySettle
    @Inject
    constructor(
        private val depths: HistoryDepthStore,
        private val store: SyncStateStore,
    ) {
        /** Marks as loaded what has finished importing. Returns true when nothing is pending. */
        suspend fun settle(type: HealthDataType): Boolean {
            val state = depths.get(type)
            val done =
                if (state.requested == state.loaded) {
                    true
                } else {
                    val sync = store.get(type)
                    val covered = sync?.coveredRange()?.takeIf { sync.initialSyncCompletedAtEpochMs != null }
                    covered != null && covered >= Duration.ofDays(state.requested.days.toLong())
                }
            if (done && state.requested != state.loaded) depths.setLoaded(type, state.requested)
            return done
        }
    }
