pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }
dependencyResolutionManagement { repositories { mavenCentral() } }
rootProject.name = "acclivitas-baseline"
include(":core")
project(":core").projectDir = file("../../legacy/android/core")
