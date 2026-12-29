package com.ruizurraca.healthmanager.feature.exercise.exercise

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailPhase
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailState
import java.time.Duration

/** One label/value pair of the summary card. */
data class ExerciseDetailRow(
    val labelKey: Int,
    val value: String,
)

/** The detail's pure data: the header, the summary rows and the origin line. */
data class ExerciseDetailUi(
    val phase: ExerciseDetailPhase,
    val date: String?,
    val type: String?,
    val range: String?,
    val rows: List<ExerciseDetailRow>,
    val origin: String?,
)

/**
 * The detail's mapping: dates in each timestamp's own offset, the session's duration, and the
 * origin already resolved by the port. A missing session keeps the phase so the screen shows the
 * header plus `No records` instead of an error.
 */
class ExerciseDetailMapper(
    private val formatters: Formatters,
    private val dates: DateFormatters,
    private val rowLabels: ExerciseDetailRowLabels,
) {
    fun map(state: ExerciseDetailState): ExerciseDetailUi {
        val session = state.session
        if (session == null) {
            return ExerciseDetailUi(
                phase = ExerciseDetailPhase.NO_DATA,
                date = null,
                type = null,
                range = null,
                rows = emptyList(),
                origin = null,
            )
        }
        return ExerciseDetailUi(
            phase = state.phase,
            date = dates.longDate(session.start, session.startOffsetSeconds),
            type = state.typeLabel,
            range =
                "${dates.time(session.start, session.startOffsetSeconds)} - " +
                    "${dates.time(session.end, session.endOffsetSeconds)}",
            rows =
                listOf(
                    ExerciseDetailRow(rowLabels.type(), state.typeLabel),
                    ExerciseDetailRow(
                        rowLabels.duration(),
                        formatters.formatDuration(Duration.between(session.start, session.end)),
                    ),
                    ExerciseDetailRow(rowLabels.start(), dates.time(session.start, session.startOffsetSeconds)),
                    ExerciseDetailRow(rowLabels.end(), dates.time(session.end, session.endOffsetSeconds)),
                ),
            origin = state.sourceLabel,
        )
    }
}
