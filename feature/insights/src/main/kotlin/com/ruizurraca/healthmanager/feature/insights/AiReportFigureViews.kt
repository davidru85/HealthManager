package com.ruizurraca.healthmanager.feature.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.ui.MetricsLabeledBarChart
import com.ruizurraca.healthmanager.core.ui.MetricsTrendChart
import com.ruizurraca.healthmanager.core.ui.exerciseTypeLabel

private const val PERCENT = 100f

@Composable
internal fun Tile(
    tile: AiTile,
    shape: Shape,
) {
    HmCard(tag = "ai.report.tile", shape = shape) {
        Caption(stringResource(tile.label))
        val value =
            when (val shown = tile.value) {
                is AiValue.Text -> shown.text
                is AiValue.Exercise -> exerciseTypeLabel(shown.type)
            }
        Text(text = value, style = HmType.listValue, color = MaterialTheme.colorScheme.onSurface)
        tile.difference?.let { difference ->
            val words = stringResource(difference.words, difference.amount)
            val arrow =
                when (difference.up) {
                    true -> "▲ "
                    false -> "▼ "
                    null -> ""
                }
            // The arrow is decoration: a screen reader hears the sentence alone.
            Caption(arrow + words, Modifier.semantics { contentDescription = words })
        }
    }
}

@Composable
internal fun Chart(
    chart: AiChart,
    accent: AccentKey,
    shape: Shape,
) {
    val title = stringResource(chart.title)
    HmCard(tag = "ai.report.chart", shape = shape) {
        Heading(title)
        when (chart) {
            is AiChart.Bars ->
                MetricsLabeledBarChart(
                    bars = chart.bars,
                    description =
                        chart.bars.joinToString(prefix = "$title. ") { "${it.label}: ${it.valueLabel ?: it.value}" },
                    accent = accent,
                )
            is AiChart.Line ->
                MetricsTrendChart(
                    points = chart.points,
                    yMin = chart.min,
                    yMax = chart.max,
                    yLabels = chart.yLabels,
                    xLabels = chart.xLabels,
                    description = "$title. ${chart.yLabels.first()} – ${chart.yLabels.last()}",
                    accent = accent,
                )
            is AiChart.Stages -> chart.shares.forEach { Stage(it, accent) }
        }
    }
}

@Composable
private fun Stage(
    share: AiStageShare,
    accent: AccentKey,
) {
    val name = stringResource(share.group.label())
    val text =
        share.usualPercent?.let { stringResource(R.string.ai_stage_with_usual, name, share.percent, it) }
            ?: stringResource(R.string.ai_stage, name, share.percent)
    Column(verticalArrangement = Arrangement.spacedBy(HmSpacing.halfStep)) {
        Body(text)
        Share(share.percent, accent, alpha = 1f)
        share.usualPercent?.let { Share(it, accent, alpha = USUAL_ALPHA) }
    }
}

@Composable
private fun Share(
    percent: Int,
    accent: AccentKey,
    alpha: Float,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth((percent / PERCENT).coerceIn(0f, 1f))
                .height(HmShape.legendSwatch)
                .background(hmAccent(accent).copy(alpha = alpha), MaterialTheme.shapes.small),
    )
}

private const val USUAL_ALPHA = 0.4f

internal fun SleepStageGroup.label(): Int =
    when (this) {
        SleepStageGroup.AWAKE -> R.string.ai_stage_awake
        SleepStageGroup.REM -> R.string.ai_stage_rem
        SleepStageGroup.LIGHT -> R.string.ai_stage_light
        SleepStageGroup.DEEP -> R.string.ai_stage_deep
    }
