plugins {
    id("healthmanager.android.library")
}

android {
    testFixtures { enable = true }
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.androidx.health.connect.client)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.androidx.health.connect.testing)
    testImplementation(project(":core:testing"))
    testImplementation(libs.turbine)
}
