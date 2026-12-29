package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val Outline = Color(0xFF1A73E8)
private val Fill = Color(0x331A73E8)

/**
 * A filled area on the map, such as where a shop delivers. It is drawn below lines and pins.
 *
 * Like a line, it has no element of its own for screen readers, and taps on it count as taps on the
 * map. Its [contentDescription] is added to the label of the map.
 *
 * @property id Identifies the area when the list changes. It must be unique among the areas of one map.
 * @property points The corners, in order. The last is joined to the first. With fewer than three
 * nothing is drawn.
 * @property fillColor The inside, by default a see-through blue.
 * @property strokeColor The outline.
 * @property strokeWidth The thickness of the outline. 0 draws none.
 * @property contentDescription What screen readers say about this area. Set it if it means something.
 */
@Immutable
public data class EasyPolygon(
    val id: String,
    val points: List<LatLng>,
    val fillColor: Color = Fill,
    val strokeColor: Color = Outline,
    val strokeWidth: Dp = 2.dp,
    val contentDescription: String? = null,
) {
    init {
        require(strokeWidth >= 0.dp) { "The width of an outline must not be negative, but is $strokeWidth" }
    }
}

/**
 * A filled circle on the map, such as a delivery radius. For screen readers and taps it is like an
 * [EasyPolygon].
 *
 * @property id It must be unique among the circles of one map.
 * @property radiusMeters The radius on the ground, so that the circle grows when zoomed in.
 */
@Immutable
public data class EasyCircle(
    val id: String,
    val center: LatLng,
    val radiusMeters: Double,
    val fillColor: Color = Fill,
    val strokeColor: Color = Outline,
    val strokeWidth: Dp = 2.dp,
    val contentDescription: String? = null,
) {
    init {
        require(radiusMeters > 0) { "The radius of a circle must be above 0, but is $radiusMeters" }
        require(strokeWidth >= 0.dp) { "The width of an outline must not be negative, but is $strokeWidth" }
    }
}
