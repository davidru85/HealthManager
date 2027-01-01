package com.ruizurraca.healthmanager.feature.insights.export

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
        }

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
