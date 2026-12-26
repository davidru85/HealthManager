package com.ruizurraca.healthmanager.feature.metrics.calories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestFullHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.metrics.ui.requestManualSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** The calories list state: no chart, no click, and an hour without either figure never appears. */
@HiltViewModel
class CaloriesListViewModel
    @Inject
    constructor(
        observeList: ObserveCaloriesListUseCase,
        private val requestSync: RequestSyncUseCase,
        private val requestFullHistory: RequestFullHistoryUseCase,
        private val mapper: CaloriesListMapper,
    ) : ViewModel() {
        val state: StateFlow<MetricsUiState<List<CaloriesHourRow>>> =
            observeList()
                .map { card ->
                    val hours = card.content
                    if (hours == null) {
                        return@map when (card.phase) {
                            TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = null)
                            TypePhase.NEVER_SYNCED, TypePhase.IMPORTING, TypePhase.UP_TO_DATE, TypePhase.FAILED ->
                                MetricsUiState.NoData
                        }
                    }
                    val rows = mapper.rows(hours)
                    when (card.phase) {
                        TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = rows)
                        else -> MetricsUiState.Content(rows)
                    }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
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
            requestFullHistory(HealthDataType.CALORIES)
        }

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
