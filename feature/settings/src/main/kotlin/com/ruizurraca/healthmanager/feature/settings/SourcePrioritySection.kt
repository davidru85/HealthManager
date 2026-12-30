package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.shape
import com.ruizurraca.healthmanager.core.model.HealthDataType

/**
 * Per-type source priority with up/down buttons. A move is offered only where it would change the
 * order: the first row has no up, the last none down, and a single-item list has neither.
 */
@Composable
fun SourcePrioritySection(
    type: HealthDataType,
    sources: List<SourceRow>,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_source_priority, stringResource(type.priorityLabelRes())),
            style = HmType.cardLabel,
        )
        if (sources.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_sources_none),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        sources.forEachIndexed { index, source ->
            val upLabel = stringResource(R.string.settings_source_move_up, source.label, index + 1, sources.size)
            val downLabel = stringResource(R.string.settings_source_move_down, source.label, index + 1, sources.size)
            // DESIGN §14.7: each type's sources are a group of rows, the tag kept on the row inside.
            HmCard(
                modifier = Modifier.testTag("settings.source.$index"),
                shape = hmGroupPosition(index, sources.size).shape(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = source.label, style = HmType.body, modifier = Modifier.weight(1f))
                    // The glyph alone would be read as "black up-pointing triangle": a screen reader needs the
                    // source, the direction and the resulting position, which is what the spec asks for.
                    IconButton(
                        onClick = { onMove(index, index - 1) },
                        enabled = index > 0,
                        modifier =
                            Modifier
                                .testTag("settings.source.up.$index")
                                .semantics { contentDescription = upLabel },
                    ) {
                        Text("▲", style = HmType.caption)
                    }
                    IconButton(
                        onClick = { onMove(index, index + 1) },
                        enabled = index < sources.lastIndex,
                        modifier =
                            Modifier
                                .testTag("settings.source.down.$index")
                                .semantics { contentDescription = downLabel },
                    ) {
                        Text("▼", style = HmType.caption)
                    }
                }
            }
        }
    }
}

private fun HealthDataType.priorityLabelRes(): Int =
    when (this) {
        HealthDataType.WEIGHT -> R.string.settings_type_weight
        HealthDataType.EXERCISE -> R.string.settings_type_exercise
        HealthDataType.SLEEP -> R.string.settings_type_sleep
        HealthDataType.HEART_RATE -> R.string.settings_type_heart_rate
        HealthDataType.STEPS, HealthDataType.CALORIES -> R.string.settings_type_steps
    }

@Preview(name = "Priority light", showBackground = true)
@Composable
private fun SourcePrioritySectionPreview() {
    HmTheme(darkTheme = false) {
        SourcePrioritySection(
            type = HealthDataType.WEIGHT,
            sources = listOf(SourceRow("com.scale", "Smart scale"), SourceRow("com.phone", "Phone")),
            onMove = { _, _ -> },
        )
    }
}

@Preview(name = "Priority empty", showBackground = true)
@Composable
private fun SourcePrioritySectionEmptyPreview() {
    HmTheme(darkTheme = true) {
        SourcePrioritySection(type = HealthDataType.SLEEP, sources = emptyList(), onMove = { _, _ -> })
    }
}
