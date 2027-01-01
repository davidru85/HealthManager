package com.ruizurraca.healthmanager.feature.insights

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmHeroCard
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.shape
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiImprovement
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent

/** The report of `docs/tasks/P19.md` §17.3: the assessment first, then everything else as one segmented list. */
@Composable
internal fun AiReportCards(
    report: AiReport,
    figures: AiReportFigures,
) {
    Assessment(report.content, figures.accent)
    Details(report.content, figures)
    Caption(stringResource(R.string.ai_disclaimer))
    Caption("${report.provider.displayName()} · ${report.model}", Modifier.testTag("ai.report.writer"))
}

@Composable
private fun Assessment(
    content: AiReportContent,
    accent: AccentKey,
) {
    HmHeroCard(accent = accent, tag = "ai.report.hero") {
        Heading(content.headline)
        Body(content.assessment)
        Points(R.string.ai_went_well, content.wentWell.map { AiImprovement(it.title, it.text, advice = "") })
        Points(R.string.ai_to_improve, content.toImprove)
    }
}

@Composable
private fun Points(
    @StringRes heading: Int,
    points: List<AiImprovement>,
) {
    if (points.isEmpty()) return
    Column(
        modifier = Modifier.padding(top = HmSpacing.cardGap),
        verticalArrangement = Arrangement.spacedBy(HmSpacing.grid),
    ) {
        Heading(stringResource(heading))
        points.forEach { point ->
            Column(verticalArrangement = Arrangement.spacedBy(HmSpacing.halfStep)) {
                if (point.title.isNotBlank()) Label(point.title)
                Body(point.text)
                if (point.advice.isNotBlank()) {
                    Caption(stringResource(R.string.ai_how_to_improve))
                    Body(point.advice)
                }
            }
        }
    }
}

/** The figures, the chart and the model's details: items of one group, `groupGap` apart. */
@Composable
private fun Details(
    content: AiReportContent,
    figures: AiReportFigures,
) {
    val reference = content.reference
    val missing = content.missing
    val items =
        buildList<@Composable (Shape) -> Unit> {
            figures.tiles.forEach { tile -> add { Tile(tile, it) } }
            figures.chart?.let { chart -> add { Chart(chart, figures.accent, it) } }
            content.findings.forEach { finding -> add { Finding(finding, it) } }
            if (reference != null) {
                add { shape ->
                    HmCard(tag = "ai.report.reference", shape = shape) {
                        Heading(stringResource(R.string.ai_general_guidance))
                        Body(reference)
                    }
                }
            }
            if (missing != null) add { HmCard(tag = "ai.report.missing", shape = it) { Body(missing) } }
        }
    Column(verticalArrangement = Arrangement.spacedBy(HmSpacing.groupGap)) {
        items.forEachIndexed { index, item -> item(hmGroupPosition(index, items.size).shape()) }
    }
}

@Composable
internal fun Heading(text: String) {
    Text(
        text = text,
        style = HmType.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
internal fun Body(text: String) {
    Text(text = text, style = HmType.body, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
internal fun Caption(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text = text, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

@Composable
private fun Label(text: String) {
    Text(text = text, style = HmType.statValue, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun Finding(
    finding: AiFinding,
    shape: Shape,
) {
    HmCard(tag = "ai.report.finding", shape = shape) {
        if (finding.title.isNotBlank()) Heading(finding.title)
        Body(finding.text)
        when (finding.versusUsual) {
            AiComparison.HIGHER -> R.string.ai_finding_higher
            AiComparison.SAME -> R.string.ai_finding_same
            AiComparison.LOWER -> R.string.ai_finding_lower
            AiComparison.UNKNOWN -> null
        }?.let { Caption(stringResource(it)) }
    }
}
