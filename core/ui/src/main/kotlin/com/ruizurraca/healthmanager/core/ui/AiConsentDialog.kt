package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
 * The consent to send health data to a cloud provider (ADR-040). Nothing is preselected and leaving the
 * dialog in any way but "Allow" is a no. The body scrolls, so large fonts never push the answers away.
 */
@Composable
fun AiConsentDialog(
    onAllow: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier.testTag("ai.consent.dialog"),
        onDismissRequest = onDecline,
        title = {
            Text(
                text = stringResource(R.string.ai_consent_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.ai_consent_body))
            }
        },
        confirmButton = {
            HmTextButton(onClick = onAllow, modifier = Modifier.testTag("ai.consent.accept")) {
                Text(stringResource(R.string.ai_consent_accept))
            }
        },
        dismissButton = {
            HmTextButton(onClick = onDecline, modifier = Modifier.testTag("ai.consent.decline")) {
                Text(stringResource(R.string.ai_consent_decline))
            }
        },
    )
}

@Preview(name = "AI consent", showBackground = true)
@Composable
private fun AiConsentDialogPreview() {
    HmTheme { AiConsentDialog(onAllow = {}, onDecline = {}) }
}

@Preview(name = "AI consent, dark", showBackground = true)
@Composable
private fun AiConsentDialogDarkPreview() {
    HmTheme(darkTheme = true) { AiConsentDialog(onAllow = {}, onDecline = {}) }
}
