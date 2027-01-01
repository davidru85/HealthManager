package com.ruizurraca.healthmanager.core.ai.cloud

/**
 * The cheap models development uses (`docs/tasks/P19.md` §2), here and in `tools/check-ai-models.py`: the Gemini
 * one is replaced when a newer stable Flash-Lite model appears, the OpenRouter one when it stops being free and
 * private.
 */
internal object AiModelsConfig {
    const val GEMINI = "gemini-3.5-flash-lite"
    const val OPENAI = "gpt-6-luna"
    const val OPENROUTER = "z-ai/glm-5.3:free"
}
