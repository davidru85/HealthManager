package com.ruizurraca.healthmanager.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("healthmanager.testing")
        extensions.configure<ApplicationExtension> {
            configureAndroidCommon(this)
            namespace = "com.ruizurraca.healthmanager"
            defaultConfig.targetSdk = HmSdk.TARGET
            buildTypes {
                debug {
                    applicationIdSuffix = ".debug"
                }
                release {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    proguardFiles(
                        getDefaultProguardFile("proguard-android-optimize.txt"),
                        "proguard-rules.pro",
                    )
                }
            }
        }
        pluginManager.apply("healthmanager.quality")
    }
}
