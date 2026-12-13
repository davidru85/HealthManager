package com.ruizurraca.healthmanager.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        pluginManager.apply("healthmanager.testing")
        extensions.configure(KotlinJvmProjectExtension::class.java) {
            jvmToolchain(21)
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        }
        pluginManager.apply("healthmanager.quality")
    }
}
