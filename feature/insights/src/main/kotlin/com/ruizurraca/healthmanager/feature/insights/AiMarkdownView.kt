package com.ruizurraca.healthmanager.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType

@Composable
internal fun AiMarkdownView(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { parseAiMarkdown(markdown) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(HmSpacing.grid)) {
        blocks.forEach { Block(it) }
    }
}

@Composable
private fun Block(block: AiBlock) {
    val color = MaterialTheme.colorScheme.onSurface
    when (block) {
        is AiBlock.Heading ->
            Text(
                text = block.text,
                style =
                    if (block.level == 2) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                color = color,
                modifier = Modifier.semantics { heading() },
            )
        is AiBlock.Bullet ->
            Row(horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid)) {
                // The dot is decoration: a screen reader reads the item alone.
                Text("•", style = HmType.body, color = color, modifier = Modifier.clearAndSetSemantics {})
                Text(block.text, style = HmType.body, color = color)
            }
        AiBlock.Divider -> HorizontalDivider()
        is AiBlock.Tip ->
            HmCard(tag = "ai.report.tip") { Text(block.text, style = HmType.body, color = color) }
        is AiBlock.Paragraph -> Text(block.text, style = HmType.body, color = color)
    }
}

private const val SAMPLE = "## Summary\nA steady week.\n### Steps\n- Monday was the best day.\n---\n> [!TIP] Rest."

@Preview(name = "Report text", showBackground = true)
@Composable
private fun AiMarkdownViewPreview() {
    HmTheme { AiMarkdownView(SAMPLE) }
}

@Preview(name = "Report text, dark, large font", showBackground = true, fontScale = 2f)
@Composable
private fun AiMarkdownViewDarkPreview() {
    HmTheme(darkTheme = true) { AiMarkdownView(SAMPLE) }
}
