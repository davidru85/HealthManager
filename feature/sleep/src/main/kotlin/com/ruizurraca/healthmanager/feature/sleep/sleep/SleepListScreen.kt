package com.ruizurraca.healthmanager.feature.sleep.sleep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmStat
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.hmGroup
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.LabeledBar
import com.ruizurraca.healthmanager.core.ui.MetricsFreshness
import com.ruizurraca.healthmanager.core.ui.MetricsLabeledBarChart
import com.ruizurraca.healthmanager.core.ui.MetricsListRow
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsPermission
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.sleep.R
import com.ruizurraca.healthmanager.core.ui.R as CoreStrings

/**
 * `sleep`: the seven-day chart with its average and best, then one card per recorded session
 * (ADR-026). The chart reads the merged night, so a split night is two cards and one bar.
 */
@Composable
fun SleepListScreen(
    state: MetricsUiState<SleepListUi>,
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
        title = stringResource(R.string.sleep_label),
        onBack = onBack,
        refresh = onRefresh,
        freshness = freshness,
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
                state.cached?.let { ui ->
                    ui.chart?.let { chart ->
                        hmSection(key = "chart") { SleepChartCard(chart) }
                    }
                    hmGroup(ui.rows, key = { it.sessionId }) { row, position ->
                        SleepRowCard(row = row, position = position, modifier = rowModifier(row.sessionId), onClick = {
                            onOpenSession(row.sessionId)
                        })
                    }
                }
            }

            is MetricsUiState.Failed -> hmSection(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                val ui = state.value
                ui.chart?.let { chart ->
                    hmSection(key = "chart") { SleepChartCard(chart) }
                }
                hmGroup(ui.rows, key = { it.sessionId }) { row, position ->
                    SleepRowCard(row = row, position = position, modifier = rowModifier(row.sessionId), onClick = {
                        onOpenSession(row.sessionId)
                    })
                }
            }
        }
    }
}

/** The week's bars: one slot per wake date, then the average and the best (DESIGN §6.3, §12). */
@Composable
private fun SleepChartCard(chart: SleepListChart) {
    MetricsStaticCard(modifier = Modifier.testTag("sleep.list.chart")) {
        Text(
            text = stringResource(R.string.sleep_week_title),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.SLEEP),
        )
        MetricsLabeledBarChart(
            bars =
                chart.bars.map { bar ->
                    LabeledBar(label = bar.weekday, valueLabel = bar.hours, value = bar.asleepMinutes?.toDouble())
                },
            description = stringResource(R.string.sleep_chart_description, sleepSeries(chart.bars)),
            accent = AccentKey.SLEEP,
            modifier = Modifier.testTag("sleep.list.chart.plot"),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.cardGap),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.sectionGap),
        ) {
            chart.average?.let { average ->
                HmStat(
                    label = stringResource(R.string.sleep_average_label),
                    value = average,
                    modifier = Modifier.testTag("sleep.list.avg"),
                )
            }
            chart.best?.let { best ->
                HmStat(
                    label = stringResource(R.string.sleep_best_label),
                    value = best,
                    modifier = Modifier.testTag("sleep.list.best"),
                )
            }
        }
    }
}

/** The seven nights as one spoken series: `Mon 8.6h, Tue --`, so each figure has its night. */
private fun sleepSeries(bars: List<SleepBar>): String =
    bars.joinToString(", ") { "${it.weekday} ${it.hours ?: NO_DATA}" }

private const val NO_DATA = "--"

/** One recorded session: its label, its own duration, its two timestamps, and the way in. */
@Composable
private fun SleepRowCard(
    row: SleepListRow,
    position: HmGroupPosition,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    MetricsListRow(
        modifier = modifier,
        accent = AccentKey.SLEEP,
        label =
            stringResource(
                if (row.label == SleepRowLabel.NAP) R.string.sleep_nap else R.string.sleep_session,
            ),
        headline = row.duration,
        captions = listOf(row.times),
        onClick = onClick,
        tag = "sleep.list.row.${row.sessionId}",
        position = position,
        headlineTag = "sleep.list.value",
    )
}

@Preview(name = "Sleep list empty, light", showBackground = true)
@Composable
private fun SleepListEmptyLightPreview() =
    HmTheme(darkTheme = false) {
        SleepListScreen(
            state = MetricsUiState.NoData,
            onBack = {},
            onOpenSession = {},
            onRefresh = {},
            onGrant = {},
        )
    }

@Preview(
    name = "Sleep list empty, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SleepListEmptyDarkPreview() =
    HmTheme(darkTheme = true) {
        SleepListScreen(
            state = MetricsUiState.NoData,
            onBack = {},
            onOpenSession = {},
            onRefresh = {},
            onGrant = {},
        )
    }
