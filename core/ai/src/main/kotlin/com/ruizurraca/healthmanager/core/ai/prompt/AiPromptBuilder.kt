package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.ai.AiPayload

/** The whole request as one text, the same for every provider. */
internal class AiPromptBuilder(
    private val source: PromptSource = ClasspathPromptSource(),
) {
    fun build(
        payload: AiPayload,
        language: String,
    ): String {
        val prompt = AiPrompts.of(payload.scope)
        return listOf(
            source.read(prompt.file),
            "",
            source.read("base.txt").replace("{language}", language),
            "",
            "DATA:",
            AiPayloadJson.of(payload, prompt.name).toString(),
        ).joinToString("\n")
    }
}
