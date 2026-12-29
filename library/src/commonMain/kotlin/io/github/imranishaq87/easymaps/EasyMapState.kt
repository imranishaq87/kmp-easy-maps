package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Where the map looks.
 *
 * @property zoom 0 shows the whole world, and each level doubles the scale. Apple Maps has no zoom
 * levels, so there it is converted and the visible area is only about the same.
 */
@Immutable
public data class EasyCamera(val target: LatLng, val zoom: Double = 12.0) {
    init {
        require(zoom in 0.0..MAX_ZOOM) { "Zoom must be between 0 and $MAX_ZOOM, was $zoom" }
    }
}

internal const val MAX_ZOOM = 22.0

/** The streets around the user. */
internal const val MY_LOCATION_ZOOM = 15.0

/** Whether the native map could be created. */
public enum class EasyMapStatus {
    Loading,

    /** The native map exists. Its tiles may still be loading, or fail to load. */
    Ready,

    /** Android only: the manifest has no Google Maps API key. A wrong key is not detected. */
    MissingApiKey,

    /** Android only: the device has no usable Google Play services. */
    PlayServicesUnavailable,
}

/** Reads and moves the camera of an [EasyMap]. Use it from the main thread, and for one map at a time. */
@Stable
public class EasyMapState(initialCamera: EasyCamera) {
    /** Where the map looks now. Follows the user's gestures. */
    public var camera: EasyCamera by mutableStateOf(initialCamera)
        private set

    public var status: EasyMapStatus by mutableStateOf(EasyMapStatus.Loading)
        internal set

    private var engine: MapEngine? = null

    /** What to show once the size of the map is known. */
    private var pendingFit: Fit? = null

    /** So that a new map, for example after a rotation, does not take the user back there. */
    private var hasShownMyLocation = false

    private class Fit(val positions: List<LatLng>, val padding: Dp)

    /** Jumps to [camera]. Before the map is ready, the last call decides where it starts. */
    public fun moveTo(camera: EasyCamera) {
        pendingFit = null
        this.camera = camera
        engine?.moveTo(camera)
    }

    /**
     * Moves smoothly to [camera], while [EasyMapState.camera] follows. The user or another call can
     * interrupt it. Jumps as [moveTo] does before the map is ready, and for users who have turned
     * animations off on their device.
     */
    public fun animateTo(camera: EasyCamera) {
        val engine = engine ?: return moveTo(camera)
        engine.moveTo(camera, isAnimated = true)
    }

    /**
     * Shows all [positions], as close as possible and with north up. For markers, pass
     * `markers.map { it.position }`. One place is shown with the streets around it, and an empty list
     * changes nothing. Before the map is ready, the last call decides where it starts.
     *
     * @param padding Free space around the positions. Pins stand above their position, so leave
     * enough for them.
     * @param isAnimated Whether to move smoothly, as [animateTo] does.
     */
    public fun fitTo(positions: List<LatLng>, padding: Dp = 64.dp, isAnimated: Boolean = true) {
        require(padding >= 0.dp) { "Padding must not be negative, was $padding" }
        if (positions.isEmpty()) return
        val engine = engine
        if (engine == null) {
            pendingFit = Fit(positions.toList(), padding)
            return
        }
        val camera = cameraToFit(positions, engine.size, padding) ?: return
        engine.moveTo(camera, isAnimated = isAnimated, isNorthUp = true)
    }

    /** Shows the markers of a tapped group, close enough for them to come apart. */
    internal fun openGroup(positions: List<LatLng>, radius: Dp) {
        val engine = engine ?: return
        val camera = cameraToOpen(positions, radius, camera.zoom, engine.size) ?: return
        engine.moveTo(camera, isAnimated = true, isNorthUp = true)
    }

    /**
     * One zoom level closer. The map has such buttons itself, on both platforms. This is for a button
     * of your own, away from the map.
     */
    public fun zoomIn(): Unit = moveTo(camera.copy(zoom = (camera.zoom + 1).coerceAtMost(MAX_ZOOM)))

    /** One zoom level farther. See [zoomIn]. */
    public fun zoomOut(): Unit = moveTo(camera.copy(zoom = (camera.zoom - 1).coerceAtLeast(0.0)))

    internal fun attach(engine: MapEngine) {
        this.engine = engine
        pendingFit?.let { fit -> cameraToFit(fit.positions, engine.size, fit.padding)?.let { camera = it } }
        pendingFit = null
        engine.moveTo(camera)
    }

    internal fun detach(engine: MapEngine) {
        if (this.engine === engine) this.engine = null
    }

    internal fun onCameraMoved(camera: EasyCamera) {
        // A new map may report its own default before it was sent to the wanted place.
        if (engine != null) this.camera = camera
    }

    internal fun onMyLocationSwitched(isEnabled: Boolean) {
        if (!isEnabled) hasShownMyLocation = false
    }

    /** Goes to the user the first time, and never farther away than the camera is now. */
    internal fun onMyLocationFound(position: LatLng) {
        if (hasShownMyLocation || engine == null) return
        hasShownMyLocation = true
        animateTo(EasyCamera(position, camera.zoom.coerceAtLeast(MY_LOCATION_ZOOM)))
    }

    internal companion object {
        val Saver = Saver<EasyMapState, List<Double>>(
            save = {
                val camera = it.camera
                listOf(camera.target.latitude, camera.target.longitude, camera.zoom, if (it.hasShownMyLocation) 1.0 else 0.0)
            },
            restore = { (latitude, longitude, zoom, hasShownMyLocation) ->
                EasyMapState(EasyCamera(LatLng(latitude, longitude), zoom)).also {
                    it.hasShownMyLocation = hasShownMyLocation == 1.0
                }
            },
        )
    }
}

/** Remembers the state of a map. The camera survives configuration changes. */
@Composable
public fun rememberEasyMapState(initialCamera: EasyCamera): EasyMapState =
    rememberSaveable(saver = EasyMapState.Saver) { EasyMapState(initialCamera) }
