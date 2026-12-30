package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.usecase.QuietRefreshPolicy
import com.ruizurraca.healthmanager.core.domain.usecase.SurfaceCache
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import java.time.Clock
import javax.inject.Inject

/**
 * The running visual of one surface (P17-01/P17-02), shared by the six lists and the five detail
 * screens: `QuietRefreshPolicy.showRunning` over that type's own persisted success. The one-minute
 * tick re-evaluates the age without waiting for an upstream emission, so the seven-day boundary is
 * elapsed time and not just the last change.
 */
class SurfaceRunning
    @Inject
    constructor(
        private val syncRepository: SyncRepository,
        private val clock: Clock,
        private val ticks: Flow<Unit>,
    ) {
        fun running(
            type: HealthDataType,
            cached: Flow<Boolean>,
        ): Flow<Boolean> =
            combine(
                syncRepository.status,
                syncRepository.observeTypeStates(),
                cached,
                ticks.onStart { emit(Unit) },
            ) { status, states, cacheExists, _ ->
                val state = states[type]
                QuietRefreshPolicy.showRunning(
                    status = status,
                    cache = SurfaceCache(exists = cacheExists, lastSuccessAt = state?.lastSuccessAt),
                    clock = clock,
                )
            }.distinctUntilChanged()
    }
