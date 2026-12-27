plugins {
    // P10-01: a `com.android.test` module that depends only on `:app`, hosting the profile generator
    // and the startup benchmark. `targetProjectPath` is what ties it to the app under test.
    // `com.android.test` must be listed first: the baseline-profile plugin configures the test
    // extension it creates, and applying it earlier finds no such extension.
    id("com.android.test")
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "com.ruizurraca.healthmanager.baselineprofile"
    compileSdk = 37

    defaultConfig {
        minSdk = 34
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true

    buildTypes {
        // The generator and the benchmark both run against a release-like, non-debuggable build so the
        // profile and the numbers reflect what ships rather than a debug build.
        create("benchmark") {
            isDebuggable = false
            matchingFallbacks += listOf("release")
        }
    }
}

baselineProfile {
    // 1.5.0 splits the plugin in two: the producer (this module) only says how to drive a device,
    // the consumer (":app") owns where the generated profile is written.
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.uiautomator)
}
