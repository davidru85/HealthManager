package com.ruizurraca.healthmanager.feature.insights.export

import android.content.Context
import androidx.annotation.StringRes
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.ui.exerciseTypeLabelRes
import com.ruizurraca.healthmanager.feature.insights.AiChart
import com.ruizurraca.healthmanager.feature.insights.AiReportFigures
import com.ruizurraca.healthmanager.feature.insights.AiTile
import com.ruizurraca.healthmanager.feature.insights.AiValue
import com.ruizurraca.healthmanager.feature.insights.R
import com.ruizurraca.healthmanager.feature.insights.displayName
import com.ruizurraca.healthmanager.feature.insights.label

sealed interface ReportBlock {
    data class Title(
        val text: String,
    ) : ReportBlock

    data class Heading(
        val text: String,
    ) : ReportBlock

    data class Subheading(
        val text: String,
    ) : ReportBlock

    data class Paragraph(
        val text: String,
    ) : ReportBlock

    data class Table(
        val header: List<String>,
        val rows: List<List<String>>,
    ) : ReportBlock
}

/** A report as a file holds it, whatever the format: `docs/tasks/P19.md` §17.4. */
data class ReportDocument(
    val blocks: List<ReportBlock>,
)

/** The app's words, so the document is built without a composition. */
interface ReportWords {
    fun text(
        @StringRes id: Int,
        vararg args: Any,
    ): String

    fun exercise(type: ExerciseType): String
}

class ResourceWords(
    private val context: Context,
) : ReportWords {
    override fun text(
        id: Int,
        vararg args: Any,
    ): String = context.getString(id, *args)

    override fun exercise(type: ExerciseType): String = context.getString(exerciseTypeLabelRes(type))
}

/** [date] is when the report was written, already formatted. Blocks follow the screen's order. */
fun reportDocument(
    report: AiReport,
    figures: AiReportFigures,
    words: ReportWords,
    date: String,
): ReportDocument =
    ReportDocument(
        buildList {
            add(ReportBlock.Title(words.text(R.string.ai_export_title)))
            add(ReportBlock.Paragraph(date))
            assessment(report, words)
            figures(figures.tiles, words)
            figures.chart?.let { chart(it, words) }
            details(report, words)
            add(ReportBlock.Paragraph(words.text(R.string.ai_disclaimer)))
            add(ReportBlock.Paragraph("${report.provider.displayName()} · ${report.model}"))
        },
    )

private fun MutableList<ReportBlock>.assessment(
    report: AiReport,
    words: ReportWords,
) {
    val content = report.content
    add(ReportBlock.Heading(content.headline))
    add(ReportBlock.Paragraph(content.summary))
    add(ReportBlock.Paragraph(content.assessment))
    if (content.wentWell.isNotEmpty()) add(ReportBlock.Heading(words.text(R.string.ai_went_well)))
    content.wentWell.forEach { point(it.title, it.text) }
    if (content.toImprove.isNotEmpty()) add(ReportBlock.Heading(words.text(R.string.ai_to_improve)))
    content.toImprove.forEach {
        point(it.title, it.text)
        if (it.advice.isNotBlank()) {
            val label = words.text(R.string.ai_how_to_improve)
            add(ReportBlock.Paragraph(words.text(R.string.ai_export_labelled, label, it.advice)))
        }
    }
}

private fun MutableList<ReportBlock>.point(
    title: String,
    text: String,
) {
    if (title.isNotBlank()) add(ReportBlock.Subheading(title))
    add(ReportBlock.Paragraph(text))
}

private fun MutableList<ReportBlock>.figures(
    tiles: List<AiTile>,
    words: ReportWords,
) {
    if (tiles.isEmpty()) return
    val header = listOf(R.string.ai_export_measure, R.string.ai_export_value, R.string.ai_export_compared)
    val rows =
        tiles.map { tile ->
            val value =
                when (val shown = tile.value) {
                    is AiValue.Text -> shown.text
                    is AiValue.Exercise -> words.exercise(shown.type)
                }
            val compared = tile.difference?.let { words.text(it.words, it.amount) }.orEmpty()
            listOf(words.text(tile.label), value, compared)
        }
    add(ReportBlock.Heading(words.text(R.string.ai_export_figures)))
    add(ReportBlock.Table(header.map { words.text(it) }, rows))
}

private fun MutableList<ReportBlock>.chart(
    chart: AiChart,
    words: ReportWords,
) {
    add(ReportBlock.Heading(words.text(chart.title)))
    val header = listOf(words.text(R.string.ai_export_when), words.text(R.string.ai_export_value))

    fun table(rows: List<Pair<String, String>>) = add(ReportBlock.Table(header, rows.map { it.toList() }))
    when (chart) {
        is AiChart.Bars -> table(chart.rows)
        is AiChart.Line -> table(chart.rows)
        is AiChart.Stages ->
            chart.shares.forEach { share ->
                val name = words.text(share.group.label())
                val usual = share.usualPercent
                val text =
                    if (usual == null) {
                        words.text(R.string.ai_stage, name, share.percent)
                    } else {
                        words.text(R.string.ai_stage_with_usual, name, share.percent, usual)
                    }
                add(ReportBlock.Paragraph(text))
            }
    }
}

private fun MutableList<ReportBlock>.details(
    report: AiReport,
    words: ReportWords,
) {
    val content = report.content
    if (content.findings.isNotEmpty()) add(ReportBlock.Heading(words.text(R.string.ai_export_details)))
    content.findings.forEach { finding ->
        point(finding.title, finding.text)
        when (finding.versusUsual) {
            AiComparison.HIGHER -> R.string.ai_finding_higher
            AiComparison.SAME -> R.string.ai_finding_same
            AiComparison.LOWER -> R.string.ai_finding_lower
            AiComparison.UNKNOWN -> null
        }?.let { add(ReportBlock.Paragraph(words.text(it))) }
    }
    content.reference?.let {
        add(ReportBlock.Heading(words.text(R.string.ai_general_guidance)))
        add(ReportBlock.Paragraph(it))
    }
    content.missing?.let { add(ReportBlock.Paragraph(it)) }
}
