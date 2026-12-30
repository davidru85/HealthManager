package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * The process-wide sync surface, and the only place the two sources of truth are joined:
 *
 * - `status` is the coordinator's own flow: it owns the throttle, the in-flight join, the failure
 *   classification and the status every trigger publishes. This class stores nothing.
 * - `observeTypeStates` is read from Room, so a card's phase survives process death.
 *
 * A caller that never ran a sync sees `Idle(lastSuccessAt = null)`: the app never invents a
 * success it did not have.
 */
class SyncRepositoryImpl(
    private val coordinator: SyncCoordinator,
    private val typeStates: () -> Flow<Map<HealthDataType, TypeSyncState>>,
) : SyncRepository {
    override val status: StateFlow<SyncStatus> = coordinator.status

    override fun observeTypeStates(): Flow<Map<HealthDataType, TypeSyncState>> = typeStates()

    /**
     * P17-02: every call through the repository comes from a sync control (dashboard, lists, details,
     * Settings), so it is marked user-requested. The coordinator's automatic triggers (foreground,
     * periodic, permission grant) and history's "Load more" call the coordinator directly.
     */
    override suspend fun sync(trigger: SyncTrigger): SyncReport =
        coordinator.sync(trigger, userRequested = trigger == SyncTrigger.MANUAL)
}
