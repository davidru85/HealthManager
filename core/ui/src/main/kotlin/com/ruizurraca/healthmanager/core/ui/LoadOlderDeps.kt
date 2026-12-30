package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.usecase.FreshnessOfListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.QuietRefreshPolicy
import com.ruizurraca.healthmanager.core.domain.usecase.SurfaceCache
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import java.time.Clock
import javax.inject.Inject

/**
 * The shared dependencies every list ViewModel needs for its footer and header, in one injected
 * value: a sixth constructor parameter per ViewModel is what pushed `WeightListViewModel` past the
 * argument limit, and these always travel together.
 *
 * The running flag is **this type's** quiet refresh (P17-01): it is true only while a sync runs and
 * this type's Room cache is not recent, so one type's freshness never hides another's indicator.
 */
class LoadOlderDeps
    @Inject
    constructor(
        private val observeLoadOlder: ObserveLoadOlderUseCase,
        private val loadOlderHistory: LoadOlderHistoryUseCase,
        private val historyAccessResult: HistoryAccessResultUseCase,
        private val syncRepository: SyncRepository,
        private val freshnessOfList: FreshnessOfListUseCase,
        private val clock: Clock,
        /** The one-minute tick every list and the dashboard share; injected so no list starts a timer. */
        private val ticks: Flow<Unit>,
    ) {
        fun freshness(type: HealthDataType): Flow<Freshness?> = freshnessOfList(type)

        /**
         * Whether the surface shows its running visual: `SyncStatus.Running` with no recent cache of
         * that type. Cache presence comes from [cached] for the same type, never from another type.
         */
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

        fun observe(type: HealthDataType): Flow<LoadOlderState> = observeLoadOlder(type)

        fun load(type: HealthDataType) = loadOlderHistory(type)

        fun accessResult(type: HealthDataType) = historyAccessResult(type)
    }
