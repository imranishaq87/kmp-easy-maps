package io.github.imranishaq87.easymaps

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.tan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CameraFitTest {
    private val phone = DpSize(400.dp, 600.dp)
    private val lahore = LatLng(31.5204, 74.3587)
    private val karachi = LatLng(24.8607, 67.0011)
    private val islamabad = LatLng(33.6844, 73.0479)

    private fun fit(vararg positions: LatLng, size: DpSize = phone, padding: Dp = 50.dp) =
        assertNotNull(cameraToFit(positions.toList(), size, padding))

    /** How far a place is from the middle of the screen, calculated in another way than the library does. */
    private fun EasyCamera.offsetOf(place: LatLng): Pair<Double, Double> {
        val world = 256 * 2.0.pow(zoom)
        val degrees = (place.longitude - target.longitude + 540) % 360 - 180
        fun y(latitude: Double) = asinh(tan(latitude * PI / 180)) / (2 * PI)
        return degrees / 360 * world to (y(place.latitude) - y(target.latitude)) * world
    }

    @Test
    fun allPlacesAreInsideThePaddingAndOneTouchesIt() {
        val places = listOf(lahore, karachi, islamabad)
        val camera = fit(*places.toTypedArray())
        val offsets = places.map { camera.offsetOf(it) }
        val x = offsets.maxOf { abs(it.first) }
        val y = offsets.maxOf { abs(it.second) }
        assertTrue(x <= 150.001 && y <= 250.001, "$x, $y")
        assertEquals(1.0, max(x / 150, y / 250), 1e-6)
    }

    @Test
    fun onePlaceIsCenteredAtAReadableZoom() {
        val camera = fit(lahore)
        assertEquals(lahore.latitude, camera.target.latitude, 1e-9)
        assertEquals(lahore.longitude, camera.target.longitude, 1e-9)
        assertEquals(MAX_FIT_ZOOM, camera.zoom)
        assertEquals(camera, fit(lahore, lahore))
    }

    @Test
    fun noPlacesGiveNoCamera() = assertNull(cameraToFit(emptyList(), phone, 0.dp))

    @Test
    fun theShortWayAcrossTheDateLineIsTaken() {
        val fiji = LatLng(-17.7, 178.0)
        val samoa = LatLng(-13.8, -172.0)
        val camera = fit(fiji, samoa)
        assertEquals(-177.0, camera.target.longitude, 1e-9)
        assertTrue(camera.zoom > 4, "${camera.zoom}")
        assertEquals(camera, fit(samoa, fiji))
    }

    @Test
    fun moreThanTheWorldFitsStaysValid() {
        val small = DpSize(100.dp, 100.dp)
        val camera = fit(LatLng(90.0, -180.0), LatLng(-90.0, 0.0), LatLng(0.0, 180.0), size = small)
        assertEquals(0.0, camera.zoom)
        assertEquals(0.0, camera.target.latitude, 1e-9)
    }

    @Test
    fun aPaddingLargerThanTheMapStillWorks() {
        val camera = fit(lahore, islamabad, padding = 1000.dp)
        for (place in listOf(lahore, islamabad)) {
            val (x, y) = camera.offsetOf(place)
            assertTrue(abs(x) < 200 && abs(y) < 300, "$x, $y")
        }
    }
}
