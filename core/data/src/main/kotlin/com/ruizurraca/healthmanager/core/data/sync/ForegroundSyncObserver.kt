package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncTrigger

/**
 * The single place the app reacts to coming back to the foreground. It goes through the coordinator,
 * never the engine: the throttle and the join are the whole point, and a direct call would skip both.
 */
class ForegroundSyncObserver(
    private val coordinator: SyncCoordinator,
) {
    suspend fun onForeground(trigger: SyncTrigger = SyncTrigger.FOREGROUND) {
        coordinator.sync(trigger)
    }
}
