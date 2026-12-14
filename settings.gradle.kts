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
include(":core:model", ":core:domain", ":core:database", ":core:healthconnect", ":core:data")
include(":core:designsystem", ":core:testing")
include(":feature:onboarding", ":feature:dashboard", ":feature:metrics", ":feature:settings")
include(
    ":feature:steps",
    ":feature:heartrate",
    ":feature:sleep",
    ":feature:weight",
    ":feature:calories",
    ":feature:exercise",
)
