package com.ruizurraca.healthmanager.core.data.sync

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A DI provider that passes `{ emptySet() }` or `{ }` as a persistence lambda makes a syncer run,
 * report success and write nothing. That is exactly how heart-rate samples were silently discarded
 * for several sub-phases while every check stayed green.
 *
 * A comment saying "do not do this" is not a guard; this scans the wiring for the shape instead.
 */
class NoNoOpPersistenceTest {
    @Test
    fun `given the app wiring then no persistence argument is a no-op`() {
        val di = File(repoRoot(), "app/src/main/kotlin/com/ruizurraca/healthmanager/di")
        val offenders =
            di
                .walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .flatMap { file ->
                    file.readLines().mapIndexedNotNull { index, line ->
                        val trimmed = line.trim()
                        val noOp =
                            trimmed.matches(
                                Regex("(apply\\w+|drain\\w*|persist\\w+)\\s*=\\s*\\{\\s*(emptySet\\(\\)|)\\s*},?"),
                            )
                        if (noOp) "${file.name}:${index + 1}: $trimmed" else null
                    }
                }.toList()

        assertTrue(offenders.isEmpty(), "a DI provider passes a no-op persistence lambda: $offenders")
    }

    /** Tests run from the module directory, so the repository is found by its settings file. */
    private fun repoRoot(): File =
        generateSequence(File(".").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
}
