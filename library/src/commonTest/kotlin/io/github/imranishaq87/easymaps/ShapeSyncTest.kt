package io.github.imranishaq87.easymaps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ShapeSyncTest {
    private val engine = FakeEngine()
    private val sync = ShapeSync(engine)
    private val corners = listOf(LatLng(0.0, 0.0), LatLng(1.0, 0.0), LatLng(1.0, 1.0))
    private val area = EasyPolygon("a", corners, contentDescription = "Delivery area")
    private val circle = EasyCircle("a", LatLng(0.0, 0.0), 100.0)

    private fun callsFor(areas: List<EasyPolygon>, circles: List<EasyCircle>): List<String> {
        engine.calls.clear()
        sync.update(areas, circles)
        return engine.calls.toList()
    }

    @Test
    fun areasAndCirclesAreAddedChangedAndRemovedById() {
        assertEquals(listOf("add area:a", "add circle:a"), callsFor(listOf(area), listOf(circle)))
        assertEquals(emptyList(), callsFor(listOf(area.copy()), listOf(circle.copy())))
        assertEquals(listOf("update circle:a"), callsFor(listOf(area), listOf(circle.copy(radiusMeters = 200.0))))
        assertEquals(listOf("remove area:a"), callsFor(emptyList(), listOf(circle.copy(radiusMeters = 200.0))))
    }

    @Test
    fun anAreaNeedsThreeCorners() {
        assertEquals(emptyList(), callsFor(listOf(area.copy(points = corners.take(2))), emptyList()))
    }

    @Test
    fun duplicateIdsAndEmptyCirclesAreRejected() {
        assertFailsWith<IllegalArgumentException> { sync.update(listOf(area, area), emptyList()) }
        assertFailsWith<IllegalArgumentException> { circle.copy(radiusMeters = 0.0) }
    }

    @Test
    fun descriptionsArePartOfTheMapsLabel() {
        assertEquals("Stores. Delivery area", mapLabel("Stores", emptyList(), listOf(area), listOf(circle)))
    }
}
