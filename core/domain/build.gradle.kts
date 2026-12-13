plugins {
    id("healthmanager.jvm.library")
}

dependencies {
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)

    testImplementation(project(":core:testing"))
}
