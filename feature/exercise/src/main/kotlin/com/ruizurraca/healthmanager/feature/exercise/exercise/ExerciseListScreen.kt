package com.ruizurraca.healthmanager.feature.exercise.exercise

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.hmGroup
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.MetricsFreshness
import com.ruizurraca.healthmanager.core.ui.MetricsListRow
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsPermission
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.exercise.R
import com.ruizurraca.healthmanager.core.ui.R as CoreStrings

/** `exercise`: one clickable card per deduplicated session, newest first (`[Q7]`). */
@Composable
fun ExerciseListScreen(
    state: MetricsUiState<List<ExerciseListRow>>,
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
    onRefresh: () -> Unit,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Boolean = false,
    freshness: MetricsFreshness? = null,
    historyProgress: com.ruizurraca.healthmanager.core.model.ImportProgress? = null,
    loadOlder: com.ruizurraca.healthmanager.core.model.LoadOlderState =
        com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
    onLoadOlder: () -> Unit = {},
    /**
     * DESIGN §14.8: the shared-container modifier of one row, keyed by the row's **route argument**.
     * `:app` supplies it, so this feature never imports the navigation scope.
     */
    rowModifier: @Composable (String) -> Modifier = { Modifier },
    /** P19-17: opens the AI report about what this screen shows. */
    onAskAi: () -> Unit = {},
) {
    MetricsScreen(
        eyebrow = stringResource(CoreStrings.string.metrics_eyebrow),
        title = stringResource(R.string.exercise_label),
        onBack = onBack,
        modifier = modifier,
        progress = progress,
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
        freshness = freshness,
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
                    hmGroup(rows, key = { it.id }) { row, position ->
                        ExerciseRowCard(
                            row = row,
                            position = position,
                            modifier = rowModifier(row.id),
                            onClick = { onOpenSession(row.id) },
                        )
                    }
                }
            }

            is MetricsUiState.Failed -> hmSection(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                hmGroup(state.value, key = { it.id }) { row, position ->
                    ExerciseRowCard(
                        row = row,
                        position = position,
                        modifier = rowModifier(row.id),
                        onClick = { onOpenSession(row.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseRowCard(
    row: ExerciseListRow,
    position: HmGroupPosition,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // DESIGN §6.3: the row's label is "Recorded activity", the headline the type; the title becomes a
    // caption and exists only when it adds something the type label does not say.
    MetricsListRow(
        modifier = modifier,
        accent = AccentKey.EXERCISE,
        label = stringResource(R.string.exercise_recorded),
        headline = row.typeLabel,
        captions = listOfNotNull(row.title, row.range),
        onClick = onClick,
        tag = "exercise.list.row.${row.id}",
        position = position,
        headlineTag = "exercise.list.value",
    )
}

@androidx.compose.ui.tooling.preview.Preview(name = "Exercise list", showBackground = true)
@Composable
private fun ExerciseListPreview() =
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        ExerciseListScreen(
            state =
                MetricsUiState.Content(
                    listOf(
                        ExerciseListRow("a", "Running", "Morning run", "15/12/2026 08:00 → 15/12/2026 09:00"),
                        ExerciseListRow("b", "Walking", null, "15/12/2026 18:00 → 15/12/2026 18:30"),
                    ),
                ),
            onBack = {},
            onOpenSession = {},
            onRefresh = {},
            onGrant = {},
        )
    }
