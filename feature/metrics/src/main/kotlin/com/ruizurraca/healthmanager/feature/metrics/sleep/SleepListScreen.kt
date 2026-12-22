package com.ruizurraca.healthmanager.feature.metrics.sleep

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsFreshness
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsPermission
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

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
    freshness: MetricsFreshness? = null,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.metrics_eyebrow),
        title = stringResource(R.string.sleep_label),
        onBack = onBack,
        trailing = {
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("metrics.refresh")) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.refresh),
                )
            }
        },
        freshness = freshness,
        modifier = modifier,
    ) {
        when (state) {
            MetricsUiState.Loading -> Unit
            MetricsUiState.NoData -> item(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.PermissionMissing -> {
                item(key = "permission") { MetricsPermission(onGrant = onGrant) }
                state.cached?.let { ui ->
                    ui.chart?.let { chart ->
                        item(key = "chart") { SleepChartCard(chart) }
                    }
                    items(ui.rows, key = { it.sessionId }) { row ->
                        SleepRowCard(row = row, onClick = { onOpenSession(row.sessionId) })
                    }
                }
            }

            is MetricsUiState.Failed -> item(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                val ui = state.value
                ui.chart?.let { chart ->
                    item(key = "chart") { SleepChartCard(chart) }
                }
                items(ui.rows, key = { it.sessionId }) { row ->
                    SleepRowCard(row = row, onClick = { onOpenSession(row.sessionId) })
                }
            }
        }
    }
}

/** The week's bars: one per wake date with a night, then the average and the best. */
@Composable
private fun SleepChartCard(chart: SleepListChart) {
    MetricsStaticCard(accent = AccentKey.SLEEP, modifier = Modifier.testTag("sleep.list.chart")) {
        Text(
            text = stringResource(R.string.sleep_week_title),
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.CARD_GAP.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            chart.bars.forEach { bar ->
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Text(text = bar.hours, style = HmType.caption, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = bar.weekday,
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.CARD_GAP.dp),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.SCREEN_MARGIN.dp),
        ) {
            chart.average?.let { average ->
                Text(
                    text = stringResource(R.string.sleep_average, average),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("sleep.list.avg"),
                )
            }
            chart.best?.let { best ->
                Text(
                    text = stringResource(R.string.sleep_best, best),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("sleep.list.best"),
                )
            }
        }
    }
}

/** One recorded session: its label, its own duration, its two timestamps, and the way in. */
@Composable
private fun SleepRowCard(
    row: SleepListRow,
    onClick: () -> Unit,
) {
    MetricsCard(
        accent = AccentKey.SLEEP,
        onClick = onClick,
        modifier = Modifier.testTag("sleep.list.row.${row.sessionId}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                        stringResource(
                            if (row.label == SleepRowLabel.NAP) R.string.sleep_nap else R.string.sleep_session,
                        ),
                    style = HmType.cardLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = row.duration,
                    style = HmType.cardValue,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("sleep.list.value"),
                )
                Text(
                    text = row.times,
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(DsR.drawable.ic_chevron_right),
                contentDescription = null,
                tint = hmAccent(AccentKey.SLEEP),
                modifier = Modifier.size(HmShape.ICON_SIZE.dp),
            )
        }
    }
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

@Preview(name = "Sleep list empty, dark", showBackground = true, backgroundColor = 0xFF0A0B12)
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
