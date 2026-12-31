package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCardCaption
import com.ruizurraca.healthmanager.core.designsystem.HmHeroCard
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.AiPillKind
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCard
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardUi
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.heartrate.R
import com.ruizurraca.healthmanager.core.ui.R as CoreStrings

/**
 * `heartrate/{date}`: the day's hero and the shared range card for the whole local day. When the
 * day has no points the card is not composed and one line says so, rather than an empty chart.
 */
@Composable
fun HeartRateDayScreen(
    state: MetricsUiState<HeartRateDayUi>,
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
        eyebrow = state.longDateOrEmpty(),
        title = stringResource(R.string.heart_detail_title),
        progress = progress,
        onBack = onBack,
        pill = { AiPill(kind = AiPillKind.ASK, onClick = onAskAi) },
        modifier = modifier,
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
                hmSection(key = "hr_hero") { HeartRateHero(ui) }
                when {
                    heartRate != null ->
                        hmSection(key = "hr_card") {
                            HeartRateChartCard(ui = heartRate, modifier = Modifier.testTag("heartrate.detail.chart"))
                        }
                    // A resting-only day has content but no series to chart: the hero already carries the
                    // value, so the line that denies the day would be wrong here.
                    ui.resting == null ->
                        hmSection(key = "hr_none") {
                            Text(
                                text = stringResource(R.string.hr_no_samples),
                                style = HmType.body,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("heartrate.detail.no_samples"),
                            )
                        }
                }
            }
        }
    }
}

@Composable
private fun HeartRateHero(ui: HeartRateDayUi) {
    HmHeroCard(accent = AccentKey.HEART_RATE) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(CoreStrings.string.heart_label),
                style = HmType.cardLabel,
                color = hmAccent(AccentKey.HEART_RATE),
            )
            ui.average?.let {
                Text(
                    text = it,
                    style = HmType.heroValue,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("heartrate.detail.avg"),
                )
            }
            ui.range?.let {
                Text(
                    text = it,
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("heartrate.detail.range"),
                )
            }
            ui.samples?.let { HmCardCaption(text = it, modifier = Modifier.testTag("heartrate.detail.samples")) }
            ui.resting?.let {
                Text(
                    text = stringResource(R.string.hr_resting, it),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("heartrate.detail.resting"),
                )
            }
        }
    }
}

/** The eyebrow is the day's long date while the state has one; empty otherwise. */
private fun MetricsUiState<HeartRateDayUi>.longDateOrEmpty(): String =
    (this as? MetricsUiState.Content)?.value?.longDate.orEmpty()

@Preview(name = "Heart-rate day empty, light", showBackground = true)
@Composable
private fun HeartRateDayEmptyLightPreview() =
    HmTheme(darkTheme = false) {
        HeartRateDayScreen(
            state = MetricsUiState.NoData,
            onBack = {},
            onRefresh = {},
        )
    }

@Preview(name = "Heart-rate day resting only, light", showBackground = true)
@Composable
private fun HeartRateDayRestingOnlyLightPreview() =
    HmTheme(darkTheme = false) {
        HeartRateDayScreen(
            state =
                MetricsUiState.Content(
                    HeartRateDayUi(
                        longDate = "Tuesday, 15 December",
                        average = null,
                        range = null,
                        resting = "58 bpm",
                        samples = null,
                    ),
                ),
            onBack = {},
            onRefresh = {},
        )
    }

@Preview(
    name = "Heart-rate day empty, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HeartRateDayEmptyDarkPreview() =
    HmTheme(darkTheme = true) {
        HeartRateDayScreen(
            state = MetricsUiState.NoData,
            onBack = {},
            onRefresh = {},
        )
    }
