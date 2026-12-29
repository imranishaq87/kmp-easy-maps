[← All guides](../README.md#documentation)

# Getting started

From an existing Compose Multiplatform app to a map on both platforms. You need:

- Kotlin 2.4.0 or later, and Compose Multiplatform. The library is built with Kotlin 2.4.21 and Compose Multiplatform 1.13.0, see [Versions that were tried](#versions-that-were-tried)
- Android: `minSdk` 24 or higher, and `compileSdk` 37.1. Tested on Android 12 only
- iOS: a Mac. Tested on iOS 27.2 only. The lowest iOS version that works is not known

[What is tested](accessibility.md#what-is-tested) has the details.

## Add the library

It is not on Maven Central yet. Build it once from its source:

```bash
git clone https://github.com/imranishaq87/kmp-easy-maps.git
cd kmp-easy-maps
./gradlew :kmp-easy-maps:publishAllPublicationsToLocalRepository
```

This fills the folder `build/repo`. Add that folder to `settings.gradle.kts` of your project:

```kotlin
dependencyResolutionManagement {
    repositories {
        maven("/path/to/kmp-easy-maps/build/repo") {
            content { includeGroup("io.github.imranishaq87") }
        }
        google()
        mavenCentral()
    }
}
```

Then add the dependency to your shared module:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.imranishaq87:kmp-easy-maps:1.0.0")
        }
    }
}
```

> **On an Intel Mac** this builds the iOS part too. If your own app uses Kotlin 2.5, that Mac cannot build the app for iOS. The library has no version for the simulator of an Intel Mac, so use an iPhone there.

## Versions that were tried

The library, built with Kotlin 2.4.21 and Compose Multiplatform 1.13.0, was published to a folder and used from there by the sample app:

| Kotlin of the app | Android Gradle Plugin, Gradle | Android | iOS |
|---|---|---|---|
| 2.4.0 | 9.1.0, 9.5.0 | Built and opened on a phone, with a warning about `compileSdk` 37.1 | Not tried |
| 2.4.0 | 9.3.1, 9.7.0 | Built | Built for the simulator, not run |
| 2.4.21 | 9.3.1, 9.7.0 | Built | All tests passed on an iPhone |
| 2.5.0 | 9.4.1, 9.8.1 | Built | **Not tried** |

- **Kotlin 2.4.0 is the lowest,** because Compose Multiplatform 1.13.0 needs it for iOS.
- **For Android, Kotlin 2.4.20 or later with Android Gradle Plugin 9.3.1 is the safer choice.** Google asks for that plugin version for `compileSdk` 37.1, and older Kotlin versions do not fully support it.

## Android

### 1. Raise `compileSdk`

The app and the shared module have to compile against Android 37.1. In the `build.gradle.kts` of the Android app:

```kotlin
android {
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
}
```

In the shared module, with the plugin `com.android.kotlin.multiplatform.library`, the same block goes inside `kotlin`:

```kotlin
kotlin {
    android {
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
    }
}
```

### 2. Get a Google Maps key

Follow [Google's guide](https://developers.google.com/maps/documentation/android-sdk/get-api-key) and enable the **Maps SDK for Android**. Restrict the key to your app's package name and signing certificate. The key ends up inside your app, so the restriction is what protects it.

A new key can take some minutes to work.

### 3. Give the key to your app

Keep it out of Git. Add it to `local.properties`, and check that `.gitignore` contains that file:

```properties
MAPS_API_KEY=your-key
```

Read it in the `build.gradle.kts` of the Android app:

```kotlin
import java.util.Properties

val mapsApiKey: String = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) load(file.reader())
}.getProperty("MAPS_API_KEY").orEmpty()

android {
    defaultConfig {
        manifestPlaceholders["mapsApiKey"] = mapsApiKey
    }
}
```

And add it to `AndroidManifest.xml`, inside `<application>`:

```xml
<meta-data android:name="com.google.android.geo.API_KEY" android:value="${mapsApiKey}" />
```

A map needs no permission from you. The user's location does, see [User location](user-location.md).

## iOS

A map needs **no key, no Swift package and no CocoaPod**. MapKit is part of iOS.

Only for the user's location, add a text to `Info.plist`. iOS shows it when it asks the user:

```xml
<key>NSLocationWhenInUseUsageDescription</key>
<string>To show where you are on the map.</string>
```

## The first map

In `commonMain`:

```kotlin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.imranishaq87.easymaps.*

@Composable
fun FirstMap() {
    val lahore = LatLng(31.5204, 74.3587)
    val state = rememberEasyMapState(EasyCamera(lahore, zoom = 14.0))

    EasyMap(
        state = state,
        modifier = Modifier.fillMaxSize(),
        markers = listOf(EasyMarker("home", lahore, title = "Home")),
    )
}
```

Show it like any other composable: from `setContent { }` in your Android activity, and from `ComposeUIViewController { }` on iOS.

Give the map a size, with `fillMaxSize()`, `height(...)` or `weight(...)`. Without one there is nothing to see.

**You should see** a map of Lahore with one red marker. If the map is blank, see [Troubleshooting](troubleshooting.md).

## Next

[Camera](camera.md) · [Markers](markers.md) · [Routes and areas](routes-and-areas.md) · [User location](user-location.md) · [State and events](state-and-events.md)
