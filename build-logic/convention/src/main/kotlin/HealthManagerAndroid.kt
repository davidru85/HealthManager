package com.ruizurraca.healthmanager.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/** Single source of truth for the Android SDK levels and the JVM bytecode target. */
object HmSdk {
    const val COMPILE = 37
    const val COMPILE_MINOR = 2
    const val MIN = 34
    const val TARGET = 36
    const val JVM_TARGET = 17
}

internal fun Project.configureAndroidCommon(extension: CommonExtension) {
    extension.apply {
        compileSdk = HmSdk.COMPILE
        compileSdkMinor = HmSdk.COMPILE_MINOR
        defaultConfig.minSdk = HmSdk.MIN
        compileOptions.sourceCompatibility = JavaVersion.VERSION_17
        compileOptions.targetCompatibility = JavaVersion.VERSION_17
        lint.warningsAsErrors = true
        lint.abortOnError = true
        lint.checkDependencies = true
        lint.checkReleaseBuilds = true
        // Versions are reviewed in docs/VERSIONS.md, not on every build: these checks only report
        // that a newer release exists, which would fail the build on a deliberately pinned version.
        lint.disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
        testOptions.unitTests.isIncludeAndroidResources = true
        packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
    extensions.configure(KotlinAndroidProjectExtension::class.java) {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }
}
