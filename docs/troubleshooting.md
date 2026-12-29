[← All guides](../README.md#documentation)

# Troubleshooting

## The map is blank on Android

| `state.status` | Cause | What to do |
|---|---|---|
| `MissingApiKey` | No key in the manifest | Add the `<meta-data>` line inside `<application>`, see [Getting started](getting-started.md#android) |
| `PlayServicesUnavailable` | The device has no Google Play services | Use a device or an emulator with Google Play |
| `Ready` | Usually a key that Google rejects | See below |
| `Loading` that never ends | Usually a map without a size | Give it `fillMaxSize()`, `height(...)` or `weight(...)` |

With a rejected key the map stays blank and markers are missing too. Look for the reason in the log:

```bash
adb logcat | grep -i "authorization failure"
```

> The lines around it can contain your key. Remove it before you share a log.

Check that:

- the **Maps SDK for Android** is enabled for the key's project;
- the key's restriction has your package name and the certificate of **this** build. Debug and release builds have different ones;
- the key is not brand new. It can take some minutes to work.

## The build says it needs compileSdk 37.1

Compose Multiplatform 1.13 needs it. Set it in the app and in the shared module, see [Getting started](getting-started.md#1-raise-compilesdk).

## Gradle cannot find `kmp-easy-maps`

- Did you run `publishAllPublicationsToLocalRepository`? Is the path in `settings.gradle.kts` the full path to `build/repo`?
- **Cannot find `kmp-easy-maps-iosarm64`:** the iOS files are missing, because the library was not built on a Mac. Build it on one.
- **`iosX64` is not supported.** Remove that target. It is only for simulators on Intel Macs.

## The user's location does not appear

- Does the user allow it, and is location switched on in the phone's settings?
- **Android:** set `isMyLocationEnabled` after the user has answered, not before.
- **iOS:** `NSLocationWhenInUseUsageDescription` must be in `Info.plist`, or iOS never asks.

See [User location](user-location.md).

## A dragged marker jumps back

Keep the new position from `onMarkerDragEnd`, and pass it with the next list. See [Drag a marker](markers.md#drag-a-marker).

## A marker shows the normal pin instead of my image

The bytes in its `PinImage` cannot be read as an image. Look for "A PinImage of … bytes is not an image that can be read" in the log. Often a server sent an error page instead of the PNG or JPEG.

## The route goes through houses

The library draws straight lines between your points. See [Make a line follow the roads](routes-and-areas.md#make-a-line-follow-the-roads).

## The map does not move inside a scrolling page

On Android the page takes vertical drags. Give the map its own screen, or a fixed place outside the scrolling part.

## Something else

[Open an issue](https://github.com/imranishaq87/kmp-easy-maps/issues) with your platform, its version and the smallest code that shows the problem. Remove your Google Maps key first.
