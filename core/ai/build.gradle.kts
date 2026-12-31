plugins {
    id("healthmanager.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.mlkit.genai.prompt)

    testImplementation(project(":core:testing"))
    testImplementation(libs.ktor.client.mock)
}
