package com.ruizurraca.healthmanager.feature.insights

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmHeroCard
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.model.ai.AiImprovement
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent

/**
 * The report of `docs/tasks/P19.md` §17.3 and ADR-045: the brief AI text first, the AI detail on demand, and the
 * app's own figures and details always visible.
 */
@Composable
internal fun AiReportCards(
    report: AiReport,
    figures: AiReportFigures,
) {
    ReportCards(report, figures)
}

/**
 * Everything the report card block holds. [startExpanded] exists for a preview of the expanded state; a generated
 * report always opens collapsed and the reader's own taps drive it afterwards (ADR-045).
 */
@Composable
internal fun ReportCards(
    report: AiReport,
    figures: AiReportFigures,
    startExpanded: Boolean = false,
) {
    Assessment(report.content, figures.accent, startExpanded)
    Details(report.content, figures)
    Caption(stringResource(R.string.ai_disclaimer))
    Caption("${report.provider.displayName()} · ${report.model}", Modifier.testTag("ai.report.writer"))
}

/**
 * Only the longer AI-written text opens and closes; the list below is never part of this (ADR-045). The state is
 * keyed by the report, so a different report starts collapsed without another model request.
 */
@Composable
private fun Assessment(
    content: AiReportContent,
    accent: AccentKey,
    startExpanded: Boolean,
) {
    var expanded by rememberSaveable(content) { mutableStateOf(startExpanded) }
    HmHeroCard(accent = accent, tag = "ai.report.hero") {
        Heading(content.headline)
        Body(content.summary)
        if (expanded) {
            Body(content.assessment)
            Points(R.string.ai_went_well, content.wentWell.map { AiImprovement(it.title, it.text, advice = "") })
            Points(R.string.ai_to_improve, content.toImprove)
        }
        Disclosure(expanded = expanded, onToggle = { expanded = !expanded })
    }
}

/** Visible words plus a direction, and a state a screen reader announces; never colour or an icon alone. */
@Composable
private fun Disclosure(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val text = stringResource(if (expanded) R.string.ai_show_summary else R.string.ai_show_detail)
    HmTextButton(
        onClick = onToggle,
        modifier =
            Modifier
                .testTag("ai.report.toggle")
                .semantics { selected = expanded },
    ) {
        // The label is its own text so its words are announced alone; the glyph only points the way.
        Text(text)
        Text(if (expanded) "▲" else "▼")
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
