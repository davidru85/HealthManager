package com.ruizurraca.healthmanager.feature.weight.weight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmStat
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.hmGroup
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.LinePoint
import com.ruizurraca.healthmanager.core.ui.MetricsListRow
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsPermission
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.core.ui.MetricsTrendChart
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.weight.R
import com.ruizurraca.healthmanager.core.ui.R as CoreStrings

/** `weight`: the trend with its three Y labels, the four statistics and one row per entry. */
@Composable
fun WeightListScreen(
    state: MetricsUiState<WeightListUi>,
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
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
        title = stringResource(R.string.weight_label),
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
                state.cached?.let { ui ->
                    hmSection(key = "chart") { WeightChartCard(ui) }
                    hmGroup(ui.rows, key = { it.id }) { row, position ->
                        WeightRowCard(
                            row = row,
                            position = position,
                            modifier = rowModifier(row.id),
                            onClick = { onOpenEntry(row.id) },
                        )
                    }
                }
            }

            is MetricsUiState.Failed -> hmSection(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                val ui = state.value
                hmSection(key = "chart") { WeightChartCard(ui) }
                hmGroup(ui.rows, key = { it.id }) { row, position ->
                    WeightRowCard(
                        row = row,
                        position = position,
                        modifier = rowModifier(row.id),
                        onClick = { onOpenEntry(row.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightChartCard(ui: WeightListUi) {
    MetricsStaticCard(modifier = Modifier.testTag("weight.list.chart")) {
        Text(
            text = stringResource(R.string.weight_chart_title),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.WEIGHT),
        )
        // DESIGN §12: three gridlines with min, mid and max, the line with its dots, the vertical fill
        // and the dashed line at the latest entry. The axis labels are the same strings the design
        // always printed; they are handed to the chart instead of being drawn by hand beside it.
        MetricsTrendChart(
            points = ui.points,
            yMin = ui.axis.minKg,
            yMax = ui.axis.maxKg,
            yLabels = listOf(ui.axis.min, ui.axis.mid, ui.axis.max),
            xLabels = listOf(ui.axis.xStart, ui.axis.xEnd),
            description =
                stringResource(
                    R.string.weight_chart_description,
                    ui.axis.xStart,
                    ui.axis.xEnd,
                    ui.axis.min,
                    ui.axis.max,
                ),
            accent = AccentKey.WEIGHT,
            modifier = Modifier.testTag("weight.list.chart.plot"),
            fill = true,
            dashedAt = ui.dashedAt,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.cardGap).testTag("weight.list.stats"),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.sectionGap),
        ) {
            ui.stats.forEach { stat ->
                HmStat(
                    label = stringResource(stat.nameKey),
                    value = stat.value,
                    modifier = Modifier.testTag("weight.list.stat.${stat.nameKey}"),
                )
            }
        }
    }
}

@Composable
private fun WeightRowCard(
    row: WeightRow,
    position: HmGroupPosition,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    MetricsListRow(
        modifier = modifier,
        accent = AccentKey.WEIGHT,
        label = stringResource(R.string.weight_entry),
        headline = row.value,
        captions = listOf(row.date),
        onClick = onClick,
        tag = "weight.list.row.${row.id}",
        position = position,
        headlineTag = "weight.list.value",
        chevronTag = "weight.list.chevron",
    )
}

private val PREVIEW_AXIS = WeightAxisUi("80.0", "75.0", "70.0", "15 Mar", "15 Dec", 80.0, 75.0, 70.0)
private val PREVIEW_POINTS = listOf(LinePoint(0f, 80.0), LinePoint(1f, 75.0))
private const val PREVIEW_LATEST = 75.0

@androidx.compose.ui.tooling.preview.Preview(name = "Weight list", showBackground = true)
@Composable
private fun WeightListPreview() =
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        WeightListScreen(
            state =
                MetricsUiState.Content(
                    WeightListUi(
                        axis = PREVIEW_AXIS,
                        points = PREVIEW_POINTS,
                        dashedAt = PREVIEW_LATEST,
                        stats =
                            listOf(
                                WeightStat(R.string.weight_current, "75.0 kg"),
                                WeightStat(R.string.weight_min, "75.0 kg"),
                                WeightStat(R.string.weight_max, "80.0 kg"),
                                WeightStat(R.string.weight_change, "\u22125.0 kg"),
                            ),
                        rows = listOf(WeightRow("a", "75.0 kg", "15/12/2026 09:00")),
                    ),
                ),
            onBack = {},
            onOpenEntry = {},
            onRefresh = {},
            onGrant = {},
        )
    }
