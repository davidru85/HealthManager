package com.ruizurraca.healthmanager.feature.calories.calories

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.hmGroup
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.MetricsListRow
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsPermission
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.calories.R
import com.ruizurraca.healthmanager.core.ui.R as CoreStrings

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
    progress: Boolean = false,
    freshness: com.ruizurraca.healthmanager.core.ui.MetricsFreshness? = null,
    historyProgress: com.ruizurraca.healthmanager.core.model.ImportProgress? = null,
    loadOlder: com.ruizurraca.healthmanager.core.model.LoadOlderState =
        com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
    onLoadOlder: () -> Unit = {},
    /** P19-17: opens the AI report about what this screen shows. */
    onAskAi: () -> Unit = {},
) {
    MetricsScreen(
        eyebrow = stringResource(CoreStrings.string.metrics_eyebrow),
        title = stringResource(R.string.calories_label),
        onBack = onBack,
        modifier = modifier,
        progress = progress,
        freshness = freshness,
        pill = { AiPill(onClick = onAskAi) },
        historyProgress = historyProgress,
        // Only a list with rows to grow offers more; a spinner, a failure or a missing grant does not.
        loadOlder =
            if (state is MetricsUiState.Content || state is MetricsUiState.NoData) {
                loadOlder
            } else {
                com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN
            },
        onLoadOlder = onLoadOlder,
        refresh = onRefresh,
    ) {
        when (state) {
            MetricsUiState.Loading -> Unit
            MetricsUiState.NoData -> hmSection(key = "empty") { MetricsNoRecords() }

            MetricsUiState.NotSynced -> {
                hmSection(key = "not_synced") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsNotSynced()
                }
            }
            is MetricsUiState.PermissionMissing -> {
                hmSection(key = "permission") { MetricsPermission(onGrant = onGrant) }
                state.cached?.let { rows ->
                    hmGroup(rows, key = { it.key }) { row, position -> CaloriesHourCard(row, position) }
                }
            }

            is MetricsUiState.Failed -> hmSection(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                // DESIGN §14.7: calories rows are not clickable, and they are grouped like the rest.
                hmGroup(state.value, key = { it.key }) { row, position -> CaloriesHourCard(row, position) }
            }
        }
    }
}

@Composable
private fun CaloriesHourCard(
    row: CaloriesHourRow,
    position: HmGroupPosition,
) {
    // A static row: no onClick, so no click action and no chevron is ever announced.
    MetricsListRow(
        accent = AccentKey.CALORIES,
        label = stringResource(row.titleKey),
        headline = row.main,
        captions = listOfNotNull(row.secondary, row.caption),
        onClick = null,
        tag = "calories.list.row.${row.key}",
        position = position,
        headlineTag = "calories.list.value",
        captionTags = listOf("calories.list.secondary"),
    )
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
