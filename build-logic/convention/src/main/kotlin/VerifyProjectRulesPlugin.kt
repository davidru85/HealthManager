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
            specDocuments.from(
                files(
                    file("BACKLOG.md"),
                    file("docs/VERSIONS.md"),
                    file("gradle/libs.versions.toml"),
                    file("gradle/wrapper/gradle-wrapper.properties"),
                    fileTree("docs/tasks") { include("P*.md") },
                    file("docs/TESTING.md"),
                ),
            )
            sourceRoot.set(layout.projectDirectory.asFile.absolutePath)
            // Always on (P10-07): a parity check that needs a flag is a check nobody runs. The
            // property stays accepted so an old invocation does not fail, but it can no longer
            // turn the gate off.
            migrationsEnabled.set(true)
            releaseEnabled.set(
                providers.gradleProperty("hm.release").map { it.toBoolean() }.orElse(false),
            )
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
    // P10-01: a com.android.test module; it depends on :app and nothing in the app depends on it.
    ":baselineprofile" to setOf(":app"),
    ":core:model" to emptySet(),
    ":core:domain" to setOf(":core:model"),
    ":core:database" to setOf(":core:model"),
    ":core:healthconnect" to setOf(":core:model"),
    ":core:data" to setOf(":core:model", ":core:domain", ":core:database", ":core:healthconnect"),
    ":core:designsystem" to emptySet(),
    ":core:testing" to setOf(":core:model", ":core:domain"),
    ":core:ai" to setOf(":core:model", ":core:domain"),
    ":core:ui" to setOf(":core:model", ":core:domain", ":core:designsystem"),
    ":feature:dashboard" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:onboarding" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:settings" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:steps" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:heartrate" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:sleep" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:weight" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:calories" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:exercise" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
    ":feature:insights" to setOf(":core:model", ":core:domain", ":core:designsystem", ":core:ui"),
)

/**
 * Every backlog item has exactly one `## <id>` section in `docs/tasks/P*.md` (SC-40's coverage rule).
 *
 * This is the "specification lint" from `docs/tasks/README.md` §11, moved from a run-by-hand Ruby
 * snippet into the `rules` job: seven items had drifted without a section before anyone noticed,
 * because the check lived in a document rather than in CI.
 */
private fun checkSpecCoverage(root: java.io.File): List<String> {
    val backlog = java.io.File(root, "BACKLOG.md")
    if (!backlog.exists()) return emptyList()
    val itemPattern = Regex("""^- \[[ x~!]] \*\*((?:P\d+|X)-[0-9A-Za-z]+)\*\*""")
    val items =
        backlog
            .readLines()
            .mapNotNull { itemPattern.find(it)?.groupValues?.get(1) }
            .distinct()
            .filter { it.startsWith("P") }
    val heading = Regex("""^## ((?:P\d+)-[0-9A-Za-z]+)\b""")
    val specs =
        (java.io.File(root, "docs/tasks").listFiles() ?: emptyArray())
            .filter { it.name.startsWith("P") && it.name.endsWith(".md") }
            .flatMap { file -> file.readLines().mapNotNull { heading.find(it)?.groupValues?.get(1) } }
    val missing = items.filterNot { it in specs }
    val unknown = specs.filterNot { it in items }
    return buildList {
        if (missing.isNotEmpty()) {
            add("docs/tasks: no section for ${missing.joinToString(", ")} (every P item needs one '## <id>' heading)")
        }
        if (unknown.isNotEmpty()) {
            add("docs/tasks: section ${unknown.joinToString(", ")} has no matching BACKLOG item")
        }
    }
}

/**
 * `docs/VERSIONS.md` must agree with `gradle/libs.versions.toml` and the Gradle wrapper.
 *
 * The table is the approved, source-checked record and the catalog is what the build resolves; they drifted
 * in six entries (Gradle, AGP, Kotlin, KSP, Hilt, androidx.sqlite) because nothing compared them. A version
 * table nobody reads is prose, and prose is what a release checklist gets its numbers from.
 */
