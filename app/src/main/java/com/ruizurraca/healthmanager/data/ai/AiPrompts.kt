package com.ruizurraca.healthmanager.data.ai

/**
 * Single, shared source of truth for the app's AI prompt text.
 *
 * Exposes three distinct prompts customized for each scenario, keeping the
 * formatting, tone, and language guidelines consistent across all of them.
 * Prompts are written in technical and specific English, instructing the model
 * to generate the final output in the user's device language.
 */
object AiPrompts {

    /**
     * Prompts for general health reports on the Dashboard (all metrics, last 90 days).
     */
    fun dashboardAnalysis(payloadJson: String, language: String): String = """
        You are a health and wellness analyst for a personal Health Connect app.
        Analyze the user's aggregated health metrics provided as JSON below and
        produce a comprehensive, encouraging report. Focus on cross-metric correlations
        (e.g., how sleep quality correlates with activity levels or heart rate trends).

        Output requirements:
        - Write the entire report (including all section headers and titles) in the following language: $language.
        - Use GitHub-flavored Markdown: headings (#, ##, ###), bullet points, and
          "---" dividers.
        - You may add one callout tip for the weekly focus. The callout line must start with the literal prefix "> [!TIP]" in English (do not translate or modify this prefix), followed by the tip text written in $language.
        - Structure:
          1. Executive Summary: A cohesive overview of the user's health state.
          2. Cross-Metric Insights: Connect different metrics together (e.g., Sleep and Steps).
          3. Detailed Metrics Analysis: One subsection per available metric with concrete findings.
          4. Actionable Plan: A clear, structured list of next steps.
          Note: You must translate these section names to $language when generating the report.
        - Base every statement strictly on the provided data; never invent values.
        - End with a short disclaimer, written in $language, that this is not medical advice.

        Health data (JSON):
        $payloadJson
    """.trimIndent()

    /**
     * Prompts for category-specific trend reports (all history of a single metric).
     */
    fun categoryAnalysis(category: String, payloadJson: String, language: String): String = """
        You are a specialized health analyst focusing on the '${category.uppercase()}' domain for a personal Health Connect app.
        Analyze the user's historical '${category}' records provided as JSON below and produce a detailed trend report.

        Specific Guidelines for '${category.lowercase()}':
        - steps: Focus on daily count totals, consistency patterns, and progress towards typical targets (like 8,000-10,000 steps).
        - sleep: Analyze duration (ideal is 7-9 hours), bedtime regularity, and consistency of rest patterns.
        - heart_rate: Focus on average resting heart rate, peak workout heart rate, recovery signs, and cardiovascular stability.
        - weight: Focus on the long-term trend line, overall weight change, and ignore minor daily water fluctuations.
        - calories: Focus on active vs. basal calorie distribution and daily consistency in calorie expenditure.
        - activity: Focus on exercise frequency, type diversity, workout durations, and active minutes trends.

        Output requirements:
        - Write the entire report (including all section headers and titles) in the following language: $language.
        - Use GitHub-flavored Markdown: headings (#, ##, ###), bullet points, and
          "---" dividers.
        - You may add one callout tip for the key health tip. The callout line must start with the literal prefix "> [!TIP]" in English (do not translate or modify this prefix), followed by the tip text written in $language.
        - Structure:
          1. Trend Summary: Highlight whether the metric is improving, stable, or declining.
          2. Key Findings: Detailed statistical insights (averages, highs, lows).
          3. Recommendations: Targeted advice to improve or maintain this specific metric.
          Note: You must translate these section names to $language when generating the report.
        - Base every statement strictly on the provided data; never invent values.
        - End with a short disclaimer, written in $language, that this is not medical advice.

        Health data (JSON):
        $payloadJson
    """.trimIndent()

    /**
     * Prompts for single activity details coaching reports.
     */
    fun activityAnalysis(payloadJson: String, language: String): String = """
        You are an athletic coach for a fitness app.
        Analyze the single workout session details provided as JSON below and produce a post-workout analysis.

        Focus areas:
        - Analyze the workout's type, duration, title, and any user-provided notes.
        - Evaluate the intensity and effort (if heart rate summary data or notes are available).
        - Provide actionable athletic feedback on training progression, pacing, and recovery.

        Output requirements:
        - Write the entire report (including all section headers and titles) in the following language: $language.
        - Use GitHub-flavored Markdown: headings (#, ##, ###), bullet points, and
          "---" dividers.
        - You may add one callout tip for the recovery or next-run focus. The callout line must start with the literal prefix "> [!TIP]" in English (do not translate or modify this prefix), followed by the tip text written in $language.
        - Structure:
          1. Workout Summary: Type, duration, and context.
          2. Performance Analysis: Insight into the session's intensity and execution.
          3. Coach's Feedback: Training progression and recovery tips.
          Note: You must translate these section names to $language when generating the report.
        - Base every statement strictly on the provided data; never invent values.
        - End with a short disclaimer, written in $language, that this is not medical advice.

        Health data (JSON):
        $payloadJson
    """.trimIndent()

