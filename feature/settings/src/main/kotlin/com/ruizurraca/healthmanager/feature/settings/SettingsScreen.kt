package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.EdgeToEdgeContent
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.model.HealthDataType

/**
 * The settings surface: one row per data type with its state, and the manual sync.
 *
 * Every string comes from resources, so the screen is localised without the mapper knowing a
 * language. The error is a non-blocking row: the cached states stay visible underneath it.
 */

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSyncNow: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onFrequency: (FrequencyChoice) -> Unit = {},
    onHistory: (HistoryChoice) -> Unit = {},
    onUnits: (com.ruizurraca.healthmanager.core.model.UnitSystem?) -> Unit = {},
    onMoveSource: (com.ruizurraca.healthmanager.core.model.HealthDataType, Int, Int) -> Unit = { _, _, _ -> },
    sources: Map<com.ruizurraca.healthmanager.core.model.HealthDataType, List<SourceRow>> = emptyMap(),
    dataActions: DataActions = DataActions.NONE,
    /** The published policy, from the single source in `:app`; null hides the row rather than faking it. */
    privacyUrl: String? = null,
    onOpenPrivacy: (String) -> Unit = {},
) {
    EdgeToEdgeContent(modifier = modifier) {
        DataDialogs(state, dataActions)
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("settings.list"),
                // Screen margins are content padding, not a modifier around the list: the rows keep the
                // window's full width for their divider, ripple and touch target (DESIGN §6.2).
                contentPadding = PaddingValues(HmSpacing.screenMargin),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
            ) {
                item {
                    Text(text = stringResource(R.string.settings_title), style = HmType.title)
                }
                errorItem(state.error, onDismissError)
                syncNowItem(state.canSyncNow, onSyncNow)
                sectionHeading(R.string.settings_sync_section, tag = "settings.heading.sync")
                items(state.rows, key = { it.type.name }) { row ->
                    SyncRow(row)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
                settingsValues(
                    values = state.values,
                    onFrequency = onFrequency,
                    onHistory = onHistory,
                    onUnits = onUnits,
                )
                // Only the types with a real per-source choice; steps and calories are aggregated.
                items(PRIORITY_TYPES, key = { "priority.${it.name}" }) { type ->
                    SourcePrioritySection(
                        type = type,
                        sources = sources[type].orEmpty(),
                        onMove = { from, to -> onMoveSource(type, from, to) },
                    )
                }
                dataControls(state, dataActions, privacyUrl, onOpenPrivacy)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.errorItem(
    error: SettingsError?,
    onDismissError: () -> Unit,
) {
    error ?: return
    item {
        Row(
            modifier = Modifier.fillMaxWidth().testTag("settings.error"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(error.copyRes()),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismissError) { Text(stringResource(R.string.settings_dismiss)) }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.syncNowItem(
    canSyncNow: Boolean,
    onSyncNow: () -> Unit,
) {
    item {
        Button(
            onClick = onSyncNow,
            enabled = canSyncNow,
            modifier = Modifier.fillMaxWidth().testTag("settings.sync_now_button"),
        ) {
            Text(stringResource(if (canSyncNow) R.string.settings_sync_now else R.string.settings_syncing))
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.settingsValues(
    values: SettingsValues,
    onFrequency: (FrequencyChoice) -> Unit,
    onHistory: (HistoryChoice) -> Unit,
    onUnits: (com.ruizurraca.healthmanager.core.model.UnitSystem?) -> Unit,
) {
    item {
        SettingsValuesSection(
            values = values,
            onFrequency = onFrequency,
            onHistory = onHistory,
            onUnits = onUnits,
        )
    }
}

/** The four types whose records can come from several apps (DESIGN, source priority). */
private val PRIORITY_TYPES =
    listOf(
        com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT,
        com.ruizurraca.healthmanager.core.model.HealthDataType.EXERCISE,
        com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP,
        com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE,
    )

/**
 * A section header in the eyebrow style, marked as a heading so a screen reader can jump between
 * sections instead of reading forty rows in a row (DESIGN §6.2).
 */
private fun androidx.compose.foundation.lazy.LazyListScope.sectionHeading(
    @androidx.annotation.StringRes textRes: Int,
    tag: String,
) {
    item(key = "heading.$tag") {
        Text(
            text = stringResource(textRes),
            style = HmType.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() }.testTag(tag),
        )
    }
}

private fun SettingsError.copyRes(): Int =
    when (this) {
        SettingsError.SYNC_FAILED -> R.string.settings_error_sync

        SettingsError.WIPE_FAILED -> R.string.settings_error_wipe

        SettingsError.UNLINK_FAILED -> R.string.settings_unlink_error
    }

@Composable
private fun DataDialogs(
    state: SettingsUiState,
    dataActions: DataActions,
) {
    if (state.unlinkDialogVisible || state.unlinkInFlight) {
        UnlinkDialog(
            inFlight = state.unlinkInFlight,
            onConfirm = dataActions.unlink,
            onDismiss = dataActions.dismissUnlink,
        )
    }
    if (state.wipeDialogVisible || state.wipeInFlight) {
        WipeDialog(
            inFlight = state.wipeInFlight,
            onConfirm = dataActions.wipe,
            onDismiss = dataActions.dismissWipe,
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.dataControls(
    state: SettingsUiState,
    dataActions: DataActions,
    privacyUrl: String?,
    onOpenPrivacy: (String) -> Unit,
) {
    if (state.revocationTypes.isNotEmpty()) {
        item(key = "revoked") {
            RevocationPromptRow(
                types = state.revocationTypes,
                inFlight = state.revocationInFlight,
                onKeep = dataActions.keepRevoked,
                onDelete = dataActions.deleteRevoked,
            )
        }
    }
    item(key = "unlink") {
        TextButton(
            onClick = dataActions.openUnlink,
            modifier = Modifier.testTag("settings.unlink.open"),
        ) {
            Text(stringResource(R.string.settings_unlink_action))
        }
    }
    privacyUrl?.let { url ->
        sectionHeading(R.string.settings_privacy_section, tag = "settings.heading.privacy")
        item(key = "privacy") {
            TextButton(
                onClick = { onOpenPrivacy(url) },
                modifier = Modifier.testTag("settings.privacy.open"),
            ) {
                Text(stringResource(R.string.settings_privacy_action))
            }
        }
    }
    sectionHeading(R.string.settings_wipe_section, tag = "settings.heading.data")
    item(key = "wipe") {
        TextButton(
            onClick = dataActions.openWipe,
            modifier = Modifier.testTag("settings.wipe.open"),
        ) {
            Text(
                text = stringResource(R.string.settings_wipe_action),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
