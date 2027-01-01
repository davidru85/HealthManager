package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.ai.AiPayload

/** The whole request as one text: base, screen, guidance, answer format and data. */
internal class AiPromptBuilder(
    private val source: PromptSource = ClasspathPromptSource(),
) {
    /** [compact] is for the on-device model, which reads far less. */
    fun build(
        payload: AiPayload,
        language: String,
        compact: Boolean = false,
    ): String {
        val prompt = AiPrompts.of(payload)
        val suffix = if (compact) "-compact" else ""
        val parts =
            listOf(source.read("base$suffix.txt").replace("{language}", language), source.read(prompt.screen)) +
                prompt.references.map(source::read) +
                source.read("output$suffix.txt")
        return parts.joinToString("\n\n", postfix = "\n\nDATA:\n") +
            AiPayloadJson.of(payload, prompt.name).toString()
    }
}
