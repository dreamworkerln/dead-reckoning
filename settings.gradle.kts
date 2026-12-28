pluginManagement {
    repositories {
        google()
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
rootProject.name = "dead-reckoning"
include(":navigation-core", ":host-tools")
// Targeted host-only mode is not Full CI.
if (providers.gradleProperty("hostOnly").orNull != "true") {
    include(":app")
}
