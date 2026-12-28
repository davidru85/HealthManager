package com.ruizurraca.healthmanager.feature.metrics.ui

import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import kotlinx.coroutines.flow.Flow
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
    ) {
        fun observe(type: HealthDataType): Flow<LoadOlderState> = observeLoadOlder(type)

        fun load(type: HealthDataType) = loadOlderHistory(type)

        fun accessResult(type: HealthDataType) = historyAccessResult(type)
    }
