package com.ruizurraca.healthmanager.feature.sleep.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.ui.hasCachedContent
import com.ruizurraca.healthmanager.core.ui.requestManualSync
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
        private val loadOlderDeps: com.ruizurraca.healthmanager.core.ui.LoadOlderDeps,
        observeList: ObserveSleepListUseCase,
        private val requestSync: RequestSyncUseCase,
        private val stateMapper: SleepListStateMapper,
    ) : ViewModel() {
        val state: StateFlow<MetricsUiState<SleepListUi>> =
            observeList()
                .map { card ->
                    when (card.phase) {
                        com.ruizurraca.healthmanager.core.model.TypePhase.PERMISSION_MISSING ->
                            com.ruizurraca.healthmanager.core.ui.MetricsUiState
                                .PermissionMissing(cached = null)
                        com.ruizurraca.healthmanager.core.model.TypePhase.FAILED ->
                            com.ruizurraca.healthmanager.core.ui.MetricsUiState.Failed(
                                cached = null,
                                reason =
                                    card.lastError
                                        ?: com.ruizurraca.healthmanager.core.model.SyncFailure
                                            .Unexpected("Unknown"),
                            )
                        com.ruizurraca.healthmanager.core.model.TypePhase.NEVER_SYNCED ->
                            com.ruizurraca.healthmanager.core.ui.MetricsUiState.NotSynced
                        else -> stateMapper.map(card)
                    }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

        /**
         * True while a sync runs **and** this type's cache is not recent: with a Room-backed result
         * refreshed under seven days ago the header shows no progress line (P17-01).
         */
        val running: StateFlow<Boolean> =
            loadOlderDeps
                .running(HealthDataType.SLEEP, state.map { it.hasCachedContent })
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = false,
                )

        /** P16-24: this type's own age, with the dashboard's words and 24-hour warning. */
        val freshness: StateFlow<com.ruizurraca.healthmanager.core.domain.Freshness?> =
            loadOlderDeps
                .freshness(com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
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

        /** ADR-032: whether the footer offers the next depth, asks for access, spins, or is absent. */
        val loadOlder: StateFlow<com.ruizurraca.healthmanager.core.model.LoadOlderState> =
            loadOlderDeps
                .observe(HealthDataType.SLEEP)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
                )

        fun onLoadOlder() {
            loadOlderDeps.load(HealthDataType.SLEEP)
        }

        fun onAccessResult() {
            loadOlderDeps.accessResult(HealthDataType.SLEEP)
        }

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
