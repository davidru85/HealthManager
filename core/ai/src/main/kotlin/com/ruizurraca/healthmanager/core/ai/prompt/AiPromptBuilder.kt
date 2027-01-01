package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiPayload

/** The whole request as one text: base, screen, guidance, answer format and data. */
internal class AiPromptBuilder(
    private val source: PromptSource = ClasspathPromptSource(),
) {
    /** [compact] is for the on-device model, which reads far less. */
    fun build(
        payload: AiPayload,
        language: AiLanguage,
        compact: Boolean = false,
    ): String {
        val prompt = AiPrompts.of(payload)
        val suffix = if (compact) "-compact" else ""
        val parts =
            listOf(named("base$suffix.txt", language), source.read(prompt.screen)) +
                prompt.references.map(source::read) +
                source.read("output$suffix.txt")
        // The language is ordered again after the data: the last thing read is the best followed.
        return parts.joinToString("\n\n", postfix = "\n\nDATA:\n") +
            AiPayloadJson.of(payload, prompt.name) +
            "\n\n" + named("language.txt", language)
    }

    /** The second pass for an [answer] that came back in another language. */
    fun translation(
        answer: String,
        language: AiLanguage,
    ): String = named("translate.txt", language) + "\n\n" + answer

    private fun named(
        file: String,
        language: AiLanguage,
    ) = source.read(file).replace("{language}", language.englishName).replace("{nativeLanguage}", language.nativeName)
}
