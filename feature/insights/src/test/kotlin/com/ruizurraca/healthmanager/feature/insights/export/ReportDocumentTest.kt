package com.ruizurraca.healthmanager.feature.insights.export

import androidx.test.core.app.ApplicationProvider
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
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
import com.ruizurraca.healthmanager.feature.insights.AiChart
import com.ruizurraca.healthmanager.feature.insights.AiDifference
import com.ruizurraca.healthmanager.feature.insights.AiReportFigures
import com.ruizurraca.healthmanager.feature.insights.AiStageShare
import com.ruizurraca.healthmanager.feature.insights.AiTile
import com.ruizurraca.healthmanager.feature.insights.AiValue
import com.ruizurraca.healthmanager.feature.insights.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ReportDocumentTest {
    private val words = ResourceWords(ApplicationProvider.getApplicationContext())

    private val content =
        AiReportContent(
            headline = "You slept less",
            summary = "About an hour shorter than usual.",
            assessment = "Shorter than usual.",
            wentWell = listOf(AiPoint("Wake time", "Steady.")),
            toImprove = listOf(AiImprovement("Bedtime", "Late.", "Try 23:30.")),
            findings = listOf(AiFinding(AiTopic.SLEEP, "Later bedtime", "00:20.", AiComparison.LOWER)),
            reference = "7 hours or more.",
            missing = "No stages.",
        )

    private val figures =
        AiReportFigures(
            accent = AccentKey.SLEEP,
            tiles =
                listOf(
                    AiTile(
                        R.string.ai_tile_asleep,
                        AiValue.Text("5 h 52 min"),
                        AiDifference(false, R.string.ai_less_than_usual, "45 min"),
                    ),
                    AiTile(R.string.ai_tile_top_type, AiValue.Exercise(ExerciseType.RUNNING)),
                ),
            chart = AiChart.Stages(R.string.ai_chart_stages, listOf(AiStageShare(SleepStageGroup.DEEP, 16, 17))),
        )

    private fun markdown(
        content: AiReportContent = this.content,
        figures: AiReportFigures = this.figures,
    ): String {
        val report =
            AiReport(
                content,
                AiPayload(AiScope.Dashboard, AiPeriod(LocalDate.EPOCH, LocalDate.EPOCH)),
                AiProviderId.GEMINI,
                "gemini-x",
                Instant.EPOCH,
            )
        return MarkdownReport.write(reportDocument(report, figures, words, "1 January 2027"))
    }

    @Test
    fun `given a report then the file holds every block in the screen's order`() {
        assertThat(markdown()).isEqualTo(
            """
            |# Health report
            |
            |1 January 2027
            |
            |## You slept less
            |
            |About an hour shorter than usual.
            |
            |Shorter than usual.
            |
            |## What went well
            |
            |### Wake time
            |
            |Steady.
            |
            |## What to improve
            |
            |### Bedtime
            |
            |Late.
            |
            |What you can do: Try 23:30.
            |
            |## Your figures
            |
            || Measure | Value | Compared |
            || --- | --- | --- |
            || Asleep | 5 h 52 min | 45 min less than usual |
            || Main activity | Running |  |
            |
            |## Sleep stages, this night and usual
            |
            |Deep: 16 % (usual 17 %)
            |
            |## Details
            |
            |### Later bedtime
            |
            |00:20.
            |
            |Lower than usual
            |
            |## General guidance
            |
            |7 hours or more.
            |
            |No stages.
            |
            |Written by an AI from your data. It is not medical advice and may be wrong.
            |
            |Gemini · gemini-x
            |
            """.trimMargin(),
        )
    }

    @Test
    fun `given a chart of values then they are a table`() {
        val chart = AiChart.Bars(R.string.ai_chart_weeks, emptyList(), listOf("5 Jan" to "7,857"))

        assertThat(markdown(figures = AiReportFigures(chart = chart))).contains("| 5 Jan | 7,857 |")
    }

    @Test
    fun `given nothing went well and no figures then those headings are absent`() {
        val written = markdown(content.copy(wentWell = emptyList()), AiReportFigures())

        assertThat(written).doesNotContain("What went well")
        assertThat(written).doesNotContain("Your figures")
    }

    @Test
    fun `given Markdown characters in the model's text then they are escaped`() {
        val written = markdown(content.copy(headline = "# *a* [b](c) | d", assessment = "- one\ntwo"))

        assertThat(written).contains("## \\# \\*a\\* \\[b\\](c) \\| d\n")
        assertThat(written).contains("\n\\- one two\n")
    }

    /** The file is the whole report, whatever the screen's state: the brief text never replaces the detail. */
    @Test
    fun `given a report then both the summary and the detailed assessment are in the file`() {
        val written = markdown()

        assertThat(written).contains("About an hour shorter than usual.")
        assertThat(written).contains("Shorter than usual.")
        assertThat(written).contains("Try 23:30.")
        assertThat(written.indexOf("Shorter than usual."))
            .isGreaterThan(written.indexOf("About an hour shorter than usual."))
    }
}
