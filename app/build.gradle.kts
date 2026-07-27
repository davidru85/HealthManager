import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
}

// Remote AI API keys, kept out of VCS: read from local.properties first, then fall back
// to an environment variable (useful for CI). Empty when unset — the app simply reports
// that remote provider as not configured and the router skips it.
val localProperties: Properties =
    Properties().apply {
        val localFile = rootProject.file("local.properties")
        if (localFile.exists()) {
            localFile.inputStream().use { load(it) }
        }
    }

fun secret(name: String): String = localProperties.getProperty(name) ?: System.getenv(name) ?: ""

val geminiApiKey: String = secret("GEMINI_API_KEY")
val openRouterApiKey: String = secret("OPENROUTER_API_KEY")
val chatGptApiKey: String = secret("CHATGPT_API_KEY")

android {
    namespace = "com.ruizurraca.healthmanager"
    compileSdk = 37
    ndkVersion = "30.0.14904198"

    val releaseKeystorePath =
        localProperties.getProperty("RELEASE_KEYSTORE_PATH") ?: System.getenv("RELEASE_KEYSTORE_PATH") ?: ""
    val releaseKeystorePassword =
        localProperties.getProperty("RELEASE_KEYSTORE_PASSWORD") ?: System.getenv("RELEASE_KEYSTORE_PASSWORD") ?: ""
    val releaseKeyAlias =
        localProperties.getProperty("RELEASE_KEY_ALIAS") ?: System.getenv("RELEASE_KEY_ALIAS") ?: ""
    val releaseKeyPassword =
        localProperties.getProperty("RELEASE_KEY_PASSWORD") ?: System.getenv("RELEASE_KEY_PASSWORD") ?: ""

    signingConfigs {
        create("release") {
            if (releaseKeystorePath.isNotEmpty()) {
                val keystoreFile = rootProject.file(releaseKeystorePath)
                storeFile = keystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "com.ruizurraca.healthmanager"
        minSdk = 33
        //noinspection EditedTargetSdkVersion
        targetSdk = 37
        versionCode = 2
        versionName = "1.0.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
        buildConfigField("String", "OPENROUTER_API_KEY", "\"$openRouterApiKey\"")
        buildConfigField("String", "CHATGPT_API_KEY", "\"$chatGptApiKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }
            configure<com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension> {
                mappingFileUploadEnabled = true
            }
            val releaseConfig = signingConfigs.findByName("release")
            if (releaseConfig != null && releaseConfig.storeFile?.exists() == true) {
                signingConfig = releaseConfig
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            configure<com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension> {
                mappingFileUploadEnabled = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/LICENSE-notice.md"
        }
    }
}

androidComponents {
    onVariants(selector().all()) { variant ->
        val variantName = variant.name.replaceFirstChar { it.uppercase() }
        val packageTaskName = "package$variantName"

        tasks.matching { it.name == packageTaskName }.configureEach {
            doLast {
                val apkFolder = File(project.layout.buildDirectory.asFile.get(), "outputs/apk/${variant.name}")
                val originalFile = apkFolder.listFiles()?.find { it.name.endsWith(".apk") }
                originalFile?.let {
                    val versionName = variant.outputs.firstOrNull()?.versionName?.orNull ?: "1.0"
                    val versionCode = variant.outputs.firstOrNull()?.versionCode?.orNull ?: 1
                    val newName = "health-manager-$versionName-$versionCode.apk"
                    it.renameTo(File(it.parent, newName))
                }
            }
        }

        val bundleTaskName = "bundle$variantName"
        tasks.matching { it.name == bundleTaskName }.configureEach {
            doLast {
                val bundleFolder = File(project.layout.buildDirectory.asFile.get(), "outputs/bundle/${variant.name}")
                val originalFile = bundleFolder.listFiles()?.find { it.name.endsWith(".aab") }
                originalFile?.let {
                    val versionName = variant.outputs.firstOrNull()?.versionName?.orNull ?: "1.0"
                    val versionCode = variant.outputs.firstOrNull()?.versionCode?.orNull ?: 1
                    val newName = "health-manager-$versionName-$versionCode.aab"
                    it.renameTo(File(it.parent, newName))
                }
            }
        }
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.androidx.room.testing)

    // Hilt
    implementation(libs.dagger.hilt.android)
    ksp(libs.dagger.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)
    androidTestImplementation(libs.androidx.work.testing)

    // Health Connect
    implementation(libs.androidx.health.connect.client)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Ktor
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    // On-device AI (AICore / Gemini Nano)
    implementation(libs.google.ai.edge.aicore)

    // Local Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)

    // Instrumentation Testing
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.mockk.android)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

detekt {
    toolVersion = "1.23.8"
    config.setFrom(files("${rootProject.projectDir}/config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
}
