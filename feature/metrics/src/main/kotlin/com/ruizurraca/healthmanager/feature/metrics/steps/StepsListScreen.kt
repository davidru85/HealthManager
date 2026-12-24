package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.AiPill
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsPermission
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsSkeletonCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import java.time.LocalDate
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/** A fixed day for the previews: a preview that followed the clock would drift every capture. */
private const val PREVIEW_YEAR = 2026
private const val PREVIEW_MONTH = 12
private const val PREVIEW_DAY = 15

/**
 * The steps list: one clickable card per day that has a row, newest first, opening the day's detail.
 *
 * The screen is stateless: the ViewModel owns the state, and every string comes from resources. The
 * unit is printed once, in the header card (`[Q13]=A`), never on every row.
 */
@Composable
fun StepsListScreen(
    state: MetricsUiState<StepsListContent>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onGrant: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    progress: Boolean = false,
    freshness: com.ruizurraca.healthmanager.feature.metrics.ui.MetricsFreshness? = null,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.metrics_eyebrow),
        title = stringResource(R.string.steps_label),
        onBack = onBack,
        modifier = modifier,
        trailing = {
            androidx.compose.material3.IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("steps.list.refresh"),
            ) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.refresh),
                )
            }
        },
        progress = progress,
        freshness = freshness,
        pill = { AiPill() },
    ) {
        when (state) {
            MetricsUiState.Loading -> {
                item(key = "loading") { MetricsSkeletonCard() }
            }

            MetricsUiState.NoData -> {
                item(key = "empty") { MetricsNoRecords() }
            }

            is MetricsUiState.PermissionMissing -> {
                item(key = "permission") { MetricsPermission(onGrant = onGrant) }
                state.cached?.let { content ->
                    items(
                        content.rows,
                        key = { it.date.toString() },
                    ) { row -> StepsRow(row = row, onClick = { onOpenDay(row.date) }) }
                }
            }

            is MetricsUiState.Failed -> {
                item(key = "banner") {
                    com.ruizurraca.healthmanager.feature.metrics.ui
                        .MetricsBanner(text = state.message)
                }
                state.cached?.let { content ->
                    items(
                        content.rows,
                        key = { it.date.toString() },
                    ) { row -> StepsRow(row = row, onClick = { onOpenDay(row.date) }) }
                }
            }

            is MetricsUiState.Content -> {
                item(key = "header_card") { StepsHeaderCard(content = state.value) }
                items(
                    state.value.rows,
                    key = { it.date.toString() },
                ) { row -> StepsRow(row = row, onClick = { onOpenDay(row.date) }) }
            }
        }
    }
}

@Composable
private fun StepsHeaderCard(content: StepsListContent) {
    MetricsCard(accent = AccentKey.STEPS, onClick = null) {
        Text(
            text = stringResource(com.ruizurraca.healthmanager.core.designsystem.R.string.steps_unit),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.STEPS),
        )
        Text(
            text = stringResource(R.string.steps_list_count, content.rows.size),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("steps.list.count"),
        )
    }
}

@Composable
private fun StepsRow(
    row: StepsListRow,
    onClick: () -> Unit,
) {
    MetricsCard(
        accent = AccentKey.STEPS,
        onClick = onClick,
        modifier = Modifier.testTag("steps.list.row.${row.date}"),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = labelText(row.label),
                    style = HmType.cardLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = row.numericDate,
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = row.value,
                style = HmType.cardValue,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("steps.list.value").clearAndSetSemantics { contentDescription = row.value },
            )
            Icon(
                painter = painterResource(DsR.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .padding(
                            start = HmSpacing.grid,
                        ).size(HmShape.iconSize)
                        .testTag("steps.list.chevron"),
            )
        }
    }
}

@Composable
private fun labelText(label: StepDayLabel): String =
    when (label) {
        StepDayLabel.Today -> stringResource(R.string.today)
        StepDayLabel.Yesterday -> stringResource(R.string.yesterday)
        is StepDayLabel.Weekday -> label.text
    }

@Preview(name = "Steps list, light", showBackground = true)
@Composable
private fun StepsListLightPreview() = StepsListPreview(dark = false)

@Preview(name = "Steps list, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StepsListDarkPreview() = StepsListPreview(dark = true)

@Composable
private fun StepsListPreview(dark: Boolean) {
    HmTheme(darkTheme = dark) {
        StepsListScreen(
            state = MetricsUiState.Content(previewContent()),
            onBack = {},
            onRefresh = {},
            onGrant = {},
            onOpenDay = {},
        )
    }
}

@Preview(name = "Steps list empty, light", showBackground = true)
@Preview(
    name = "Steps list empty, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun StepsListEmptyPreview() {
    HmTheme {
        StepsListScreen(
            state = MetricsUiState.NoData,
            onBack = {},
            onRefresh = {},
            onGrant = {},
            onOpenDay = {},
        )
    }
}

@Preview(name = "Steps list permission, light", showBackground = true)
@Preview(
    name = "Steps list permission, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun StepsListPermissionPreview() {
    HmTheme {
        StepsListScreen(
            state = MetricsUiState.PermissionMissing(cached = null),
            onBack = {},
            onRefresh = {},
            onGrant = {},
            onOpenDay = {},
        )
    }
}

private fun previewContent(): StepsListContent {
    val today = LocalDate.of(PREVIEW_YEAR, PREVIEW_MONTH, PREVIEW_DAY)
    return StepsListContent(
        rows =
            listOf(
                StepsListRow(today, StepDayLabel.Today, "12,345", "15 Dec"),
                StepsListRow(today.minusDays(1), StepDayLabel.Yesterday, "9,120", "14 Dec"),
                StepsListRow(today.minusDays(2), StepDayLabel.Weekday("SUNDAY 13 DEC"), "0", "13 Dec"),
            ),
        phase = TypePhase.UP_TO_DATE,
        importProgress = null,
        lastSuccessAt = null,
    )
}
