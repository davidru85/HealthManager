package com.ruizurraca.healthmanager.feature.heartrate

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.HeartRateSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.TypePhase

/**
 * The heart-rate rules:
 *
 * - only `summary.today` supplies the headline. An older day must never be shown as today's average,
 *   so a missing today yields `--` rather than the most recent value.
 * - the range is rendered only when both bounds exist; a single bound uses its own copy so no
 *   separator is left dangling.
 * - daily summaries older than the retention window remain valid input; retention is not a filter.
 */
class HeartRateCardMapper(
    private val formatters: Formatters,
) {
    fun map(card: TypeCard<HeartRateSummary>): HeartRateCardUiState {
        val content = card.content?.let { toContent(it) }
        return when (card.phase) {
            TypePhase.PERMISSION_MISSING -> HeartRateCardUiState.PermissionMissing(cached = content)
            // Saved data stays on screen exactly as it is while the import runs behind it.
            TypePhase.IMPORTING -> importingOf(card, content)

            TypePhase.FAILED ->
                content?.let { HeartRateCardUiState.Content(it) }
                    ?: HeartRateCardUiState.Failed(
                        card.lastError ?: com.ruizurraca.healthmanager.core.model.SyncFailure
                            .Unexpected("Unknown"),
                    )
            TypePhase.NEVER_SYNCED ->
                content?.let { HeartRateCardUiState.Content(it) } ?: HeartRateCardUiState.NotSynced
            TypePhase.UP_TO_DATE ->
                content?.let { HeartRateCardUiState.Content(it) } ?: HeartRateCardUiState.NoData
        }
    }

    private fun toContent(summary: HeartRateSummary): HeartRateContent? {
        val today = summary.today
        if (today == null && summary.recent.isEmpty()) return null
        return HeartRateContent(
            average = today?.avgBpm?.let { formatters.formatBpm(it) },
            minimum = today?.minBpm?.let { formatters.formatBpm(it) },
            maximum = today?.maxBpm?.let { formatters.formatBpm(it) },
            resting = today?.restingBpm?.let { formatters.formatBpm(it) },
        )
    }

    private fun importingOf(
        card: TypeCard<HeartRateSummary>,
        content: HeartRateContent?,
    ): HeartRateCardUiState =
        content?.let { HeartRateCardUiState.Content(it) }
            ?: card.importProgress?.let { HeartRateCardUiState.Importing(it, null) }
            ?: HeartRateCardUiState.Loading
}
