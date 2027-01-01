package com.ruizurraca.healthmanager.core.ai

import android.content.Context
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextLanguage
import com.ruizurraca.healthmanager.core.domain.ai.DetectedLanguage
import com.ruizurraca.healthmanager.core.domain.ai.LanguageDetector
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

private const val UNDETERMINED = "und"

/** Android's own language identification: on the device, with no library and no download. */
class SystemLanguageDetector(
    private val context: Context,
    private val io: CoroutineDispatcher,
) : LanguageDetector {
    override suspend fun detect(text: String): DetectedLanguage? =
        withContext(io) {
            // The platform forbids this on the main thread. A failure means "cannot tell", which rejects.
            runCatching {
                val classifier = context.getSystemService(TextClassificationManager::class.java).textClassifier
                val found = classifier.detectLanguage(TextLanguage.Request.Builder(text).build())
                if (found.localeHypothesisCount == 0) {
                    null
                } else {
                    val locale = found.getLocale(0)
                    DetectedLanguage(locale.language, found.getConfidenceScore(locale))
                        .takeIf { it.language.isNotEmpty() && it.language != UNDETERMINED }
                }
            }.getOrNull()
        }
}
