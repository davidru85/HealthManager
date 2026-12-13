package com.ruizurraca.healthmanager.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/** Single source of truth for the Android SDK levels and the JVM bytecode target. */
object HmSdk {
    const val COMPILE = 36
    const val MIN = 34
    const val TARGET = 36
    const val JVM_TARGET = 17
}

internal fun Project.configureAndroidCommon(extension: CommonExtension<*, *, *, *, *, *>) {
    extension.apply {
        compileSdk = HmSdk.COMPILE
        defaultConfig.minSdk = HmSdk.MIN
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
        lint {
            warningsAsErrors = true
            abortOnError = true
            checkDependencies = true
            checkReleaseBuilds = true
        }
        testOptions.unitTests.isIncludeAndroidResources = true
        packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
    extensions.configure(KotlinAndroidProjectExtension::class.java) {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }
}
