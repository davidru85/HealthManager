package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType

/**
 * The last onboarding step: background read, history, and the notification rationale. Each card is
 * optional and says so; the screen never implies that skipping breaks the app.
 */
@Composable
fun BackgroundStepScreen(
    state: BackgroundStepUiState,
    onAllowBackground: () -> Unit,
    onSkipBackground: () -> Unit,
    onAllowHistory: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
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
                text = stringResource(R.string.onboarding_background_title),
                style = HmType.title,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            BackgroundCards(
                state = state,
                onAllowBackground = onAllowBackground,
                onSkipBackground = onSkipBackground,
                onAllowHistory = onAllowHistory,
            )
            Button(
                onClick = onFinish,
                enabled = state.finishEnabled,
                modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.SCREEN_MARGIN.dp),
            ) {
                Text(stringResource(R.string.onboarding_finish))
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.padding(top = HmSpacing.GRID.dp)) {
                Text(stringResource(R.string.onboarding_back))
            }
        }
    }
}

@Composable
private fun BackgroundCards(
    state: BackgroundStepUiState,
    onAllowBackground: () -> Unit,
    onSkipBackground: () -> Unit,
    onAllowHistory: () -> Unit,
) {
    if (state.backgroundVisible) {
        BackgroundCard(state = state, onAllowBackground = onAllowBackground, onSkip = onSkipBackground)
    }
    if (state.historyVisible) {
        HistoryCard(state = state, onAllowHistory = onAllowHistory)
    }
    if (state.notificationRationaleVisible) {
        Text(
            text = stringResource(R.string.onboarding_notifications_rationale),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
        )
    }
}

@Composable
private fun BackgroundCard(
    state: BackgroundStepUiState,
    onAllowBackground: () -> Unit,
    onSkip: () -> Unit,
) {
    Text(
        text = stringResource(R.string.onboarding_background_body),
        style = HmType.body,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
    )
    when (state.backgroundStatus) {
        BackgroundDecision.GRANTED ->
            Text(
                text = stringResource(R.string.onboarding_background_allowed),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
            )

        BackgroundDecision.UNDECIDED -> {
            Button(
                onClick = onAllowBackground,
                enabled = !state.requestInFlight,
                modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
            ) {
                Text(stringResource(R.string.onboarding_background_allow))
            }
            TextButton(
                onClick = onSkip,
                modifier = Modifier.padding(top = HmSpacing.GRID.dp).testTag("background.not_now_button"),
            ) {
                Text(stringResource(R.string.onboarding_background_not_now))
            }
        }

        BackgroundDecision.SKIPPED ->
            Text(
                text = stringResource(R.string.onboarding_background_skipped),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
            )
    }
}

@Composable
private fun HistoryCard(
    state: BackgroundStepUiState,
    onAllowHistory: () -> Unit,
) {
    Text(
        text = stringResource(R.string.onboarding_history_body),
        style = HmType.body,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
    )
    if (state.historyGranted) {
        Text(
            text = stringResource(R.string.onboarding_history_granted),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = HmSpacing.GRID.dp),
        )
    } else {
        Button(
            onClick = onAllowHistory,
            enabled = !state.requestInFlight,
            modifier = Modifier.padding(top = HmSpacing.GRID.dp),
        ) {
            Text(stringResource(R.string.onboarding_history_allow))
        }
    }
}

@Preview(name = "Background step: undecided", showBackground = true)
@Composable
private fun BackgroundStepUndecidedPreview() {
    HmTheme {
        BackgroundStepScreen(
            state =
                BackgroundStepUiState.derive(
                    BackgroundStepUiState.Input(true, false, true, false, BackgroundDecision.UNDECIDED, false, false),
                ),
            onAllowBackground = { },
            onSkipBackground = { },
            onAllowHistory = { },
            onFinish = { },
            onBack = { },
        )
    }
}

@Preview(name = "Background step: skipped", showBackground = true, backgroundColor = 0xFF0A0B12)
@Composable
private fun BackgroundStepSkippedPreview() {
    HmTheme {
        BackgroundStepScreen(
            state =
                BackgroundStepUiState.derive(
                    BackgroundStepUiState.Input(true, false, true, false, BackgroundDecision.SKIPPED, false, false),
                ),
            onAllowBackground = { },
            onSkipBackground = { },
            onAllowHistory = { },
            onFinish = { },
            onBack = { },
        )
    }
}
