plugins {
    id("healthmanager.android.library")
    id("healthmanager.android.room")
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(project(":core:testing"))
}
