package com.ruizurraca.healthmanager.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.shape
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent

/**
 * The segmented list below the top AI card: the app's figures and chart, then the model's findings, guidance and
 * missing data. Its content, order and presentation are the same whether the card above is collapsed or expanded,
 * and no control of the card touches it (ADR-045).
 */
@Composable
internal fun Details(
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
internal fun Finding(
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
internal fun Label(text: String) {
    Text(text = text, style = HmType.statValue, color = MaterialTheme.colorScheme.onSurface)
}
