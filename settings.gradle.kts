pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "jcc-ai"
include(":app", ":vision", ":game-data", ":state-manager", ":decision-engine", ":simulator", ":training", ":authorized-executor", ":replay", ":testing")
