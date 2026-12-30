package com.ruizurraca.healthmanager.feature.sleep.sleep

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateRangeUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardMapper
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardUi
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.ui.hasCachedContent
import com.ruizurraca.healthmanager.core.ui.requestManualSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The night detail state. A detail is opened for one id, so the flow is bound at construction; an id
 * that no longer resolves emits null, not an error.
 */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class SleepDetailViewModel
    @Inject
    constructor(
        private val observeDetail: ObserveSleepDetailUseCase,
        private val requestSync: RequestSyncUseCase,
        private val detailMapper: SleepDetailMapper,
        private val observeHeartRateRange: ObserveHeartRateRangeUseCase,
        private val heartRateMapper: HeartRateChartCardMapper,
        private val syncDeps: com.ruizurraca.healthmanager.core.ui.DetailSyncDeps,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val sessionId: String = savedState.get<String>("sessionId").orEmpty()

        val state: StateFlow<MetricsUiState<SleepDetailUi?>> =
            com.ruizurraca.healthmanager.core.ui
                .detailStateFlow(
                    content = observeDetail(sessionId).map { detail -> detail?.let { detailMapper.map(it) } },
                    typeState = syncDeps.state(com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP),
                ).stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

        /** The night's own interval; the card is absent when nothing was recorded inside it. */
        val heartRate: StateFlow<HeartRateChartCardUi?> =
            observeDetail(sessionId)
                .flatMapLatest { detail ->
                    if (detail == null) {
                        flowOf(null)
                    } else {
                        observeHeartRateRange(
                            detail.start,
                            detail.end,
                            detail.startOffsetSeconds,
                            detail.endOffsetSeconds,
                        ).map { range ->
                            range?.let { heartRateMapper.map(it) }
                        }
                    }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
                )

        /**
         * P17-02: the shared progress line. Automatic runs stay silent over a recent cache (P17-01);
         * a sync the user started from this screen's refresh or retry always shows it.
         */
        val progress: StateFlow<Boolean> =
            syncDeps
                .running(
                    com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP,
                    state.map { it.hasCachedContent },
                ).stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = false,
                )

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
