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
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.model.HealthAvailability

/**
 * The first screen: is Health Connect usable at all? It states the problem instead of showing a
 * disabled "Continue" with no reason, and offers the one action that helps for each case.
 */
@Composable
fun AvailabilityScreen(
    state: AvailabilityUiState,
    onContinue: () -> Unit,
    onOpenHealthConnect: () -> Unit,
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
                    text = stringResource(R.string.onboarding_availability_title),
                    style = HmType.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                AvailabilityBody(state = state)
                // Exactly one filled button per screen (DESIGN §6.1): continuing is the primary action, and
                // updating Health Connect is the same action in the one case where continuing is blocked, so
                // they are alternatives rather than two buttons the user has to choose between.
                if (state.canContinue) {
                    HmButton(
                        onClick = onContinue,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    top = HmSpacing.screenMargin,
                                ).testTag("onboarding.primary"),
                    ) {
                        Text(stringResource(R.string.onboarding_continue))
                    }
                } else if (state.blocksWithMessage) {
                    HmButton(
                        onClick = onOpenHealthConnect,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    top = HmSpacing.screenMargin,
                                ).testTag("onboarding.primary"),
                    ) {
                        Text(stringResource(R.string.onboarding_open_health_connect))
                    }
                }
            }
        }
    }
}

/** What the availability check found, in one sentence per case. */
@Composable
private fun AvailabilityBody(state: AvailabilityUiState) {
    when {
        state.checking -> Unit // No claim before the query answers.
        state.availability == HealthAvailability.AVAILABLE ->
            Text(
                text = stringResource(R.string.onboarding_availability_ok),
                style = HmType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HmSpacing.cardGap),
            )

        state.availability == HealthAvailability.UPDATE_REQUIRED ->
            Text(
                text = stringResource(R.string.onboarding_availability_update),
                style = HmType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HmSpacing.cardGap),
            )

        else ->
            Text(
                text = stringResource(R.string.onboarding_availability_missing),
                style = HmType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HmSpacing.cardGap),
            )
    }
}

@Preview(name = "Availability: available", showBackground = true)
@Composable
private fun AvailabilityAvailablePreview() {
    HmTheme {
        AvailabilityScreen(
            state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
            onContinue = { },
            onOpenHealthConnect = { },
        )
    }
}

@Preview(
    name = "Availability: update required",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AvailabilityUpdatePreview() {
    HmTheme {
        AvailabilityScreen(
            state = AvailabilityUiState(checking = false, availability = HealthAvailability.UPDATE_REQUIRED),
            onContinue = { },
            onOpenHealthConnect = { },
        )
    }
}
