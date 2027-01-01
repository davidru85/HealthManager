package com.ruizurraca.healthmanager.core.model.ai

/** The language a report must be written in: the device's first. */
data class AiLanguage(
    /** BCP 47, such as `es-ES`. */
    val tag: String,
    /** As the English prompts name it: "Spanish (Spain)". */
    val englishName: String,
    /** As its own speakers name it: "español (España)". */
    val nativeName: String,
)
