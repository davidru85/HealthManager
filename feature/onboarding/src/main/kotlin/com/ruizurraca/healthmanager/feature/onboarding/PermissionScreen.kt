package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.EdgeToEdgeContent
import com.ruizurraca.healthmanager.core.designsystem.HmIconBadge
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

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
                    text = stringResource(R.string.onboarding_permissions_title),
                    style = HmType.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.onboarding_permissions_body),
                    style = HmType.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HmSpacing.cardGap),
                )
                state.rows.forEach { row -> PermissionRowItem(row) }
                if (state.showDeniedMessage) {
                    Text(
                        text = stringResource(R.string.onboarding_permissions_denied),
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = HmSpacing.cardGap),
                    )
                }
                PermissionActions(state = state, onRequest = onRequest, onContinue = onContinue)
                if (state.showSettingsButton) {
                    TextButton(onClick = onOpenSettings, modifier = Modifier.padding(top = HmSpacing.cardGap)) {
                        Text(stringResource(R.string.onboarding_open_settings))
                    }
                }
            }
        }
    }
}

/**
 * Exactly one filled button (DESIGN §6.1): "Allow access" while something is missing, "Continue" once
 * everything is granted, with `Continue` outlined in between so a partial grant stays usable. Two
 * filled buttons side by side left the user to guess which one the step wanted.
 */
@Composable
private fun PermissionActions(
    state: PermissionUiState,
    onRequest: () -> Unit,
    onContinue: () -> Unit,
) {
    val allGranted = state.rows.isNotEmpty() && state.rows.all { it.granted }
    if (!allGranted) {
        Button(
            onClick = onRequest,
            enabled = !state.requestInFlight,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = HmSpacing.screenMargin)
                    .testTag("onboarding.primary"),
        ) {
            Text(stringResource(R.string.onboarding_allow_access))
        }
    } else if (state.canContinue) {
        Button(
            onClick = onContinue,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = HmSpacing.screenMargin)
                    .testTag("onboarding.primary"),
        ) {
            Text(stringResource(R.string.onboarding_continue))
        }
    }
    if (!allGranted && state.canContinue) {
        // Outlined, never filled: the secondary path keeps the partial grant usable.
        OutlinedButton(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.cardGap),
        ) {
            Text(stringResource(R.string.onboarding_continue))
        }
    }
}

/**
 * One type and whether it is granted; a granted type stays visible on purpose. DESIGN §6.1 (phase 14):
 * the row leads with `HmIconBadge` in the type's own accent, so the six types are recognisable at a
 * glance and the row matches the dashboard's cards.
 */
@Composable
private fun PermissionRowItem(row: PermissionRow) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.cardGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HmIconBadge(
            icon = painterResource(typeBadge(row.type)),
            accent = typeAccent(row.type),
            modifier = Modifier.padding(end = HmSpacing.cardGap),
        )
        Text(
            text = stringResource(typeLabel(row.type)),
            style = HmType.body,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (row.granted) {
            // The design's own icon rather than a bare "✓" character: a screen reader pronounced the
            // glyph as "tick" instead of reading a checked state, and the font's tick is not the
            // Material Symbols one (DESIGN §6.1).
            Icon(
                painter = painterResource(DsR.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(HmShape.iconSize).testTag("onboarding.granted_icon.${row.type.name}"),
            )
        }
        Text(
            text = stringResource(if (row.granted) R.string.onboarding_granted else R.string.onboarding_not_granted),
            style = HmType.unit,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The type's own icon, the same vectors the dashboard's cards draw (DESIGN §3.3). */
private fun typeBadge(type: com.ruizurraca.healthmanager.core.model.HealthDataType): Int =
    when (type) {
        com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS -> DsR.drawable.ic_steps
        com.ruizurraca.healthmanager.core.model.HealthDataType.CALORIES -> DsR.drawable.ic_flame
        com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT -> DsR.drawable.ic_weight
        com.ruizurraca.healthmanager.core.model.HealthDataType.EXERCISE -> DsR.drawable.ic_exercise
        com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP -> DsR.drawable.ic_sleep
        com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE -> DsR.drawable.ic_heart
    }

/** The accent of a type: one exhaustive `when`, so a new type cannot reach a screen without one. */
internal fun typeAccent(type: com.ruizurraca.healthmanager.core.model.HealthDataType): AccentKey =
    when (type) {
        com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS -> AccentKey.STEPS
        com.ruizurraca.healthmanager.core.model.HealthDataType.CALORIES -> AccentKey.CALORIES
        com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT -> AccentKey.WEIGHT
        com.ruizurraca.healthmanager.core.model.HealthDataType.EXERCISE -> AccentKey.EXERCISE
        com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP -> AccentKey.SLEEP
        com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE -> AccentKey.HEART_RATE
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

@Preview(
    name = "Permissions: denied, settings needed",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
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
