package com.ruizurraca.healthmanager.feature.sleep

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.SleepSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.SleepStageType
import com.ruizurraca.healthmanager.core.model.TypePhase
import java.time.Duration

/**
 * The sleep rules:
 *
 * - only the night whose wake date is today supplies the headline. A null headline renders `--`, never
 *   last night's stale value from an earlier wake date.
 * - stages appear only when every session reported them; a night without stages shows "no stage data"
 *   rather than zeros, which would read as "slept no deep sleep".
 * - naps are summed separately and never enter the asleep headline.
 */
class SleepCardMapper(
    private val formatters: Formatters,
) {
    fun map(card: TypeCard<SleepSummary>): SleepCardUiState {
        val content = card.content?.let { toContent(it) }
        return when (card.phase) {
            TypePhase.PERMISSION_MISSING -> SleepCardUiState.PermissionMissing(cached = content)
            // Saved data stays on screen exactly as it is while the import runs behind it.
            TypePhase.IMPORTING -> importingOf(card, content)

            TypePhase.FAILED ->
                content?.let { SleepCardUiState.Content(it) }
                    ?: SleepCardUiState.Failed(
                        card.lastError ?: com.ruizurraca.healthmanager.core.model.SyncFailure
                            .Unexpected("Unknown"),
                    )
            TypePhase.NEVER_SYNCED ->
                content?.let { SleepCardUiState.Content(it) } ?: SleepCardUiState.NotSynced
            TypePhase.UP_TO_DATE ->
                content?.let { SleepCardUiState.Content(it) } ?: SleepCardUiState.NoData
        }
    }

    private fun toContent(summary: SleepSummary): SleepContent? {
        val night = summary.lastNight
        val naps = summary.napsToday
        if (night == null && naps.isEmpty()) return null
        return SleepContent(
            asleep = night?.let { formatters.formatDuration(it.asleep) },
            stages =
                night?.takeIf { it.hasStages }?.let {
                    SleepStages(
                        deep = formatters.formatDuration(it.stageTotals[SleepStageType.DEEP] ?: Duration.ZERO),
                        rem = formatters.formatDuration(it.stageTotals[SleepStageType.REM] ?: Duration.ZERO),
                    )
                },
            naps =
                if (naps.isEmpty()) {
                    null
                } else {
                    NapSummary(
                        count = naps.size,
                        totalDuration =
                            formatters.formatDuration(
                                naps.map { it.duration }.fold(Duration.ZERO) { a, b -> a.plus(b) },
                            ),
                    )
                },
        )
    }

    private fun importingOf(
        card: TypeCard<SleepSummary>,
        content: SleepContent?,
    ): SleepCardUiState =
        content?.let { SleepCardUiState.Content(it) }
            ?: card.importProgress?.let { SleepCardUiState.Importing(it, null) }
            ?: SleepCardUiState.Loading
}
