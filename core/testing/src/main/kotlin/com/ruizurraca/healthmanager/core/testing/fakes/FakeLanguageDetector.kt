package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.ai.DetectedLanguage
import com.ruizurraca.healthmanager.core.domain.ai.LanguageDetector
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage

/** A text starting with "xx:" is in `xx`; any other is in [default], or cannot be told when that is null. */
class FakeLanguageDetector(
    var default: String? = "en",
) : LanguageDetector {
    var confidence = 1f

    override suspend fun detect(text: String): DetectedLanguage? {
        val marked = Regex("^([a-z]{2}): ").find(text)?.groupValues?.get(1)
        return (marked ?: default)?.let { DetectedLanguage(it, confidence) }
    }
}

val ENGLISH = AiLanguage("en-US", "English", "English")
val SPANISH = AiLanguage("es-ES", "Spanish (Spain)", "español (España)")
