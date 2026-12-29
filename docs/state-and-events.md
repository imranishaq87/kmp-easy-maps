[← All guides](../README.md#documentation)

# State and events

## Content is state

You never call "add marker" or "remove line". You pass what the map should show, and when it changes you pass the new list:

```kotlin
var places by remember { mutableStateOf(listOf(LatLng(31.5204, 74.3587))) }

EasyMap(
    state,
    markers = places.mapIndexed { index, place -> EasyMarker("place-$index", place, title = "Place ${index + 1}") },
    onMapClick = { position -> places = places + position },
)
```

The library compares the lists by `id`, so markers that did not change are left alone. Keep an `id` stable for the same thing, and unique within its list.

A `mutableStateListOf` works too, also for the `points` of a line or area: the map follows when you add, replace or remove something in it. A change inside an ordinary `mutableListOf` is not noticed by Compose, so pass a new list instead.

The same is true for `mapType`, `colorScheme`, `clustering`, `accessibility` and `isMyLocationEnabled`: change the value, and the map follows.

## The camera is different

The camera is moved by you **and** by the user, so it is in `EasyMapState`, with functions to move it. See [Camera](camera.md).

`rememberEasyMapState` keeps it when the phone is rotated. To move the map from a view model, let the view model tell the screen, and call the state there.

## Events

| Parameter | Called when | You get |
|---|---|---|
| `onMapClick` | The user taps the map beside the markers | `LatLng` |
| `onMapLongClick` | The user presses and holds the map beside the markers | `LatLng` |
| `onMarkerClick` | The user taps a marker | `EasyMarker` |
| `onMarkerDragEnd` | The user drops a draggable marker | The `EasyMarker` as it was, and its new `LatLng` |
| `onCameraIdle` | The map has stopped moving | `EasyCamera` |

```kotlin
EasyMap(
    state,
    markers = markers,
    onMapClick = { position -> println("Map at ${position.latitude}, ${position.longitude}") },
    onMarkerClick = { marker -> println("Marker ${marker.id}") },
    onMapLongClick = { position -> println("Held at $position") },
    onCameraIdle = { camera -> println("Stopped at zoom ${camera.zoom}") },
)
```

- A tap on a group of markers zooms in and calls nothing.
- Lines, areas and circles have no events. A tap on them is a tap on the map.

## Is the map there?

`state.status` tells whether the platform's map could be created:

| Status | Meaning |
|---|---|
| `Loading` | Not yet |
| `Ready` | The map exists. Its images may still be loading |
| `MissingApiKey` | Android: there is no Google Maps key in the manifest |
| `PlayServicesUnavailable` | Android: the device has no usable Google Play services |

With the last two, the map's space stays empty. Show something else there:

```kotlin
when (state.status) {
    EasyMapStatus.MissingApiKey, EasyMapStatus.PlayServicesUnavailable -> BasicText("The map is not available")
    else -> Unit
}
```

> A **wrong** key also gives `Ready`. Google's SDK reports it only in the log.
