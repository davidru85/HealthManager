plugins {
    `kotlin-dsl`
}

group = "com.ruizurraca.healthmanager.buildlogic"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}

kotlin {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "healthmanager.android.application"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "healthmanager.android.library"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "healthmanager.android.compose"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.AndroidComposeConventionPlugin"
        }
        register("androidHilt") {
            id = "healthmanager.android.hilt"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.AndroidHiltConventionPlugin"
        }
        register("androidRoom") {
            id = "healthmanager.android.room"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.AndroidRoomConventionPlugin"
        }
        register("jvmLibrary") {
            id = "healthmanager.jvm.library"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.JvmLibraryConventionPlugin"
        }
        register("testing") {
            id = "healthmanager.testing"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.TestingConventionPlugin"
        }
        register("quality") {
            id = "healthmanager.quality"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.QualityConventionPlugin"
        }
        register("verifyProjectRules") {
            id = "healthmanager.verifyProjectRules"
            implementationClass = "com.ruizurraca.healthmanager.buildlogic.VerifyProjectRulesPlugin"
        }
    }
}

dependencies {
    // AGP and every plugin applied by id from these conventions must be on the *consumer's*
    // classpath (`compileOnly` only satisfies this module's own compilation).
    implementation(libs.android.gradlePlugin)
    implementation(libs.android.gradleCommonApi)
    implementation(libs.kotlin.gradlePlugin)
    implementation(libs.ksp.gradlePlugin)
    implementation(libs.detekt.gradlePlugin)
    implementation(libs.kotlin.serialization.gradlePlugin)
    implementation(libs.spotless.gradlePlugin)
    implementation(libs.kover.gradlePlugin)
    implementation(libs.hilt.gradlePlugin)
    implementation(libs.room3.gradlePlugin)
    implementation(libs.compose.compiler.gradlePlugin)
}
