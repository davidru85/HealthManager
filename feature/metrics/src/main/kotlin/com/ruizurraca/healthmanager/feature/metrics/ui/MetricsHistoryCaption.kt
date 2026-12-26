package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.feature.metrics.R

/**
 * ADR-030: a list whose type is still importing says how many of its weeks are already in Room, so the
 * year loads visibly instead of looking stuck.
 */
@Composable
internal fun MetricsHistoryCaption(progress: ImportProgress) {
    Text(
        text =
            pluralStringResource(
                R.plurals.metrics_history_importing,
                progress.totalBlocks,
                progress.completedBlocks,
                progress.totalBlocks,
            ),
        style = HmType.caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("metrics.history"),
    )
}

@Preview(name = "History caption light", showBackground = true)
@Composable
private fun MetricsHistoryCaptionLightPreview() = HmTheme(darkTheme = false) { MetricsHistoryCaption(PREVIEW_PROGRESS) }

@Preview(
    name = "History caption dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MetricsHistoryCaptionDarkPreview() = HmTheme(darkTheme = true) { MetricsHistoryCaption(PREVIEW_PROGRESS) }

/** A plausible mid-import state for the two previews; never used at runtime. */
private val PREVIEW_PROGRESS = ImportProgress(completedBlocks = 3, totalBlocks = 53)
