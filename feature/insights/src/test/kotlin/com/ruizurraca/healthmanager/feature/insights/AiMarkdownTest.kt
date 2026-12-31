package com.ruizurraca.healthmanager.feature.insights

import org.junit.Test
import kotlin.test.assertEquals

class AiMarkdownTest {
    @Test
    fun `given each supported element then it becomes its block`() {
        val text = "## Summary\n\n### Steps\n- first\n---\nPlain text.\n> [!TIP] Walk after lunch."

        assertEquals(
            listOf(
                AiBlock.Heading(2, "Summary"),
                AiBlock.Heading(3, "Steps"),
                AiBlock.Bullet("first"),
                AiBlock.Divider,
                AiBlock.Paragraph("Plain text."),
                AiBlock.Tip("Walk after lunch."),
            ),
            parseAiMarkdown(text),
        )
    }

    @Test
    fun `given a tip whose text is on the next quoted line then it is one tip`() {
        assertEquals(
            listOf(AiBlock.Tip("Sleep earlier. Keep it."), AiBlock.Paragraph("After.")),
            parseAiMarkdown("> [!TIP]\r\n> Sleep earlier.\r\n> Keep it.\r\nAfter."),
        )
    }

    @Test
    fun `given unknown syntax then it is shown as written`() {
        val lines = listOf("# Title", "1. one", "**bold**", "| a | b |", "> quote", "-no space")

        assertEquals(lines.map(AiBlock::Paragraph), parseAiMarkdown(lines.joinToString("\n")))
    }

    @Test
    fun `given nothing then no blocks`() {
        assertEquals(emptyList(), parseAiMarkdown(" \n\n "))
    }
}
