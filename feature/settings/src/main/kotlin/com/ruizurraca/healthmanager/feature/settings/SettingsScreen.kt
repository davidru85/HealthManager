package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase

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
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(HmSpacing.SCREEN_MARGIN.dp)
                    .testTag("settings.list"),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.CARD_GAP.dp),
        ) {
            item {
                Text(text = stringResource(R.string.settings_title), style = HmType.title)
            }
            state.error?.let { error ->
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
            item {
                Button(
                    onClick = onSyncNow,
                    enabled = state.canSyncNow,
                    modifier = Modifier.fillMaxWidth().testTag("settings.sync_now_button"),
                ) {
                    Text(
                        stringResource(
                            if (state.canSyncNow) R.string.settings_sync_now else R.string.settings_syncing,
                        ),
                    )
                }
            }
            item {
                Text(text = stringResource(R.string.settings_sync_section), style = HmType.cardLabel)
            }
            items(state.rows, key = { it.type.name }) { row ->
                SyncRow(row)
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun SyncRow(row: SyncRowUiState) {
    Row(
        modifier = Modifier.fillMaxWidth().testTag("settings.sync_row.${row.type.name}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(row.type.labelRes()), style = HmType.body)
            Text(
                text = stringResource(row.detail.copyRes()),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun SyncRowDetail.copyRes(): Int =
    when (this) {
        SyncRowDetail.PermissionNeeded -> R.string.settings_detail_permission
        SyncRowDetail.Syncing -> R.string.settings_syncing
        is SyncRowDetail.Failed -> R.string.settings_detail_failed
        is SyncRowDetail.LastSynced -> R.string.settings_detail_last_synced
        SyncRowDetail.NeverSynced -> R.string.settings_detail_never
        is SyncRowDetail.Importing -> R.string.settings_syncing
    }

private fun SettingsError.copyRes(): Int =
    when (this) {
        SettingsError.SYNC_FAILED -> R.string.settings_error_sync
    }

@Composable
private fun HealthDataType.labelRes(): Int =
    when (this) {
        HealthDataType.STEPS -> R.string.settings_type_steps
        HealthDataType.HEART_RATE -> R.string.settings_type_heart_rate
        HealthDataType.SLEEP -> R.string.settings_type_sleep
        HealthDataType.WEIGHT -> R.string.settings_type_weight
        HealthDataType.CALORIES -> R.string.settings_type_calories
        HealthDataType.EXERCISE -> R.string.settings_type_exercise
    }

@Preview(name = "Settings light", showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    HmTheme(darkTheme = false) {
        SettingsScreen(state = sampleState(), onSyncNow = {}, onDismissError = {})
    }
}

@Preview(name = "Settings dark", showBackground = true)
@Composable
private fun SettingsScreenDarkPreview() {
    HmTheme(darkTheme = true) {
        SettingsScreen(
            state = SettingsUiState(rows = emptyList(), canSyncNow = true, error = SettingsError.SYNC_FAILED),
            onSyncNow = {},
            onDismissError = {},
        )
    }
}

/** Preview fixtures only: the real screen never computes an age, the mapper does. */
private const val PREVIEW_AGE_MINUTES = 10

private fun sampleState() =
    SettingsUiState(
        rows =
            HealthDataType.entries.map { type ->
                SyncRowUiState(
                    type = type,
                    phase = TypePhase.UP_TO_DATE,
                    detail = SyncRowDetail.LastSynced(AgeCopy.Minutes(PREVIEW_AGE_MINUTES)),
                    isRunning = false,
                )
            },
        canSyncNow = true,
        error = null,
    )
