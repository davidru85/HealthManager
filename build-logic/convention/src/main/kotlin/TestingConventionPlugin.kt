package com.ruizurraca.healthmanager.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

class TestingConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        val isAndroid = pluginManager.hasPlugin("com.android.library") ||
            pluginManager.hasPlugin("com.android.application") ||
            pluginManager.hasPlugin("com.android.test")
        dependencies {
            add("testImplementation", libs.lib("kotlin-test"))
            add("testImplementation", libs.lib("kotlin-test-junit"))
            add("testImplementation", libs.lib("junit4"))
            add("testImplementation", libs.lib("assertk"))
            add("testImplementation", libs.lib("turbine"))
            add("testImplementation", libs.lib("kotlinx-coroutines-test"))
            if (isAndroid) {
                add("testImplementation", libs.lib("robolectric"))
                add("testImplementation", libs.lib("androidx-test-core"))
                add("testImplementation", libs.lib("androidx-test-ext-junit"))
            }
        }
        tasks.withType<Test>().configureEach {
            // Modules without tests yet must not fail the build; P1-10 adds one per module.
            failOnNoDiscoveredTests.set(false)
            useJUnit()
            maxParallelForks = 1
            testLogging {
                events("failed", "skipped")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            }
        }
    }
}
