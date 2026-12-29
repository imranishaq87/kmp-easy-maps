package io.github.imranishaq87.easymaps

import kotlin.test.Test
import kotlin.test.assertEquals

class ZoomTest {
    @Test
    fun zoomSurvivesTheConversion() {
        for (latitude in listOf(-60.0, 0.0, 31.5, 80.0)) {
            for (height in listOf(120.0, 852.0)) {
                for (zoom in listOf(0.0, 3.5, 14.0, 21.0)) {
                    val distance = zoomToDistance(zoom, latitude, height)
                    assertEquals(zoom, distanceToZoom(distance, latitude, height), 1e-9)
                }
            }
        }
    }
}
