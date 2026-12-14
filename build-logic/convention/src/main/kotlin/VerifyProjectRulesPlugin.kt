package com.ruizurraca.healthmanager.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Result of a dependency check, computed at configuration time and consumed by the task. */
internal data class DependencyViolations(val serialized: String) {
    fun lines(): List<String> = serialized.lines().filter { it.isNotBlank() }
}

class VerifyProjectRulesPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        val sources = files(
            fileTree(".") {
                include("**/src/main/**/*.kt", "**/src/test/**/*.kt", "**/src/androidTest/**/*.kt")
                exclude("**/build/**", "build-logic/**", "**/src/testFixtures/**")
            },
            fileTree("core/healthconnect/src/main") { include("**/*.kt") },
        )
        val verify = tasks.register("verifyProjectRules", VerifyProjectRulesTask::class.java) {
            group = "verification"
            description = "Enforces the module dependency allow-list, import rules and forbidden code patterns."
            dependencyViolations.set("")
            sourceFiles.from(sources)
            sourceRoot.set(layout.projectDirectory.asFile.absolutePath)
        }
        gradle.projectsEvaluated {
            verify.configure { dependencyViolations.set(readProjectDependencies()) }
        }
        subprojects {
            plugins.withId("healthmanager.quality") {
                tasks.named("check") { dependsOn(verify) }
            }
        }
    }

    /**
     * Walks every project's resolvable configurations once, at configuration time, and reports
     * project dependencies that the allow-list does not permit.
     */
    private fun Project.readProjectDependencies(): String {
        val allow = ALLOWED_PROJECT_DEPENDENCIES
        val problems = mutableListOf<String>()
        allprojects {
            configurations.forEach { configuration ->
                val isTest = configuration.name.contains("test", ignoreCase = true)
                configuration.dependencies.withType(ProjectDependency::class.java).forEach { dependency ->
                    val from = path.ifEmpty { ":" }
                    val to = dependency.path
                    if (to == from) return@forEach
                    if (!isAllowed(allow, from, to, isTest)) {
                        problems += "Module $from must not depend on $to (configuration ${configuration.name})"
                    }
                }
            }
        }
        return problems.distinct().sorted().joinToString("\n")
    }
}

private const val TEST = "test"

private val ALLOWED_PROJECT_DEPENDENCIES: Map<String, Set<String>> = mapOf(
    ":app" to setOf("*"),
    ":core:model" to emptySet(),
    ":core:domain" to setOf(":core:model"),
    ":core:database" to setOf(":core:model"),
    ":core:healthconnect" to setOf(":core:model"),
    ":core:data" to setOf(":core:model", ":core:domain", ":core:database", ":core:healthconnect"),
    ":core:designsystem" to emptySet(),
    ":core:testing" to setOf(":core:model", ":core:domain"),
    ":feature:dashboard" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:onboarding" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:metrics" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:settings" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:steps" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:heartrate" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:sleep" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:weight" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:calories" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:exercise" to setOf(":core:model", ":core:domain", ":core:designsystem"),
)

private fun isAllowed(allow: Map<String, Set<String>>, from: String, to: String, isTest: Boolean): Boolean {
    if (to == ":core:testing") return isTest
    if (from == ":core:data" && isTest && to == ":core:healthconnect") return true
    val allowed = allow[from] ?: return false
    return "*" in allowed || to in allowed
}

@CacheableTask
abstract class VerifyProjectRulesTask : org.gradle.api.DefaultTask() {
    @get:Input
    abstract val dependencyViolations: Property<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFiles: ConfigurableFileCollection

    @get:Input
    abstract val sourceRoot: Property<String>

    @TaskAction
    fun verify() {
        val failures = mutableListOf<String>()
        failures += dependencyViolations.get().lines().filter { it.isNotBlank() }

        val root = java.io.File(sourceRoot.get())
        val testFixturesAllowed = java.io.File(root, "core/healthconnect/src/testFixtures")
        sourceFiles.files.sortedBy { it.path }.forEach { file ->
            val relative = file.relativeTo(root).invariantSeparatorsPath
            if (relative.startsWith("core/healthconnect/src/testFixtures")) return@forEach
            val module = relative.substringBefore("/src/")
            val isForbiddenImportModule = module in setOf("core/model", "core/domain", "core/testing")
            file.readLines().forEachIndexed { index, line ->
                val location = "$relative:${index + 1}"
                val trimmed = line.trimStart()
                if (!relative.startsWith("core/healthconnect/") && trimmed.startsWith("import androidx.health.connect")) {
                    failures += "$location: Health Connect types may not leave :core:healthconnect"
                }
                if (isForbiddenImportModule && (trimmed.startsWith("import android.") || trimmed.startsWith("import androidx."))) {
                    failures += "$location: $module must stay pure Kotlin (no Android imports)"
                }
                if (relative.contains("/src/main/") && !isTimeOrDispatcherProvider(file.name)) {
                    FORBIDDEN_PATTERNS.forEach { pattern ->
                        if (line.contains(pattern)) failures += "$location: forbidden pattern '$pattern'"
                    }
                }
            }
        }
        if (failures.isNotEmpty()) {
            throw GradleException("Project rules violated:\n" + failures.joinToString("\n"))
        }
    }
}

/**
 * The two Hilt providers construct the real clock/zone/dispatchers once; every other file must use
 * the injected values (README §3 rule 2, P3-05).
 */
private fun isTimeOrDispatcherProvider(fileName: String): Boolean =
    fileName == "TimeModule.kt" || fileName == "CoroutinesModule.kt"

// Patterns owned by later tasks are appended to this list by the task that introduces them (SC-35).
private val FORBIDDEN_PATTERNS: List<String> = listOf(
    "Clock.systemUTC(",
    "Clock.systemDefaultZone(",
    "ZoneId.systemDefault(",
    "Instant.now(",
    "LocalDate.now(",
    "LocalDateTime.now(",
    "LocalTime.now(",
    "System.currentTimeMillis(",
    "Dispatchers.IO",
    "Dispatchers.Default",
    "Dispatchers.Main",
    "GlobalScope",
    "runBlocking",
    "fallbackToDestructiveMigration",
    "exportSchema = false",
    "printStackTrace",
    "Log.v(",
    "Log.d(",
    "Log.i(",
)
