package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.model.HealthDataType

@Composable
internal fun SyncRowDetail.copyRes(): Int =
    when (this) {
        SyncRowDetail.PermissionNeeded -> R.string.settings_detail_permission
        SyncRowDetail.Syncing -> R.string.settings_syncing
        is SyncRowDetail.Failed -> R.string.settings_detail_failed
        is SyncRowDetail.LastSynced -> R.string.settings_detail_last_synced
        SyncRowDetail.NeverSynced -> R.string.settings_detail_never
        is SyncRowDetail.Importing -> R.string.settings_syncing
    }

@Composable
internal fun SyncRow(row: SyncRowUiState) {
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

@Composable
internal fun HealthDataType.labelRes(): Int =
    when (this) {
        HealthDataType.STEPS -> R.string.settings_type_steps
        HealthDataType.HEART_RATE -> R.string.settings_type_heart_rate
        HealthDataType.SLEEP -> R.string.settings_type_sleep
        HealthDataType.WEIGHT -> R.string.settings_type_weight
        HealthDataType.CALORIES -> R.string.settings_type_calories
        HealthDataType.EXERCISE -> R.string.settings_type_exercise
    }
