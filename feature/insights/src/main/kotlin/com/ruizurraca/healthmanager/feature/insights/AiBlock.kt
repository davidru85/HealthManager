package com.ruizurraca.healthmanager.feature.insights

/** The only Markdown a report may use (`docs/tasks/P19.md` §3.3). */
sealed interface AiBlock {
    data class Heading(
        val level: Int,
        val text: String,
    ) : AiBlock

    data class Bullet(
        val text: String,
    ) : AiBlock

    data object Divider : AiBlock

    data class Tip(
        val text: String,
    ) : AiBlock

    data class Paragraph(
        val text: String,
    ) : AiBlock
}

private const val TIP = "> [!TIP]"
private const val QUOTE = ">"

/** One block per line; a model that writes anything else is shown as it wrote it. */
fun parseAiMarkdown(text: String): List<AiBlock> {
    val lines = text.lines().map(String::trim)
    val blocks = mutableListOf<AiBlock>()
    var index = 0
    while (index < lines.size) {
        val line = lines[index++]
        if (line == TIP) {
            // The text of a tip may follow its marker on quoted lines of their own.
            val quoted = lines.drop(index).takeWhile { it.startsWith(QUOTE) }
            index += quoted.size
            blocks += AiBlock.Tip(quoted.joinToString(" ") { it.removePrefix(QUOTE).trim() })
        } else if (line.isNotEmpty()) {
            blocks += blockOf(line)
        }
    }
    return blocks
}

private fun blockOf(line: String): AiBlock =
    when {
        line.startsWith(TIP) -> AiBlock.Tip(line.removePrefix(TIP).trim())
        line.startsWith("### ") -> AiBlock.Heading(level = 3, text = line.removePrefix("### "))
        line.startsWith("## ") -> AiBlock.Heading(level = 2, text = line.removePrefix("## "))
        line.startsWith("- ") -> AiBlock.Bullet(line.removePrefix("- "))
        line == "---" -> AiBlock.Divider
        else -> AiBlock.Paragraph(line)
    }
