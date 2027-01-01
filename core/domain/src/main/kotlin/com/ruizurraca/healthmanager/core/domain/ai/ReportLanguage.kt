package com.ruizurraca.healthmanager.core.domain.ai

/** The most likely language of a text, with how sure the detector is, from 0 to 1. */
data class DetectedLanguage(
    val language: String,
    val confidence: Float,
)

/** Implementations run on the device: a report is never sent anywhere to learn its language. */
fun interface LanguageDetector {
    /** Null when it cannot tell. */
    suspend fun detect(text: String): DetectedLanguage?
}
