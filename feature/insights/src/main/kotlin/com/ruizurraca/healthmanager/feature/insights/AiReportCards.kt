package com.ruizurraca.healthmanager.feature.insights

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmHeroCard
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiReport

/** The report of `docs/tasks/P19.md` §15, top to bottom: the model's words around the app's figures. */
@Composable
internal fun AiReportCards(
    report: AiReport,
    figures: AiReportFigures,
) {
    val content = report.content
    HmHeroCard(accent = figures.accent, tag = "ai.report.hero") {
        Heading(content.headline)
        Body(content.assessment)
        Points(R.string.ai_went_well, content.wentWell.map { Triple(it.title, it.text, "") })
        Points(R.string.ai_to_improve, content.toImprove.map { Triple(it.title, it.text, it.advice) })
    }
    figures.tiles.forEach { Tile(it) }
    figures.chart?.let { Chart(it, figures.accent) }
    content.findings.forEach { Finding(it) }
    content.reference?.let {
        HmCard(tag = "ai.report.reference") {
            Heading(stringResource(R.string.ai_general_guidance))
            Body(it)
        }
    }
    content.missing?.let { Caption(it) }
    Caption(stringResource(R.string.ai_disclaimer))
    Caption("${report.provider.displayName()} · ${report.model}", Modifier.testTag("ai.report.writer"))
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
private fun Finding(finding: AiFinding) {
    HmCard(tag = "ai.report.finding") {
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

@Composable
private fun Points(
    @StringRes heading: Int,
    points: List<Triple<String, String, String>>,
) {
    if (points.isEmpty()) return
    Heading(stringResource(heading))
    points.forEach { (title, text, advice) ->
        if (title.isNotBlank()) Text(title, style = HmType.statValue, color = MaterialTheme.colorScheme.onSurface)
        Body(text)
        if (advice.isNotBlank()) Body(advice)
    }
}
