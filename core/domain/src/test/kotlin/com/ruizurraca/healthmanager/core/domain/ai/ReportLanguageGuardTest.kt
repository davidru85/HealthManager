package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.ai.AiImprovement
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiPoint
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.testing.fakes.FakeLanguageDetector
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The fake reads "en:" at the start of a text as English, and everything else as Spanish. */
class ReportLanguageGuardTest {
    private val spanish = AiLanguage("es-ES", "Spanish (Spain)", "español (España)")
    private val detector = FakeLanguageDetector(default = "es")
    private val guard = ReportLanguageGuard(detector)
    private val long = "una frase bastante larga sobre cómo has dormido esta noche"

    private fun content(
        assessment: String = long,
        title: String = "Sueño",
        advice: String = long,
        reference: String? = null,
        summary: String = long,
    ) = AiReportContent(
        headline = "Has dormido menos",
        summary = summary,
        assessment = assessment,
        wentWell = listOf(AiPoint(title, long)),
        toImprove = listOf(AiImprovement(title, long, advice)),
        findings = emptyList(),
        reference = reference,
        missing = null,
    )

    @Test
    fun `given every text in the language then it is accepted`() =
        runTest { assertTrue(guard.accepts(content(), spanish)) }

    @Test
    fun `given the report in another language then it is rejected`() =
        runTest {
            detector.default = "en"

            assertFalse(guard.accepts(content(), spanish))
        }

    @Test
    fun `given one long text in another language then it is rejected`() =
        runTest {
            assertFalse(guard.accepts(content(advice = "en: go to bed a little earlier than you did tonight"), spanish))
            assertFalse(guard.accepts(content(assessment = "en: you slept less than you usually do"), spanish))
            assertFalse(
                guard.accepts(content(reference = "en: adults are advised to sleep seven hours or more"), spanish),
            )
        }

    @Test
    fun `given the titles in another language then it is rejected`() =
        runTest { assertFalse(guard.accepts(content(title = "en: Bedtime and wake time"), spanish)) }

    @Test
    fun `given the language cannot be told then it is rejected`() =
        runTest {
            detector.default = null

            assertFalse(guard.accepts(content(), spanish))
        }

    @Test
    fun `given one text the detector only half doubts then it is accepted`() =
        runTest {
            detector.confidence = 0.5f

            assertTrue(guard.accepts(content(advice = "en: a sentence the detector is unsure about here"), spanish))
        }

    @Test
    fun `given an old or a regional code for the same language then it is accepted`() =
        runTest {
            detector.default = "iw"
            assertTrue(guard.accepts(content(), AiLanguage("he-IL", "Hebrew (Israel)", "עברית")))
            detector.default = "no"
            assertTrue(guard.accepts(content(), AiLanguage("nb-NO", "Norwegian Bokmål (Norway)", "norsk bokmål")))
        }
}
