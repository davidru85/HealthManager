package com.ruizurraca.healthmanager.feature.metrics.weight

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightDetailUseCase
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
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
        unitSystem: UnitSystemResolver,
        localeProvider: LocaleProvider,
        settings: SettingsRepository,
        labels: WeightDetailLabels,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val mapper = WeightDetailMapper(formatters, dates, labels)
        private val id: String? = savedState.get<String>("weightId")

        val state: StateFlow<MetricsUiState<WeightDetailUi>> =
            if (id == null) {
                kotlinx.coroutines.flow.flowOf(MetricsUiState.NoData)
            } else {
                combine(observeDetail(id), settings.settings) { detail, appSettings ->
                    if (detail == null) {
                        MetricsUiState.NoData
                    } else {
                        val system = unitSystem.resolve(appSettings.unitsOverride, localeProvider.region())
                        MetricsUiState.Content(mapper.map(detail, system))
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = MetricsUiState.Loading,
            )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
