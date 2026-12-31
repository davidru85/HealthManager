package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.shape

internal fun LazyListScope.aiSection(
    state: AiSettingsUiState,
    actions: AiSettingsActions,
) {
    section(tag = "settings.heading.ai", titleRes = R.string.ai_settings_title) {
        SettingsGroup(listOf(Unit)) { _, position ->
            HmCard(shape = position.shape(), tag = "settings.ai.card") {
                CloudAiSwitch(allowed = state.cloudAllowed, onChange = actions.setCloudAi)
            }
        }
    }
}

/** The whole row toggles, so the label is part of the switch for a screen reader and for a finger. */
@Composable
private fun CloudAiSwitch(
    allowed: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = HmShape.minTouchTarget)
                .toggleable(value = allowed, role = Role.Switch, onValueChange = onChange)
                .testTag("settings.ai.switch"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.groupGap),
    ) {
        Text(
            text = stringResource(R.string.ai_cloud_switch),
            style = HmType.body,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = allowed, onCheckedChange = null)
    }
}

@Preview(name = "AI section", showBackground = true)
@Composable
private fun AiSettingsSectionPreview() {
    HmTheme { LazyColumn { aiSection(AiSettingsUiState(cloudAllowed = true), AiSettingsActions.NONE) } }
}

@Preview(name = "AI section, dark", showBackground = true)
@Composable
private fun AiSettingsSectionDarkPreview() {
    HmTheme(darkTheme = true) { LazyColumn { aiSection(AiSettingsUiState(), AiSettingsActions.NONE) } }
}
