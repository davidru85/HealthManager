package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.ai.AiPayload

/** The whole request as one text, the same for every provider. */
class AiPromptBuilder {
    fun build(
        payload: AiPayload,
        language: String,
    ): String {
        val prompt = AiPrompts.of(payload.scope)
        return listOf(
            "You are ${prompt.role}.",
            prompt.focus,
            "Write these sections, translating the headings: ${prompt.sections}.",
            "",
            AiPrompts.rules(language),
            "",
            "DATA:",
            AiPayloadJson.of(payload, prompt.name).toString(),
        ).joinToString("\n")
    }
}
