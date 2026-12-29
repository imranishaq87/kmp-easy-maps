package io.github.imranishaq87.easymaps

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** How much of the map lies under the bars of the system, from each side. */
internal data class MapInsets(val left: Dp = 0.dp, val top: Dp = 0.dp, val right: Dp = 0.dp, val bottom: Dp = 0.dp)

/** The part of [bars] that covers a map at [map], in pixels. Nothing if the map ends before them. */
internal fun coveredBy(bars: IntRect, map: IntRect, window: IntSize) = IntRect(
    left = (bars.left - map.left).coerceIn(0, map.width),
    top = (bars.top - map.top).coerceIn(0, map.height),
    right = (map.right - (window.width - bars.right)).coerceIn(0, map.width),
    bottom = (map.bottom - (window.height - bars.bottom)).coerceIn(0, map.height),
)

/**
 * Neither native map finds this out by itself inside Compose.
 *
 * @param place Where the map is in the window, in pixels. A change alone, as in a list that scrolls,
 * composes nothing again.
 */
@Composable
internal fun rememberMapInsets(place: State<IntRect>): State<MapInsets> {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val window = LocalWindowInfo.current
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    return remember(density, direction, window, bars) {
        derivedStateOf {
            val sides = IntRect(
                left = bars.getLeft(density, direction),
                top = bars.getTop(density),
                right = bars.getRight(density, direction),
                bottom = bars.getBottom(density),
            )
            val covered = coveredBy(sides, place.value, window.containerSize)
            with(density) {
                MapInsets(covered.left.toDp(), covered.top.toDp(), covered.right.toDp(), covered.bottom.toDp())
            }
        }
    }
}
