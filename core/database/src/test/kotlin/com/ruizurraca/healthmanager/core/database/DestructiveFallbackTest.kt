package com.ruizurraca.healthmanager.core.database

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A destructive fallback silently deletes the user's health history on an upgrade. It must never
 * exist in production code: the exported schema plus a real migration is the only allowed path.
 */
class DestructiveFallbackTest {
    @Test
    fun `given production sources then no destructive fallback is configured`() {
        val roots = listOf("app", "core", "feature").map { File(rootDir(), it) }
        val offenders =
            roots
                .filter { it.exists() }
                .flatMap { root -> root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() }
                .filter { file -> file.readText().contains("fallbackToDestructiveMigration") }
                .filterNot { it.path.contains("/test/") || it.path.contains("/build/") }
                .map { it.path }

        assertTrue(offenders.isEmpty(), "destructive fallback found in production: $offenders")
    }

    /** The module root: tests run from `core/database`, so the repository is two levels up. */
    private fun rootDir(): File =
        generateSequence(File(".").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
}
