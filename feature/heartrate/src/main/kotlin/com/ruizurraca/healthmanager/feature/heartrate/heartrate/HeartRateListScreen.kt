package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.hmGroup
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.MetricsListRow
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsPermission
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.ui.loadOlderForState
import com.ruizurraca.healthmanager.feature.heartrate.R
import java.time.LocalDate
import com.ruizurraca.healthmanager.core.ui.R as CoreStrings

/** `heartrate`: one card per day with a stored summary, newest first, opening that day. */
@Composable
fun HeartRateListScreen(
    state: MetricsUiState<List<HeartRateListRow>>,
    onBack: () -> Unit,
    onOpenDay: (java.time.LocalDate) -> Unit,
    onRefresh: () -> Unit,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Boolean = false,
    freshness: com.ruizurraca.healthmanager.core.ui.MetricsFreshness? = null,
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
        title = stringResource(CoreStrings.string.heart_label),
        onBack = onBack,
        modifier = modifier,
        progress = progress,
        freshness = freshness,
        pill = { AiPill(onClick = onAskAi) },
        historyProgress = historyProgress,
        loadOlder = loadOlderForState(state is MetricsUiState.Content || state is MetricsUiState.NoData, loadOlder),
        onLoadOlder = onLoadOlder,
        refresh = onRefresh,
    ) {
        rows(
            state = state,
            onGrant = onGrant,
            onOpenDay = onOpenDay,
            rowModifier = rowModifier,
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.rows(
    state: MetricsUiState<List<HeartRateListRow>>,
    onGrant: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    rowModifier: @Composable (String) -> Modifier,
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
                hmGroup(rows, key = { it.date.toString() }) { row, position ->
                    HeartRateRowCard(
                        row = row,
                        position = position,
                        modifier = rowModifier(row.date.toString()),
                        onClick = { onOpenDay(row.date) },
                    )
                }
            }
        }

        is MetricsUiState.Failed -> hmSection(key = "empty") { MetricsNoRecords() }
        is MetricsUiState.Content -> {
            hmGroup(state.value, key = { it.date.toString() }) { row, position ->
                HeartRateRowCard(
                    row = row,
                    position = position,
                    modifier = rowModifier(row.date.toString()),
                    onClick = { onOpenDay(row.date) },
                )
            }
        }
    }
}

@Composable
private fun HeartRateRowCard(
    row: HeartRateListRow,
    position: HmGroupPosition,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // DESIGN §6.3: the day as the row label, the average with its unit as the headline, then the range,
    // the resting rate and the sample count as captions.
    MetricsListRow(
        modifier = modifier,
        accent = AccentKey.HEART_RATE,
        label = row.dayLabel,
        headline = row.average ?: NO_DATA,
        captions = listOfNotNull(row.range, row.resting?.let { stringResource(R.string.hr_resting, it) }, row.samples),
        onClick = onClick,
        tag = "heartrate.list.row.${row.date}",
        position = position,
        headlineTag = "heartrate.list.value",
    )
}

private const val NO_DATA = "--"

@Preview(name = "Heart-rate list empty, light", showBackground = true)
@Composable
private fun HeartRateListEmptyLightPreview() =
    HmTheme(darkTheme = false) {
        HeartRateListScreen(
            state = MetricsUiState.NoData,
            onBack = {},
            onOpenDay = {},
            onRefresh = {},
            onGrant = {},
        )
    }

@Preview(
    name = "Heart-rate list empty, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HeartRateListEmptyDarkPreview() =
    HmTheme(darkTheme = true) {
        HeartRateListScreen(
            state = MetricsUiState.NoData,
            onBack = {},
            onOpenDay = {},
            onRefresh = {},
            onGrant = {},
        )
    }
