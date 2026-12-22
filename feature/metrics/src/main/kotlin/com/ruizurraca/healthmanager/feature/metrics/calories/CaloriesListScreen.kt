package com.ruizurraca.healthmanager.feature.metrics.calories

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsPermission
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * `calories`: one non-clickable card per local clock hour, newest first, with no chevron and no
 * chart. An hour with neither figure has no row at all.
 */
@Composable
fun CaloriesListScreen(
    state: MetricsUiState<List<CaloriesHourRow>>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.metrics_eyebrow),
        title = stringResource(R.string.calories_label),
        onBack = onBack,
        modifier = modifier,
        trailing = {
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("metrics.refresh")) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.refresh),
                )
            }
        },
    ) {
        when (state) {
            MetricsUiState.Loading -> Unit
            MetricsUiState.NoData -> item(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.PermissionMissing -> {
                item(key = "permission") { MetricsPermission(onGrant = onGrant) }
                state.cached?.let { rows ->
                    items(rows, key = { it.key }) { row -> CaloriesHourCard(row) }
                }
            }

            is MetricsUiState.Failed -> item(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                items(state.value, key = { it.key }) { row -> CaloriesHourCard(row) }
            }
        }
    }
}

@Composable
private fun CaloriesHourCard(row: CaloriesHourRow) {
    // A static card: no onClick, so no click action and no chevron is ever announced.
    MetricsStaticCard(accent = AccentKey.CALORIES, modifier = Modifier.testTag("calories.list.row.${row.key}")) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(row.titleKey),
                style = HmType.cardLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = row.main,
                style = HmType.cardValue,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("calories.list.value"),
            )
            row.secondary?.let { secondary ->
                Text(
                    text = secondary,
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("calories.list.secondary"),
                )
            }
            Text(text = row.caption, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Calories list", showBackground = true)
@Composable
private fun CaloriesListPreview() =
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        CaloriesListScreen(
            state =
                MetricsUiState.Content(
                    listOf(
                        CaloriesHourRow(
                            "2026-12-15T12",
                            R.string.calories_total_hour,
                            "45 kcal",
                            null,
                            "2026-12-15 12:00–13:00",
                        ),
                        CaloriesHourRow(
                            "2026-12-15T9",
                            R.string.calories_total_hour,
                            "--",
                            "Active 80 kcal",
                            "2026-12-15 09:00–10:00",
                        ),
                    ),
                ),
            onBack = {},
            onRefresh = {},
            onGrant = {},
        )
    }
