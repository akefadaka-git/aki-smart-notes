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
rootProject.name = "AKI-SMART-NOTES"
include(":app", ":core:common", ":core:domain", ":core:data", ":core:database", ":core:designsystem", ":feature:notes", ":feature:editor", ":feature:settings")
