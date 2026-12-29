package io.github.imranishaq87.easymaps

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Taps on groups, with the groups and the camera as on a real map. */
class OpenGroupTest {
    private val lowMaps = listOf(DpSize(360.dp, 200.dp), DpSize(360.dp, 100.dp), DpSize(360.dp, 300.dp), DpSize(320.dp, 568.dp))
    private val normalMaps = listOf(DpSize(360.dp, 640.dp), DpSize(400.dp, 600.dp))
    private val startZooms = listOf(12.0, 12.5, 12.9)

    /** Groups at zoom 12, as offsets in dp from their first marker. */
    private val groups = mapOf(
        "two, north to south" to listOf(0 to 0, 0 to 50),
        "two, west to east" to listOf(0 to 0, 50 to 0),
        "three, north to south" to listOf(0 to 0, 0 to -52, 0 to 52),
        "three, west to east" to listOf(0 to 0, -52 to 0, 52 to 0),
        "five" to listOf(0 to 0, 0 to -52, 0 to 52, -52 to 0, 52 to 0),
        "two, almost at the same place" to listOf(0 to 0, 0 to 1),
        "three at the same place" to listOf(0 to 0, 0 to 0, 0 to 0),
    )

    /** Near the equator, where a degree is as long to the north as to the east. */
    private fun place(x: Double, y: Double): LatLng {
        val degreesPerDp = 360 / (TILE_SIZE * 2.0.pow(12))
        return LatLng(y * degreesPerDp, x * degreesPerDp)
    }

    private fun places(offsets: List<Pair<Int, Int>>) = offsets.map { (x, y) -> place(x.toDouble(), y.toDouble()) }

    private class Map(size: DpSize, zoom: Double, positions: List<LatLng>, private val radius: Dp = 56.dp) {
        val engine = FakeEngine(size)
        val state = EasyMapState(EasyCamera(positions[0], zoom))
        private val markers = positions.mapIndexed { index, position -> EasyMarker("$index", position) }
        private val sync = MarkerSync(engine)

        val groups get() = engine.markers.values.filter { it.count != null }

        init {
            state.attach(engine)
            update()
        }

        private fun update() =
            sync.update(markers, false, EasyClustering(radius), clusterZoom(state.camera.zoom))

        fun tap(group: MarkerSpec) {
            state.openGroup(assertNotNull(sync.clusterPositions(group.id)), radius)
            state.onCameraMoved(assertNotNull(engine.camera))
            update()
        }
    }

    private fun assertEachOpensWithOneTap(sizes: List<DpSize>, zooms: List<Double>, radius: Dp = 56.dp) {
        val closed = mutableListOf<String>()
        for (size in sizes) for (zoom in zooms) for ((name, offsets) in groups) {
            val map = Map(size, zoom, places(offsets), radius)
            val group = map.groups.single()
            assertEquals(offsets.size, group.count)
            map.tap(group)
            if (map.groups.any { it.count == offsets.size }) closed += "$size from $zoom: $name"
        }
        assertEquals("", closed.joinToString("\n"), "Still closed after a tap")
    }

    @Test
    fun aGroupOpensWithOneTapOnALowMap() = assertEachOpensWithOneTap(lowMaps, startZooms)

    @Test
    fun aGroupOpensWithOneTapOnANormalMap() = assertEachOpensWithOneTap(normalMaps, startZooms)

    @Test
    fun aGroupWithALargeRadiusOpensWithOneTap() = assertEachOpensWithOneTap(lowMaps + normalMaps, startZooms, radius = 120.dp)

    @Test
    fun aTapStopsAtTheFirstLevelWhereTheGroupSplits() {
        val map = Map(DpSize(360.dp, 200.dp), 12.9, places(groups.getValue("two, north to south")))
        map.tap(map.groups.single())
        assertEquals(13.0, map.state.camera.zoom)
        assertTrue(map.engine.isAnimated)
    }

    @Test
    fun aTapGoesNoCloserThanZoom17() {
        for (size in lowMaps + normalMaps) {
            val same = Map(size, 12.5, places(groups.getValue("three at the same place")))
            same.tap(same.groups.single())
            assertEquals(17.0, same.state.camera.zoom)
            assertEquals(3, same.engine.markers.size)
        }
        val near = List(2) { place(0.0, it * 50 / 16.0) } // 50 dp apart at zoom 16
        val map = Map(DpSize(360.dp, 200.dp), 16.5, near)
        map.tap(map.groups.single())
        assertEquals(17.0, map.state.camera.zoom)
        assertEquals(emptyList(), map.groups)
    }

    @Test
    fun theGroupIsInTheMiddle() {
        for (size in lowMaps + normalMaps) for (offsets in groups.values) {
            val positions = places(offsets)
            val map = Map(size, 12.0, positions)
            map.tap(map.groups.single())
            assertEquals(assertNotNull(cameraToFit(positions, size, 64.dp)).target, map.state.camera.target)
        }
    }

    /** There, fitting the markers was always enough, so a tap leads to the same camera as before. */
    @Test
    fun onANormalMapATapFitsTheMarkersAsBefore() {
        val random = Random(1)
        val scattered = List(300) {
            val others = List(random.nextInt(1, 7)) { random.nextInt(-39, 40) to random.nextInt(-39, 40) }
            listOf(0 to 0) + others
        }
        for (size in normalMaps) for (zoom in startZooms) for (offsets in groups.values + scattered) {
            val positions = places(offsets)
            val map = Map(size, zoom, positions)
            map.tap(map.groups.single())
            assertEquals(cameraToFit(positions, size, 64.dp), map.state.camera)
        }
    }

    /** Where other markers are near, they may take over some of the group. Then the next tap goes on. */
    @Test
    fun amongManyMarkersEveryTapComesCloserUntilNoGroupIsLeft() {
        val random = Random(2)
        val positions = List(60) { place(random.nextDouble(-150.0, 150.0), random.nextDouble(-150.0, 150.0)) }
        for (size in lowMaps + normalMaps) {
            val map = Map(size, 11.5, positions)
            while (map.groups.isNotEmpty()) {
                val level = clusterZoom(map.state.camera.zoom)
                map.tap(map.groups.first())
                assertTrue(clusterZoom(map.state.camera.zoom) > level, "$size stays at $level")
            }
        }
    }
}
