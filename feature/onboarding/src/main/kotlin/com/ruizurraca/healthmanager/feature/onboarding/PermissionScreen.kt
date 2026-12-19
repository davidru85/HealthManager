package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType

/**
 * One row per data type, in domain order. A granted type stays visible and ticked, because the user
 * needs to see what the app can read, not only what it cannot.
 */
@Composable
fun PermissionScreen(
    state: PermissionUiState,
    onRequest: () -> Unit,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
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
                text = stringResource(R.string.onboarding_permissions_title),
                style = HmType.title,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.onboarding_permissions_body),
                style = HmType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
            )
            state.rows.forEach { row -> PermissionRowItem(row) }
            if (state.showDeniedMessage) {
                Text(
                    text = stringResource(R.string.onboarding_permissions_denied),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
                )
            }
            // Hidden once every row is granted: "Allow access" after a full grant is a dead button.
            val allGranted = state.rows.isNotEmpty() && state.rows.all { it.granted }
            if (!allGranted) {
                Button(
                    onClick = onRequest,
                    enabled = !state.requestInFlight,
                    modifier = Modifier.padding(top = HmSpacing.SCREEN_MARGIN.dp),
                ) {
                    Text(stringResource(R.string.onboarding_allow_access))
                }
            }
            if (state.canContinue) {
                Button(onClick = onContinue, modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp)) {
                    Text(stringResource(R.string.onboarding_continue))
                }
            }
            if (state.showSettingsButton) {
                TextButton(onClick = onOpenSettings, modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp)) {
                    Text(stringResource(R.string.onboarding_open_settings))
                }
            }
        }
    }
}

/** One type and whether it is granted; a granted type stays visible on purpose. */
@Composable
private fun PermissionRowItem(row: PermissionRow) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.CARD_GAP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(typeLabel(row.type)),
            style = HmType.body,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (row.granted) {
            // An icon as well as the colour: "granted" was colour-only, which fails a colour-blind
            // reader and the accessibility rule that colour never carries meaning alone.
            Text(text = "✓", style = HmType.unit, color = MaterialTheme.colorScheme.primary)
        }
        Text(
            text = stringResource(if (row.granted) R.string.onboarding_granted else R.string.onboarding_not_granted),
            style = HmType.unit,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The row label for a type; a resource per type so the screen never shows a raw enum name. An
 * exhaustive `when` means a new data type is a compile error here rather than a missing row.
 */
private fun typeLabel(type: com.ruizurraca.healthmanager.core.model.HealthDataType): Int =
    when (type) {
        com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS -> R.string.type_steps
        com.ruizurraca.healthmanager.core.model.HealthDataType.CALORIES -> R.string.type_calories
        com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT -> R.string.type_weight
        com.ruizurraca.healthmanager.core.model.HealthDataType.EXERCISE -> R.string.type_exercise
        com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP -> R.string.type_sleep
        com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE -> R.string.type_heart_rate
    }

@Preview(name = "Permissions: partial grant", showBackground = true)
@Composable
private fun PermissionPartialPreview() {
    HmTheme {
        PermissionScreen(
            state =
                PermissionUiState(
                    rows =
                        listOf(
                            PermissionRow(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS, true),
                            PermissionRow(com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP, false),
                        ),
                    canContinue = true,
                ),
            onRequest = { },
            onContinue = { },
            onOpenSettings = { },
        )
    }
}

@Preview(name = "Permissions: denied, settings needed", showBackground = true, backgroundColor = 0xFF0A0B12)
@Composable
private fun PermissionDeniedPreview() {
    HmTheme {
        PermissionScreen(
            state = PermissionUiState(showDeniedMessage = true, showSettingsButton = true),
            onRequest = { },
            onContinue = { },
            onOpenSettings = { },
        )
    }
}
