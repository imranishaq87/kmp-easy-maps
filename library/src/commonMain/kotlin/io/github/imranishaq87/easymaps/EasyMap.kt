package io.github.imranishaq87.easymaps

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role

/**
 * A native map: Google Maps on Android and Apple Maps on iOS.
 *
 * ```
 * val state = rememberEasyMapState(EasyCamera(LatLng(31.5204, 74.3587), zoom = 14.0))
 * EasyMap(
 *     state = state,
 *     modifier = Modifier.fillMaxSize(),
 *     markers = listOf(EasyMarker("store", LatLng(31.5204, 74.3587), title = "Main Street store")),
 *     accessibility = MapAccessibility.Interactive(label = "Stores near you"),
 * )
 * ```
 *
 * @param markers The pins. Changes are applied by [EasyMarker.id], so unchanged markers stay untouched.
 * @param clustering Groups markers that are close together. By default every marker is shown.
 * @param polygons Filled areas, below lines and pins. Changes are applied by [EasyPolygon.id].
 * @param circles Filled circles, as [polygons]. Changes are applied by [EasyCircle.id].
 * @param polylines Lines, such as a route, below the pins. Changes are applied by [EasyPolyline.id].
 * @param accessibility How the map appears to screen readers. By default it can be explored.
 * @param isMyLocationEnabled Whether to show the user's location as a dot, with a button that moves the
 * camera there. When the dot first appears, the camera moves there too and zooms in, once each time
 * this is switched on. The app has to ask for the location permission first, and set this after it has it:
 * without the permission nothing is shown. On iOS the app also needs
 * `NSLocationWhenInUseUsageDescription` in its `Info.plist`.
 * @param mapType Streets, or photos from above.
 * @param colorScheme Light or dark. By default as the device is set.
 * @param isScrollEnabled Whether the map can be dragged.
 * @param isZoomEnabled Whether the map can be zoomed with gestures.
 * @param onMapClick Called for taps beside the markers.
 * @param onMarkerClick Called for taps on a marker, in addition to showing its callout.
 * @param onMapLongClick Called when the user presses and holds the map beside the markers.
 * @param onCameraIdle Called when the camera has stopped moving, for example to load the places that
 * are now visible.
 * @param onMarkerDragEnd Called when the user has dropped a marker with [EasyMarker.isDraggable], with
 * the marker as it was in the list and its new position.
 */
@Composable
public fun EasyMap(
    state: EasyMapState,
    modifier: Modifier = Modifier,
    markers: List<EasyMarker> = emptyList(),
    polylines: List<EasyPolyline> = emptyList(),
    clustering: EasyClustering? = null,
    polygons: List<EasyPolygon> = emptyList(),
    circles: List<EasyCircle> = emptyList(),
    accessibility: MapAccessibility = MapAccessibility.Interactive(),
    isMyLocationEnabled: Boolean = false,
    mapType: EasyMapType = EasyMapType.Normal,
    colorScheme: EasyColorScheme = EasyColorScheme.System,
    isScrollEnabled: Boolean = true,
    isZoomEnabled: Boolean = true,
    onMapClick: ((LatLng) -> Unit)? = null,
    onMarkerClick: ((EasyMarker) -> Unit)? = null,
    onMapLongClick: ((LatLng) -> Unit)? = null,
    onCameraIdle: ((EasyCamera) -> Unit)? = null,
    onMarkerDragEnd: ((EasyMarker, LatLng) -> Unit)? = null,
) {
    key(state) {
        val currentMarkers by rememberUpdatedState(markers)
        val currentOnMapClick by rememberUpdatedState(onMapClick)
        val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)
        val currentOnMapLongClick by rememberUpdatedState(onMapLongClick)
        val currentOnCameraIdle by rememberUpdatedState(onCameraIdle)
        val currentOnMarkerDragEnd by rememberUpdatedState(onMarkerDragEnd)
        var markerSync by remember { mutableStateOf<MarkerSync?>(null) }
        val listener = remember {
            object : MapEngineListener {
                override fun onCameraMoved(camera: EasyCamera) = state.onCameraMoved(camera)

                override fun onMapClick(position: LatLng) {
                    currentOnMapClick?.invoke(position)
                }

                override fun onMarkerClick(id: String) {
                    markerSync?.clusterPositions(id)?.let { return state.fitTo(it) }
                    val marker = currentMarkers.find { it.id == id } ?: return
                    currentOnMarkerClick?.invoke(marker)
                }

                override fun onMapLongClick(position: LatLng) {
                    currentOnMapLongClick?.invoke(position)
                }

                override fun onCameraIdle() {
                    currentOnCameraIdle?.invoke(state.camera)
                }

                override fun onMarkerDragEnd(id: String, position: LatLng) {
                    markerSync?.moved(id, position)
                    val marker = currentMarkers.find { it.id == id } ?: return
                    currentOnMarkerDragEnd?.invoke(marker, position)
                }

                override fun onMyLocationFound(position: LatLng) = state.onMyLocationFound(position)
            }
        }
        var engine by remember { mutableStateOf<MapEngine?>(null) }

        // On a parent of the native view, because Android replaces the semantics of the view's own node.
        Box(modifier.mapSemantics(accessibility), propagateMinConstraints = true) {
            NativeMap(
                isAccessible = accessibility is MapAccessibility.Interactive,
                listener = listener,
                onStatus = { state.status = it },
                onEngine = { engine = it },
            )
        }

        engine?.let { ready ->
            val sync = remember(ready) { MarkerSync(ready).also { markerSync = it } }
            val lineSync = remember(ready) { PolylineSync(ready) }
            val shapeSync = remember(ready) { ShapeSync(ready) }
            // Changes only with whole zoom levels, not with every move of the camera.
            val zoom by remember { derivedStateOf { clusterZoom(state.camera.zoom) } }
            val groupingZoom = if (clustering == null) 0 else zoom
            DisposableEffect(ready) {
                state.attach(ready)
                onDispose { state.detach(ready) }
            }
            SideEffect {
                state.onMyLocationSwitched(isMyLocationEnabled)
                ready.setMyLocation(isMyLocationEnabled)
                ready.setAppearance(mapType, colorScheme)
                ready.setGestures(isScrollEnabled, isZoomEnabled)
                ready.setAccessibilityLabel(
                    (accessibility as? MapAccessibility.Interactive)?.let { mapLabel(it.label, polylines, polygons, circles) },
                )
                shapeSync.update(polygons, circles)
                lineSync.update(polylines)
                sync.update(markers, onMarkerClick != null, clustering, groupingZoom)
            }
        }
    }
}

private fun Modifier.mapSemantics(accessibility: MapAccessibility): Modifier = when (accessibility) {
    // The native map speaks for itself.
    is MapAccessibility.Interactive -> this

    is MapAccessibility.Summary -> clearAndSetSemantics {
        contentDescription = accessibility.description
        role = Role.Image
    }

    MapAccessibility.Hidden -> clearAndSetSemantics {}
}

/**
 * Shows the platform's map.
 *
 * @param isAccessible Whether assistive technology may look into the native view.
 * @param onStatus Called when the status changes, and with [EasyMapStatus.Ready] before [onEngine].
 * @param onEngine Called once, when the map can be used and has a size.
 */
@Composable
internal expect fun NativeMap(
    isAccessible: Boolean,
    listener: MapEngineListener,
    onStatus: (EasyMapStatus) -> Unit,
    onEngine: (MapEngine) -> Unit,
)
