package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent

/** Below this length a single text says too little about its language to be judged alone. */
private const val JUDGED_ALONE = 20

/** How sure the detector must be to reject one text of a report that is otherwise right. */
private const val SURE = 0.8f

/** Codes a detector may use for the same language as the one the phone names. */
private val ALIASES = mapOf("iw" to "he", "in" to "id", "ji" to "yi", "nb" to "no", "nn" to "no", "tl" to "fil")

/**
 * No report is shown in a language other than the reader's (ADR-044). It fails closed: what cannot be told
 * apart is rejected.
 */
class ReportLanguageGuard(
    private val detector: LanguageDetector,
) {
    /** The whole report must read as [language], and no long text of it may clearly read as another. */
    suspend fun accepts(
        content: AiReportContent,
        language: AiLanguage,
    ): Boolean {
        val wanted = canonical(language.tag.substringBefore('-'))
        val texts = texts(content)
        val whole = detector.detect(texts.joinToString(" "))
        return whole != null &&
            canonical(whole.language) == wanted &&
            texts.filter { it.length >= JUDGED_ALONE }.none { clearlyOther(it, wanted) }
    }

    private suspend fun clearlyOther(
        text: String,
        wanted: String,
    ): Boolean {
        val found = detector.detect(text) ?: return false
        return canonical(found.language) != wanted && found.confidence >= SURE
    }

    /** Every text the model wrote; the titles, each too short to judge, go together. */
    private fun texts(content: AiReportContent): List<String> {
        val titles =
            content.wentWell.map { it.title } + content.toImprove.map { it.title } + content.findings.map { it.title }
        val body =
            listOf(content.headline, content.summary, content.assessment) +
                content.wentWell.map { it.text } +
                content.toImprove.flatMap { listOf(it.text, it.advice) } +
                content.findings.map { it.text } +
                listOfNotNull(content.reference, content.missing)
        return (body + titles.filter { it.isNotBlank() }.joinToString(". ")).filter { it.isNotBlank() }
    }

    private fun canonical(code: String): String = code.lowercase().let { ALIASES[it] ?: it }
}
