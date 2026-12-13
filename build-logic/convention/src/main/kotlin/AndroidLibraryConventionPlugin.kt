package com.ruizurraca.healthmanager.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        pluginManager.apply("healthmanager.testing")
        extensions.configure<LibraryExtension> {
            configureAndroidCommon(this)
            namespace = "com.ruizurraca.healthmanager" + project.path.replace(":", ".")
        }
        pluginManager.apply("healthmanager.quality")
    }
}
