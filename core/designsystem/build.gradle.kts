plugins {
    id("healthmanager.android.library")
    id("healthmanager.android.compose")
}

dependencies {
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
