package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.EdgeToEdgeContent
import com.ruizurraca.healthmanager.core.designsystem.HmButton
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType

/**
 * Why the app reads what it reads, and what it does with it. Every claim here is a property the code
 * enforces, not a promise: read-only access, no INTERNET permission, data stays in Room on the device.
 * That is why the privacy text lives in this module and not in a web page the user cannot verify.
 */
@Composable
fun RationaleScreen(
    onContinue: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EdgeToEdgeContent(modifier = modifier) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                // With a large font scale or a small screen the action buttons fell off the bottom.
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(HmSpacing.screenMargin),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_rationale_title),
                    style = HmType.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                listOf(
                    R.string.onboarding_rationale_read_only,
                    R.string.onboarding_rationale_on_device,
                    R.string.onboarding_rationale_no_internet,
                    R.string.onboarding_rationale_revocable,
                ).forEach { line ->
                    Text(
                        text = stringResource(line),
                        style = HmType.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = HmSpacing.cardGap),
                    )
                }
                HmButton(
                    onClick = onContinue,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = HmSpacing.screenMargin)
                            .testTag("onboarding.primary"),
                ) {
                    Text(stringResource(R.string.onboarding_continue))
                }
                HmTextButton(onClick = onOpenPrivacyPolicy, modifier = Modifier.padding(top = HmSpacing.cardGap)) {
                    Text(stringResource(R.string.onboarding_privacy_policy))
                }
            }
        }
    }
}

@Preview(name = "Rationale, light", showBackground = true)
@Preview(name = "Rationale, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RationaleScreenPreview() {
    HmTheme { RationaleScreen(onContinue = { }, onOpenPrivacyPolicy = { }) }
}
