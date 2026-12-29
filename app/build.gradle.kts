plugins {
    id("healthmanager.android.application")
    // P10-01: the consumer side of the baseline-profile plugin; it writes the profile into
    // src/main/baselineProfiles and packs it into the release APK.
    alias(libs.plugins.androidx.baselineprofile)
    id("healthmanager.android.compose")
    id("healthmanager.android.hilt")
}

baselineProfile {
    saveInSrc = true
}

android {
    defaultConfig {
        applicationId = "com.ruizurraca.healthmanager"
        versionCode = 1
        versionName = "1.0.0"
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:database"))
    implementation(project(":core:healthconnect"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:dashboard"))
    implementation(project(":core:ui"))
    implementation(project(":feature:metrics"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:steps"))
    implementation(project(":feature:heartrate"))
    implementation(project(":feature:sleep"))
    implementation(project(":feature:weight"))
    implementation(project(":feature:calories"))
    implementation(project(":feature:exercise"))

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room3.runtime)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    ksp(libs.androidx.hilt.compiler)

    testImplementation(project(":core:testing"))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.androidx.hilt.compiler)
}
