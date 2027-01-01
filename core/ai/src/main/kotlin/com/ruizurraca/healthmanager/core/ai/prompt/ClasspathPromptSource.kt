package com.ruizurraca.healthmanager.core.ai.prompt

/** The texts shipped in `resources/prompts`: `active.txt` names the version folder that is read. */
internal class ClasspathPromptSource : PromptSource {
    private val version by lazy { resource("active.txt") }

    override fun read(name: String): String = resource("$version/$name")

    private fun resource(path: String): String =
        checkNotNull(javaClass.getResourceAsStream("/prompts/$path")) { "missing prompt file $path" }
            .use { it.readBytes().decodeToString() }
            .trim()
}
