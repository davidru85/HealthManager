package com.ruizurraca.healthmanager.feature.steps

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.StepsSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.TypePhase
import java.time.LocalDate

/**
 * Pure mapping from the domain summary to what the card draws. The seven entries always exist:
 * a missing day is a null value with a label, never a zero bar, because "no data" and "0 steps" are
 * different facts and the design requires them to look different.
 */
class StepsCardMapper(
    private val formatters: Formatters,
    private val today: LocalDate,
) {
    fun map(card: TypeCard<StepsSummary>): StepsCardUiState {
        val content = card.content
        return when (card.phase) {
            // NEVER_SYNCED with no content is the first emission: the card owns its loading state.
            TypePhase.NEVER_SYNCED ->
                if (content ==
                    null
                ) {
                    StepsCardUiState.Loading
                } else {
                    StepsCardUiState.Content(toContent(content))
                }
            TypePhase.PERMISSION_MISSING ->
                StepsCardUiState.PermissionMissing(cached = content?.let { toContent(it) })
            TypePhase.IMPORTING -> {
                val progress = card.importProgress
                if (progress == null) {
                    if (content == null) StepsCardUiState.NoData else StepsCardUiState.Content(toContent(content))
                } else {
                    StepsCardUiState.Importing(progress, content?.let { toContent(it) })
                }
            }
            TypePhase.UP_TO_DATE, TypePhase.FAILED ->
                if (content == null) StepsCardUiState.NoData else StepsCardUiState.Content(toContent(content))
        }
    }

    private fun toContent(summary: StepsSummary): StepsContent {
        val byDate = summary.recent.associateBy { it.date }
        val week =
            (WEEK - 1 downTo 0).map { offset ->
                val date = today.minusDays(offset.toLong())
                StepsWeekDay(
                    label = formatters.dayLabel(date),
                    steps = byDate[date]?.let { formatters.formatSteps(it.total) },
                    isToday = date == today,
                )
            }
        val todayTotal = summary.today?.total
        return StepsContent(
            value = todayTotal?.let { formatters.formatSteps(it) } ?: NO_VALUE,
            caption = CAPTION,
            week = week,
            accessibilityValue = todayTotal?.let { formatters.formatSteps(it) } ?: NO_DATA_ACCESSIBILITY,
        )
    }

    private companion object {
        const val WEEK = 7
        const val NO_VALUE = "--"
        const val CAPTION = "Today"
        const val NO_DATA_ACCESSIBILITY = "No data"
    }
}
