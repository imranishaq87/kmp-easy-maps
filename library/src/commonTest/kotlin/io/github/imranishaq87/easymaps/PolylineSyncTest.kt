package io.github.imranishaq87.easymaps

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PolylineSyncTest {
    private val engine = FakeEngine()
    private val sync = PolylineSync(engine)
    private val points = listOf(LatLng(1.0, 1.0), LatLng(2.0, 2.0))
    private val a = EasyPolyline("a", points)
    private val b = EasyPolyline("b", points)

    private fun callsFor(polylines: List<EasyPolyline>): List<String> {
        engine.calls.clear()
        sync.update(polylines)
        return engine.calls.toList()
    }

    @Test
    fun addsUpdatesAndRemovesById() {
        assertEquals(listOf("add a", "add b"), callsFor(listOf(a, b)))
        assertEquals(emptyList(), callsFor(listOf(b, a.copy())))
        assertEquals(listOf("update a"), callsFor(listOf(a.copy(color = Color.Red), b)))
        assertEquals(listOf("update a"), callsFor(listOf(a.copy(width = 8.dp), b)))
        assertEquals(listOf("remove a"), callsFor(listOf(b)))
        assertEquals(listOf("remove b"), callsFor(emptyList()))
    }

    @Test
    fun aPointAddedToTheSameListIsSeen() {
        val growing = points.toMutableList()
        callsFor(listOf(EasyPolyline("a", growing)))
        growing.add(LatLng(3.0, 3.0))
        assertEquals(listOf("update a"), callsFor(listOf(EasyPolyline("a", growing))))
        assertEquals(3, engine.polylines.getValue("a").points.size)
    }

    @Test
    fun aLineWithFewerThanTwoPointsIsNotDrawn() {
        assertEquals(emptyList(), callsFor(listOf(a.copy(points = emptyList()), b.copy(points = points.take(1)))))
        assertEquals(listOf("add a"), callsFor(listOf(a)))
        assertEquals(listOf("remove a"), callsFor(listOf(a.copy(points = points.take(1)))))
    }

    @Test
    fun aNewDescriptionDoesNotTouchTheLine() {
        callsFor(listOf(a))
        assertEquals(emptyList(), callsFor(listOf(a.copy(contentDescription = "Route"))))
    }

    @Test
    fun duplicateIdsAndWrongWidthsAreRejected() {
        assertFailsWith<IllegalArgumentException> { sync.update(listOf(a, a.copy(points = emptyList()))) }
        for (width in listOf(0.dp, (-1).dp, Dp.Unspecified)) {
            assertFailsWith<IllegalArgumentException> { EasyPolyline("a", points, width = width) }
        }
    }

    @Test
    fun theMapLabelSaysWhatTheLinesSay() {
        val route = a.copy(contentDescription = "Route to the store")
        assertEquals("Places. Route to the store", mapLabel("Places", listOf(route, b)))
        assertEquals("Route to the store", mapLabel(null, listOf(route)))
        assertEquals("Places", mapLabel("Places", listOf(b.copy(contentDescription = " "))))
        assertNull(mapLabel(null, listOf(b)))
    }
}
