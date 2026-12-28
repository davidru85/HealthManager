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
            TypePhase.IMPORTING ->
                content?.let { CaloriesCardUiState.Content(it) }
                    ?: CaloriesCardUiState.Importing(
                        progress = card.importProgress ?: return CaloriesCardUiState.Loading,
                        content = null,
                    )

            TypePhase.FAILED -> content?.let { CaloriesCardUiState.Content(it) } ?: CaloriesCardUiState.NoData
            TypePhase.NEVER_SYNCED, TypePhase.UP_TO_DATE ->
                content?.let { CaloriesCardUiState.Content(it) } ?: CaloriesCardUiState.NoData
        }
    }

    private fun toContent(summary: CaloriesSummary): CaloriesContent =
        CaloriesContent(
            total = summary.today?.totalKcal?.let { formatters.formatKcal(it) },
            active = summary.today?.activeKcal?.let { formatters.formatKcal(it) },
        )
}
