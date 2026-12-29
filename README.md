# kmp-easy-maps

**One Compose Multiplatform map for Android and iOS.** Write the map once in shared Kotlin, and get Google Maps on Android and Apple Maps (MapKit) on iOS, with screen reader support built in.

![Status: early development](https://img.shields.io/badge/status-early%20development-orange)
![Version 1.0.0, not released yet](https://img.shields.io/badge/version-1.0.0%20%28not%20released%20yet%29-blue)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)
![Kotlin 2.4.21](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform 1.13.0](https://img.shields.io/badge/Compose%20Multiplatform-1.13.0-4285F4)
![Android minSdk 24](https://img.shields.io/badge/Android-minSdk%2024-3DDC84?logo=android&logoColor=white)
![iOS arm64 and simulator](https://img.shields.io/badge/iOS-arm64%20%7C%20simulator-000000)

<img src="docs/images/android-route-and-areas.jpg" width="280" alt="Sample app on Android: a blue route on Google Maps from a red pin to a shop icon, with a green golf course and a blue delivery circle">

*The sample app on Android, with Google Maps. The same shared Kotlin code shows Apple Maps on iOS. Route and golf course: © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright).*

> [!IMPORTANT]
> **Not released yet.** There is no version on Maven Central yet. You can [build it yourself](#installation) to try it.

[Quick start](#quick-start) · [Installation](#installation) · [Features](#features) · [Examples](#examples) · [Documentation](#documentation) · [Sample app](#sample-app) · [Limitations](#known-limitations)

## Why this library

Compose Multiplatform has no map of its own. Without a library you write the map twice, once for the Google Maps SDK and once for MapKit, and keep markers, camera and callbacks the same on both.

`kmp-easy-maps` gives you one `EasyMap` composable in `commonMain`:

- **Native maps.** Users see the map they know from their platform, with its own gestures.
- **Made for Compose.** You pass lists of markers, lines and areas. When a list changes, only the differences reach the map.
- **Accessible by default.** Screen readers can find the map and its markers, and you decide what they say. See [Accessibility](docs/accessibility.md).
- **Small API.** Nothing from Google's or Apple's SDK appears in your shared code.

**It is not the right choice if you need** directions or place search, a map that looks identical on both platforms, access to the native `GoogleMap` or `MKMapView`, or control over rotation and tilt.

## Features

| Feature | How |
|---|---|
| Move, animate and fit the camera | `moveTo`, `animateTo`, `fitTo`, `zoomIn`, `zoomOut` |
| Markers with title and second line | `EasyMarker` |
| Marker colours and your own images | `PinColor`, `PinImage` |
| Draggable markers | `isDraggable`, `onMarkerDragEnd` |
| Groups for close markers | `EasyClustering` |
| Lines, such as a route | `EasyPolyline` |
| Areas and circles | `EasyPolygon`, `EasyCircle` |
| Street, satellite and hybrid maps | `EasyMapType` |
| Light and dark map | `EasyColorScheme` |
| The user's location | `isMyLocationEnabled` |
| Taps, long presses, camera stopped | `onMapClick`, `onMarkerClick`, `onMapLongClick`, `onCameraIdle` |
| + and − buttons on the map | Always shown |
| Text for screen readers | `MapAccessibility`, `contentDescription` |

Each one is available on both platforms. [What is tested](docs/accessibility.md#what-is-tested) says what was checked on which device, and what was not.

## Quick start

This is the whole shared code for a map with two markers and a route:

```kotlin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.imranishaq87.easymaps.*

@Composable
fun StoreMap() {
    val home = LatLng(31.5204, 74.3587)
    val store = LatLng(31.5304, 74.3587)
    val state = rememberEasyMapState(EasyCamera(home, zoom = 14.0))

    EasyMap(
        state = state,
        modifier = Modifier.fillMaxSize(),
        markers = listOf(
            EasyMarker("home", home, title = "Home"),
            EasyMarker(
                id = "store",
                position = store,
                title = "Store",
                snippet = "Open until 6 pm",
                color = PinColor.Green,
            ),
        ),
        polylines = listOf(
            EasyPolyline("route", listOf(home, store), contentDescription = "Way to the store"),
        ),
        accessibility = MapAccessibility.Interactive(label = "Stores near you"),
        onMarkerClick = { marker -> println("Tapped ${marker.id}") },
    )
}
```

**Android also needs a Google Maps key**, or the map stays blank. iOS needs no key. Both are covered below.

## Installation

The library is not on Maven Central yet, so you build it once and use it from a folder. For iOS, do this on a Mac.

**1. Build the library:**

```bash
git clone https://github.com/imranishaq87/kmp-easy-maps.git
cd kmp-easy-maps
./gradlew :kmp-easy-maps:publishAllPublicationsToLocalRepository
```

**2. Add the folder** to `settings.gradle.kts` of your project:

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

**3. Add the dependency** in the shared module:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.imranishaq87:kmp-easy-maps:1.0.0")
        }
    }
}
```

This one dependency brings the Google Maps SDK for Android with it. MapKit is part of iOS. What it cannot do for you is the platform setup:

### Android setup

1. [Create a Google Maps key](https://developers.google.com/maps/documentation/android-sdk/get-api-key) for the Maps SDK for Android.
2. Add it to the `AndroidManifest.xml` of your app, inside `<application>`:

   ```xml
   <meta-data android:name="com.google.android.geo.API_KEY" android:value="${mapsApiKey}" />
   ```

3. Fill in `mapsApiKey` from a file that Git ignores. [Getting started](docs/getting-started.md#android) shows how.

### iOS setup

Showing a map needs no key, no Swift package and no CocoaPod. To show the user's location, add `NSLocationWhenInUseUsageDescription` to `Info.plist`.

### Requirements

| Requirement | Details |
|---|---|
| Kotlin | Built with 2.4.21. Apps need 2.4.0 or later, see [which versions were tried](docs/getting-started.md#versions-that-were-tried) |
| Compose Multiplatform | Built with 1.13.0. Other versions were not tried |
| Android | `minSdk` 24, `compileSdk` 37.1, a device with Google Play services. Tested on Android 12 only |
| iOS | Tested on iOS 27.2 only. **The lowest version that works is not known** |
| iOS targets | `iosArm64`, `iosSimulatorArm64` (no Intel simulator) |
| To build for iOS | A Mac. With Kotlin 2.5 it needs Apple silicon, and so does the iOS simulator |

The project itself uses Android Gradle Plugin 9.3.1 and Gradle 9.7.0, the newest that Kotlin 2.4.21 fully supports.

## Examples

### Markers

<img src="docs/images/android-markers.jpg" width="240" alt="Android: a green marker and a round shop icon on Google Maps, with buttons to choose the marker colour">

*A coloured marker, and one with its own image, on Android. On iOS, coloured markers are Apple's round ones, with the title below.*

```kotlin
EasyMarker("home", position, title = "Home", color = PinColor.Green)
EasyMarker("store", position, title = "Store", icon = PinImage(pngBytes, anchorY = 0.5f))
```

### Groups of close markers

<img src="docs/images/android-clustering.jpg" width="240" alt="Android: blue circles with the number of markers in each group">

*Groups on Android. On iOS they are Apple's own markers with a number. A tap on a group zooms in until its markers come apart.*

```kotlin
EasyMap(state, markers = places, clustering = EasyClustering())
```

### Camera

```kotlin
state.animateTo(EasyCamera(LatLng(24.8607, 67.0011), zoom = 11.0))
state.fitTo(markers.map { it.position })
```

### Map styles

<img src="docs/images/android-dark-map.jpg" width="240" alt="Android: dark street map">

*The dark street map on Android. The hybrid map, not shown here, is a satellite photo with streets and names on it.*

```kotlin
EasyMap(state, colorScheme = EasyColorScheme.Dark)
EasyMap(state, mapType = EasyMapType.Hybrid)
```

### Taps

<img src="docs/images/android-marker-tapped.jpg" width="240" alt="Android: a tapped marker shows a bubble with Home, Lahore, and the app says You tapped the pin Home">

*A tapped marker on Android. The platform shows its title: Google in a bubble, Apple below a larger marker. The text under the map comes from `onMarkerClick`.*

```kotlin
EasyMap(
    state,
    markers = markers,
    onMarkerClick = { marker -> println(marker.id) },
    onMapClick = { position -> println(position) },
)
```

## API overview

| Type | Purpose |
|---|---|
| `EasyMap` | The composable that shows the map |
| `EasyMapState`, `rememberEasyMapState` | Reads and moves the camera, and tells whether the map could be created |
| `EasyCamera`, `LatLng` | Where the map looks: a place and a zoom from 0 to 22 |
| `EasyMarker`, `PinColor`, `PinImage` | A marker and its look |
| `EasyPolyline`, `EasyPolygon`, `EasyCircle` | A line, an area and a circle |
| `EasyClustering` | Groups close markers |
| `EasyMapType`, `EasyColorScheme` | The look of the map |
| `MapAccessibility` | What screen readers find |

Every parameter with its default is in the [API reference](docs/api.md).

## Documentation

| Guide | What it covers |
|---|---|
| [Getting started](docs/getting-started.md) | Dependency, Android, iOS and the first map |
| [Camera](docs/camera.md) | Move, animate, fit and read the camera |
| [Markers](docs/markers.md) | Titles, colours, images, dragging and groups |
| [Routes and areas](docs/routes-and-areas.md) | Lines, polygons and circles |
| [User location](docs/user-location.md) | Permissions on both platforms |
| [State and events](docs/state-and-events.md) | Changing content, callbacks and the map's status |
| [Accessibility](docs/accessibility.md) | Screen readers, and what is tested |
| [Platform differences](docs/platform-differences.md) | What differs, and all known limitations |
| [Troubleshooting](docs/troubleshooting.md) | Blank map, build errors and more |
| [API reference](docs/api.md) | Every public type and parameter |
| [Roadmap](docs/roadmap.md) | What is still missing |

## Sample app

The app in [`sample`](sample) has one screen for each feature, with the code that does it. The code is in [Demos.kt](sample/shared/src/commonMain/kotlin/Demos.kt).

| Android | iOS |
|:---:|:---:|
| <img src="docs/images/android-sample-home.jpg" width="220" alt="Home screen of the sample app on Android, with a tile for each feature"> | <img src="docs/images/ios-sample-home.jpg" width="205" alt="Home screen of the sample app on iOS, with the same tiles"> |

*The menu of the sample app. Each tile opens the screen of one feature.*

**Android**, with a phone connected by USB. First create `sample/local.properties` with the line `MAPS_API_KEY=your-key`:

```bash
./gradlew :kmp-easy-maps:publishAllPublicationsToLocalRepository
./gradlew -p sample :androidApp:installDebug
```

**iOS** simulator, on Apple silicon with Xcode 26.4 or later and JDK 21. No key needed:

```bash
sample/run-ios.sh
```

## Known limitations

- **Testing so far is narrow.** The automated tests pass on one Android phone (Android 12) and one iPhone (iOS 27.2). Nobody has tried VoiceOver or TalkBack by hand.
- **No padding for your own content over the map.** A bottom sheet can cover the logo and the zoom buttons. The bars of the system are taken into account.
- **Lines, areas and circles cannot be tapped.** Taps on them count as taps on the map.
- **Rotation and tilt** cannot be read or set. The user can still do both with gestures.
- **A map inside a scrolling page** behaves differently: a vertical drag moves the page on Android and the map on iOS.
- **A rejected Google key** cannot be detected. The map just stays blank.

The full list is in [Platform differences](docs/platform-differences.md).

## Roadmap

Before the first release: a check by hand with VoiceOver and TalkBack, and Maven Central. See the [roadmap](docs/roadmap.md).

## Contributing

Bug reports and questions are welcome in the [issues](https://github.com/imranishaq87/kmp-easy-maps/issues). [CONTRIBUTING.md](CONTRIBUTING.md) explains how to build and test.

## License

Copyright 2026 Muhammad Imran Ishaq. Licensed under the [Apache License 2.0](LICENSE): you may use, change and share the library, also in commercial apps, under its conditions.

Not covered by it: the example route and the golf course in the sample, which are © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), under the Open Database License. Google Maps and Apple Maps also have their own terms of use.
