package com.ruizurraca.healthmanager.feature.insights

import androidx.annotation.StringRes
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.ui.LabeledBar
import com.ruizurraca.healthmanager.core.ui.LinePoint
import kotlin.math.roundToLong

/** A figure's text: already formatted from the facts, or an exercise type named by the screen. */
sealed interface AiValue {
    data class Text(
        val text: String,
    ) : AiValue

    data class Exercise(
        val type: ExerciseType,
    ) : AiValue
}

/** Which way a figure differs, with the sentence that says it: never an arrow or a colour alone. */
data class AiDifference(
    val up: Boolean?,
    @param:StringRes val words: Int,
    val amount: String,
)

data class AiTile(
    @param:StringRes val label: Int,
    val value: AiValue,
    val difference: AiDifference? = null,
)

data class AiStageShare(
    val group: SleepStageGroup,
    val percent: Int,
    val usualPercent: Int?,
)

sealed interface AiChart {
    @get:StringRes
    val title: Int

    data class Bars(
        override val title: Int,
        val bars: List<LabeledBar>,
        /** What each bar is and its value, for a reader without the drawing (the exported file). */
        val rows: List<Pair<String, String>> =
            bars.map { it.label to (it.valueLabel ?: it.value?.roundToLong()?.toString() ?: "–") },
    ) : AiChart

    data class Line(
        override val title: Int,
        val points: List<LinePoint>,
        val min: Double,
        val max: Double,
        val yLabels: List<String>,
        val xLabels: List<String>,
        val rows: List<Pair<String, String>> = emptyList(),
    ) : AiChart

    data class Stages(
        override val title: Int,
        val shares: List<AiStageShare>,
    ) : AiChart
}

/** Everything on the report that the app states itself: it all comes from `AiReport.facts`. */
data class AiReportFigures(
    val accent: AccentKey = AccentKey.STEPS,
    val tiles: List<AiTile> = emptyList(),
    val chart: AiChart? = null,
)
