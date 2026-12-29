pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }

rootProject.name = "kmp-easy-maps-root"

// The project name is the artifact name. The sample is a separate build, see sample/README.md.
include(":kmp-easy-maps")
project(":kmp-easy-maps").projectDir = file("library")
