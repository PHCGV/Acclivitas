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

rootProject.name = "AcclivitasPrototype"

val coreOnly = providers.gradleProperty("coreOnly").orNull?.toBoolean() == true

include(":core")
if (!coreOnly) {
    include(":shared", ":androidApp")
}
