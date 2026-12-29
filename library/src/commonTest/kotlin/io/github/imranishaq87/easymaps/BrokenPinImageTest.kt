package io.github.imranishaq87.easymaps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What reaches the engine. That the platforms recognise a broken image is tested on devices. */
class BrokenPinImageTest {
    private val engine = FakeEngine()
    private val sync = MarkerSync(engine)
    private val good = PinImage(byteArrayOf(1, 2), anchorY = 0.5f)
    private val broken = PinImage(brokenBytes, anchorY = 0.5f)
    private val pin = EasyMarker("a", LatLng(1.0, 1.0), title = "Store", color = PinColor.Green)
    private val other = EasyMarker("b", LatLng(2.0, 2.0))

    private fun callsFor(vararg markers: EasyMarker, clustering: EasyClustering? = null, zoom: Int = 0): List<String> {
        engine.calls.clear()
        sync.update(markers.toList(), false, clustering, zoom)
        return engine.calls.toList()
    }

    @Test
    fun aBrokenImageGivesTheMarkerAsItIsWithoutAnImage() {
        assertEquals(listOf("add a", "add b"), callsFor(pin.copy(icon = broken), other))
        assertEquals(pin.toSpec(false), engine.markers["a"])
        assertEquals(PinColor.Green, engine.markers["a"]?.color)
        assertEquals(emptyList(), callsFor(pin, other))
    }

    /** As from a server that answers with nothing. */
    @Test
    fun anImageWithoutAnyBytesIsLikeABrokenOne() {
        val empty = PinImage(ByteArray(0), anchorY = 0.5f)
        assertEquals(listOf("add a"), callsFor(pin.copy(icon = empty)))
        assertEquals(pin.toSpec(false), engine.markers["a"])
        assertEquals(listOf("update a"), callsFor(pin.copy(icon = good)))
        assertEquals(listOf("update a"), callsFor(pin.copy(icon = empty)))
        assertEquals(pin.toSpec(false), engine.markers["a"])
    }

    @Test
    fun aGoodImageAfterABrokenOneIsShown() {
        callsFor(pin.copy(icon = broken))
        assertEquals(listOf("update a"), callsFor(pin.copy(icon = good)))
        assertEquals(good, engine.markers["a"]?.icon)
        assertNull(engine.markers["a"]?.color)
    }

    @Test
    fun aBrokenImageAfterAGoodOneBringsBackThePin() {
        callsFor(pin.copy(icon = good))
        assertEquals(listOf("update a"), callsFor(pin.copy(icon = broken)))
        assertEquals(pin.toSpec(false), engine.markers["a"])
    }

    @Test
    fun aMarkerWithABrokenImageCanStillChange() {
        callsFor(pin.copy(icon = broken))
        assertEquals(listOf("update a"), callsFor(pin.copy(icon = broken, position = other.position)))
        assertEquals(other.position, engine.markers["a"]?.position)
        assertEquals(listOf("remove a"), callsFor())
    }

    /** So that the log has one line for it, not one for every change of the map. */
    @Test
    fun anImageIsCheckedOnceWhileItIsInTheList() {
        val grouped = arrayOf(pin.copy(icon = broken), pin.copy(id = "c", icon = PinImage(brokenBytes, anchorY = 0.5f)))
        callsFor(*grouped)
        callsFor(*grouped, clustering = EasyClustering(), zoom = 10)
        callsFor(*grouped, clustering = EasyClustering(), zoom = 17)
        assertEquals(1, engine.imageChecks)
        callsFor(other)
        callsFor(pin.copy(icon = broken))
        assertEquals(2, engine.imageChecks)
    }

    @Test
    fun aGoodImageIsPassedOnUnchanged() {
        assertEquals(listOf("add a"), callsFor(pin.copy(icon = good)))
        assertEquals(pin.copy(icon = good).toSpec(false), engine.markers["a"])
        assertEquals(emptyList(), callsFor(pin.copy(icon = good)))
    }
}
