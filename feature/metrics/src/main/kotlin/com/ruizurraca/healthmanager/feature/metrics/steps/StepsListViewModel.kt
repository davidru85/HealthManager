package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * The steps list state. `init` never starts a sync: the process-level trigger owns that. The refresh
 * button is the user's explicit request and calls [RequestSyncUseCase] once per accepted click.
 */
class StepsListViewModel(
    observeList: ObserveStepsListUseCase,
    observeSyncStatus: ObserveSyncStatusUseCase,
    private val requestSync: RequestSyncUseCase,
    formatters: Formatters,
    private val mapperToday: () -> LocalDate,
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

    /** One trigger per accepted click; the coordinator joins a run already in flight. */
    fun refresh() {
        viewModelScope.launch { requestSync(SyncTrigger.MANUAL) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
