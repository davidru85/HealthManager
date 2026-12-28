package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.metrics.ui.requestManualSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

/**
 * The steps list state. `init` never starts a sync: the process-level trigger owns that. The refresh
 * button is the user's explicit request and calls [RequestSyncUseCase] once per accepted click.
 */
@HiltViewModel
class StepsListViewModel
    @Inject
    constructor(
        private val loadOlderHistory: com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase,
        private val historyAccessResult: com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase,
        observeLoadOlder: com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase,
        observeList: ObserveStepsListUseCase,
        observeSyncStatus: ObserveSyncStatusUseCase,
        private val requestSync: RequestSyncUseCase,
        formatters: Formatters,
        private val mapperToday: @JvmSuppressWildcards () -> LocalDate,
    ) : ViewModel() {
        /** Recomputed per emission so a midnight rollover moves "today" without recreating the ViewModel. */
        private val lists = observeList()

        val state: StateFlow<MetricsUiState<StepsListContent>> =
            lists
                .map { card -> StepsListStateMapper(formatters, mapperToday()).map(card) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

        /** True while a sync is running, which is what the header's progress line reads. */
        val running: StateFlow<Boolean> =
            observeSyncStatus()
                .map { it is SyncStatus.Running }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = false,
                )

        /** ADR-030: how far this type's full-history import has got, so the list can say so. */
        val importProgress: StateFlow<com.ruizurraca.healthmanager.core.model.ImportProgress?> =
            lists
                .map { it.importProgress }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
                )

        /** ADR-032: whether the footer shows a button, the access prompt, a spinner or nothing. */
        val loadOlder: StateFlow<com.ruizurraca.healthmanager.core.model.LoadOlderState> =
            observeLoadOlder(HealthDataType.STEPS)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
                )

        fun onLoadOlder() {
            loadOlderHistory(HealthDataType.STEPS)
        }

        fun onAccessResult() {
            historyAccessResult(HealthDataType.STEPS)
        }

        /** One trigger per accepted click; the coordinator joins a run already in flight. */
        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
