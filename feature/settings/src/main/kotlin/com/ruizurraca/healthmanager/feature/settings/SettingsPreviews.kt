package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase

/** The settings screen as it looks in both themes and in its error state. */
@Preview(name = "Settings light", showBackground = true)
@Composable
internal fun SettingsScreenPreview() {
    HmTheme(darkTheme = false) {
        SettingsScreen(state = sampleState(), onSyncNow = {}, onDismissError = {})
    }
}

@Preview(name = "Settings dark", showBackground = true)
@Composable
internal fun SettingsScreenDarkPreview() {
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

internal fun sampleState() =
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
