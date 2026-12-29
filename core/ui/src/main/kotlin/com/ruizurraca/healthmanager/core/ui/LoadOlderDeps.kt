package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * The three use cases every list ViewModel needs for its footer, in one injected value: a sixth
 * constructor parameter per ViewModel is what pushed `WeightListViewModel` past the argument limit,
 * and the three always travel together.
 */
class LoadOlderDeps
    @Inject
    constructor(
        private val observeLoadOlder: ObserveLoadOlderUseCase,
        private val loadOlderHistory: LoadOlderHistoryUseCase,
        private val historyAccessResult: HistoryAccessResultUseCase,
        /** The sync's running flag every list header reads (P16-23). */
        private val observeSyncStatus: com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase,
        /** This type's age line, from the same tick the dashboard uses (P16-24). */
        private val freshnessOfList: com.ruizurraca.healthmanager.core.domain.usecase.FreshnessOfListUseCase,
    ) {
        fun freshness(type: HealthDataType): Flow<com.ruizurraca.healthmanager.core.domain.Freshness?> =
            freshnessOfList(type)

        fun running(): Flow<Boolean> =
            observeSyncStatus().map { it is com.ruizurraca.healthmanager.core.model.SyncStatus.Running }

        fun observe(type: HealthDataType): Flow<LoadOlderState> = observeLoadOlder(type)

        fun load(type: HealthDataType) = loadOlderHistory(type)

        fun accessResult(type: HealthDataType) = historyAccessResult(type)
    }
