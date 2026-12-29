package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.pow

/**
 * Shows markers that are close together as one pin with their number. A tap on it moves the camera so
 * that they come apart. From zoom 17 on every marker is shown. Draggable markers are never grouped.
 *
 * @property radius Markers closer than this on the screen are grouped.
 * @property label What screen readers say for a group of this many. Translate it in your app.
 */
@Immutable
public data class EasyClustering(
    val radius: Dp = 56.dp,
    val label: (count: Int) -> String = { "$it places" },
) {
    init {
        require(radius > 0.dp) { "The radius of a cluster must be above 0, but is $radius" }
    }
}

/** The zoom levels for which the groups are calculated. They do not change in between. */
internal fun clusterZoom(zoom: Double): Int = floor(zoom + 0.01).toInt()

/**
 * The markers in groups, in the order of the list. A group starts at its first marker and takes the
 * later ones that are within [radius] of that one.
 */
internal fun groupMarkers(markers: List<EasyMarker>, zoom: Int, radius: Dp): List<List<EasyMarker>> {
    if (zoom >= MAX_FIT_ZOOM) return markers.map { listOf(it) }
    // In cells as wide as the radius, only the neighbouring ones have to be searched.
    val world = TILE_SIZE * 2.0.pow(zoom)
    val cell = radius.value.toDouble()
    class Group(val x: Double, val y: Double, val members: MutableList<EasyMarker>)

    val groups = ArrayList<Group>()
    val cells = HashMap<Pair<Int, Int>, MutableList<Group>>()
    for (marker in markers) {
        val x = (marker.position.longitude + 180) / 360 * world
        val y = mercatorY(marker.position.latitude) * world
        val column = floor(x / cell).toInt()
        val row = floor(y / cell).toInt()
        val near = if (marker.isDraggable) {
            null
        } else {
            (-1..1).firstNotNullOfOrNull { i ->
                (-1..1).firstNotNullOfOrNull { j ->
                    cells[column + i to row + j]?.firstOrNull {
                        (it.x - x) * (it.x - x) + (it.y - y) * (it.y - y) <= cell * cell
                    }
                }
            }
        }
        if (near != null) {
            near.members += marker
        } else {
            val group = Group(x, y, mutableListOf(marker))
            groups += group
            if (!marker.isDraggable) cells.getOrPut(column to row) { mutableListOf() } += group
        }
    }
    return groups.map { it.members }
}

/**
 * The camera that shows a group's [positions] and is close enough for them to come apart, seen from
 * [zoom]. On a low or narrow map, fitting them is not always close enough. Then it goes to the first
 * level where they do, and those at the edge may be outside the map.
 */
internal fun cameraToOpen(positions: List<LatLng>, radius: Dp, zoom: Double, size: DpSize): EasyCamera? {
    val fit = cameraToFit(positions, size, padding = 64.dp) ?: return null
    val markers = positions.mapIndexed { index, position -> EasyMarker("$index", position) }
    var level = clusterZoom(zoom) + 1
    while (level < MAX_FIT_ZOOM && groupMarkers(markers, level, radius).size == 1) level++
    return if (clusterZoom(fit.zoom) >= level) fit else fit.copy(zoom = level.toDouble().coerceAtMost(MAX_FIT_ZOOM))
}