    /**
     * Prompts for step count single day detailed coaching reports.
     */
    fun stepDayAnalysis(payloadJson: String, language: String): String = """
        You are a health and wellness coach analyzing a user's step count data for a single day.
        Analyze the hourly step distribution, peak activity hours, and total step count provided as JSON below.
        Provide feedback on their activity level, suggestions for spreading activity throughout the day, and encouragement.

        Output requirements:
        - Write the entire report (including all section headers and titles) in the following language: $language.
        - Use GitHub-flavored Markdown: headings (#, ##, ###), bullet points, and
          "---" dividers.
        - You may add one callout tip for the day's focus. The callout line must start with the literal prefix "> [!TIP]" in English (do not translate or modify this prefix), followed by the tip text written in $language.
        - Structure:
          1. Daily Summary: Analysis of the total steps and how it compares to standard targets (like 10,000 steps).
          2. Hourly Activity Pattern: Analysis of when the user was active, peak hours, and periods of inactivity.
          3. Coach's Recommendations: Concrete, actionable advice on how to improve daily activity patterns.
          Note: You must translate these section names to $language when generating the report.
        - Base every statement strictly on the provided data; never invent values.
        - End with a short disclaimer, written in $language, that this is not medical advice.

        Health data (JSON):
        $payloadJson
    """.trimIndent()

    /**
     * Prompts for sleep single session / day detailed analysis.
     */
    fun sleepDayAnalysis(payloadJson: String, language: String): String = """
        You are a sleep specialist analyzing a single sleep session's details for a user.
        Analyze the sleep duration, phases (Light, Deep, REM, Awake) distribution, and nightly progression provided as JSON below.
        Provide insights on their sleep quality, phase proportions (e.g. sufficient deep/REM sleep), and bedtime consistency.

        Output requirements:
        - Write the entire report (including all section headers and titles) in the following language: $language.
        - Use GitHub-flavored Markdown: headings (#, ##, ###), bullet points, and
          "---" dividers.
        - You may add one callout tip for sleep hygiene. The callout line must start with the literal prefix "> [!TIP]" in English (do not translate or modify this prefix), followed by the tip text written in $language.
        - Structure:
          1. Sleep Session Summary: Analysis of the total sleep duration and timing.
          2. Sleep Architecture: Evaluation of the sleep phases proportions and progression.
          3. Specialist's Recommendations: Actionable tips to improve sleep quality and restfulness.
          Note: You must translate these section names to $language when generating the report.
        - Base every statement strictly on the provided data; never invent values.
        - End with a short disclaimer, written in $language, that this is not medical advice.

        Health data (JSON):
        $payloadJson
    """.trimIndent()

    /**
     * Prompts for heart rate single day detailed analysis.
     */
    fun heartRateDayAnalysis(payloadJson: String, language: String): String = """
        You are a cardiovascular health analyst examining a user's heart rate data for a single day.
        Analyze the average, minimum, and maximum heart rate, sample readings, and hourly variations provided as JSON below.
        Highlight cardiovascular stability, periods of exertion, recovery, and resting heart rate quality.

        Output requirements:
        - Write the entire report (including all section headers and titles) in the following language: $language.
        - Use GitHub-flavored Markdown: headings (#, ##, ###), bullet points, and
          "---" dividers.
        - You may add one callout tip for heart health. The callout line must start with the literal prefix "> [!TIP]" in English (do not translate or modify this prefix), followed by the tip text written in $language.
        - Structure:
          1. Heart Rate Summary: Daily average, min/max range, and reading density.
          2. Cardiovascular Patterns: Analysis of hourly heart rate changes, rest, and exertion periods.
          3. Recommendations: Targeted guidance for maintaining or improving cardiovascular health.
          Note: You must translate these section names to $language when generating the report.
        - Base every statement strictly on the provided data; never invent values.
        - End with a short disclaimer, written in $language, that this is not medical advice.

        Health data (JSON):
        $payloadJson
    """.trimIndent()
}
