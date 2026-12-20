package com.ruizurraca.healthmanager.feature.metrics.steps

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import java.time.Instant
import java.time.LocalDate

/**
 * What the steps list renders. The chrome data (progress, freshness, import progress) travels with
 * the content because the header is part of the same list, not a second top bar.
 */
data class StepsListContent(
    val rows: List<StepsListRow>,
    val phase: TypePhase,
    val importProgress: ImportProgress?,
    val lastSuccessAt: Instant?,
)

class StepsListStateMapper(
    private val formatters: Formatters,
    private val today: LocalDate,
) {
    private val rows = StepsListMapper(formatters, today)

    fun map(card: TypeCard<List<DailySteps>>): MetricsUiState<StepsListContent> {
        val days = card.content
        if (days == null) {
            // No rows: only the phase decides whether that is "nothing yet" or "permission gone".
            return when (card.phase) {
                TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = null)
                TypePhase.NEVER_SYNCED, TypePhase.IMPORTING -> MetricsUiState.NoData
                TypePhase.UP_TO_DATE, TypePhase.FAILED -> MetricsUiState.NoData
            }
        }
        val content =
            StepsListContent(
                rows = rows.rows(days),
                phase = card.phase,
                importProgress = card.importProgress,
                lastSuccessAt = card.lastSuccessAt,
            )
        return when (card.phase) {
            TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(cached = content)
            else -> MetricsUiState.Content(content)
        }
    }
}
