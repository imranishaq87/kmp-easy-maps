[← All guides](../README.md#documentation)

# Camera

The camera is part of `EasyMapState`. Create it with a start position:

```kotlin
val state = rememberEasyMapState(EasyCamera(LatLng(31.5204, 74.3587), zoom = 14.0))
```

The position survives a rotation of the phone. Use one state for one map at a time, from the main thread.

## Zoom

| Zoom | Shows about |
|---|---|
| 0 | The world |
| 12 (the default) | A city |
| 15 | Streets |
| 22 | The closest value you can pass |

Each level doubles the scale. The map itself may stop earlier: on one Android phone, asking for 22 gave 21, and asking for 0 gave 2. Apple Maps has no zoom levels, so the library converts them, and the visible area is only about the same.

## Move

```kotlin
state.moveTo(EasyCamera(LatLng(24.8607, 67.0011), zoom = 11.0))    // jumps
state.animateTo(EasyCamera(LatLng(24.8607, 67.0011), zoom = 11.0)) // moves smoothly
state.zoomIn()  // one level closer
state.zoomOut() // one level farther
```

`animateTo` jumps for users who have turned animations off on their device. The user or another call can interrupt it.

## Show several places at once

```kotlin
state.fitTo(markers.map { it.position })
state.fitTo(markers.map { it.position }, padding = 96.dp, isAnimated = false)
```

`fitTo` goes as close as possible, with north up. The padding is 64 dp by default. Markers stand above their position, so leave some room for them. An empty list changes nothing.

All these calls also work before the map is ready. Then the last one decides where the map starts.

## Read the camera

`state.camera` follows the user's gestures. It is Compose state, so what reads it is updated:

```kotlin
BasicText("Zoom ${state.camera.zoom}")
```

It changes many times during a movement. To do something once the map has stopped, such as loading places, use `onCameraIdle`:

```kotlin
EasyMap(state, onCameraIdle = { camera -> loadPlaces(camera.target) })
```

## Gestures

```kotlin
EasyMap(state, isScrollEnabled = false, isZoomEnabled = false)
```

This turns off dragging and zooming with fingers. The + and − buttons on the map stay, and they still work.

## Not possible

The camera has no rotation or tilt. The user can rotate and tilt the map with gestures, but the app cannot read, set or save that. There is also no way to read the visible area, or to limit the zoom.
