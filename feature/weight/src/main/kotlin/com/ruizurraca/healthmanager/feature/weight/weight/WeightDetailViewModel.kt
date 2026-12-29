package com.ruizurraca.healthmanager.feature.weight.weight

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightDetailUseCase
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.ui.requestManualSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** The weight entry detail; the unit system comes from settings, as the list does. */
@HiltViewModel
class WeightDetailViewModel
    @Inject
    constructor(
        observeDetail: ObserveWeightDetailUseCase,
        formatters: Formatters,
        dates: DateFormatters,
        private val unitsInput: WeightUnitsInput,
        labels: WeightDetailLabels,
        private val observeTypeState: com.ruizurraca.healthmanager.core.domain.usecase.ObserveTypeStateUseCase,
        private val requestSync: com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val mapper = WeightDetailMapper(formatters, dates, labels)
        private val id: String? = savedState.get<String>("weightId")

        val state: StateFlow<MetricsUiState<WeightDetailUi>> =
            if (id == null) {
                kotlinx.coroutines.flow.flowOf(MetricsUiState.NoData)
            } else {
                com.ruizurraca.healthmanager.core.ui.detailStateFlow(
                    content =
                        combine(observeDetail(id), unitsInput.settings.settings) { detail, appSettings ->
                            detail?.let {
                                val system =
                                    unitsInput.units.resolve(
                                        appSettings.unitsOverride,
                                        unitsInput.localeProvider.region(),
                                    )
                                mapper.map(it, system)
                            }
                        },
                    typeState = observeTypeState(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT),
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = MetricsUiState.Loading,
            )

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
