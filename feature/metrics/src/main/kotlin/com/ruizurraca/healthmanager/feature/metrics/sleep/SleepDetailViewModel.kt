package com.ruizurraca.healthmanager.feature.metrics.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The night detail state. A detail is opened for one id, so the flow is bound at construction; an id
 * that no longer resolves emits null, not an error.
 */
class SleepDetailViewModel
    @Inject
    constructor(
        private val observeDetail: ObserveSleepDetailUseCase,
        private val requestSync: RequestSyncUseCase,
        private val detailMapper: SleepDetailMapper,
        sessionId: String,
    ) : ViewModel() {
        val state: StateFlow<MetricsUiState<SleepDetailUi?>> =
            observeDetail(sessionId)
                .map { detail -> detail?.let { MetricsUiState.Content(detailMapper.map(it)) } ?: MetricsUiState.NoData }
                .stateIn(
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
