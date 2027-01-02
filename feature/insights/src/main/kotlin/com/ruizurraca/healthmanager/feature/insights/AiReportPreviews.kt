package com.ruizurraca.healthmanager.feature.insights

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiImprovement
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiPoint
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import java.time.Instant
import java.time.LocalDate

@Composable
private fun Sample(
    state: AiReportUiState,
    dark: Boolean = false,
) {
    HmTheme(darkTheme = dark) { AiReportScreen(AiReportTitle.GENERAL, state, AiReportActions()) }
}

@Preview(name = "Choose", showBackground = true)
@Composable
private fun AiReportChoosePreview() {
    Sample(AiReportUiState.Choose(listOf(AiProviderId.ON_DEVICE, AiProviderId.GEMINI), canDownload = false))
}

@Preview(name = "Generating, dark", showBackground = true)
@Composable
private fun AiReportGeneratingPreview() {
    Sample(AiReportUiState.Generating, dark = true)
}

@Preview(name = "Failed, large font", showBackground = true, fontScale = 2f)
@Composable
private fun AiReportFailedPreview() {
    Sample(AiReportUiState.Failed(AiFailure.Offline))
}

/** The card opens collapsed: the brief text and the control, with the figures and details already visible. */
@Preview(name = "Report, collapsed", showBackground = true, heightDp = 1400)
@Composable
private fun AiReportReportPreview() {
    Sample(AiReportUiState.Report(PREVIEW_REPORT, PREVIEW_FIGURES))
}

@Preview(name = "Report, collapsed, dark, large font", showBackground = true, fontScale = 2f, heightDp = 2400)
@Composable
private fun AiReportReportDarkPreview() {
    Sample(AiReportUiState.Report(PREVIEW_REPORT, PREVIEW_FIGURES), dark = true)
}

/** The same report once the reader asked for the detail: nothing outside the top card moves. */
@Preview(name = "Report, expanded", showBackground = true, heightDp = 1700)
@Composable
private fun AiReportExpandedPreview() {
    HmTheme { ReportCards(PREVIEW_REPORT, PREVIEW_FIGURES, startExpanded = true) }
}

@Preview(name = "Report, expanded, dark, large font", showBackground = true, fontScale = 2f, heightDp = 2800)
@Composable
private fun AiReportExpandedDarkPreview() {
    HmTheme(darkTheme = true) { ReportCards(PREVIEW_REPORT, PREVIEW_FIGURES, startExpanded = true) }
}

private val PREVIEW_REPORT =
    AiReport(
        content =
            AiReportContent(
                headline = "You slept less than usual",
                summary = "You slept about an hour less than usual last night.",
                assessment = "You slept less than you usually do, so you may feel more tired today.",
                wentWell = listOf(AiPoint("Steady wake time", "You got up at your usual time.")),
                toImprove = listOf(AiImprovement("Later bedtime", "You went to bed late.", "Try 23:30 tonight.")),
                findings = listOf(AiFinding(AiTopic.SLEEP, "Bedtime", "00:20.", AiComparison.LOWER)),
                reference = "Adults are advised to sleep 7 hours or more.",
                missing = null,
            ),
        facts = AiPayload(AiScope.Dashboard, AiPeriod(LocalDate.EPOCH, LocalDate.EPOCH)),
        provider = AiProviderId.GEMINI,
        model = "model",
        createdAt = Instant.EPOCH,
    )

private val PREVIEW_FIGURES =
    AiReportFigures(
        accent = AccentKey.SLEEP,
        tiles =
            listOf(
                AiTile(
                    R.string.ai_tile_asleep,
                    AiValue.Text("5 h 52 min"),
                    AiDifference(false, R.string.ai_less_than_usual, "1 h 3 min"),
                ),
            ),
        chart = AiChart.Stages(R.string.ai_chart_stages, listOf(AiStageShare(SleepStageGroup.DEEP, 16, 17))),
    )
