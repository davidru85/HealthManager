package com.ruizurraca.healthmanager

import org.junit.Test

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testParseMarkdownInline() {
        val result = com.ruizurraca.healthmanager.presentation.ui.parseMarkdownInline(
            "Tu peso ha mostrado una tendencia general al aumento a **78 kg**"
        )
        println("Result 1 text: '${result.text}'")
        assertEquals("Tu peso ha mostrado una tendencia general al aumento a 78 kg", result.text)

        val result2 = com.ruizurraca.healthmanager.presentation.ui.parseMarkdownInline(
            "Tu patrón de sueño a largo plazo muestra **buena consistencia**"
        )
        println("Result 2 text: '${result2.text}'")
        assertEquals("Tu patrón de sueño a largo plazo muestra buena consistencia", result2.text)

        val resultUnclosedBold = com.ruizurraca.healthmanager.presentation.ui.parseMarkdownInline(
            "Tu peso ha mostrado una tendencia general al aumento a **78 kg"
        )
        println("Result unclosed bold text: '${resultUnclosedBold.text}'")
        assertEquals("Tu peso ha mostrado una tendencia general al aumento a **78 kg", resultUnclosedBold.text)

        val resultSingleAsterisk = com.ruizurraca.healthmanager.presentation.ui.parseMarkdownInline(
            "Tu peso ha mostrado una tendencia general al aumento a *78 kg"
        )
        println("Result single asterisk text: '${resultSingleAsterisk.text}'")
        assertEquals("Tu peso ha mostrado una tendencia general al aumento a *78 kg", resultSingleAsterisk.text)

        val resultUnclosedItalic = com.ruizurraca.healthmanager.presentation.ui.parseMarkdownInline(
            "Tu peso ha mostrado una tendencia general al aumento a _78 kg"
        )
        println("Result unclosed italic text: '${resultUnclosedItalic.text}'")
        assertEquals("Tu peso ha mostrado una tendencia general al aumento a _78 kg", resultUnclosedItalic.text)

        val resultMultipleBold = com.ruizurraca.healthmanager.presentation.ui.parseMarkdownInline(
            "Tu peso ha mostrado una tendencia general al aumento a **78.5 kg** (comenzando en **75 kg** y terminando en **78.5 kg**)."
        )
        println("Result multiple bold text: '${resultMultipleBold.text}'")
        assertEquals("Tu peso ha mostrado una tendencia general al aumento a 78.5 kg (comenzando en 75 kg y terminando en 78.5 kg).", resultMultipleBold.text)

        val resultUnderscoreItalic = com.ruizurraca.healthmanager.presentation.ui.parseMarkdownInline(
            "Tu peso ha mostrado una tendencia general al aumento a _78.5 kg_"
        )
        println("Result underscore italic text: '${resultUnderscoreItalic.text}'")
        assertEquals("Tu peso ha mostrado una tendencia general al aumento a 78.5 kg", resultUnderscoreItalic.text)
    }

    @Test
    fun testParseMarkdown() {
        val markdown = """
            # Reporte de Salud
            ## Resumen
            Tu peso ha mostrado una tendencia general al aumento a **78.5 kg**
            - Pasos promedio: 8.500
        """.trimIndent()
        val blocks = com.ruizurraca.healthmanager.presentation.ui.parseMarkdown(markdown)
        assertEquals(4, blocks.size)
        assertTrue(blocks[0] is com.ruizurraca.healthmanager.presentation.ui.MarkdownBlock.Header)
        assertTrue(blocks[1] is com.ruizurraca.healthmanager.presentation.ui.MarkdownBlock.Header)
        assertTrue(blocks[2] is com.ruizurraca.healthmanager.presentation.ui.MarkdownBlock.Paragraph)
        assertTrue(blocks[3] is com.ruizurraca.healthmanager.presentation.ui.MarkdownBlock.ListBlock)
        
        val paragraph = blocks[2] as com.ruizurraca.healthmanager.presentation.ui.MarkdownBlock.Paragraph
        assertEquals("Tu peso ha mostrado una tendencia general al aumento a **78.5 kg**", paragraph.text)
    }
}