package com.ruizurraca.healthmanager.feature.calories

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.CaloriesSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.TypePhase

/**
 * The rules the spec fixes:
 *
 * - total comes from `summary.today`; when null it renders `--`, never an older day's value.
 * - active is a secondary line. It is never promoted into the total and the two are never added.
 * - `NoData` only when there is no summary at all. A stored zero renders `0`, not `NoData`.
 */
class CaloriesCardMapper(
    private val formatters: Formatters,
) {
    fun map(card: TypeCard<CaloriesSummary>): CaloriesCardUiState {
        val content = card.content?.let { toContent(it) }
        return when (card.phase) {
            TypePhase.PERMISSION_MISSING -> CaloriesCardUiState.PermissionMissing(cached = content)
            // Saved data stays on screen exactly as it is while the import runs behind it.
            TypePhase.IMPORTING -> importingOf(card, content)

            TypePhase.FAILED -> content?.let { CaloriesCardUiState.Content(it) } ?: failedOf(card)
            TypePhase.NEVER_SYNCED ->
                content?.let { CaloriesCardUiState.Content(it) } ?: CaloriesCardUiState.NotSynced
            TypePhase.UP_TO_DATE ->
                content?.let { CaloriesCardUiState.Content(it) } ?: CaloriesCardUiState.NoData
        }
    }

    private fun importingOf(
        card: TypeCard<CaloriesSummary>,
        content: CaloriesContent?,
    ): CaloriesCardUiState =
        content?.let { CaloriesCardUiState.Content(it) }
            ?: card.importProgress?.let { CaloriesCardUiState.Importing(it, null) }
            ?: CaloriesCardUiState.Loading

    private fun failedOf(card: TypeCard<CaloriesSummary>): CaloriesCardUiState =
        CaloriesCardUiState.Failed(
            card.lastError ?: com.ruizurraca.healthmanager.core.model.SyncFailure
                .Unexpected("Unknown"),
        )

    private fun toContent(summary: CaloriesSummary): CaloriesContent =
        CaloriesContent(
            total = summary.today?.totalKcal?.let { formatters.formatKcal(it) },
            active = summary.today?.activeKcal?.let { formatters.formatKcal(it) },
        )
}
