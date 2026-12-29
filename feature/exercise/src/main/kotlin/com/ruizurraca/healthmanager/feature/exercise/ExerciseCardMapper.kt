package com.ruizurraca.healthmanager.feature.exercise

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.TypePhase
import java.time.Duration

/**
 * The exercise rules:
 *
 * - the headline is today's session count, grouped like any integer. It is not the seven-day count,
 *   which the reference screenshot used.
 * - the latest session comes from `recent`, newest first, and is not a count.
 * - an unknown code resolves to OTHER for the label; the screen maps the enum exhaustively.
 */
class ExerciseCardMapper(
    private val formatters: Formatters,
) {
    fun map(card: TypeCard<ExerciseSummary>): ExerciseCardUiState {
        val content = card.content?.let { toContent(it) }
        return when (card.phase) {
            TypePhase.PERMISSION_MISSING -> ExerciseCardUiState.PermissionMissing(cached = content)
            // Saved data stays on screen exactly as it is while the import runs behind it.
            TypePhase.IMPORTING -> importingOf(card, content)

            TypePhase.FAILED ->
                content?.let { ExerciseCardUiState.Content(it) }
                    ?: ExerciseCardUiState.Failed(
                        card.lastError ?: com.ruizurraca.healthmanager.core.model.SyncFailure
                            .Unexpected("Unknown"),
                    )
            TypePhase.NEVER_SYNCED ->
                content?.let { ExerciseCardUiState.Content(it) } ?: ExerciseCardUiState.NotSynced
            TypePhase.UP_TO_DATE ->
                content?.let { ExerciseCardUiState.Content(it) } ?: ExerciseCardUiState.NoData
        }
    }

    private fun toContent(summary: ExerciseSummary): ExerciseContent? {
        if (summary.today.isEmpty() && summary.recent.isEmpty()) return null
        val latest = summary.recent.firstOrNull()
        return ExerciseContent(
            // Today with no session is a real zero, not "no data".
            todayCount = formatters.formatSteps(summary.today.size.toLong()),
            latest =
                latest?.let {
                    LatestExercise(
                        type = ExerciseType.fromCode(it.exerciseTypeCode),
                        duration = formatters.formatDuration(Duration.between(it.start, it.end)),
                    )
                },
        )
    }

    private fun importingOf(
        card: TypeCard<ExerciseSummary>,
        content: ExerciseContent?,
    ): ExerciseCardUiState =
        content?.let { ExerciseCardUiState.Content(it) }
            ?: card.importProgress?.let { ExerciseCardUiState.Importing(it, null) }
            ?: ExerciseCardUiState.Loading
}
