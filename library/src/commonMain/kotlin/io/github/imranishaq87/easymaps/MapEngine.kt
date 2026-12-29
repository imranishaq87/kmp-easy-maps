package io.github.imranishaq87.easymaps

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize

/** What a native map has to do. Main thread only. */
internal interface MapEngine {
    /** Without the insets. */
    val size: DpSize

    /** Keeps the buttons, the logo and the middle of the camera away from what covers the map. */
    fun setInsets(insets: MapInsets)

    /**
     * @param isAnimated A wish: without animations if the user has turned them off.
     * @param isNorthUp Whether to undo that the user has turned or tilted the map.
     */
    fun moveTo(camera: EasyCamera, isAnimated: Boolean = false, isNorthUp: Boolean = false)

    /** Whether the bytes are an image the platform can read. If not, this also writes it to the log. */
    fun canDraw(image: PinImage): Boolean

    /** The marker's image is one that this engine can draw. */
    fun addMarker(marker: MarkerSpec)

    /** The marker with the same id was added before. Its image is one that this engine can draw. */
    fun updateMarker(marker: MarkerSpec)

    fun removeMarker(id: String)

    /** Above the lines added before, and below the markers. */
    fun addPolyline(polyline: PolylineSpec)

    /** The line with the same id was added before. It keeps its place among the lines. */
    fun updatePolyline(polyline: PolylineSpec)

    fun removePolyline(id: String)

    /** Above the shapes added before, and below the lines and markers. */
    fun addShape(shape: ShapeSpec)

    /** The shape with the same id was added before. */
    fun updateShape(shape: ShapeSpec)

    fun removeShape(id: String)

    /** Shows where the user is, and a button to go there. Nothing without the location permission. */
    fun setMyLocation(isEnabled: Boolean)

    fun setAppearance(type: EasyMapType, colorScheme: EasyColorScheme)

    fun setGestures(isScrollEnabled: Boolean, isZoomEnabled: Boolean)

    /** Null for the platform's default. */
    fun setAccessibilityLabel(label: String?)
}

internal interface MapEngineListener {
    fun onCameraMoved(camera: EasyCamera)

    fun onMapClick(position: LatLng)

    fun onMarkerClick(id: String)

    fun onMapLongClick(position: LatLng)

    /** The camera has stopped moving. */
    fun onCameraIdle()

    /** The user has dropped a marker at [position]. */
    fun onMarkerDragEnd(id: String, position: LatLng)

    /** The dot of the user's location has appeared at [position], after it was switched on. */
    fun onMyLocationFound(position: LatLng)
}

/** Everything an engine needs to know about a marker, with the accessibility rules already applied. */
internal data class MarkerSpec(
    val id: String,
    val position: LatLng,
    val title: String?,
    val snippet: String?,
    val accessibilityLabel: String?,
    /** Whether a tap does something, so that it can be announced as a button. */
    val isActionable: Boolean,
    val color: PinColor?,
    val icon: PinImage? = null,
    val isDraggable: Boolean = false,
    /** For a group of markers: how many it stands for. */
    val count: Int? = null,
)

internal fun EasyMarker.toSpec(hasClickListener: Boolean): MarkerSpec {
    val title = title.orNullIfBlank()
    val snippet = snippet.orNullIfBlank()
    return MarkerSpec(
        id = id,
        position = position,
        title = title,
        snippet = snippet.takeIf { title != null },
        accessibilityLabel = contentDescription.orNullIfBlank()
            ?: listOfNotNull(title, snippet).joinToString().orNullIfBlank(),
        isActionable = hasClickListener || title != null,
        color = color.takeIf { icon == null },
        icon = icon,
        isDraggable = isDraggable,
    )
}

private fun clusterSpec(group: List<EasyMarker>, clustering: EasyClustering) = MarkerSpec(
    // By the first member, so that a group that grows stays the same pin.
    id = "easymaps-cluster:" + group[0].id,
    // Members are close together, except across the date line, where the first one stands for all.
    position = group.map { it.position }.let { positions ->
        val longitudes = positions.map { it.longitude }
        if (longitudes.max() - longitudes.min() > 180) {
            positions[0]
        } else {
            LatLng(positions.sumOf { it.latitude } / positions.size, longitudes.average())
        }
    },
    title = null,
    snippet = null,
    accessibilityLabel = clustering.label(group.size),
    isActionable = true,
    color = null,
    count = group.size,
)

/** Everything an engine needs to draw a line. Its description is part of the map's label. */
internal data class PolylineSpec(
    val id: String,
    /** At least two. */
    val points: List<LatLng>,
    val color: Color,
    val width: Dp,
)

/** An area or a circle. Its description is part of the map's label. */
internal data class ShapeSpec(
    /** Areas and circles have ids of their own, so these start with what they are. */
    val id: String,
    val geometry: Geometry,
    val fillColor: Color,
    val strokeColor: Color,
    val strokeWidth: Dp,
) {
    sealed interface Geometry

    /** At least three corners. */
    data class Area(val points: List<LatLng>) : Geometry

    data class Circle(val center: LatLng, val radiusMeters: Double) : Geometry
}

