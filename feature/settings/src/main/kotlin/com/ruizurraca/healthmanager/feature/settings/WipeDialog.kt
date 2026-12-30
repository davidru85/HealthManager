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
 * The last confirmation before everything local is deleted. The body says what this does **not**
 * touch — the user's data in Health Connect — because that is the fear the dialog has to answer.
 *
 * Confirm is disabled while a wipe runs: the deletion is not reversible, so a double tap must not
 * be able to start a second one.
 */
@Composable
fun WipeDialog(
    inFlight: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier.testTag("settings.wipe.dialog"),
        onDismissRequest = { if (!inFlight) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.settings_wipe_title),
                // DESIGN §14.2 and §14.6: a dialog's title is the emphasized headline.
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
        },
        text = { Text(stringResource(R.string.settings_wipe_body)) },
        confirmButton = {
            HmTextButton(
                onClick = onConfirm,
                enabled = !inFlight,
                modifier = Modifier.testTag("settings.wipe.confirm"),
            ) {
                Text(
                    text = stringResource(R.string.settings_wipe_confirm),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            HmTextButton(
                onClick = onDismiss,
                enabled = !inFlight,
                modifier = Modifier.testTag("settings.wipe.cancel"),
            ) {
                Text(stringResource(R.string.settings_wipe_cancel))
            }
        },
    )
}

@Preview(name = "Wipe dialog", showBackground = true)
@Composable
private fun WipeDialogPreview() {
    HmTheme { WipeDialog(inFlight = false, onConfirm = {}, onDismiss = {}) }
}

@Preview(name = "Wipe dialog, in flight", showBackground = true)
@Composable
private fun WipeDialogInFlightPreview() {
    HmTheme { WipeDialog(inFlight = true, onConfirm = {}, onDismiss = {}) }
}
