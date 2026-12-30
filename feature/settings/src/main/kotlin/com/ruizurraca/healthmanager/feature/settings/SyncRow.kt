package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.shape
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * The row's second line, resolved here rather than in the mapper: ages, failure reasons and import
 * progress are plurals and templates, and a `@StringRes` id cannot carry an argument.
 *
 * Every row used to read "Last synced" with no age, because the mapper computed the bucket and the
 * screen then ignored it.
 */
@Composable
internal fun SyncRowDetail.describe(): String =
    when (this) {
        SyncRowDetail.PermissionNeeded -> stringResource(R.string.settings_detail_permission)
        SyncRowDetail.Syncing -> stringResource(R.string.settings_syncing)
        is SyncRowDetail.Failed -> stringResource(reason.res())
        is SyncRowDetail.LastSynced -> ageCopyString(age)
        SyncRowDetail.NeverSynced -> stringResource(R.string.settings_detail_never)
        is SyncRowDetail.Importing ->
            pluralStringResource(
                R.plurals.settings_detail_importing,
                total,
                completed.coerceIn(0, total),
                total,
            )
    }

@Composable
private fun ageCopyString(age: AgeCopy): String =
    when (age) {
        AgeCopy.JustNow -> stringResource(R.string.settings_detail_just_now)
        is AgeCopy.Minutes -> pluralStringResource(R.plurals.settings_detail_last_synced_minutes, age.n, age.n)
        is AgeCopy.Hours -> pluralStringResource(R.plurals.settings_detail_last_synced_hours, age.n, age.n)
        is AgeCopy.Days -> pluralStringResource(R.plurals.settings_detail_last_synced_days, age.n, age.n)
    }

/** One string per failure class; the raw code never reaches the screen. */
internal fun FailureCopy.res(): Int =
    when (this) {
        FailureCopy.PERMISSION -> R.string.settings_failure_permission
        FailureCopy.UNAVAILABLE -> R.string.settings_failure_unavailable
        FailureCopy.QUOTA -> R.string.settings_failure_quota
        FailureCopy.TRANSIENT -> R.string.settings_failure_transient
        FailureCopy.STORAGE -> R.string.settings_failure_storage
        FailureCopy.UNEXPECTED -> R.string.settings_detail_failed
    }

/**
 * DESIGN §14.7: one row of the sync group. The type icon in the type's accent comes first, so the six
 * rows are recognisable without reading them; [position] closes the group's corners.
 */
@Composable
internal fun SyncRow(
    row: SyncRowUiState,
    position: com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition,
) {
    com.ruizurraca.healthmanager.core.designsystem.HmCard(
        shape = position.shape(),
        contentPadding =
            androidx.compose.foundation.layout
                .PaddingValues(com.ruizurraca.healthmanager.core.designsystem.HmSpacing.cardPadding),
        tag = "settings.sync_row.card.${row.type.name}",
    ) {
        Row(
            modifier =
                androidx.compose.ui.Modifier
                    .testTag("settings.sync_row.${row.type.name}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(
                painter =
                    androidx.compose.ui.res
                        .painterResource(row.type.icon()),
                contentDescription = null,
                tint =
                    com.ruizurraca.healthmanager.core.designsystem
                        .hmAccent(row.type.accent()),
                modifier =
                    androidx.compose.ui.Modifier
                        .padding(end = com.ruizurraca.healthmanager.core.designsystem.HmSpacing.cardGap)
                        .size(com.ruizurraca.healthmanager.core.designsystem.HmShape.iconSize),
            )
            Column(
                modifier =
                    androidx.compose.ui.Modifier
                        .weight(1f),
            ) {
                Text(text = stringResource(row.type.labelRes()), style = HmType.body)
                Text(
                    text = row.detail.describe(),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The type's own vector, the same the dashboard's cards and the permissions screen draw. */
private fun HealthDataType.icon(): Int =
    when (this) {
        HealthDataType.STEPS -> DsR.drawable.ic_steps
        HealthDataType.HEART_RATE -> DsR.drawable.ic_heart
        HealthDataType.SLEEP -> DsR.drawable.ic_sleep
        HealthDataType.WEIGHT -> DsR.drawable.ic_weight
        HealthDataType.CALORIES -> DsR.drawable.ic_flame
        HealthDataType.EXERCISE -> DsR.drawable.ic_exercise
    }

/** The type's accent: the same mapping as the permissions screen, which this module cannot import. */
private fun HealthDataType.accent(): com.ruizurraca.healthmanager.core.designsystem.AccentKey =
    when (this) {
        HealthDataType.STEPS -> com.ruizurraca.healthmanager.core.designsystem.AccentKey.STEPS
        HealthDataType.HEART_RATE -> com.ruizurraca.healthmanager.core.designsystem.AccentKey.HEART_RATE
        HealthDataType.SLEEP -> com.ruizurraca.healthmanager.core.designsystem.AccentKey.SLEEP
        HealthDataType.WEIGHT -> com.ruizurraca.healthmanager.core.designsystem.AccentKey.WEIGHT
        HealthDataType.CALORIES -> com.ruizurraca.healthmanager.core.designsystem.AccentKey.CALORIES
        HealthDataType.EXERCISE -> com.ruizurraca.healthmanager.core.designsystem.AccentKey.EXERCISE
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

@androidx.compose.ui.tooling.preview.Preview(name = "Sync row", showBackground = true)
@Composable
private fun SyncRowPreview() {
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        SyncRow(
            row =
                SyncRowUiState(
                    type = HealthDataType.STEPS,
                    phase = com.ruizurraca.healthmanager.core.model.TypePhase.NEVER_SYNCED,
                    detail = SyncRowDetail.NeverSynced,
                    isRunning = false,
                ),
            position = com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition.ONLY,
        )
    }
}
