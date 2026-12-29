package io.github.imranishaq87.easymaps

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals

class MapInsetsTest {
    private val window = IntSize(1080, 2280)
    private val bars = IntRect(left = 0, top = 117, right = 0, bottom = 144)

    @Test
    fun aFullScreenMapIsCoveredByAllBars() =
        assertEquals(bars, coveredBy(bars, IntRect(0, 0, 1080, 2280), window))

    @Test
    fun aMapBetweenTheBarsIsNotCovered() {
        assertEquals(IntRect.Zero, coveredBy(bars, IntRect(0, 117, 1080, 2136), window))
        assertEquals(IntRect.Zero, coveredBy(bars, IntRect(0, 500, 1080, 900), window))
    }

    @Test
    fun onlyTheCoveredPartCounts() =
        assertEquals(IntRect(0, 17, 0, 44), coveredBy(bars, IntRect(0, 100, 1080, 2180), window))

    @Test
    fun inLandscapeTheSidesCount() = assertEquals(
        IntRect(100, 0, 144, 0),
        coveredBy(IntRect(100, 0, 144, 0), IntRect(0, 200, 2280, 900), IntSize(2280, 1080)),
    )

    @Test
    fun aMapOutsideTheWindowLosesNoMoreThanItsSize() {
        assertEquals(IntRect(0, 50, 0, 0), coveredBy(bars, IntRect(0, -60, 1080, -10), window))
        assertEquals(IntRect(0, 0, 0, 50), coveredBy(bars, IntRect(0, 2300, 1080, 2350), window))
    }

    @Test
    fun aMapWithoutASizeIsNotCovered() = assertEquals(IntRect.Zero, coveredBy(bars, IntRect.Zero, window))
}
