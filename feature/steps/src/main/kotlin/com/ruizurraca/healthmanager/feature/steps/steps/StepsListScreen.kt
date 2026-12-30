package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmGroup
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.MetricsListRow
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsPermission
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsSkeletonCard
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.steps.R
import java.time.LocalDate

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
    onRetry: () -> Unit = {},
    progress: Boolean = false,
    freshness: com.ruizurraca.healthmanager.core.ui.MetricsFreshness? = null,
    historyProgress: com.ruizurraca.healthmanager.core.model.ImportProgress? = null,
    loadOlder: com.ruizurraca.healthmanager.core.model.LoadOlderState =
        com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
    onLoadOlder: () -> Unit = {},
) {
    MetricsScreen(
        eyebrow = stringResource(com.ruizurraca.healthmanager.core.ui.R.string.metrics_eyebrow),
        title = stringResource(R.string.steps_label),
        onBack = onBack,
        modifier = modifier,
        refresh = onRefresh,
        progress = progress,
        freshness = freshness,
        pill = { AiPill() },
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
            MetricsUiState.Loading -> hmSection(key = "loading") { MetricsSkeletonCard() }
            MetricsUiState.NoData -> hmSection(key = "empty") { MetricsNoRecords() }

            MetricsUiState.NotSynced -> {
                hmSection(key = "not_synced") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsNotSynced()
                }
            }

            is MetricsUiState.PermissionMissing -> {
                hmSection(key = "permission") { MetricsPermission(onGrant = onGrant) }
                state.cached?.let { content ->
                    hmGroup(content.rows, key = { it.date.toString() }) { row, position ->
                        StepsRow(row = row, position = position, onClick = { onOpenDay(row.date) })
                    }
                }
            }

            is MetricsUiState.Failed -> {
                hmSection(key = "banner") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsFailed(state = state, onRetry = onRetry)
                }
                state.cached?.let { content ->
                    hmGroup(content.rows, key = { it.date.toString() }) { row, position ->
                        StepsRow(row = row, position = position, onClick = { onOpenDay(row.date) })
                    }
                }
            }

            is MetricsUiState.Content -> {
                hmSection(key = "count") { StepsCount(state.value) }
                // DESIGN §14.7: every row of the list is one group, so the days read as one block.
                hmGroup(state.value.rows, key = { it.date.toString() }) { row, position ->
                    StepsRow(row = row, position = position, onClick = { onOpenDay(row.date) })
                }
            }
        }
    }
}

/**
 * DESIGN §6.3: `Days with data: N` is a caption **without a card**, directly under the header. A card
 * would give it the same weight as the rows, which carry the days themselves.
 */
@Composable
private fun StepsCount(content: StepsListContent) {
    Text(
        text = stringResource(R.string.steps_list_count, content.rows.size),
        style = HmType.caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("steps.list.count"),
    )
}

@Composable
private fun StepsRow(
    row: StepsListRow,
    position: HmGroupPosition,
    onClick: () -> Unit,
) {
    MetricsListRow(
        accent = AccentKey.STEPS,
        label = labelText(row.label),
        // DESIGN §6.3: `8,432 steps` — the unit is part of the headline, written once.
        headline = "${row.value} ${stringResource(com.ruizurraca.healthmanager.core.designsystem.R.string.steps_unit)}",
        captions = listOf(row.numericDate),
        onClick = onClick,
        tag = "steps.list.row.${row.date}",
        position = position,
        headlineTag = "steps.list.value",
        chevronTag = "steps.list.chevron",
    )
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
