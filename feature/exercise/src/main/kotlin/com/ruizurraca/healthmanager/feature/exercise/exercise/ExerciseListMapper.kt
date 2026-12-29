package com.ruizurraca.healthmanager.feature.exercise.exercise

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.ExerciseType

/** One list row: the resolved label, an optional title and the times. */
data class ExerciseListRow(
    val id: String,
    val typeLabel: String,
    val title: String?,
    val range: String,
)

/**
 * The exercise list's pure mapping. The raw `exerciseTypeCode` never leaves this class: it becomes
 * an [ExerciseType], and the screen turns that into a localised string through one exhaustive
 * `when`. The title appears only when it adds information: non-blank and different from the type.
 */
class ExerciseListMapper(
    private val dates: DateFormatters,
    /** The localised label the row will show; the title rule compares against exactly this text. */
    private val label: (ExerciseType) -> String,
) {
    fun rows(sessions: List<ExerciseSession>): List<ExerciseListRow> =
        sessions.map { session ->
            val type = ExerciseType.fromCode(session.exerciseTypeCode)
            ExerciseListRow(
                id = session.id,
                typeLabel = label(type),
                title = session.title?.takeIf { it.isNotBlank() && it != label(type) },
                range =
                    "${dates.shortDateTime(session.start, session.startOffsetSeconds)} " +
                        "\u2192 ${dates.shortDateTime(session.end, session.endOffsetSeconds)}",
            )
        }
}
