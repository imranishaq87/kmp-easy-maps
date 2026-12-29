package io.github.imranishaq87.easymaps

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EasyMapStateTest {
    private val start = EasyCamera(LatLng(31.5204, 74.3587), 14.0)
    private val other = EasyCamera(LatLng(24.8607, 67.0011), 11.0)
    private val state = EasyMapState(start)
    private val engine = FakeEngine()

    @Test
    fun theLastMoveBeforeTheMapIsReadyWins() {
        state.moveTo(EasyCamera(LatLng(0.0, 0.0)))
        state.moveTo(other)
        state.attach(engine)
        assertEquals(other, engine.camera)
    }

    @Test
    fun aNewMapDoesNotReplaceTheCameraWithItsOwn() {
        state.onCameraMoved(EasyCamera(LatLng(0.0, 0.0), 2.0)) // where Google's map starts
        state.attach(engine)
        assertEquals(start, engine.camera)
        state.onCameraMoved(other)
        assertEquals(other, state.camera)
    }

    @Test
    fun zoomButtonsStayWithinTheLimits() {
        state.attach(engine)
        state.zoomIn()
        assertEquals(15.0, engine.camera?.zoom)
        repeat(30) { state.zoomIn() }
        assertEquals(MAX_ZOOM, state.camera.zoom)
        repeat(30) { state.zoomOut() }
        assertEquals(0.0, state.camera.zoom)
    }

    @Test
    fun animationsAreFollowedInsteadOfAnticipated() {
        state.attach(engine)
        state.animateTo(other)
        assertEquals(other, engine.camera)
        assertTrue(engine.isAnimated)
        assertEquals(start, state.camera)
        state.onCameraMoved(other)
        assertEquals(other, state.camera)
        state.moveTo(start)
        assertFalse(engine.isAnimated)
    }

    @Test
    fun aMapStartsWhereItWasToldToAnimate() {
        state.animateTo(other)
        state.attach(engine)
        assertEquals(other, engine.camera)
        assertFalse(engine.isAnimated)
    }

    @Test
    fun placesFitAsSoonAsTheSizeIsKnown() {
        val places = listOf(start.target, other.target)
        state.fitTo(places)
        state.attach(engine)
        val expected = cameraToFit(places, engine.size, 64.dp)
        assertEquals(expected, engine.camera)
        assertEquals(expected, state.camera)
        assertFalse(engine.isAnimated)

        state.moveTo(start)
        state.fitTo(places)
        assertEquals(expected, engine.camera)
        assertTrue(engine.isAnimated)
        state.fitTo(places, isAnimated = false)
        assertFalse(engine.isAnimated)
    }

    @Test
    fun theLastCallBeforeTheMapIsReadyWinsOverFitting() {
        state.fitTo(listOf(start.target))
        state.moveTo(other)
        state.attach(engine)
        assertEquals(other, engine.camera)
    }

    @Test
    fun fittingNothingChangesNothing() {
        state.fitTo(emptyList())
        state.attach(engine)
        state.fitTo(emptyList())
        assertEquals(start, engine.camera)
    }

    @Test
    fun aDetachedEngineIsLeftAlone() {
        state.attach(engine)
        val next = FakeEngine()
        state.attach(next)
        state.detach(engine) // late, as the new map is already there
        state.moveTo(other)
        assertEquals(start, engine.camera)
        assertEquals(other, next.camera)
    }

    @Test
    fun theCameraGoesToTheUserOnceEachTimeTheLocationIsSwitchedOn() {
        state.attach(engine)
        state.onMyLocationFound(other.target)
        assertEquals(EasyCamera(other.target, MY_LOCATION_ZOOM), engine.camera)
        assertTrue(engine.isAnimated)

        state.moveTo(start)
        state.onMyLocationSwitched(true)
        state.onMyLocationFound(other.target)
        assertEquals(start, engine.camera)

        state.onMyLocationSwitched(false)
        state.onMyLocationFound(other.target)
        assertEquals(other.target, engine.camera?.target)
    }

    @Test
    fun goingToTheUserNeverZoomsOut() {
        state.attach(engine)
        state.moveTo(EasyCamera(start.target, zoom = 18.0))
        state.onMyLocationFound(other.target)
        assertEquals(EasyCamera(other.target, zoom = 18.0), engine.camera)
    }

    @Test
    fun aRestoredMapDoesNotGoBackToTheUser() {
        state.attach(engine)
        state.onMyLocationFound(other.target)
        val saved = with(EasyMapState.Saver) { SaverScope { true }.save(state) }!!
        val restored = EasyMapState.Saver.restore(saved)!!
        val next = FakeEngine()
        restored.attach(next)
        restored.moveTo(start)
        restored.onMyLocationFound(other.target)
        assertEquals(start, next.camera)
    }

    @Test
    fun impossibleValuesAreRejected() {
        assertFailsWith<IllegalArgumentException> { LatLng(91.0, 0.0) }
        assertFailsWith<IllegalArgumentException> { LatLng(0.0, Double.NaN) }
        assertFailsWith<IllegalArgumentException> { EasyCamera(start.target, -1.0) }
        assertFailsWith<IllegalArgumentException> { state.fitTo(listOf(start.target), padding = (-1).dp) }
    }
}
