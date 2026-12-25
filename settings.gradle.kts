pluginManagement {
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

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "RepForge"

include(":core:brand")
include(":core:designsystem")
include(":core:model")
include(":core:training")
include(":core:database")
include(":core:data")
include(":core:food")
include(":core:sound")
include(":core:equipment")
include(":core:health")
include(":core:watchlink")
include(":feature:session")
include(":feature:today")
include(":feature:setup")
include(":feature:train")
include(":feature:food")
include(":feature:library")
include(":feature:stats")
include(":feature:settings")
include(":feature:widget")
include(":feature:you")
include(":app")
include(":wear")
include(":backend")
