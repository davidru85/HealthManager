plugins {
    id("healthmanager.android.library")
    id("healthmanager.android.room")
}

android {
    sourceSets {
        getByName("test") {
            assets.directories += "$projectDir/schemas"
        }
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.sqlcipher.android)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)

    testImplementation(project(":core:testing"))
    testImplementation(libs.androidx.room3.testing)
    testImplementation(libs.androidx.sqlite.framework)
}
