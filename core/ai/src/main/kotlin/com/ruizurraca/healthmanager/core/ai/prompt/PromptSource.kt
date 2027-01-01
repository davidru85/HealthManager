package com.ruizurraca.healthmanager.core.ai.prompt

/** Where the prompt texts come from. Replacing them, or the whole source, changes no other code. */
internal fun interface PromptSource {
    fun read(name: String): String
}
