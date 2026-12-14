package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ObserveImportProgressUseCase(
    private val syncRepository: SyncRepository,
) {
    operator fun invoke(): Flow<Map<HealthDataType, ImportProgress>> =
        syncRepository
            .observeTypeStates()
            .map { states ->
                val importing = states.filterValues { it.phase == TypePhase.IMPORTING }
                buildMap {
                    importing.forEach { (type, state) ->
                        state.importProgress?.let { put(type, it) }
                    }
                }
            }.distinctUntilChanged()
}
