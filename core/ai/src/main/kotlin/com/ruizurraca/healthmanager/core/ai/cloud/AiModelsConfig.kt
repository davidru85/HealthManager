package com.ruizurraca.healthmanager.core.ai.cloud

/**
 * The cheap models development uses (`docs/tasks/P19.md` §2). The Gemini one is replaced when a newer stable
 * Flash-Lite model appears, here and in `tools/check-ai-models.py`.
 */
internal object AiModelsConfig {
    const val GEMINI = "gemini-3.5-flash-lite"
    const val OPENAI = "gpt-6-luna"
}
