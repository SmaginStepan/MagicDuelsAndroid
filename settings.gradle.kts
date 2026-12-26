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
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MagicDuel"
include(":app")
// The animations of bots 11 and up: a Play asset pack downloaded after install (enemyanims/build.gradle.kts).
include(":enemyanims")
// The other animations a new player doesn't need yet: a second, smaller asset pack (extraanims/build.gradle.kts).
include(":extraanims")
