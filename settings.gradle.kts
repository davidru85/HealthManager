pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "HealthManager"

include(":app")
// P10-01, approved by the owner on 2026-12-27: a com.android.test module depending only on :app.
include(":baselineprofile")
include(":core:model", ":core:domain", ":core:database", ":core:healthconnect", ":core:data")
include(":core:designsystem", ":core:testing", ":core:ui")
include(":core:ai")
include(":feature:onboarding", ":feature:dashboard", ":feature:settings")
include(
    ":feature:steps",
    ":feature:heartrate",
    ":feature:sleep",
    ":feature:weight",
    ":feature:calories",
    ":feature:exercise",
    ":feature:insights",
)
