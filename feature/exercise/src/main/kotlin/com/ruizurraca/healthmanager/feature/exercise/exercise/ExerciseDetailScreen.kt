package com.ruizurraca.healthmanager.feature.exercise.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailPhase
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.AiPillKind
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCard
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardUi
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.exercise.R
import com.ruizurraca.healthmanager.core.ui.R as CoreStrings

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
    /** P17-02: the shared running line, true only for a sync the user started. */
    progress: Boolean = false,
    heartRate: HeartRateChartCardUi? = null,
    onGrant: () -> Unit = {},
    onRetry: () -> Unit = {},
    /** P19-17: opens the AI report about what this screen shows. */
    onAskAi: () -> Unit = {},
) {
    MetricsScreen(
        eyebrow = eyebrowOf(state) ?: stringResource(R.string.exercise_detail_title),
        title = stringResource(R.string.exercise_detail_title),
        progress = progress,
        onBack = onBack,
        pill = { AiPill(kind = AiPillKind.ASK, onClick = onAskAi) },
        modifier = modifier,
        refresh = onRefresh,
    ) {
        when (state) {
            MetricsUiState.Loading -> Unit
            MetricsUiState.NoData ->
                hmSection(key = "empty") {
                    Text(stringResource(CoreStrings.string.no_records))
                }
            MetricsUiState.NotSynced ->
                hmSection(key = "not_synced") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsNotSynced()
                }
            is MetricsUiState.PermissionMissing ->
                hmSection(key = "permission") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsPermission(onGrant = onGrant)
                }
            is MetricsUiState.Failed ->
                hmSection(key = "banner") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsFailed(state = state, onRetry = onRetry)
                }
            is MetricsUiState.Content -> {
                val ui = state.value
                if (ui == null || ui.phase == ExerciseDetailPhase.NO_DATA) {
                    hmSection(key = "empty") { Text(stringResource(CoreStrings.string.no_records)) }
                } else {
                    hmSection(key = "exercise_header") { ExerciseDetailHeader(ui) }
                    hmSection(key = "exercise_summary") { ExerciseSummaryCard(ui) }
                    if (heartRate != null) {
                        hmSection(key = "exercise_hr") { HeartRateChartCard(ui = heartRate) }
                    }
                    ui.origin?.let { origin ->
                        hmSection(key = "exercise_origin") { ExerciseOrigin(origin) }
                    }
                }
            }
        }
    }
}

/** DESIGN §6.3: the eyebrow is the session's long date, absent until the session loads. */
private fun eyebrowOf(state: MetricsUiState<ExerciseDetailUi?>): String? =
    when (state) {
        is MetricsUiState.Content -> state.value?.date
        is MetricsUiState.PermissionMissing -> state.cached?.date
        is MetricsUiState.Failed -> state.cached?.date
        MetricsUiState.Loading -> null
        MetricsUiState.NoData -> null

        MetricsUiState.NotSynced -> null
    }

@Composable
private fun ExerciseDetailHeader(ui: ExerciseDetailUi) {
    // DESIGN §6.3: an unboxed block, the type in cardValue and the time range below it.
    Column(modifier = Modifier.fillMaxWidth().testTag("exercise.detail.type")) {
        ui.type?.let {
            Text(text = it, style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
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
    MetricsStaticCard(modifier = Modifier.testTag("exercise.detail.summary")) {
        Text(
            text = stringResource(R.string.exercise_summary),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.EXERCISE),
        )
        ui.rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = HmSpacing.grid),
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
    MetricsStaticCard(modifier = Modifier.testTag("exercise.detail.origin")) {
        Text(
            text = stringResource(R.string.exercise_origin),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.EXERCISE),
        )
        Text(text = origin, style = HmType.body, color = MaterialTheme.colorScheme.onSurface)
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
