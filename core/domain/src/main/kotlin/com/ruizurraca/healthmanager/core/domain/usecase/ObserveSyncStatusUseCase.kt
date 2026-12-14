package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.SyncStatus
import kotlinx.coroutines.flow.Flow

class ObserveSyncStatusUseCase(
    private val syncRepository: SyncRepository,
) {
    operator fun invoke(): Flow<SyncStatus> = syncRepository.status
}
