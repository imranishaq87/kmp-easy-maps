package io.github.imranishaq87.easymaps

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Runs the real composition, without a screen, so that changes arrive only if Compose sees them. */
class MapContentTest {
    private val engine = FakeEngine()
    private val clock = BroadcastFrameClock()
    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined + clock)
    private val recomposer = Recomposer(scope.coroutineContext)
    private val composition = Composition(NoNodes(), recomposer)

    private val corners = listOf(LatLng(1.0, 1.0), LatLng(2.0, 1.0), LatLng(2.0, 2.0))
    private var insets by mutableStateOf(MapInsets())
    private val a = EasyMarker("a", LatLng(1.0, 1.0))
    private val b = EasyMarker("b", LatLng(2.0, 2.0))

    private class NoNodes : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun onClear() = Unit
    }

    private fun show(
        markers: List<EasyMarker> = emptyList(),
        polylines: List<EasyPolyline> = emptyList(),
        polygons: List<EasyPolygon> = emptyList(),
        circles: List<EasyCircle> = emptyList(),
        clustering: EasyClustering? = null,
        onCompose: () -> Unit = {},
    ) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { recomposer.runRecomposeAndApplyChanges() }
        val state = EasyMapState(EasyCamera(LatLng(0.0, 0.0)))
        val markerSync = MarkerSync(engine)
        composition.setContent {
            onCompose()
            MapContent(
                engine = engine,
                markerSync = markerSync,
                state = state,
                insets = insets,
                markers = markers,
                polylines = polylines,
                clustering = clustering,
                polygons = polygons,
                circles = circles,
                accessibility = MapAccessibility.Interactive("Map"),
                isMyLocationEnabled = false,
                mapType = EasyMapType.Normal,
                colorScheme = EasyColorScheme.System,
                isScrollEnabled = true,
                isZoomEnabled = true,
                hasMarkerClickListener = false,
            )
        }
    }

    /** What the engine is told in the next frame after [change]. */
    private fun callsAfter(change: () -> Unit): List<String> {
        engine.calls.clear()
        change()
        Snapshot.sendApplyNotifications()
        clock.sendFrame(0L)
        return engine.calls.toList()
    }

    @AfterTest
    fun stop() {
        composition.dispose()
        recomposer.cancel()
        scope.cancel()
    }

    @Test
    fun changesInAListOfMarkersAreSeen() {
        val markers = mutableStateListOf(a)
        show(markers = markers)
        assertEquals(listOf("add a"), engine.calls)
        assertEquals(listOf("add b"), callsAfter { markers += b })
        assertEquals(listOf("update a"), callsAfter { markers[0] = a.copy(contentDescription = "Open") })
        assertEquals("Open", engine.markers["a"]?.accessibilityLabel)
        assertEquals(listOf("remove a"), callsAfter { markers.removeAt(0) })
        assertEquals(listOf("remove b"), callsAfter { markers.clear() })
    }

    @Test
    fun changesInAListOfLinesAreSeen() {
        val line = EasyPolyline("a", corners, contentDescription = "Route")
        val lines = mutableStateListOf(line)
        show(polylines = lines)
        assertEquals("Map. Route", engine.label)
        assertEquals(listOf("add b"), callsAfter { lines += line.copy(id = "b", contentDescription = "Detour") })
        assertEquals("Map. Route. Detour", engine.label)
        assertEquals(listOf("update a"), callsAfter { lines[0] = line.copy(points = corners.take(2)) })
        assertEquals(listOf("remove a"), callsAfter { lines.removeAt(0) })
        assertEquals("Map. Detour", engine.label)
        assertEquals(listOf("remove b"), callsAfter { lines.clear() })
        assertEquals("Map", engine.label)
    }

    @Test
    fun changesInAListOfAreasAreSeen() {
        val area = EasyPolygon("a", corners, contentDescription = "Park")
        val areas = mutableStateListOf(area)
        show(polygons = areas)
        assertEquals("Map. Park", engine.label)
        assertEquals(listOf("add area:b"), callsAfter { areas += area.copy(id = "b", contentDescription = "Lake") })
        assertEquals("Map. Park. Lake", engine.label)
        assertEquals(listOf("update area:a"), callsAfter { areas[0] = area.copy(points = corners.reversed()) })
        assertEquals(listOf("remove area:a"), callsAfter { areas.removeAt(0) })
        assertEquals(listOf("remove area:b"), callsAfter { areas.clear() })
        assertEquals("Map", engine.label)
    }

    @Test
    fun changesInAListOfCirclesAreSeen() {
        val circle = EasyCircle("a", corners[0], radiusMeters = 100.0, contentDescription = "Near")
        val circles = mutableStateListOf(circle)
        show(circles = circles)
        assertEquals("Map. Near", engine.label)
        assertEquals(listOf("add circle:b"), callsAfter { circles += circle.copy(id = "b", contentDescription = "Far") })
        assertEquals("Map. Near. Far", engine.label)
        assertEquals(listOf("update circle:a"), callsAfter { circles[0] = circle.copy(radiusMeters = 200.0) })
        assertEquals(listOf("remove circle:a"), callsAfter { circles.removeAt(0) })
        assertEquals(listOf("remove circle:b"), callsAfter { circles.clear() })
        assertEquals("Map", engine.label)
    }

    @Test
    fun changesInThePointsOfALineAreSeen() {
        val points = mutableStateListOf(corners[0], corners[1])
        show(polylines = listOf(EasyPolyline("a", points)))
        assertEquals(listOf("update a"), callsAfter { points += corners[2] })
        assertEquals(corners, engine.polylines["a"]?.points)
        assertEquals(listOf("remove a"), callsAfter { points.clear() })
    }

    @Test
    fun changesInThePointsOfAnAreaAreSeen() {
        val points = mutableStateListOf(corners[0], corners[1])
        show(polygons = listOf(EasyPolygon("a", points)))
        assertEquals(emptyList(), engine.calls)
        assertEquals(listOf("add area:a"), callsAfter { points += corners[2] })
        assertEquals(ShapeSpec.Area(corners), engine.shapes["area:a"]?.geometry)
        assertEquals(listOf("update area:a"), callsAfter { points[0] = LatLng(0.0, 0.0) })
        assertEquals(listOf("remove area:a"), callsAfter { points.removeAt(0) })
    }

    /** A description alone changes nothing that is drawn, only what screen readers say. */
    @Test
    fun aNewDescriptionAloneIsSeen() {
        val lines = mutableStateListOf(EasyPolyline("a", corners, contentDescription = "Route"))
        val areas = mutableStateListOf(EasyPolygon("a", corners, contentDescription = "Park"))
        val circles = mutableStateListOf(EasyCircle("a", corners[0], 100.0, contentDescription = "Near"))
        show(polylines = lines, polygons = areas, circles = circles)
        assertEquals("Map. Route. Park. Near", engine.label)
        assertEquals(emptyList(), callsAfter { lines[0] = lines[0].copy(contentDescription = "Way") })
        assertEquals("Map. Way. Park. Near", engine.label)
        assertEquals(emptyList(), callsAfter { areas[0] = areas[0].copy(contentDescription = "Lake") })
        assertEquals("Map. Way. Lake. Near", engine.label)
        assertEquals(emptyList(), callsAfter { circles[0] = circles[0].copy(contentDescription = "Far") })
        assertEquals("Map. Way. Lake. Far", engine.label)
    }

    @Test
    fun aMarkerAddedToAGroupIsSeen() {
        val markers = mutableStateListOf(a, a.copy(id = "b"))
        show(markers = markers, clustering = EasyClustering())
        assertEquals(listOf("add easymaps-cluster:a"), engine.calls)
        assertEquals(listOf("update easymaps-cluster:a"), callsAfter { markers += a.copy(id = "c") })
        assertEquals(3, engine.markers["easymaps-cluster:a"]?.count)
    }

    /** Compose cannot see this change, but it must not be lost when something else recomposes the map. */
    @Test
    fun anOrdinaryListIsReadAgainWithTheNextRecomposition() {
        val markers = mutableListOf(a)
        var other by mutableStateOf(0)
        show(markers = markers, onCompose = { other })
        assertEquals(emptyList(), callsAfter { markers += b })
        assertEquals(listOf("add b"), callsAfter { other++ })
        assertEquals(emptyList(), callsAfter { other++ })
    }

    @Test
    fun theInsetsAreSetBeforeTheCameraAndWhenTheyChange() {
        insets = MapInsets(top = 24.dp)
        show()
        assertEquals("insets", engine.calls.first())
        assertEquals(MapInsets(top = 24.dp), engine.insetsAtFirstMove)

        assertEquals(listOf("insets"), callsAfter { insets = MapInsets(top = 24.dp, bottom = 48.dp) })
        assertEquals(MapInsets(top = 24.dp, bottom = 48.dp), engine.shownInsets)
    }
}
