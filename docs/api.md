[← All guides](../README.md#documentation)

# API reference

Everything public, in the package `io.github.imranishaq87.easymaps`. The same texts are in the KDoc of the [source](../library/src/commonMain/kotlin/io/github/imranishaq87/easymaps).

## EasyMap

Only `state` is required.

| Parameter | Type | Default | More |
|---|---|---|---|
| `state` | `EasyMapState` | | The camera and the status |
| `modifier` | `Modifier` | `Modifier` | Give the map a size |
| `markers` | `List<EasyMarker>` | empty | [Markers](markers.md) |
| `polylines` | `List<EasyPolyline>` | empty | [Lines](routes-and-areas.md#lines) |
| `clustering` | `EasyClustering?` | `null`, no groups | [Groups](markers.md#group-close-markers) |
| `polygons` | `List<EasyPolygon>` | empty | [Areas](routes-and-areas.md#areas) |
| `circles` | `List<EasyCircle>` | empty | [Circles](routes-and-areas.md#circles) |
| `accessibility` | `MapAccessibility` | `Interactive()` | [Accessibility](accessibility.md) |
| `isMyLocationEnabled` | `Boolean` | `false` | [User location](user-location.md) |
| `mapType` | `EasyMapType` | `Normal` | `Normal`, `Satellite` or `Hybrid` |
| `colorScheme` | `EasyColorScheme` | `System` | `System`, `Light` or `Dark`. Changes the street map, not the photos |
| `isScrollEnabled` | `Boolean` | `true` | Whether the map can be dragged |
| `isZoomEnabled` | `Boolean` | `true` | Whether it can be zoomed with gestures |
| `onMapClick` | `((LatLng) -> Unit)?` | `null` | [Events](state-and-events.md#events) |
| `onMarkerClick` | `((EasyMarker) -> Unit)?` | `null` | The user taps a marker |
| `onMapLongClick` | `((LatLng) -> Unit)?` | `null` | The user presses and holds the map |
| `onCameraIdle` | `((EasyCamera) -> Unit)?` | `null` | The map has stopped moving |
| `onMarkerDragEnd` | `((EasyMarker, LatLng) -> Unit)?` | `null` | The user drops a marker |

## EasyMapState

Create it with `rememberEasyMapState(initialCamera)`.

| Member | What it does |
|---|---|
| `camera: EasyCamera` | Where the map looks now. Read only |
| `status: EasyMapStatus` | `Loading`, `Ready`, `MissingApiKey` or `PlayServicesUnavailable`. Read only |
| `moveTo(camera)` | Jumps |
| `animateTo(camera)` | Moves smoothly |
| `fitTo(positions, padding = 64.dp, isAnimated = true)` | Shows all positions |
| `zoomIn()`, `zoomOut()` | One level |

## Places

| Type | Properties |
|---|---|
| `LatLng` | `latitude` from -90 to 90, `longitude` from -180 to 180 |
| `EasyCamera` | `target: LatLng`, `zoom: Double = 12.0` from 0 to 22 |

## Content

| Type | Required | Optional, with default |
|---|---|---|
| `EasyMarker` | `id`, `position` | `title`, `snippet`, `contentDescription`, `color`, `icon` (all `null`), `isDraggable = false` |
| `EasyPolyline` | `id`, `points` | `color` (blue), `width = 4.dp`, `contentDescription = null` |
| `EasyPolygon` | `id`, `points` | `fillColor` (see-through blue), `strokeColor` (blue), `strokeWidth = 2.dp`, `contentDescription = null` |
| `EasyCircle` | `id`, `center`, `radiusMeters` | The same as `EasyPolygon` |
| `EasyClustering` | | `radius = 56.dp`, `label = { "$it places" }` |
| `PinColor` | `hue` from 0 to under 360 | Ten named colours, such as `PinColor.Green` |
| `PinImage` | `data`, the bytes of a PNG or JPEG | `width = 40.dp`, `anchorX = 0.5f`, `anchorY = 1f` |

A value outside its range throws an `IllegalArgumentException` that says what is wrong.

## MapAccessibility

| Value | Screen readers find |
|---|---|
| `Interactive(label = null)` | The map and its markers |
| `Summary(description)` | One image with your description |
| `Hidden` | Nothing |
