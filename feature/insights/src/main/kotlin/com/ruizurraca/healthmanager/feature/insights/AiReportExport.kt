package com.ruizurraca.healthmanager.feature.insights

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmButton
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.feature.insights.export.ReportFormat

/** The export button and the choice of format that follows it (ADR-043). */
@Composable
internal fun AiReportExport(
    failed: Boolean,
    onExport: (ReportFormat) -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    HmButton(
        onClick = { choosing = true },
        modifier = Modifier.fillMaxWidth().testTag("ai.report.export"),
    ) { Text(stringResource(R.string.ai_export)) }
    if (failed) {
        Text(
            text = stringResource(R.string.ai_export_failed),
            style = HmType.body,
            color = MaterialTheme.colorScheme.error,
        )
    }
    if (choosing) {
        FormatChoice(onDismiss = { choosing = false }) {
            choosing = false
            onExport(it)
        }
    }
}

@Composable
private fun FormatChoice(
    onDismiss: () -> Unit,
    onPick: (ReportFormat) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ai_export_choose)) },
        text = {
            Column {
                Text(stringResource(R.string.ai_export_warning))
                ReportFormat.entries.forEach { format ->
                    TextButton(onClick = { onPick(format) }, modifier = Modifier.fillMaxWidth()) {
                        Text(format.label())
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ai_export_cancel)) } },
    )
}

/** Format names, which are not translated. */
private fun ReportFormat.label(): String =
    when (this) {
        ReportFormat.PDF -> "PDF"
        ReportFormat.MARKDOWN -> "Markdown"
    }

@Preview(name = "Export failed", showBackground = true)
@Composable
private fun AiReportExportPreview() {
    HmTheme { Column { AiReportExport(failed = true, onExport = {}) } }
}

@Preview(name = "Format choice, dark", showBackground = true)
@Composable
private fun FormatChoicePreview() {
    HmTheme(darkTheme = true) { FormatChoice(onDismiss = {}, onPick = {}) }
}
