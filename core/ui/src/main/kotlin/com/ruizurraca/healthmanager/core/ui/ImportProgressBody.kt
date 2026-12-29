package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.model.ImportProgress

/**
 * The first import's progress, identical on all six cards (P16-22): "Importing week N of M" and a
 * determinate bar in the type's accent. The numbers matter because a year takes minutes, and the
 * block index is clamped so a completed run never reads "week 6 of 5".
 */
@Composable
fun ImportProgressBody(
    progress: ImportProgress,
    accent: AccentKey,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val week = progress.completedBlocks.coerceIn(1, progress.totalBlocks)
    val description = stringResource(R.string.importing_week_progress, week, progress.totalBlocks)
    val fraction =
        if (progress.totalBlocks <= 0) {
            0f
        } else {
            (progress.completedBlocks.toFloat() / progress.totalBlocks.toFloat()).coerceIn(0f, 1f)
        }
    Column(modifier = modifier) {
        Text(
            text = description,
            style = HmType.caption,
            modifier = Modifier.testTag("$tagPrefix.importing_text"),
        )
        LinearProgressIndicator(
            progress = { fraction },
            color = hmAccent(accent),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = HmSpacing.grid)
                    .testTag("$tagPrefix.progress")
                    .clearAndSetSemantics { contentDescription = description },
        )
    }
}

@Preview(name = "Import progress light", showBackground = true)
@Composable
private fun ImportProgressBodyLightPreview() {
    HmTheme(darkTheme = false) {
        ImportProgressBody(
            progress = ImportProgress(completedBlocks = 2, totalBlocks = 5),
            accent = AccentKey.STEPS,
            tagPrefix = "preview",
        )
    }
}

@Preview(name = "Import progress dark", showBackground = true)
@Composable
private fun ImportProgressBodyDarkPreview() {
    HmTheme(darkTheme = true) {
        ImportProgressBody(
            progress = ImportProgress(completedBlocks = 2, totalBlocks = 5),
            accent = AccentKey.STEPS,
            tagPrefix = "preview",
        )
    }
}
