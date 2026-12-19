package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            // With a large font scale or a small screen the action buttons fell off the bottom.
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(HmSpacing.SCREEN_MARGIN.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_availability_title),
                style = HmType.title,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            when {
                state.checking -> Unit // No claim before the query answers.
                state.availability == HealthAvailability.AVAILABLE ->
                    Text(
                        text = stringResource(R.string.onboarding_availability_ok),
                        style = HmType.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
                    )

                state.availability == HealthAvailability.UPDATE_REQUIRED ->
                    Text(
                        text = stringResource(R.string.onboarding_availability_update),
                        style = HmType.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
                    )

                else ->
                    Text(
                        text = stringResource(R.string.onboarding_availability_missing),
                        style = HmType.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
                    )
            }
            if (state.canContinue) {
                Button(onClick = onContinue, modifier = Modifier.padding(top = HmSpacing.SCREEN_MARGIN.dp)) {
                    Text(stringResource(R.string.onboarding_continue))
                }
            } else if (state.blocksWithMessage) {
                Button(onClick = onOpenHealthConnect, modifier = Modifier.padding(top = HmSpacing.SCREEN_MARGIN.dp)) {
                    Text(stringResource(R.string.onboarding_open_health_connect))
                }
            }
        }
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

@Preview(name = "Availability: update required", showBackground = true, backgroundColor = 0xFF0A0B12)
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
