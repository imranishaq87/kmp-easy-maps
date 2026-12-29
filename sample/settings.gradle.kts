pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }
    repositories {
        // The published library, as an app would use it. Fill it with
        // ./gradlew :kmp-easy-maps:publishAllPublicationsToLocalRepository
        maven(rootDir.resolve("../build/repo")) { content { includeGroup("io.github.imranishaq87") } }
        google()
        mavenCentral()
    }
}

rootProject.name = "easymaps-sample"
include(":shared", ":androidApp")
