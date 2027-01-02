package com.ruizurraca.healthmanager.feature.insights.export

import androidx.test.core.app.ApplicationProvider
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isLessThan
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
import com.ruizurraca.healthmanager.core.ui.LabeledBar
import com.ruizurraca.healthmanager.core.ui.LinePoint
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
        assertThat(markdown()).isEqualTo(expectedFile)
    }

    /** One report as a file: the order and the drawn bars of `docs/tasks/P19.md` §17.4. */
    private val expectedFile =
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
            |Asleep: 5 h 52 min
            |`███████████████░░░░░`
            |45 min less than usual
            |
            |## Sleep stages, this night and usual
            |
            |Deep 16 %
            |`████████████████████`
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
        """.trimMargin()

    @Test
    fun `given a chart of values then they are a table`() {
        val chart = AiChart.Bars(R.string.ai_chart_weeks, emptyList(), listOf("5 Jan" to "7,857"))

        assertThat(markdown(figures = AiReportFigures(chart = chart))).contains("| 5 Jan | 7,857 |")
    }

    /** A figure the app compares against the reader's own usual gets a drawn bar beside its sentence (P20-06). */
    @Test
    fun `given a figure with a comparison then the file draws its bar and keeps the sentence`() {
        val written = markdown()

        assertThat(written).contains("45 min less than usual")
        assertThat(written).contains("█")
    }

    @Test
    fun `given a figure without a comparison then no bar is drawn for it`() {
        val plain = AiTile(R.string.ai_tile_value, AiValue.Text("100.8 kg"))

        val written = markdown(figures = AiReportFigures(tiles = listOf(plain)))

        assertThat(written).contains("100.8 kg")
        assertThat(written).doesNotContain("█")
    }

    /** A chart is visible in the file, and each row is drawn from its own value, never invented. */
    @Test
    fun `given a bars chart then every value becomes a bar and the highest is named`() {
        val bars =
            listOf(
                LabeledBar("Mon", "7,857", 7_857.0),
                LabeledBar("Tue", "3,000", 3_000.0),
                LabeledBar("Wed", "12,000", 12_000.0),
            )

        val written = markdown(figures = AiReportFigures(chart = AiChart.Bars(R.string.ai_chart_weeks, bars)))

        assertThat(written).contains("| Mon | 7,857 |")
        assertThat(written).contains("| Wed | 12,000 |")
        // Drawn against the highest value: the tallest bar is full and the smallest is a fraction of it.
        val drawn = written.lines().filter { it.startsWith("`█") }.map { it.count { cell -> cell == '█' } }
        assertThat(drawn).hasSize(3)
        assertThat(drawn.max()).isEqualTo(20)
        assertThat(drawn.min()).isLessThan(12)
    }

    @Test
    fun `given a stage chart then the four shares are shown with their usual values`() {
        val chart =
            AiChart.Stages(
                R.string.ai_chart_stages,
                listOf(
                    AiStageShare(SleepStageGroup.DEEP, 16, 17),
                    AiStageShare(SleepStageGroup.REM, 21, 20),
                ),
            )

        val written = markdown(figures = AiReportFigures(chart = chart))

        assertThat(written).contains("Deep: 16 % (usual 17 %)")
        assertThat(written).contains("█")
    }

    @Test
    fun `given a line chart then its points become bars and its ends are named`() {
        val chart =
            AiChart.Line(
                R.string.ai_chart_rate,
                listOf(LinePoint(0f, 54.0), LinePoint(1f, 61.0), LinePoint(2f, 58.0)),
                54.0,
                61.0,
                listOf("54", "57.5", "61"),
                listOf("Mon", "Wed", "Fri"),
                listOf("Mon" to "54", "Wed" to "61", "Fri" to "58"),
            )

        val written = markdown(figures = AiReportFigures(chart = chart))

        assertThat(written).contains("| Mon | 54 |")
        assertThat(written).contains("█")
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
