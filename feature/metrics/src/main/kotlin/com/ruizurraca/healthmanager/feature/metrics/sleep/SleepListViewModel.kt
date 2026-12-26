package com.ruizurraca.healthmanager.feature.metrics.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestFullHistoryUseCase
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
import javax.inject.Inject

/**
 * The sleep list state. `init` never starts a sync; the refresh button is the user's explicit request.
 */
@HiltViewModel
class SleepListViewModel
    @Inject
    constructor(
        observeList: ObserveSleepListUseCase,
        observeSyncStatus: ObserveSyncStatusUseCase,
        private val requestSync: RequestSyncUseCase,
        private val requestFullHistory: RequestFullHistoryUseCase,
        private val stateMapper: SleepListStateMapper,
    ) : ViewModel() {
        val state: StateFlow<MetricsUiState<SleepListUi>> =
            observeList()
                .map { card -> stateMapper.map(card) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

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
            observeList()
                .map { it.importProgress }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
                )

        /** Called by the route when the list is shown; a repeat call is a no-op in the data layer. */
        fun onOpened() {
            requestFullHistory(HealthDataType.SLEEP)
        }

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
