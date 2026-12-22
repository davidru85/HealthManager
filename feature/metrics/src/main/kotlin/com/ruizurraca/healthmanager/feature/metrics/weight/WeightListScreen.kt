package com.ruizurraca.healthmanager.feature.metrics.weight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsPermission
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/** `weight`: the trend with its three Y labels, the four statistics and one row per entry. */
@Composable
fun WeightListScreen(
    state: MetricsUiState<WeightListUi>,
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
    onRefresh: () -> Unit,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.metrics_eyebrow),
        title = stringResource(R.string.weight_label),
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
                state.cached?.let { ui ->
                    item(key = "chart") { WeightChartCard(ui) }
                    item(key = "stats") { WeightStatsRow(ui) }
                    items(ui.rows, key = { it.id }) { row ->
                        WeightRowCard(row = row, onClick = { onOpenEntry(row.id) })
                    }
                }
            }

            is MetricsUiState.Failed -> item(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                val ui = state.value
                item(key = "chart") { WeightChartCard(ui) }
                item(key = "stats") { WeightStatsRow(ui) }
                items(ui.rows, key = { it.id }) { row ->
                    WeightRowCard(row = row, onClick = { onOpenEntry(row.id) })
                }
            }
        }
    }
}

@Composable
private fun WeightChartCard(ui: WeightListUi) {
    MetricsStaticCard(accent = AccentKey.WEIGHT, modifier = Modifier.testTag("weight.list.chart")) {
        Text(
            text = stringResource(R.string.weight_chart_title),
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.CARD_GAP.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(ui.axis.max, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(ui.axis.mid, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(ui.axis.min, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(ui.axis.xStart, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.GRID.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            Text(ui.axis.xEnd, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeightStatsRow(ui: WeightListUi) {
    Row(
        modifier = Modifier.fillMaxWidth().testTag("weight.list.stats"),
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.CARD_GAP.dp),
    ) {
        ui.stats.forEach { stat ->
            Column(modifier = Modifier.weight(1f).testTag("weight.list.stat.${stat.nameKey}")) {
                Text(
                    text = stringResource(stat.nameKey),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = stat.value, style = HmType.body, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun WeightRowCard(
    row: WeightRow,
    onClick: () -> Unit,
) {
    MetricsCard(
        accent = AccentKey.WEIGHT,
        onClick = onClick,
        modifier = Modifier.testTag("weight.list.row.${row.id}"),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.weight_entry),
                    style = HmType.cardLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = row.value,
                    style = HmType.cardValue,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("weight.list.value"),
                )
                Text(text = row.date, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                painter = painterResource(DsR.drawable.ic_chevron_right),
                contentDescription = null,
                tint = hmAccent(AccentKey.WEIGHT),
                modifier = Modifier.size(HmShape.ICON_SIZE.dp).testTag("weight.list.chevron"),
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Weight list", showBackground = true)
@Composable
private fun WeightListPreview() =
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        WeightListScreen(
            state =
                MetricsUiState.Content(
                    WeightListUi(
                        axis = WeightAxisUi("80.0", "75.0", "70.0", "15 Mar", "15 Dec"),
                        latestFraction = 0.5f,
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
