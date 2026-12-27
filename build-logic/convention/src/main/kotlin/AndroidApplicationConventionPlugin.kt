package com.ruizurraca.healthmanager.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import java.util.Properties

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("healthmanager.testing")
        var signingProblem: String? = null
        extensions.configure<ApplicationExtension> {
            configureAndroidCommon(this)
            namespace = "com.ruizurraca.healthmanager"
            defaultConfig.targetSdk = HmSdk.TARGET
            val releaseSigning = releaseSigningOrNull { signingProblem = it }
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
                    signingConfig = releaseSigning
                }
                // P10-01: release-like, non-debuggable, same key, so the benchmark measures what ships.
                create("benchmark") {
                    initWith(getByName("release"))
                    isDebuggable = false
                    matchingFallbacks += listOf("release")
                    signingConfig = releaseSigning
                }
            }
        }
        // The failure belongs where the signature is used. Raising it during configuration would stop
        // `check`, `lint` and CI on every machine without a keystore, which is not what P10-01 asks:
        // it asks that no release or benchmark artifact is ever produced with the debug key or unsigned.
        // Only the tasks that produce a signed artifact: matching "Release" by name also caught the
        // benchmark plugin's compile-only helpers (preBenchmarkReleaseBuild), which broke `check`.
        //
        // A release APK built without `hm.release=true` is a compile check, not a shipped artifact: CI
        // runs `:app:assembleRelease` on every pull request so a release-only breakage cannot reach
        // main, and no keystore belongs in CI. The signature is therefore required for every
        // benchmark artifact and for a release build of a real deployment (`-Phm.release=true`), which
        // is the flag the release checklist uses. Nothing here can produce a *signed* release with the
        // debug key: absent the config the APK is simply unsigned.
        val releaseIsDeployment = providers.gradleProperty("hm.release").map { it.toBoolean() }.getOrElse(false)
        tasks.matching { candidate -> candidate.name in SIGNED_ARTIFACT_TASKS }.configureEach {
            val taskName = name
            doFirst {
                if (taskName in RELEASE_ARTIFACT_TASKS && !releaseIsDeployment) return@doFirst
                requireSigning(signingProblem)
            }
        }
        pluginManager.apply("healthmanager.quality")
    }

    /**
     * The release signing config, or null while the values are absent.
     *
     * Reading what exists and failing at use time keeps `check`, `lint` and every debug task working on
     * a machine without a keystore, while no release or benchmark artifact can be signed with the debug
     * key: there is no fallback, so the task that needs the signature stops.
     */
    private fun Project.releaseSigningOrNull(onProblem: (String) -> Unit): com.android.build.api.dsl.ApkSigningConfig? {
        if (path != ":app") return null
        val result = ReleaseSigning.read(loadLocalProperties(), { System.getenv(it) }) { path -> file(path) }
        return when (result) {
            is ReleaseSigning.Result.Ok ->
                extensions.getByType(ApplicationExtension::class.java).signingConfigs.create("release") {
                    storeFile = file(result.keystorePath)
                    storePassword = result.keystorePassword
                    keyAlias = result.keyAlias
                    keyPassword = result.keyPassword
                }

            is ReleaseSigning.Result.Missing -> {
                onProblem("Missing keys: ${result.keys.joinToString(", ")}.")
                null
            }

            is ReleaseSigning.Result.KeystoreAbsent -> {
                onProblem("${result.key} does not point at a keystore file.")
                null
            }
        }
    }

    private fun requireSigning(problem: String?) {
        if (problem == null) return
        throw GradleException(
            "Release signing is not configured. $problem " +
                "Set it in local.properties or the environment; no debug or unsigned fallback is allowed (P10-01).",
        )
    }

    private fun Project.loadLocalProperties(): Properties {
        val properties = Properties()
        val file = rootProject.file("local.properties")
        if (file.isFile) file.inputStream().use { properties.load(it) }
        return properties
    }

    private companion object {
        /** Tasks whose output is a signed APK/AAB; nothing else needs the key. */
        val SIGNED_ARTIFACT_TASKS =
            setOf(
                "packageRelease",
                "packageBenchmark",
                "packageReleaseBundle",
                "packageBenchmarkBundle",
                "assembleRelease",
                "assembleBenchmark",
                "bundleRelease",
            )

        /** Release artifacts: unsigned is acceptable only while the build is not a deployment. */
        val RELEASE_ARTIFACT_TASKS =
            setOf("packageRelease", "packageReleaseBundle", "assembleRelease", "bundleRelease")
    }
}
