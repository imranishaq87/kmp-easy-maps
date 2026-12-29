import org.jetbrains.kotlin.gradle.dsl.JvmTarget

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

    android {
        namespace = "io.github.imranishaq87.easymaps"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
        withHostTest {}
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

publishing {
    repositories {
        // Fills build/repo, from which the sample takes the library as any app would.
        maven(rootProject.layout.buildDirectory.dir("repo")) { name = "local" }
    }
}
