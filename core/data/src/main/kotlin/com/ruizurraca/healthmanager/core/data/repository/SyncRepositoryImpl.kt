package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The process-wide sync surface, and the only place the two sources of truth are joined:
 *
 * - `status` is pushed by the coordinator, which owns the throttle, the in-flight join and the
 *   failure classification. This class stores the last value; it decides nothing.
 * - `observeTypeStates` is read from Room, so a card's phase survives process death.
 *
 * A caller that never ran a sync sees `Idle(lastSuccessAt = null)`: the app never invents a
 * success it did not have.
 */
class SyncRepositoryImpl(
    private val coordinator: SyncCoordinator,
    private val typeStates: () -> Flow<Map<HealthDataType, TypeSyncState>>,
) : SyncRepository {
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle(lastSuccessAt = null))
    override val status: StateFlow<SyncStatus> = _status.asStateFlow()

    override fun observeTypeStates(): Flow<Map<HealthDataType, TypeSyncState>> = typeStates()

    override suspend fun sync(trigger: SyncTrigger): SyncReport =
        coordinator.sync(trigger) { status -> _status.value = status }
}
