package com.ruizurraca.healthmanager.data.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class AiPromptsTest {

    @Test
    fun dashboardAnalysisIncludesInstructionsAndEmbedsPayload() {
        val prompt = AiPrompts.dashboardAnalysis("{\"k\":\"v\"}", "French (France)")

        assertTrue(prompt.contains("French (France)"))
        assertTrue(prompt.contains("OUTPUT FORMAT"))
        assertTrue(prompt.contains("medical advice"))
        assertTrue(prompt.contains("Executive Summary"))
        assertTrue(prompt.contains("Cross-Metric Insights"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }

    @Test
    fun categoryAnalysisIncludesInstructionsAndEmbedsPayload() {
        val prompt = AiPrompts.categoryAnalysis("steps", "{\"k\":\"v\"}", "German (Germany)")

        assertTrue(prompt.contains("German (Germany)"))
        assertTrue(prompt.contains("OUTPUT FORMAT"))
        assertTrue(prompt.contains("medical advice"))
        assertTrue(prompt.contains("steps"))
        assertTrue(prompt.contains("Trend Summary"))
        assertTrue(prompt.contains("Key Findings"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }

    @Test
    fun activityAnalysisIncludesInstructionsAndEmbedsPayload() {
        val prompt = AiPrompts.activityAnalysis("{\"k\":\"v\"}", "Japanese (Japan)")

        assertTrue(prompt.contains("Japanese (Japan)"))
        assertTrue(prompt.contains("OUTPUT FORMAT"))
        assertTrue(prompt.contains("medical advice"))
        assertTrue(prompt.contains("Workout Summary"))
        assertTrue(prompt.contains("Performance Analysis"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }

    @Test
    fun activityAnalysisAsksForTheSessionHeartRate() {
        val prompt = AiPrompts.activityAnalysis("{\"k\":\"v\"}", "Japanese (Japan)")

        assertTrue(prompt.contains("\"heartRate\" object"))
        assertTrue(prompt.contains("segments"))
        assertTrue(prompt.contains("maxBpmTimeIso"))
    }

    @Test
    fun sleepDayAnalysisIncludesInstructionsAndTheOvernightHeartRate() {
        val prompt = AiPrompts.sleepDayAnalysis("{\"k\":\"v\"}", "Spanish (Spain)")

        assertTrue(prompt.contains("Spanish (Spain)"))
        assertTrue(prompt.contains("OUTPUT FORMAT"))
        assertTrue(prompt.contains("medical advice"))
        assertTrue(prompt.contains("Sleep Architecture"))
        assertTrue(prompt.contains("Overnight Heart Rate"))
        assertTrue(prompt.contains("\"heartRate\" object"))
        assertTrue(prompt.contains("minBpmTimeIso"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }
}
