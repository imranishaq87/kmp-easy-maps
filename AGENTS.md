# AGENTS.md

Instructions for AI coding agents that add **KMP Easy Maps** (`kmp-easy-maps`) to an app or use it there. This file is a guide to the documentation, not a copy of it. Follow the links for details.

- **What it is:** one `EasyMap` composable for Compose Multiplatform. It shows Google Maps on Android and Apple Maps (MapKit) on iOS.
- **Version covered here:** 1.0.0. Package: `io.github.imranishaq87.easymaps`
- **Changing this library itself?** Read [CONTRIBUTING.md](CONTRIBUTING.md) instead.

## Rules for agents

1. **Inspect the project first.** Read its Gradle files, version catalog, Kotlin, Compose and `compileSdk` versions, targets, manifest, `Info.plist` and any existing map code before you suggest a change.
2. **Use only the released API.** The [list below](#the-whole-public-api) is complete. If a name is not in it or in the [API reference](docs/api.md), it does not exist. Do not guess from `maps-compose`, the Google Maps SDK or MapKit.
3. **Prefer what the library has.** It already does clustering, camera fitting, zoom buttons, the location dot, dark mode and the map's lifecycle. Do not build these again.
4. **Add no other map dependency.** One line is enough: no `play-services-maps`, no `maps-compose`, no Swift package, no CocoaPod.
5. **Do not assume that Android and iOS behave the same.** The API is shared, the maps are not. Check [Platform differences](docs/platform-differences.md).
6. **Say so when something is not possible.** See [Limitations](#limitations). Do not present a workaround as a feature of the library.
7. **Never print, commit or hard-code a Google Maps key.** Logs can contain it too.
8. **Do not upgrade Kotlin, Gradle, the Android Gradle Plugin or Compose without asking.** Say what the library needs and let the developer decide.
9. **Report what you checked.** A build does not show that the map appears. That needs a device or emulator and, on Android, a valid key.

## Requirements

| | |
|---|---|
| Project | Kotlin Multiplatform with Compose Multiplatform |
| Kotlin | 2.4.0 or later. The library is built with 2.4.21 |
| Compose Multiplatform | Built with 1.13.0. Other versions were not tried |
| Android | `minSdk` 24, `compileSdk` 37.1, Google Play services on the device, a Google Maps key |
| iOS | Targets `iosArm64` and `iosSimulatorArm64`. The lowest iOS version is **not known**: do not state one |
| Not supported | `iosX64`, desktop, web |

It was tested only on Android 12 and iOS 27.2. Which Gradle and plugin versions were tried is in [Getting started](docs/getting-started.md#versions-that-were-tried).

## Install

`google()` and `mavenCentral()` must be among the repositories. In the shared module:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.imranishaq87:kmp-easy-maps:1.0.0")
        }
    }
}
```

If the project has a version catalog, add it there instead. Do not add the `-android` or `-iosarm64` artifacts: Gradle picks them.

## Android

1. Set `compileSdk` to 37.1 in the app **and** the shared module: [how](docs/getting-started.md#1-raise-compilesdk).
2. The developer creates a key for the **Maps SDK for Android** and restricts it: [how](docs/getting-started.md#2-get-a-google-maps-key).
3. Put the key in a file that Git ignores, and pass it on as a manifest placeholder: [how](docs/getting-started.md#3-give-the-key-to-your-app).
4. Add this to `AndroidManifest.xml`, inside `<application>`:

   ```xml
   <meta-data android:name="com.google.android.geo.API_KEY" android:value="${mapsApiKey}" />
   ```

Then call the shared composable from `setContent { }`, like any other.

## iOS

A map needs **no key**. Never ask for one, and do not add the Google Maps SDK for iOS.

The library has **no SwiftUI or UIKit API**. `EasyMap` is a composable, so a SwiftUI app shows a Compose screen that contains it. Most Compose Multiplatform projects already have this bridge: look for `ComposeUIViewController` and reuse it. If there is none, use Compose's own bridge. In `iosMain`, in a file named `MainViewController.kt`:

```kotlin
import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController() = ComposeUIViewController { StoreMap() }
```

In the iOS app, where `Shared` is the name of the project's Kotlin framework:

```swift
import Shared
import SwiftUI
import UIKit