private fun checkVersionTable(root: java.io.File): List<String> {
    val catalogFile = java.io.File(root, "gradle/libs.versions.toml")
    val docFile = java.io.File(root, "docs/VERSIONS.md")
    val wrapper = java.io.File(root, "gradle/wrapper/gradle-wrapper.properties")
    if (!catalogFile.exists() || !docFile.exists()) return emptyList()

    // `[versions]` is a flat table of quoted `key = "value"` lines; no TOML parser is needed for that,
    // which keeps the build logic dependency-free.
    val catalog = mutableMapOf<String, String>()
    val keyLine = Regex("""^\s*([A-Za-z0-9\-]+)\s*=\s*"([^"]+)"\s*$""")
    var inVersions = false
    catalogFile.readLines().forEach { line ->
        val trimmed = line.trim()
        if (trimmed.startsWith("[")) {
            inVersions = trimmed == "[versions]"
            return@forEach
        }
        if (!inVersions) return@forEach
        keyLine.find(line)?.let { catalog[it.groupValues[1]] = it.groupValues[2] }
    }

    val rows = mutableMapOf<String, String>()
    val rowLine = Regex("""^\|\s*([^|]+?)\s*\|\s*([^|]+?)\s*\|""")
    docFile.readLines().forEach { line ->
        rowLine.find(line)?.let { rows.putIfAbsent(it.groupValues[1], it.groupValues[2].trim().trim('`')) }
    }

    val pairs =
        mapOf(
            "AGP" to "android-gradlePlugin",
            "Kotlin" to "kotlin",
            "KSP" to "ksp",
            "Compose BOM" to "compose-bom",
            "Hilt" to "hilt",
            "AndroidX Hilt" to "androidx-hilt",
            "Room 3" to "room3",
            "androidx.sqlite" to "androidx-sqlite",
            "WorkManager" to "work",
            "DataStore" to "datastore",
            "Lifecycle" to "lifecycle",
            "Activity" to "activity",
            "Navigation" to "navigation",
            "core-ktx" to "core-ktx",
            "Startup" to "startup",
            "connect-client" to "health-connect-client",
            "connect-testing" to "health-connect-testing",
            "kotlinx-coroutines" to "coroutines",
            "Ktor" to "ktor",
            "kotlinx-serialization-json" to "serialization-json",
            "ML Kit GenAI Prompt" to "genai-prompt",
            "AssertK" to "assertk",
            "Turbine" to "turbine",
            "Robolectric" to "robolectric",
            "detekt" to "detekt",
            "Spotless" to "spotless",
            "ktlint (engine used by Spotless)" to "ktlint",
            "SQLCipher for Android" to "sqlcipher",
            "Kover" to "kover",
        )

    return buildList {
        if (wrapper.exists()) {
            val version = Regex("""gradle-([0-9.]+)-bin\.zip""").find(wrapper.readText())?.groupValues?.get(1)
            val documented = rows["Gradle"]
            if (version != null && documented != version) {
                add("docs/VERSIONS.md: Gradle says $documented, the wrapper runs $version")
            }
        }
        pairs.forEach { (label, key) ->
            val documented = rows[label]
            val actual = catalog[key]
            when {
                documented == null -> add("docs/VERSIONS.md: no row for $label (catalog $key = $actual)")
                actual == null -> add("docs/VERSIONS.md: catalog has no [versions] key '$key' for $label")
                documented != actual -> add("docs/VERSIONS.md: $label says $documented, the catalog says $actual")
            }
        }
    }
}

/**
 * No provider key may be compiled into the app: it would ship to every install, and rotating it would need a
 * release (ADR-038 step 2, P19-20). Settings stores the reader's own key, encrypted, instead.
 */
private fun checkNoProviderKeyInTheArtifact(root: java.io.File): List<String> {
    val pattern = Regex("""buildConfigField\w*\(\s*"String"\s*,\s*"(\w*(?:API_KEY|APIKEY|TOKEN))\"""")
    return java.io.File(root, "app")
        .walkTopDown()
        .filter { it.isFile && (it.extension == "kts" || it.extension == "kt") }
        .flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                val match = pattern.find(line) ?: return@mapIndexedNotNull null
                "${file.relativeTo(root).invariantSeparatorsPath}:${index + 1}: " +
                    "${match.groupValues[1]} is compiled into the app; the reader's key comes from Settings (P19-20)"
            }
        }.toList()
}

