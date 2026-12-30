package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmTheme

/**
 * Unlinking removes access, not data. The body says so before the user commits, because "unlink"
 * reads like "delete" to a worried user and losing saved data is the fear to answer.
 */
@Composable
fun UnlinkDialog(
    inFlight: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier.testTag("settings.unlink.dialog"),
        onDismissRequest = { if (!inFlight) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.settings_unlink_title),
                // DESIGN §14.2 and §14.6: a dialog's title is the emphasized headline.
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
        },
        text = { Text(stringResource(R.string.settings_unlink_body)) },
        confirmButton = {
            HmTextButton(
                onClick = onConfirm,
                enabled = !inFlight,
                modifier = Modifier.testTag("settings.unlink.confirm"),
            ) {
                Text(
                    text = stringResource(R.string.settings_unlink_confirm),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            HmTextButton(
                onClick = onDismiss,
                enabled = !inFlight,
                modifier = Modifier.testTag("settings.unlink.cancel"),
            ) {
                Text(stringResource(R.string.settings_unlink_cancel))
            }
        },
    )
}

@Preview(name = "Unlink dialog", showBackground = true)
@Composable
private fun UnlinkDialogPreview() {
    HmTheme { UnlinkDialog(inFlight = false, onConfirm = {}, onDismiss = {}) }
}

@Preview(name = "Unlink dialog, in flight", showBackground = true)
@Composable
private fun UnlinkDialogInFlightPreview() {
    HmTheme { UnlinkDialog(inFlight = true, onConfirm = {}, onDismiss = {}) }
}
