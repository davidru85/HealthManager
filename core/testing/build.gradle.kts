plugins {
    id("healthmanager.jvm.library")
}

dependencies {
    api(project(":core:model"))
    api(project(":core:domain"))
    api(libs.kotlinx.coroutines.test)
    api(libs.kotlin.test)
    api(libs.junit4)
    api(libs.assertk)
    api(libs.turbine)
}