/**
 * ADR-030: a syncer's window comes from `HistoryWindowPolicy`, never straight from the settings.
 *
 * Reading `historyRange` directly in `:app` looks harmless and silently disables the two-tier import:
 * every type then imports the configured year, which is what the owner asked to stop. The read spans
 * three lines, so the one-line `FORBIDDEN_PATTERNS` cannot see it.
 */
private fun checkSyncersAskTheWindowPolicy(root: java.io.File): List<String> {
    val failures = mutableListOf<String>()
    java.io.File(root, "app/src/main").walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
        file.readLines().forEachIndexed { index, line ->
            if (line.contains(".historyRange")) {
                failures +=
                    "${file.relativeTo(root).invariantSeparatorsPath}:${index + 1}: " +
                        "the sync window comes from HistoryWindowPolicy, not from the settings (ADR-030)"
            }
        }
    }
    return failures
}

/**
 * The rest of the specification lint from `docs/tasks/README.md` §11, which lived only in that document.
 *
 * Three checks, each of which passes today; the point is that they keep passing. They are cheap and they
 * catch the failure mode this repository keeps having: a document describing something the tree does not
 * contain.
 */
private fun checkDocumentation(root: java.io.File): List<String> {
    val failures = mutableListOf<String>()

    // 1. A placeholder that must never reach a release-bound document.
    val placeholder = Regex("""/Users/|<contact email|TODO\("P|val [A-Za-z]+ = \.\.\. """.trim())
    // Scoped exactly as the README's Ruby was: the item files and the ADRs, never `README.md`, which
    // documents the pattern and would always match itself.
    val executableSpecs =
        (
            java.io.File(root, "docs/tasks").listFiles()?.filter {
                it.isFile && it.extension == "md" &&
                    (it.name.startsWith("P") || it.name == "X.md")
            }.orEmpty() +
                java.io.File(root, "docs/adr").walkTopDown().filter { it.isFile && it.extension == "md" }.toList()
        )
    executableSpecs.forEach { file ->
        file.readLines().forEachIndexed { index, line ->
            if (placeholder.containsMatchIn(line)) {
                failures +=
                    "${file.relativeTo(root).invariantSeparatorsPath}:${index + 1}: " +
                    "specification placeholder in an executable document"
            }
        }
    }

    // 2. `example.invalid` may appear only as a described release-guard fixture ("must fail when").
    executableSpecs.forEach { file ->
        file.readLines().forEachIndexed { index, line ->
            if (line.contains("example.invalid") && !line.contains("must fail when")) {
                failures +=
                    "${file.relativeTo(root).invariantSeparatorsPath}:${index + 1}: " +
                    "example.invalid must be described as a guard fixture ('must fail when')"
            }
        }
    }

    // 3. Every internal Markdown link target exists.
    val link = Regex("""\]\(([^)#]+)(?:#[^)]+)?\)""")
    val markdown =
        listOf(java.io.File(root, "AGENTS.md"), java.io.File(root, "BACKLOG.md")) +
            (java.io.File(root, "docs").walkTopDown().filter { it.isFile && it.extension == "md" }.toList())
    markdown.filter { it.isFile }.forEach { file ->
        file.readLines().forEachIndexed { index, line ->
            link.findAll(line).forEach { match ->
                val target = match.groupValues[1]
                if (target.startsWith("http") || target.startsWith("mailto:")) return@forEach
                val resolved = java.io.File(file.parentFile, target).normalize()
                if (!resolved.exists()) {
                    failures +=
                        "${file.relativeTo(root).invariantSeparatorsPath}:${index + 1}: " +
                        "broken internal link '$target'"
                }
            }
        }
    }
    return failures
}

