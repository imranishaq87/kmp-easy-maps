package io.github.imranishaq87.easymaps

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.min
import kotlin.math.tan

/** At zoom 0 the world is this wide, on both platforms. */
internal const val TILE_SIZE = 256.0

/** Close enough for one place, and still with the streets around it. */
internal const val MAX_FIT_ZOOM = 17.0

/** Where the Mercator projection of both maps ends. */
private const val MAX_LATITUDE = 85.05112878

/** The closest camera that shows all [positions], or null if there are none. North is up. */
internal fun cameraToFit(positions: List<LatLng>, size: DpSize, padding: Dp): EasyCamera? {
    if (positions.isEmpty()) return null

    // As fractions of the world's width, from west to east and from north to south.
    val (west, width) = shortestSpan(positions.map { (it.longitude + 180) / 360 })
    val ys = positions.map { mercatorY(it.latitude) }
    val top = ys.min()
    val height = ys.max() - top

    val zoom = min(zoomToFit(width, size.width, padding), zoomToFit(height, size.height, padding))
    return EasyCamera(
        target = LatLng(
            latitude = latitudeAt(top + height / 2),
            longitude = ((west + width / 2) % 1.0 * 360 - 180).coerceIn(-180.0, 180.0),
        ),
        zoom = zoom.coerceIn(0.0, MAX_FIT_ZOOM),
    )
}

/** Infinite for a single place, which fits at any zoom. */
private fun zoomToFit(fraction: Double, available: Dp, padding: Dp): Double {
    // On a small map a large padding must not use up all the space.
    val space = maxOf(available - padding * 2, available / 4).value.toDouble()
    return log2(space / (fraction * TILE_SIZE))
}

/** Where the span starts and how wide it is. It crosses the date line if that is shorter. */
private fun shortestSpan(xs: List<Double>): Pair<Double, Double> {
    val sorted = xs.sorted()
    var start = sorted.first()
    var widestGap = start + 1 - sorted.last()
    for ((left, right) in sorted.zipWithNext()) {
        if (right - left > widestGap) {
            widestGap = right - left
            start = right
        }
    }
    return start to 1 - widestGap
}

internal fun mercatorY(latitude: Double): Double {
    val radians = latitude.coerceIn(-MAX_LATITUDE, MAX_LATITUDE) * PI / 180
    return 0.5 - ln(tan(PI / 4 + radians / 2)) / (2 * PI)
}

private fun latitudeAt(y: Double) = (2 * atan(exp((0.5 - y) * 2 * PI)) - PI / 2) * 180 / PI
