package io.github.imranishaq87.easymaps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class MarkerSyncTest {
    private val engine = FakeEngine()
    private val sync = MarkerSync(engine)
    private val a = EasyMarker("a", LatLng(1.0, 1.0), title = "A")
    private val b = EasyMarker("b", LatLng(2.0, 2.0), title = "B")

    private fun callsFor(markers: List<EasyMarker>, hasClickListener: Boolean = false): List<String> {
        engine.calls.clear()
        sync.update(markers, hasClickListener)
        return engine.calls.toList()
    }

    @Test
    fun addsUpdatesAndRemovesById() {
        assertEquals(listOf("add a", "add b"), callsFor(listOf(a, b)))
        assertEquals(listOf("update a"), callsFor(listOf(a.copy(position = LatLng(3.0, 3.0)), b)))
        assertEquals(listOf("remove a"), callsFor(listOf(b)))
        assertEquals(listOf("remove b"), callsFor(emptyList()))
    }

    @Test
    fun sameOrReorderedMarkersCauseNoCalls() {
        callsFor(listOf(a, b))
        assertEquals(emptyList(), callsFor(listOf(a.copy(), b.copy())))
        assertEquals(emptyList(), callsFor(listOf(b, a)))
    }

    @Test
    fun aNewDescriptionReachesTheEngine() {
        callsFor(listOf(a))
        assertEquals(listOf("update a"), callsFor(listOf(a.copy(contentDescription = "Closed"))))
        assertEquals("Closed", engine.markers.getValue("a").accessibilityLabel)
    }

    @Test
    fun aNewColorReachesTheEngine() {
        callsFor(listOf(a))
        assertEquals(listOf("update a"), callsFor(listOf(a.copy(color = PinColor.Green))))
        assertEquals(PinColor.Green, engine.markers.getValue("a").color)
        assertEquals(listOf("update a"), callsFor(listOf(a)))
        assertNull(engine.markers.getValue("a").color)
    }

    @Test
    fun aHueOutsideTheColorWheelIsRejected() {
        for (hue in listOf(-1f, 360f, Float.NaN)) assertFailsWith<IllegalArgumentException> { PinColor(hue) }
    }

    @Test
    fun anImageIsComparedByItsBytesAndReplacesTheColor() {
        val pin = a.copy(color = PinColor.Green, icon = PinImage(byteArrayOf(1, 2)))
        callsFor(listOf(pin))
        assertNull(engine.markers.getValue("a").color)
        assertEquals(emptyList(), callsFor(listOf(pin.copy(icon = PinImage(byteArrayOf(1, 2))))))
        assertEquals(listOf("update a"), callsFor(listOf(pin.copy(icon = PinImage(byteArrayOf(3))))))
        assertEquals(listOf("update a"), callsFor(listOf(pin.copy(icon = null))))
        assertEquals(PinColor.Green, engine.markers.getValue("a").color)
    }

    @Test
    fun aDraggedMarkerStaysIfTheListFollowsAndReturnsIfNot() {
        val pin = a.copy(isDraggable = true)
        val dropped = LatLng(5.0, 5.0)
        callsFor(listOf(pin))
        sync.moved("a", dropped)
        assertEquals(emptyList(), callsFor(listOf(pin.copy(position = dropped))))
        assertEquals(listOf("update a"), callsFor(listOf(pin)))
    }

    @Test
    fun closeMarkersBecomeOnePinUntilZoomedIn() {
        val near = listOf(EasyMarker("x", LatLng(31.52, 74.35)), EasyMarker("y", LatLng(31.53, 74.35)))
        val far = EasyMarker("z", LatLng(24.86, 67.0))
        sync.update(near + far, false, EasyClustering(), zoom = 12)
        assertEquals(setOf("easymaps-cluster:x", "z"), engine.markers.keys)
        val cluster = engine.markers.getValue("easymaps-cluster:x")
        assertEquals("2 places", cluster.accessibilityLabel)
        assertEquals(2, cluster.count)
        assertEquals(near.map { it.position }, sync.clusterPositions(cluster.id))
        sync.update(near + far, false, EasyClustering(), zoom = 15)
        assertEquals(setOf("x", "y", "z"), engine.markers.keys)
        assertNull(sync.clusterPositions("easymaps-cluster:x"))
    }

    @Test
    fun nothingIsGroupedWhenCloseUpOrDraggable() {
        val same = List(3) { EasyMarker("$it", LatLng(1.0, 1.0)) }
        assertEquals(1, groupMarkers(same, 10, EasyClustering().radius).size)
        assertEquals(3, groupMarkers(same, 17, EasyClustering().radius).size)
        assertEquals(3, groupMarkers(same.map { it.copy(isDraggable = true) }, 10, EasyClustering().radius).size)
    }

    @Test
    fun movingOneOfManyCausesOneUpdate() {
        val many = List(1000) { EasyMarker("$it", LatLng(0.0, it / 10.0)) }
        callsFor(many)
        assertEquals(listOf("update 500"), callsFor(many.map { if (it.id == "500") it.copy(position = a.position) else it }))
    }

    @Test
    fun duplicateIdsAreRejected() {
        assertFailsWith<IllegalArgumentException> { sync.update(listOf(a, a.copy(title = "Other")), false) }
    }
}
