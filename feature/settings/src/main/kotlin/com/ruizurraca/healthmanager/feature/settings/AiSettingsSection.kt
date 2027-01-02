package com.ruizurraca.healthmanager.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.shape
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyPreview
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId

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
    if (state.cloudAllowed) {
        section(tag = "settings.heading.ai_keys", titleRes = R.string.ai_keys_title) {
            KEYED.forEach { provider ->
                item(key = "ai_key_${provider.name}") {
                    HmCard(tag = "settings.ai.key.${provider.name}") {
                        ProviderKeyField(
                            provider = provider,
                            preview = state.keyPreviews[provider],
                            typed = state.keyInputs[provider].orEmpty(),
                            onType = { actions.typeKey(provider, it) },
                            onSave = { actions.saveKey(provider, it) },
                            onDelete = { actions.deleteKey(provider) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * One masked field per cloud provider, with the last four characters of a saved key and a Delete that appears only
 * when there is one. The field is never pre-filled and never shows what was typed back after a save (P19-20).
 */
@Composable
private fun ProviderKeyField(
    provider: AiProviderId,
    preview: AiKeyPreview?,
    typed: String,
    onType: (String) -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(HmSpacing.groupGap)) {
        Text(
            text = stringResource(provider.label()),
            style = HmType.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
            value = typed,
            onValueChange = onType,
            singleLine = true,
            label = { Text(stringResource(R.string.ai_key_label)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().testTag("settings.ai.key.field.${provider.name}"),
        )
        preview?.lastFour?.let { lastFour ->
            Text(
                text = stringResource(R.string.ai_key_saved, lastFour),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HmSpacing.groupGap)) {
            HmTextButton(
                onClick = { onSave(typed) },
                enabled = typed.isNotBlank(),
                modifier = Modifier.testTag("settings.ai.key.save.${provider.name}"),
            ) { Text(stringResource(R.string.ai_key_save)) }
            if (preview != null) {
                HmTextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("settings.ai.key.delete.${provider.name}"),
                ) { Text(stringResource(R.string.ai_key_delete)) }
            }
        }
        Text(
            text = stringResource(R.string.ai_key_hint),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Providers that take a typed key: the on-device model has none. */
private val KEYED = AiProviderId.entries.filter { it != AiProviderId.ON_DEVICE }

@StringRes
private fun AiProviderId.label(): Int =
    when (this) {
        AiProviderId.GEMINI -> R.string.ai_provider_gemini
        AiProviderId.OPENAI -> R.string.ai_provider_openai
        AiProviderId.OPENROUTER -> R.string.ai_provider_openrouter
        AiProviderId.ON_DEVICE -> R.string.ai_provider_on_device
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
