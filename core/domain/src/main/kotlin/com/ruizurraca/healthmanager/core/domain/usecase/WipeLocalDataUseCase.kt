package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult

/** The wipe as the UI sees it: one call, one result, no intermediate state to model. */
class WipeLocalDataUseCase(
    private val repository: DataLifecycleRepository,
) {
    suspend operator fun invoke(): WipeResult = repository.wipeAllLocalData()
}
