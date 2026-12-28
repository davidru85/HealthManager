package com.ruizurraca.healthmanager.feature.metrics.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.ExerciseSession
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

/**
 * The exercise list state. The label resolver is injected so the mapper's title rule compares
 * against the same text the row shows; the screen owns the resource strings.
 */
@HiltViewModel
class ExerciseListViewModel
    @Inject
    constructor(
        private val loadOlderHistory: com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase,
        private val historyAccessResult: com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase,
        observeLoadOlder: com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase,
        observeList: ObserveExerciseListUseCase,
        private val requestSync: RequestSyncUseCase,
        private val dates: DateFormatters,
        private val labels: ExerciseTypeLabels,
    ) : ViewModel() {
        private val mapper = ExerciseListMapper(dates, labels::label)

        val state: StateFlow<MetricsUiState<List<ExerciseListRow>>> =
            observeList()
                .map { card -> card.toState() }
                .stateIn(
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

        /** ADR-032: whether the footer offers the next depth, asks for access, spins, or is absent. */
        val loadOlder: StateFlow<com.ruizurraca.healthmanager.core.model.LoadOlderState> =
            observeLoadOlder(HealthDataType.EXERCISE)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
                )

        fun onLoadOlder() {
            loadOlderHistory(HealthDataType.EXERCISE)
        }

        fun onAccessResult() {
            historyAccessResult(HealthDataType.EXERCISE)
        }

        fun refresh() {
            requestManualSync(requestSync)
        }

        private fun TypeCard<List<ExerciseSession>>.toState(): MetricsUiState<List<ExerciseListRow>> {
            val sessions = content
            if (sessions == null) {
                return when (phase) {
                    TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = null)
                    TypePhase.NEVER_SYNCED, TypePhase.IMPORTING, TypePhase.UP_TO_DATE, TypePhase.FAILED ->
                        MetricsUiState.NoData
                }
            }
            val rows = mapper.rows(sessions)
            return when (phase) {
                TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = rows)
                else -> MetricsUiState.Content(rows)
            }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
