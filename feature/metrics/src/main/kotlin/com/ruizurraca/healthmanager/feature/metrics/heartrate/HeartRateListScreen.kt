package com.ruizurraca.healthmanager.feature.metrics.heartrate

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
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCardCaption
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsPermission
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/** `heartrate`: one card per day with a stored summary, newest first, opening that day. */
@Composable
fun HeartRateListScreen(
    state: MetricsUiState<List<HeartRateListRow>>,
    onBack: () -> Unit,
    onOpenDay: (java.time.LocalDate) -> Unit,
    onRefresh: () -> Unit,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.metrics_eyebrow),
        title = stringResource(R.string.heart_label),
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
                state.cached?.let { rows ->
                    items(rows, key = { it.date.toString() }) { row ->
                        HeartRateRowCard(row = row, onClick = { onOpenDay(row.date) })
                    }
                }
            }

            is MetricsUiState.Failed -> item(key = "empty") { MetricsNoRecords() }
            is MetricsUiState.Content -> {
                items(state.value, key = { it.date.toString() }) { row ->
                    HeartRateRowCard(row = row, onClick = { onOpenDay(row.date) })
                }
            }
        }
    }
}

@Composable
private fun HeartRateRowCard(
    row: HeartRateListRow,
    onClick: () -> Unit,
) {
    MetricsCard(
        accent = AccentKey.HEART_RATE,
        onClick = onClick,
        modifier = Modifier.testTag("heartrate.list.row.${row.date}"),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.dayLabel,
                    style = HmType.cardLabel,
                    color = hmAccent(AccentKey.HEART_RATE),
                )
                row.average?.let {
                    Text(
                        text = it,
                        style = HmType.cardValue,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("heartrate.list.value"),
                    )
                }
                row.range?.let {
                    Text(
                        text = it,
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("heartrate.list.range"),
                    )
                }
                row.samples?.let { HmCardCaption(text = it) }
                row.resting?.let {
                    Text(
                        text = stringResource(R.string.hr_resting, it),
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("heartrate.list.resting"),
                    )
                }
            }
            Icon(
                painter = painterResource(DsR.drawable.ic_chevron_right),
                contentDescription = null,
                tint = hmAccent(AccentKey.HEART_RATE),
                modifier = Modifier.size(HmShape.iconSize),
            )
        }
    }
}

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
