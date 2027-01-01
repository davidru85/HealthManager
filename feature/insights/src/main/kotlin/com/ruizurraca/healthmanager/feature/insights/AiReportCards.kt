package com.ruizurraca.healthmanager.feature.insights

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
import com.ruizurraca.healthmanager.core.model.ai.AiAction
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.model.ai.AiTone

/** The report of `docs/tasks/P19.md` §15, top to bottom: the model's words around the app's figures. */
@Composable
internal fun AiReportCards(
    report: AiReport,
    figures: AiReportFigures,
) {
    val content = report.content
    HmHeroCard(accent = figures.accent, tag = "ai.report.hero") {
        Heading(content.headline)
        if (content.summary.isNotBlank()) Body(content.summary)
    }
    figures.tiles.forEach { Tile(it) }
    figures.chart?.let { Chart(it, figures.accent) }
    content.findings.forEach { Finding(it) }
    if (content.actions.isNotEmpty()) Actions(content.actions)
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
        val marks =
            listOfNotNull(
                when (finding.versusUsual) {
                    AiComparison.HIGHER -> R.string.ai_finding_higher
                    AiComparison.SAME -> R.string.ai_finding_same
                    AiComparison.LOWER -> R.string.ai_finding_lower
                    AiComparison.UNKNOWN -> null
                },
                when (finding.tone) {
                    AiTone.POSITIVE -> R.string.ai_finding_positive
                    AiTone.IMPROVE -> R.string.ai_finding_improve
                    AiTone.NEUTRAL -> null
                },
            ).map { stringResource(it) }
        if (marks.isNotEmpty()) Caption(marks.joinToString(" · "))
    }
}

@Composable
private fun Actions(actions: List<AiAction>) {
    HmCard(tag = "ai.report.actions") {
        Heading(stringResource(R.string.ai_try_next))
        actions.forEachIndexed { index, action ->
            Text(
                text = "${index + 1}. ${action.title}",
                style = HmType.statValue,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (action.detail.isNotBlank()) Body(action.detail)
        }
    }
}
