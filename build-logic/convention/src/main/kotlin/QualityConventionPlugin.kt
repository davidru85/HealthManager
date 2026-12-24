package com.ruizurraca.healthmanager.buildlogic

import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType

class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("io.gitlab.arturbosch.detekt")
        pluginManager.apply("com.diffplug.spotless")
        pluginManager.apply("org.jetbrains.kotlinx.kover")

        val rootDir = rootProject.layout.projectDirectory.asFile.absolutePath
        extensions.configure<DetektExtension> {
            buildUponDefaultConfig = true
            config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
            parallel = true
            source.setFrom(files("src/main/kotlin", "src/test/kotlin", "src/androidTest/kotlin"))
        }
        tasks.withType<Detekt>().configureEach {
            reports {
                html.required.set(true)
                xml.required.set(false)
                txt.required.set(false)
                sarif.required.set(false)
                md.required.set(false)
            }
        }

        val ktlintVersion = extensions.getByType<VersionCatalogsExtension>()
            .named("libs").findVersion("ktlint").get().requiredVersion
        extensions.configure<com.diffplug.gradle.spotless.SpotlessExtension> {
            kotlin {
                target("src/**/*.kt")
                targetExclude("**/build/**")
                ktlint(ktlintVersion).editorConfigOverride(
                    mapOf(
                        "ktlint_code_style" to "ktlint_official",
                        "max_line_length" to "120",
                        // Unused imports are a lint finding nobody was checking: detekt's rule is off
                        // and ktlint does not run it under the default `ktlint_official` style, so a
                        // dead import passed every gate. This is the one rule that catches it.
                        "ktlint_standard_no-unused-imports" to "enabled",
                    ),
                )
            }
            kotlinGradle {
                target("*.gradle.kts")
                ktlint(ktlintVersion)
            }
        }

        // Each module owns one rule: `:core:domain` gates domain coverage and `:core:data` gates the
        // sync engine. Applying both everywhere made `:core:data` measure code it does not contain,
        // so the domain rule failed on it with a number that had nothing to do with its tests.
        val domainMin = coverageMinimum("hm.coverage.domain.min")
        val engineMin = coverageMinimum("hm.coverage.engine.min")
        val domainClasses = "com.ruizurraca.healthmanager.core.domain.*"
        val engineClasses = "com.ruizurraca.healthmanager.core.data.sync.*"
        val ruleName: String?
        val ruleMin: Int
        val ruleClasses: String?
        when (path) {
            ":core:domain" -> {
                ruleName = "domain"
                ruleMin = domainMin
                ruleClasses = domainClasses
            }
            ":core:data" -> {
                ruleName = "engine"
                ruleMin = engineMin
                ruleClasses = engineClasses
            }
            else -> {
                ruleName = null
                ruleMin = 0
                ruleClasses = null
            }
        }
        if (ruleClasses != null) {
            extensions.configure<KoverProjectExtension> {
                reports {
                    filters { includes { classes(ruleClasses) } }
                    verify { rule(ruleName!!) { minBound(ruleMin) } }
                }
            }
        }

        afterEvaluate {
            tasks.findByName("check")?.apply {
                dependsOn(tasks.withType<Detekt>())
                dependsOn("spotlessCheck")
            }
        }
    }

    private fun Project.coverageMinimum(property: String): Int =
        (findProperty(property) as String?)?.toIntOrNull() ?: 0
}
