package com.ruizurraca.healthmanager.feature.metrics.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailPhase
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateCardBox
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateCardUi
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * `exercise/{sessionId}`: date, type and time block, the summary rows, the shared heart-rate card
 * and the origin. A session that no longer exists keeps the header and says `No records`.
 */
@Composable
fun ExerciseDetailScreen(
    state: MetricsUiState<ExerciseDetailUi?>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    heartRate: HeartRateCardUi? = null,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.exercise_detail_title),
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
    ) {
        when (state) {
            MetricsUiState.Loading -> Unit
            MetricsUiState.NoData -> item(key = "empty") { Text(stringResource(R.string.no_records)) }
            is MetricsUiState.PermissionMissing -> item(key = "empty") { Text(stringResource(R.string.no_records)) }
            is MetricsUiState.Failed -> item(key = "empty") { Text(stringResource(R.string.no_records)) }
            is MetricsUiState.Content -> {
                val ui = state.value
                if (ui == null || ui.phase == ExerciseDetailPhase.NO_DATA) {
                    item(key = "empty") { Text(stringResource(R.string.no_records)) }
                } else {
                    item(key = "exercise_header") { ExerciseDetailHeader(ui) }
                    item(key = "exercise_summary") { ExerciseSummaryCard(ui) }
                    if (heartRate != null) {
                        item(key = "exercise_hr") { HeartRateCardBox(ui = heartRate) }
                    }
                    ui.origin?.let { origin ->
                        item(key = "exercise_origin") { ExerciseOrigin(origin) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseDetailHeader(ui: ExerciseDetailUi) {
    Column(modifier = Modifier.fillMaxWidth().testTag("exercise.detail.type")) {
        ui.date?.let {
            Text(text = it, style = HmType.cardLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ui.type?.let {
            Text(text = it, style = HmType.title, color = MaterialTheme.colorScheme.onSurface)
        }
        ui.range?.let {
            Text(
                text = it,
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("exercise.detail.range"),
            )
        }
    }
}

@Composable
private fun ExerciseSummaryCard(ui: ExerciseDetailUi) {
    MetricsStaticCard(accent = AccentKey.EXERCISE, modifier = Modifier.testTag("exercise.detail.summary")) {
        ui.rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = HmSpacing.GRID.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(row.labelKey),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = row.value, style = HmType.body, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun ExerciseOrigin(origin: String) {
    MetricsStaticCard(accent = AccentKey.EXERCISE, modifier = Modifier.testTag("exercise.detail.origin")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.exercise_row_source),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = origin, style = HmType.body, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Exercise detail", showBackground = true)
@Composable
private fun ExerciseDetailPreview() =
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        ExerciseDetailScreen(
            state =
                MetricsUiState.Content(
                    ExerciseDetailUi(
                        phase = ExerciseDetailPhase.CONTENT,
                        date = "Tuesday, 15 December",
                        type = "Running",
                        range = "09:00 - 09:40",
                        rows =
                            listOf(
                                ExerciseDetailRow(R.string.exercise_row_type, "Running"),
                                ExerciseDetailRow(R.string.exercise_row_duration, "40 min"),
                                ExerciseDetailRow(R.string.exercise_row_start, "09:00"),
                                ExerciseDetailRow(R.string.exercise_row_end, "09:40"),
                            ),
                        origin = "Fitbit",
                    ),
                ),
            onBack = {},
            onRefresh = {},
        )
    }
