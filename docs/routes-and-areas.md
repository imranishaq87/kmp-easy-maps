[← All guides](../README.md#documentation)

# Routes and areas

<img src="images/android-route-and-areas.jpg" width="240" alt="Android: a route, a green area and a blue circle on Google Maps">

*A line, a polygon and a circle, on Android. Data: © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright).*

Areas and circles lie at the bottom, lines above them, and markers on top. As with markers, each list is compared by `id`, and you change the map by passing a changed list.

## Lines

```kotlin
EasyMap(
    state,
    polylines = listOf(
        EasyPolyline(
            id = "route",
            points = routePoints,
            color = Color(0xFF1A73E8),
            width = 4.dp,
            contentDescription = "Route to the store, 2 km",
        ),
    ),
)
```

Only `id` and `points` are required. With fewer than two points nothing is drawn.

### Make a line follow the roads

The library joins your points with **straight lines**. It does not know where the roads are, and does not calculate routes. For a line along the streets, get the points from a directions service and pass them on. Many services return hundreds of points for one route.

Read the service's terms first. Some of them say on which map its routes may be shown.

## Areas

```kotlin
EasyPolygon(
    id = "zone",
    points = listOf(LatLng(31.52, 74.34), LatLng(31.53, 74.35), LatLng(31.52, 74.36)),
    fillColor = Color(0x552E7D32),
    strokeColor = Color(0xFF2E7D32),
    strokeWidth = 2.dp,
    contentDescription = "Delivery zone",
)
```

The last corner is joined to the first by itself. With fewer than three corners nothing is drawn. Holes are not supported.

The first two digits of `0x552E7D32` make the colour see-through, so that the map stays visible below it.

## Circles

```kotlin
EasyCircle(
    id = "delivery",
    center = LatLng(31.5304, 74.3587),
    radiusMeters = 300.0,
    contentDescription = "Delivery within 300 metres",
)
```

The radius is in metres on the ground, so the circle grows when the user zooms in.

Pass areas with `polygons = listOf(...)` and circles with `circles = listOf(...)`.

## Good to know

- **Taps go through.** A tap on a line, area or circle counts as a tap on the map.
- **Screen readers cannot focus them.** Their `contentDescription` becomes part of the map's label. See [Accessibility](accessibility.md#describe-lines).
- **Many lines at once are slow.** On one Android phone, adding 1000 lines of 20 points blocked the app for about 0.6 seconds.
- A changed area or circle moves above the other ones.
