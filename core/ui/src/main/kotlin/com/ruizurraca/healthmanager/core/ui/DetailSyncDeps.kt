package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTypeStateUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * What a detail screen needs from the sync layer: its type's stored state (P16-26) and the shared
 * running line (P17-01/P17-02). They always travel together, and bundling them keeps each detail
 * ViewModel under the constructor-parameter limit.
 */
class DetailSyncDeps
    @Inject
    constructor(
        private val observeTypeState: ObserveTypeStateUseCase,
        private val surfaceRunning: SurfaceRunning,
    ) {
        fun state(type: HealthDataType): Flow<TypeSyncState?> = observeTypeState(type)

        fun running(
            type: HealthDataType,
            cached: Flow<Boolean>,
        ): Flow<Boolean> = surfaceRunning.running(type, cached)
    }
