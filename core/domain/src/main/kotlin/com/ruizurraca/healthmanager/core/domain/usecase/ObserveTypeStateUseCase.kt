package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * One type's sync state for a detail screen (P16-26): its phase and last error, so a detail can say
 * "not synced" or "failed" instead of "no records". `null` means the type has never written a state.
 */
class ObserveTypeStateUseCase(
    private val syncRepository: SyncRepository,
) {
    operator fun invoke(type: HealthDataType): Flow<TypeSyncState?> =
        syncRepository.observeTypeStates().map { it[type] }.distinctUntilChanged()
}
