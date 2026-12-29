import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

// Never in the repository: from the environment, or from sample/local.properties, which Git ignores.
val mapsApiKey: String = providers.environmentVariable("MAPS_API_KEY").orNull?.trim().orEmpty().ifEmpty {
    val file = providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.orNull.orEmpty()
    Properties().apply { load(file.reader()) }.getProperty("MAPS_API_KEY").orEmpty().trim()
}
if (mapsApiKey.isEmpty()) {
    logger.warn("No Google Maps key, so the map stays blank. Add MAPS_API_KEY=your-key to sample/local.properties")
}

android {
    namespace = "io.github.imranishaq87.easymaps.sample"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        applicationId = "io.github.imranishaq87.easymaps.sample"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["mapsApiKey"] = mapsApiKey.ifEmpty { "no-key" }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
