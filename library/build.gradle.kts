import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    `maven-publish`
}

group = "io.github.imranishaq87"
version = libs.versions.easymaps.get()

kotlin {
    explicitApi()

    // Compares the public API with the files in library/api, as part of check.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    android {
        namespace = "io.github.imranishaq87.easymaps"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
        withHostTest {
            // The Compose runtime calls Android's Trace, which does nothing in these tests.
            isReturnDefaultValues = true
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.ui)
            implementation(libs.compose.runtime.saveable)
            implementation(libs.compose.foundation.layout)
        }
        androidMain.dependencies {
            implementation(libs.play.services.maps)
            implementation(libs.lifecycle.runtime.compose)
        }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}

// The repositories, the data for Maven Central, signing and the checks before a release.
apply(from = "release.gradle.kts")

// Compiles the iOS code against what device and simulator have in common. Publishing needs it, and
// compiling for each of them does not show when something is missing there.
tasks.named("check") { dependsOn("compileIosMainKotlinMetadata") }