struct MapScreen: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
```

A native SwiftUI app without Kotlin Multiplatform would have to add a shared Kotlin module first. Say so before you suggest this library. The sample starts Compose from Kotlin, so it has no SwiftUI example.

## A first map

In `commonMain`:

```kotlin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.imranishaq87.easymaps.*

@Composable
fun StoreMap() {
    val store = LatLng(31.5204, 74.3587)
    val state = rememberEasyMapState(EasyCamera(store, zoom = 14.0))

    EasyMap(
        state = state,
        modifier = Modifier.fillMaxSize(),
        markers = listOf(EasyMarker("store", store, title = "Store")),
        accessibility = MapAccessibility.Interactive(label = "Our store"),
    )
}
```

**Lifecycle.** The library creates, pauses and destroys the native map itself. There is nothing to initialise, no `MapView` calls to forward, and no "map ready" callback.

- `state.status` is `Loading`, `Ready`, `MissingApiKey` or `PlayServicesUnavailable`. Show something else for the last two, where the map stays empty: [example](docs/state-and-events.md#is-the-map-there).
- Camera calls also work before the map is ready.
- Use one `EasyMapState` for one map at a time, from the main thread. Create it with `rememberEasyMapState`, which keeps the camera when the phone is rotated. Do not keep it in a view model.

## The whole public API

| Kind | Names |
|---|---|
| Map | `EasyMap`, `EasyMapState`, `rememberEasyMapState`, `EasyMapStatus` |
| `EasyMapState` | `camera` and `status` (read only), `moveTo`, `animateTo`, `fitTo`, `zoomIn`, `zoomOut` |
| Places | `LatLng(latitude, longitude)`, `EasyCamera(target, zoom = 12.0)` |
| Markers | `EasyMarker`, `PinColor`, `PinImage`, `EasyClustering` |
| Lines and areas | `EasyPolyline`, `EasyPolygon`, `EasyCircle` |
| Look | `EasyMapType` (`Normal`, `Satellite`, `Hybrid`), `EasyColorScheme` (`System`, `Light`, `Dark`) |
| Screen readers | `MapAccessibility` (`Interactive`, `Summary`, `Hidden`) |

Parameters and defaults are in the [API reference](docs/api.md). The exact released signatures are in the [source of version 1.0.0](https://github.com/imranishaq87/kmp-easy-maps/tree/v1.0.0/library/src/commonMain/kotlin/io/github/imranishaq87/easymaps).

## Common tasks

Content is state: there is no `addMarker`. Pass a changed list, and the library applies the differences by `id`. Every `id` must be stable, and unique within its list.

| Task | Use | Guide |
|---|---|---|
| Move the camera | `state.moveTo(camera)`, `state.animateTo(camera)` | [Camera](docs/camera.md) |
| Show several places | `state.fitTo(markers.map { it.position })` | [Camera](docs/camera.md#show-several-places-at-once) |
| React when the map stops | `onCameraIdle`, not `state.camera`, which changes all the time | [Camera](docs/camera.md#read-the-camera) |
| Coloured marker or own image | `color = PinColor.Green`, `icon = PinImage(pngBytes)` | [Markers](docs/markers.md) |
| Draggable marker | `isDraggable = true`, and keep the position from `onMarkerDragEnd` | [Markers](docs/markers.md#drag-a-marker) |
| Clustering | `clustering = EasyClustering()` | [Markers](docs/markers.md#group-close-markers) |
| Route, area, circle | `polylines`, `polygons`, `circles` | [Routes and areas](docs/routes-and-areas.md) |
| Taps | `onMapClick`, `onMarkerClick`, `onMapLongClick` | [State and events](docs/state-and-events.md#events) |
| Turn gestures off | `isScrollEnabled = false`, `isZoomEnabled = false` | [Camera](docs/camera.md#gestures) |
| Map style | `mapType`, `colorScheme` | [API reference](docs/api.md#easymap) |
| The user's location | `isMyLocationEnabled`, after the app has asked for permission | [User location](docs/user-location.md) |
| Screen readers | `accessibility`, and a `title` or `contentDescription` for each marker | [Accessibility](docs/accessibility.md) |

```kotlin
@Composable
fun StoreFinder(markers: List<EasyMarker>, onOpen: (String) -> Unit) {
    val state = rememberEasyMapState(EasyCamera(LatLng(31.5204, 74.3587)))

    EasyMap(
        state = state,
        modifier = Modifier.fillMaxSize(),
        markers = markers,
        clustering = EasyClustering(label = { count -> "$count stores" }),
        colorScheme = EasyColorScheme.System,
        onMarkerClick = { marker -> onOpen(marker.id) },
    )
}
```

## Where the platforms differ

- **Key:** Android needs one, iOS does not.
- **Look:** pins, groups, map colours and place names are each platform's own. Do not promise the same look.
- **Zoom:** Apple Maps has no zoom levels. They are converted, so the visible area is only about the same.
- **Location permission:** on Android, set `isMyLocationEnabled` after the user has answered. iOS may switch it on at once, but needs `NSLocationWhenInUseUsageDescription` in `Info.plist`. The library never asks for the permission itself.
- **Map in a scrolling page:** a vertical drag moves the page on Android and the map on iOS.

All of them are in [Platform differences](docs/platform-differences.md).

## Limitations

Version 1.0.0 has **no** way to do these. Do not invent a parameter for them:

- reach the native `GoogleMap` or `MKMapView`
- read or set rotation and tilt, read the visible area, or limit the zoom
- add padding for content over the map, or hide the zoom buttons
- use a custom map style, such as a JSON style or a cloud map ID
- use a composable as a marker, or change the look of a group
- get taps on lines, areas or circles, or draw holes in areas
- get the user's coordinates, directions, addresses or place search
- find out that Google rejected the key

VoiceOver and TalkBack were not tried by hand. What was tested is listed [here](docs/accessibility.md#what-is-tested).

## Common mistakes

| Mistake | Instead |
|---|---|
| The map has no size, so nothing appears | `fillMaxSize()`, `height(...)` or `weight(...)` |
| `Ready` is taken as proof that the key works | A rejected key also gives `Ready`. Look at the log |
| An ordinary `mutableListOf` is changed in place | Pass a new list, or use `mutableStateListOf` |
| `id` is a list index that shifts | Use the id of the thing it shows |
| Coordinates in the order longitude, latitude, as in GeoJSON | `LatLng(latitude, longitude)` |
| A zoom outside 0 to 22, or a hue of 360 | Out-of-range values throw `IllegalArgumentException` |
| SVG, a file path or a URL in `PinImage` | The bytes of a PNG or JPEG |
| A line is expected to follow the roads | Points are joined by straight lines. Get route points from a directions service |

## Troubleshooting

Start with `state.status`, then read [Troubleshooting](docs/troubleshooting.md):

- **Blank map on Android:** [status by status](docs/troubleshooting.md#the-map-is-blank-on-android). With `Ready`, it is usually a key that Google rejects.
- **Build error about `compileSdk`:** [fix](docs/troubleshooting.md#the-build-says-it-needs-compilesdk-371)
- **Gradle cannot find the library:** [checks](docs/troubleshooting.md#gradle-cannot-find-kmp-easy-maps). Often the unsupported `iosX64` target.
- **No location dot:** [checks](docs/troubleshooting.md#the-users-location-does-not-appear)

Still stuck? The developer can [open an issue](https://github.com/imranishaq87/kmp-easy-maps/issues). Leave the key out.

## Working examples

| File | Shows |
|---|---|
| [Demos.kt](sample/shared/src/commonMain/kotlin/Demos.kt) | **Start here:** every feature, in shared code |
| [MainActivity.kt](sample/androidApp/src/main/kotlin/MainActivity.kt) | Android start and location permission |
| [Main.kt](sample/shared/src/iosMain/kotlin/Main.kt) | iOS location permission, and a start without an Xcode project |
| [AndroidManifest.xml](sample/androidApp/src/main/AndroidManifest.xml) | The key and the location permissions |

The sample takes the library from a local folder, not from Maven Central. Do not copy its `settings.gradle.kts`. All guides are listed in the [README](README.md#documentation).
