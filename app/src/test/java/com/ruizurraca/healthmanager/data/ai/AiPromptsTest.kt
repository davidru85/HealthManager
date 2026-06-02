package com.ruizurraca.healthmanager.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPromptsTest {

    @Test
    fun healthAnalysisIncludesInstructionsAndEmbedsPayload() {
        val prompt = AiPrompts.healthAnalysis("{\"k\":\"v\"}")

        assertTrue(prompt.contains("Spanish"))
        assertTrue(prompt.contains("Markdown"))
        assertTrue(prompt.contains("not medical advice"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }

    @Test
    fun generalMockReportInterpolatesDates() {
        val report = AiPrompts.MockReports.general(startDate = "2026-04-01", endDate = "2026-05-01")

        assertTrue(report.contains("Reporte de Salud General"))
        assertTrue(report.contains("2026-04-01 a 2026-05-01"))
    }

    @Test
    fun categoryMockReportReturnsMatchingReport() {
        assertTrue(AiPrompts.MockReports.category("steps").contains("Pasos"))
        assertTrue(AiPrompts.MockReports.category("weight").contains("Peso"))
        assertTrue(AiPrompts.MockReports.category("sleep").contains("Sueño"))
        assertTrue(AiPrompts.MockReports.category("heart_rate").contains("Ritmo Cardíaco"))
        assertTrue(AiPrompts.MockReports.category("calories").contains("Calorías"))
        assertTrue(AiPrompts.MockReports.category("activity").contains("Actividad"))
    }

    @Test
    fun categoryMockReportFallsBackForUnknownCategory() {
        assertEquals("# Análisis Desconocido", AiPrompts.MockReports.category("unknown"))
    }
}
