package com.ruizurraca.healthmanager.feature.metrics.sleep

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.SleepListContent
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import javax.inject.Inject

/**
 * Maps the list's domain content to what the screen draws. The chrome (freshness) travels with the
 * state because the header is part of the same list.
 */
class SleepListStateMapper
    @Inject
    constructor(
        private val formatters: Formatters,
        private val dates: DateFormatters,
    ) {
        private val mapper = SleepListMapper(formatters, dates)

        fun map(card: TypeCard<SleepListContent>): MetricsUiState<SleepListUi> {
            val content = card.content
            if (content == null) {
                return when (card.phase) {
                    TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = null)
                    TypePhase.NEVER_SYNCED, TypePhase.IMPORTING -> MetricsUiState.NoData
                    TypePhase.UP_TO_DATE, TypePhase.FAILED -> MetricsUiState.NoData
                }
            }
            val ui = mapper.map(content)
            return when (card.phase) {
                TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = ui)
                else -> MetricsUiState.Content(ui)
            }
        }
    }
