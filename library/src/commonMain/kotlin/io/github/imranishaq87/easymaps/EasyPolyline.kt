package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A line on the map, such as a route. It runs straight on the map from each point to the next.
 *
 * A line has no element of its own for screen readers, and taps on it count as taps on the map. Its
 * [contentDescription] is added to the label of the map.
 *
 * @property id Identifies the line when the list changes. It must be unique among the lines of one map.
 * @property points The places the line goes through, in order. With fewer than two nothing is drawn.
 * @property color Any colour, also a see-through one. By default blue.
 * @property width The thickness of the line. It does not change with the zoom.
 * @property contentDescription What screen readers say about this line, such as "Route to the store,
 * 2 km". Set it for every line that means something.
 */
@Immutable
public data class EasyPolyline(
    val id: String,
    val points: List<LatLng>,
    val color: Color = Color(0xFF1A73E8),
    val width: Dp = 4.dp,
    val contentDescription: String? = null,
) {
    init {
        require(width > 0.dp) { "The width of a line must be above 0, but is $width" }
    }
}
