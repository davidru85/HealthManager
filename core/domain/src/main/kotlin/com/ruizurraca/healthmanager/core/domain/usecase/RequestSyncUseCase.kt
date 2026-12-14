package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger

class RequestSyncUseCase(
    private val syncRepository: SyncRepository,
) {
    suspend operator fun invoke(trigger: SyncTrigger): SyncReport = syncRepository.sync(trigger)
}
