package com.ruizurraca.healthmanager.data.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class AiPromptsTest {

    @Test
    fun dashboardAnalysisIncludesInstructionsAndEmbedsPayload() {
        val prompt = AiPrompts.dashboardAnalysis("{\"k\":\"v\"}")

        assertTrue(prompt.contains("Spanish"))
        assertTrue(prompt.contains("Markdown"))
        assertTrue(prompt.contains("not medical advice"))
        assertTrue(prompt.contains("Resumen Ejecutivo"))
        assertTrue(prompt.contains("Análisis Cruzado"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }

    @Test
    fun categoryAnalysisIncludesInstructionsAndEmbedsPayload() {
        val prompt = AiPrompts.categoryAnalysis("steps", "{\"k\":\"v\"}")

        assertTrue(prompt.contains("Spanish"))
        assertTrue(prompt.contains("Markdown"))
        assertTrue(prompt.contains("not medical advice"))
        assertTrue(prompt.contains("steps"))
        assertTrue(prompt.contains("Resumen de Tendencia"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }

    @Test
    fun activityAnalysisIncludesInstructionsAndEmbedsPayload() {
        val prompt = AiPrompts.activityAnalysis("{\"k\":\"v\"}")

        assertTrue(prompt.contains("Spanish"))
        assertTrue(prompt.contains("Markdown"))
        assertTrue(prompt.contains("not medical advice"))
        assertTrue(prompt.contains("Resumen del Entrenamiento"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }
}
