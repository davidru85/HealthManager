package com.ruizurraca.healthmanager.feature.metrics.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailPhase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateRangeUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateCardMapper
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateCardUi
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.metrics.ui.requestManualSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** The exercise detail state; the heart-rate card obeys P11-15's empty rule. */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseDetailViewModel
    @Inject
    constructor(
        private val observeDetail: ObserveExerciseDetailUseCase,
        private val observeHeartRateRange: ObserveHeartRateRangeUseCase,
        private val requestSync: RequestSyncUseCase,
        formatters: Formatters,
        dates: DateFormatters,
        rowLabels: ExerciseDetailRowLabels,
        private val heartRateMapper: HeartRateCardMapper,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val sessionId: String = savedState.get<String>("sessionId").orEmpty()

        private val mapper = ExerciseDetailMapper(formatters, dates, rowLabels)

        private val detail = observeDetail(sessionId)

        val state: StateFlow<MetricsUiState<ExerciseDetailUi?>> =
            detail
                .map { d ->
                    if (d.phase == ExerciseDetailPhase.NO_DATA) {
                        MetricsUiState.NoData
                    } else {
                        MetricsUiState.Content(mapper.map(d))
                    }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

        /** The session's own interval; absent when nothing was recorded inside it. */
        val heartRate: StateFlow<HeartRateCardUi?> =
            detail
                .flatMapLatest { d ->
                    val session = d.session
                    if (session == null) {
                        flowOf(null)
                    } else {
                        observeHeartRateRange(session.start, session.end).map { range ->
                            range?.let { heartRateMapper.map(it) }
                        }
                    }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
                )

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
