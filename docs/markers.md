[← All guides](../README.md#documentation)

# Markers

<img src="images/android-markers.jpg" width="240" alt="Android: a green marker and a round shop icon on Google Maps">

*A coloured marker, and one with its own image, on Android. The look is the platform's own: on iOS, coloured markers are round, with the title below.*

```kotlin
EasyMap(
    state,
    markers = listOf(
        EasyMarker("home", LatLng(31.5204, 74.3587), title = "Home", snippet = "Lahore"),
        EasyMarker("store", LatLng(31.5304, 74.3587), title = "Store", color = PinColor.Green),
    ),
)
```

Every marker needs its own `id` within the map. To add, move, change or remove markers, pass a changed list. The library compares it by `id` and changes only what is different.

## Title and text

A tap on a marker shows its `title` and `snippet`. Without a `title` nothing is shown, but `onMarkerClick` is still called.

Give every marker a `title` or a `contentDescription`. Otherwise a screen reader finds a marker, but cannot say what it is:

```kotlin
EasyMarker("store", position, title = "Store", contentDescription = "Store, open until 6 pm")
```

## Colour

```kotlin
EasyMarker("a", position, color = PinColor.Violet)
EasyMarker("b", position, color = PinColor(150f)) // a hue from 0 to under 360
```

Ready to use: `Red`, `Orange`, `Yellow`, `Green`, `Cyan`, `Azure`, `Blue`, `Violet`, `Magenta` and `Rose`. Black, white, grey, dark and pale colours are not possible, because Google's marker takes only a hue. For a brand colour, use an image.

## Your own image

`PinImage` takes the bytes of a **PNG or JPEG** file:

```kotlin
EasyMarker("store", position, title = "Store", icon = PinImage(pngBytes, width = 40.dp, anchorY = 0.5f))
```

- `width` is the size on the map, 40 dp by default. The height follows the shape of the image.
- `anchorX` and `anchorY` say which point of the image stands on the position. The default is the bottom centre, as for a pin. For a round badge use `anchorY = 0.5f`.
- `color` is used only if the image cannot be read.

With Compose resources, you get the bytes with `Res.readBytes("files/store.png")`. It is a suspending function, so load the image first and show the marker after it.

> **Bytes that are not an image** do not crash the app: the marker is shown as a normal pin, and a line in the log says so. When you pass a good image later, it takes the place of the pin.

## Clicks

<img src="images/android-marker-tapped.jpg" width="240" alt="Android: a tapped marker shows a bubble with Home, Lahore">

*A tapped marker on Android. On iOS the marker grows, and shows the text below it.*

```kotlin
EasyMap(state, markers = markers, onMarkerClick = { marker -> println(marker.id) })
```

## Drag a marker

The user presses and holds the marker, then drags it. Keep the new position, or the next change of the map puts the marker back:

```kotlin
var position by remember { mutableStateOf(LatLng(31.5204, 74.3587)) }

EasyMap(
    state,
    markers = listOf(EasyMarker("home", position, title = "Home", isDraggable = true)),
    onMarkerDragEnd = { _, newPosition -> position = newPosition },
)
```

Screen reader users cannot drag a marker, so offer another way too, such as a search field.

## Group close markers

<img src="images/android-clustering.jpg" width="240" alt="Android: blue circles with the number of markers in each group">

*Groups on Android. On iOS they are Apple's own markers with a number.*

```kotlin
EasyMap(
    state,
    markers = places,
    clustering = EasyClustering(radius = 56.dp, label = { count -> "$count places" }),
)
```

- Markers closer than `radius` on the screen become one marker with their number.
- A tap on it zooms in until they come apart. `onMarkerClick` is not called for a group.
- On a very low or narrow map, not all of them may fit once they are apart. The map then shows the middle of the group, and the user has to move it to see the rest.
- From zoom 17 on, every marker is shown. Draggable markers are never grouped.
- `label` is what screen readers say. Translate it in your app.
- The look of a group cannot be changed.

Use it when you have more than a few hundred markers. Adding thousands at once can make the app stutter for a moment.
