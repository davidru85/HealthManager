package com.ruizurraca.healthmanager.feature.metrics.exercise

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsFreshness
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsPermission
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/** `exercise`: one clickable card per deduplicated session, newest first (`[Q7]`). */
@Composable
fun ExerciseListScreen(
    state: MetricsUiState<List<ExerciseListRow>>,
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
    onRefresh: () -> Unit,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
    freshness: MetricsFreshness? = null,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.metrics_eyebrow),
        title = stringResource(R.string.exercise_label),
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
        freshness = freshness,
    ) {
        when (state) {
            MetricsUiState.Loading -> Unit
            MetricsUiState.NoData -> item(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.PermissionMissing -> {
                item(key = "permission") { MetricsPermission(onGrant = onGrant) }
                state.cached?.let { rows ->
                    items(rows, key = { it.id }) { row ->
                        ExerciseRowCard(row = row, onClick = { onOpenSession(row.id) })
                    }
                }
            }

            is MetricsUiState.Failed -> item(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                items(state.value, key = { it.id }) { row ->
                    ExerciseRowCard(row = row, onClick = { onOpenSession(row.id) })
                }
            }
        }
    }
}

@Composable
private fun ExerciseRowCard(
    row: ExerciseListRow,
    onClick: () -> Unit,
) {
    MetricsCard(
        accent = AccentKey.EXERCISE,
        onClick = onClick,
        modifier = Modifier.testTag("exercise.list.row.${row.id}"),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.typeLabel,
                    style = HmType.cardLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("exercise.list.value"),
                )
                // Line 3 exists only when the title adds something the type label does not say.
                row.title?.let { title ->
                    Text(
                        text = title,
                        style = HmType.cardValue,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("exercise.list.title"),
                    )
                }
                Text(
                    text = row.range,
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("exercise.list.range"),
                )
            }
            Icon(
                painter = painterResource(DsR.drawable.ic_chevron_right),
                contentDescription = null,
                tint = hmAccent(AccentKey.EXERCISE),
                modifier = Modifier.size(HmShape.ICON_SIZE.dp),
            )
        }
    }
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
