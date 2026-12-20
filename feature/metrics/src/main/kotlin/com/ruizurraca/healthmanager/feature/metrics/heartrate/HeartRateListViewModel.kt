package com.ruizurraca.healthmanager.feature.metrics.heartrate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The heart-rate list state. */
class HeartRateListViewModel
    @Inject
    constructor(
        observeList: ObserveHeartRateListUseCase,
        private val requestSync: RequestSyncUseCase,
        formatters: Formatters,
        dates: DateFormatters,
        labels: HeartRateListLabels,
    ) : ViewModel() {
        private val mapper = HeartRateListMapper(formatters, dates, labels)

        val state: StateFlow<MetricsUiState<List<HeartRateListRow>>> =
            observeList()
                .map { card ->
                    val days = card.content
                    if (days == null) {
                        return@map when (card.phase) {
                            TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = null)
                            TypePhase.NEVER_SYNCED, TypePhase.IMPORTING, TypePhase.UP_TO_DATE, TypePhase.FAILED ->
                                MetricsUiState.NoData
                        }
                    }
                    val rows = mapper.rows(days)
                    when (card.phase) {
                        TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = rows)
                        else -> MetricsUiState.Content(rows)
                    }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

        fun refresh() {
            viewModelScope.launch { requestSync(SyncTrigger.MANUAL) }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