/** The label of the map, followed by what its lines and shapes say. Null for the platform's default. */
internal fun mapLabel(
    label: String?,
    polylines: List<EasyPolyline>,
    polygons: List<EasyPolygon> = emptyList(),
    circles: List<EasyCircle> = emptyList(),
): String? =
    (listOf(label) + polylines.map { it.contentDescription } + polygons.map { it.contentDescription } +
        circles.map { it.contentDescription })
        .mapNotNull { it.orNullIfBlank() }
        .joinToString(". ")
        .orNullIfBlank()

/** For the log. Without the bytes and the marker, which may be private. */
internal fun brokenImageMessage(image: PinImage) =
    "A PinImage of ${image.data.size} bytes is not an image that can be read. The marker is shown as a normal pin."

private fun String?.orNullIfBlank() = this?.takeIf { it.isNotBlank() }

/** Passes only the differences between two lists of markers to the engine. */
internal class MarkerSync(private val engine: MapEngine) {
    private val sync = SpecSync(engine::addMarker, engine::updateMarker, engine::removeMarker)

    /** Where the members of each group are. */
    private var clusters = emptyMap<String, List<LatLng>>()

    /** Whether the engine can draw these images, so that each is checked and logged only once. */
    private val checkedImages = HashMap<PinImage, Boolean>()

    /** Where the markers of this group are, or null if [id] is a single marker. */
    fun clusterPositions(id: String): List<LatLng>? = clusters[id]

    fun update(markers: List<EasyMarker>, hasClickListener: Boolean, clustering: EasyClustering? = null, zoom: Int = 0) {
        val next = LinkedHashMap<String, MarkerSpec>()
        val ids = HashSet<String>()
        for (marker in markers) require(ids.add(marker.id)) { "Two markers have the id \"${marker.id}\"" }
        val positions = HashMap<String, List<LatLng>>()
        val groups = if (clustering == null) markers.map { listOf(it) } else groupMarkers(markers, zoom, clustering.radius)
        for (group in groups) {
            val spec = if (clustering == null || group.size == 1) {
                group[0].withoutBrokenImage().toSpec(hasClickListener)
            } else {
                clusterSpec(group, clustering).also { cluster -> positions[cluster.id] = group.map { it.position } }
            }
            next[spec.id] = spec
        }
        clusters = positions
        sync.update(next)
        if (checkedImages.isNotEmpty()) checkedImages.keys.retainAll(markers.mapNotNullTo(HashSet()) { it.icon })
    }

    /** Before the engine chooses a view and an anchor, so that the marker is like any other without an image. */
    private fun EasyMarker.withoutBrokenImage(): EasyMarker =
        if (icon == null || checkedImages.getOrPut(icon) { engine.canDraw(icon) }) this else copy(icon = null)

    /** The user has moved a marker, so the list is compared with where it is now. */
    fun moved(id: String, position: LatLng) = sync.change(id) { it.copy(position = position) }
}

/** Passes only the differences between two lists of lines to the engine. */
internal class PolylineSync(engine: MapEngine) {
    private val sync = SpecSync(engine::addPolyline, engine::updatePolyline, engine::removePolyline)

    fun update(polylines: List<EasyPolyline>) {
        val ids = HashSet<String>()
        val next = LinkedHashMap<String, PolylineSpec>()
        for (line in polylines) {
            require(ids.add(line.id)) { "Two lines have the id \"${line.id}\"" }
            if (line.points.size < 2) continue
            // A copy, so that a change of the app's own list is seen next time.
            next[line.id] = PolylineSpec(line.id, line.points.toList(), line.color, line.width)
        }
        sync.update(next)
    }
}

/** Passes only the differences between two lists of areas and circles to the engine. */
internal class ShapeSync(engine: MapEngine) {
    private val sync = SpecSync(engine::addShape, engine::updateShape, engine::removeShape)

    fun update(polygons: List<EasyPolygon>, circles: List<EasyCircle>) {
        val ids = HashSet<String>()
        val next = LinkedHashMap<String, ShapeSpec>()
        for (area in polygons) {
            val id = "area:" + area.id
            require(ids.add(id)) { "Two areas have the id \"${area.id}\"" }
            if (area.points.size < 3) continue
            val points = ShapeSpec.Area(area.points.toList())
            next[id] = ShapeSpec(id, points, area.fillColor, area.strokeColor, area.strokeWidth)
        }
        for (circle in circles) {
            val id = "circle:" + circle.id
            require(ids.add(id)) { "Two circles have the id \"${circle.id}\"" }
            val round = ShapeSpec.Circle(circle.center, circle.radiusMeters)
            next[id] = ShapeSpec(id, round, circle.fillColor, circle.strokeColor, circle.strokeWidth)
        }
        sync.update(next)
    }
}

private class SpecSync<T : Any>(
    private val add: (T) -> Unit,
    private val change: (T) -> Unit,
    private val remove: (String) -> Unit,
) {
    private var specs = emptyMap<String, T>()

    /** Notes what has changed on the map itself. */
    fun change(id: String, change: (T) -> T) {
        val old = specs[id] ?: return
        specs = specs + (id to change(old))
    }

    fun update(next: Map<String, T>) {
        for (id in specs.keys) if (id !in next) remove(id)
        for ((id, spec) in next) {
            val old = specs[id]
            if (old == null) add(spec) else if (old != spec) change(spec)
        }
        specs = next
    }
}