/**
 * Every `FooTest` named in `docs/TESTING.md`'s scenario table must exist as a test file.
 *
 * The table is the acceptance inventory for the engine, which the definition calls the critical piece.
 * It used to name five files that were never written under those names, so a reader following it found
 * nothing; a test that is renamed or deleted now fails the build instead of silently leaving a scenario
 * unproven.
 */
private fun checkTestingDocNames(root: java.io.File): List<String> {
    val doc = java.io.File(root, "docs/TESTING.md")
    if (!doc.exists()) return emptyList()
    val named = Regex("""`([A-Z][A-Za-z0-9_]*Test)`""").findAll(doc.readText()).map { it.groupValues[1] }.toSet()
    if (named.isEmpty()) return emptyList()
    val existing =
        root.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".kt") && it.path.contains("/src/test/") }
            .map { it.nameWithoutExtension }
            .toSet()
    val missing = named.filterNot { it in existing }.sorted()
    return if (missing.isEmpty()) {
        emptyList()
    } else {
        listOf("docs/TESTING.md names test files that do not exist: ${missing.joinToString(", ")}")
    }
}

/**
 * QA-012: a `com.android.test` module compiles from `src/main`, so sources under its
 * `src/androidTest` are never compiled and never run. The baseline-profile module carried its
 * generator and benchmark there for weeks while `compileBenchmarkReleaseKotlin` reported
 * `NO-SOURCE` and every build stayed green.
 */
