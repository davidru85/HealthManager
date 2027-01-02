package com.ruizurraca.healthmanager.feature.insights.export

import kotlin.math.roundToInt

/** Markdown for a [ReportDocument]. Every text is escaped: the model writes plain text, never markup. */
object MarkdownReport {
    fun write(document: ReportDocument): String = document.blocks.joinToString("\n\n", postfix = "\n") { block(it) }

    private fun block(block: ReportBlock): String =
        when (block) {
            is ReportBlock.Title -> "# ${escape(block.text)}"
            is ReportBlock.Heading -> "## ${escape(block.text)}"
            is ReportBlock.Subheading -> "### ${escape(block.text)}"
            is ReportBlock.Paragraph -> escape(block.text)
            is ReportBlock.Table ->
                (listOf(row(block.header), row(block.header.map { "---" }, escaped = false)) + block.rows.map(::row))
                    .joinToString("\n")
            is ReportBlock.Bar -> bar(block)
            is ReportBlock.StackedBar -> stacked(block)
        }

    /** Plain block characters, so a file without a renderer still shows the size and a reader hears the sentence. */
    private fun bar(block: ReportBlock.Bar): String {
        val filled = (block.fraction * BAR_CELLS).roundToInt().coerceIn(1, BAR_CELLS)
        val drawn = "█".repeat(filled) + "░".repeat(BAR_CELLS - filled)
        val text = "${escape(block.label)}: ${escape(block.value)}"
        return if (block.sentence == null) "$text\n`$drawn`" else "$text\n`$drawn`\n${escape(block.sentence)}"
    }

    private fun stacked(block: ReportBlock.StackedBar): String {
        val whole = block.segments.sumOf { it.share }.takeIf { it > 0.0 } ?: return ""
        val cells = block.segments.map { (it.share / whole * BAR_CELLS).roundToInt() }
        return block.segments
            .map { segment -> "${escape(segment.label)} ${segment.share.roundToInt()} %" }
            .joinToString("\n") + "\n" + "`" + cells.joinToString("") { "█".repeat(it.coerceAtLeast(0)) } + "`"
    }

    private const val BAR_CELLS = 20

    private fun row(
        cells: List<String>,
        escaped: Boolean = true,
    ) = cells.joinToString(" | ", prefix = "| ", postfix = " |") { if (escaped) escape(it) else it }

    private fun escape(text: String): String =
        text
            .replace(LINE_BREAKS, " ")
            .replace(MARKUP) { "\\${it.value}" }
            .replace(BLOCK_START) { "${it.groupValues[1]}\\${it.groupValues[2]}" }

    private val LINE_BREAKS = Regex("\\s*\\R\\s*")

    private val MARKUP = Regex("[\\\\`*_\\[\\]<>|#]")

    /** What would start a list: `-`, `+`, or the dot of `1.`. */
    private val BLOCK_START = Regex("^(\\d*)([-+]|(?<=\\d)[.)])(?=\\s)")
}