private fun checkAndroidTestModulesHaveNoInstrumentationSources(root: java.io.File): List<String> {
    val offenders = mutableListOf<String>()
    root.listFiles { file -> file.isDirectory }?.forEach { top ->
        val modules =
            if (java.io.File(top, "src").isDirectory) listOf(top) else top.listFiles { it.isDirectory }?.toList().orEmpty()
        modules.filter { java.io.File(it, "build.gradle.kts").isFile }.forEach { module ->
            val build = java.io.File(module, "build.gradle.kts").readText()
            // Only `com.android.test`: a library or application module's androidTest is compiled by
            // its own `compileDebugAndroidTestKotlin`, which CI runs for :app and :core:database.
            if (!build.contains("\"com.android.test\"")) return@forEach
            val instrumentation = java.io.File(module, "src/androidTest")
            if (instrumentation.isDirectory && instrumentation.walkTopDown().any { it.isFile && it.name.endsWith(".kt") }) {
                offenders +=
                    module.relativeTo(root).invariantSeparatorsPath +
                    "/src/androidTest holds Kotlin that com.android.test never compiles; move it to src/main"
            }
        }
    }
    return offenders
}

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

    /**
     * `BACKLOG.md` and every `docs/tasks/P*.md`. The spec-coverage check reads them, so they are task
     * inputs: a new backlog item without its spec section must fail the same build it is committed in.
     */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val specDocuments: ConfigurableFileCollection

    /** The schema/migration parity check (P10-03, P10-07). Always true; kept as a task input. */
    @get:Input
    abstract val migrationsEnabled: Property<Boolean>

    /** `-Phm.release=true` turns on the no-placeholder privacy guard (P9-05). */
    @get:Input
    abstract val releaseEnabled: Property<Boolean>

    @TaskAction
    fun verify() {
        val failures = mutableListOf<String>()
        failures += dependencyViolations.get().lines().filter { it.isNotBlank() }
        failures += checkSpecCoverage(java.io.File(sourceRoot.get()))
        failures += checkTestingDocNames(java.io.File(sourceRoot.get()))
        failures += checkAndroidTestModulesHaveNoInstrumentationSources(java.io.File(sourceRoot.get()))
        failures += checkVersionTable(java.io.File(sourceRoot.get()))
        failures += checkDocumentation(java.io.File(sourceRoot.get()))
        failures += checkSyncersAskTheWindowPolicy(java.io.File(sourceRoot.get()))
        failures += checkNoProviderKeyInTheArtifact(java.io.File(sourceRoot.get()))
        if (migrationsEnabled.getOrElse(false)) failures += checkMigrations(java.io.File(sourceRoot.get()))
        if (releaseEnabled.getOrElse(false)) failures += checkPrivacyIsFinal(java.io.File(sourceRoot.get()))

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
    /**
     * Schema versions and migration tests must agree, or an upgrade silently drops a table.
     *
     * At version 1 there is nothing to migrate and the check passes: the shipped baseline is the
     * exported `1.json` and no `Migration` objects exist yet. From version 2 on, every JSON version
     * needs a real `Migration(n, n+1)` and a `Migration<n>To<n+1>Test`, so a committed schema can
     * never be a file nobody migrates to.
     */
    private fun checkMigrations(root: java.io.File): List<String> {
        val failures = mutableListOf<String>()
        val schemas =
            java.io.File(root, "core/database/schemas/com.ruizurraca.healthmanager.core.database.HealthDatabase")
        val versions =
            schemas
                .listFiles { file -> file.extension == "json" }
                .orEmpty()
                .mapNotNull { it.nameWithoutExtension.toIntOrNull() }
                .sorted()
        if (versions.isEmpty()) {
            return listOf("no exported schema found in ${schemas.path}")
        }
        versions.forEachIndexed { index, version ->
            if (version != index + 1) failures += "schema versions must be 1..n with no gaps, found $versions"
        }
        val database = java.io.File(root, "core/database/src/main/kotlin/com/ruizurraca/healthmanager/core/database/HealthDatabase.kt")
        val declared =
            Regex("version\\s*=\\s*(\\d+)").find(database.readText())?.groupValues?.get(1)?.toIntOrNull()
        if (declared == null) {
            failures += "HealthDatabase version not found"
        } else {
            if (versions.maxOrNull() != declared) {
                failures += "highest schema is ${versions.maxOrNull()} but HealthDatabase.version is $declared"
            }
            (2..declared).forEach { to ->
                val from = to - 1
                val mainSources =
                    java.io.File(root, "core/database/src/main").walkTopDown()
                        .filter { it.isFile && it.extension == "kt" }
                        .any { it.readText().contains("Migration($from, $to)") }
                if (!mainSources) failures += "version $to has no Migration($from, $to)"
                val hasTest =
                    java.io.File(root, "core/database/src/test").walkTopDown()
                        .any { it.isFile && it.name == "Migration${from}To${to}Test.kt" }
                if (!hasTest) failures += "version $to has no Migration${from}To${to}Test"
            }
        }
        return failures
    }

    /**
     * A release build must carry a real policy: a placeholder URL or an unresolved token ships as a
     * promise the app cannot keep. It scans the **files**, not an expected value, so any of them can
     * be the offender and the failure names it.
     */
    private fun checkPrivacyIsFinal(root: java.io.File): List<String> {
        val files =
            listOf(
                "app/src/main/kotlin/com/ruizurraca/healthmanager/PrivacyPolicyLinkImpl.kt",
                "docs/PRIVACY_POLICY.md",
                "docs/PLAY_RELEASE.md",
            ).map { java.io.File(root, it) }
        val roots =
            listOf(
                "app/src/main",
                "feature/onboarding/src/main",
                "feature/settings/src/main",
            ).map { java.io.File(root, it) }.filter { it.exists() }
        val scanned =
            roots.flatMap { dir ->
                dir.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }.toList()
            } + files.filter { it.exists() }
        val failures = mutableListOf<String>()
        if (files.none { it.exists() }) {
            failures += "no privacy policy file found (docs/PRIVACY_POLICY.md)"
        }
        val placeholders = listOf("example.invalid", "<contact", "TODO", "TBD", "PENDING")
        scanned.forEach { file ->
            val text = runCatching { file.readText() }.getOrNull() ?: return@forEach
            placeholders.forEach { token ->
                if (text.contains(token)) failures += "${file.path}: contains placeholder '$token'"
            }
        }
        val impl = files.first()
        if (impl.exists()) {
            val url =
                Regex("\"https?://[^\"]+\"").find(impl.readText())?.value?.trim('"')
            when {
                url == null -> failures += "${impl.path}: no policy URL"
                !url.startsWith("https://") -> failures += "${impl.path}: policy URL is not https: $url"
            }
        }
        return failures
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
