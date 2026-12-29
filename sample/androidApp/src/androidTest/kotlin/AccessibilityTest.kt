package io.github.imranishaq87.easymaps.sample

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Looks at the same tree of nodes as TalkBack does, and presses nodes as TalkBack does. */
@RunWith(AndroidJUnit4::class)
class AccessibilityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation = instrumentation.uiAutomation

    @Before
    fun start() {
        exploreByTouch(true)
        val context = instrumentation.targetContext
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        openFromMenu("Test screen")
        waitFor("the map") { find("Ready screen=MAP") }
    }

    @Test
    fun mapAndMarkersCanBeFound() {
        waitFor("the map's label") { find("Places in Lahore") }
        waitFor("title and snippet") { find("Home, Lahore") }
        waitFor("the description") { find("Store, open") }
        dump()
    }

    @Test
    fun aNewDescriptionIsRead() {
        waitFor("the description") { find("Store, open") }
        press("[TOGGLE STORE]")
        waitFor("the new description") { find("Store, closed") }
        assertNull("The old description is still there", find("Store, open"))
    }

    /** The tree says nothing about colours, so this looks at the screen. */
    @Test
    fun markersHaveTheirColors() {
        waitForColor("Home, Lahore", hue = 0f) // Google's own pin
        waitForColor("Store, open", hue = 120f)
        press("[RECOLOUR HOME]") // changes the marker in place
        waitForColor("Home, Lahore", hue = 270f)
        press("[RECOLOUR HOME]")
        waitForColor("Home, Lahore", hue = 0f)
        press("[TOGGLE STORE]") // with a new description, so the marker is created again
        waitForColor("Store, closed", hue = 30f)
    }

    @Test
    fun theRouteIsReadAsPartOfTheMapsLabel() {
        waitFor("the route") { find("Places in Lahore. Route to the store") }
        press("[NEXT ROUTE]")
        waitFor("the new route") { find("Places in Lahore. New route to the store") }
        press("[NEXT ROUTE]")
        waitFor("the screen without a route") { find("Places in Lahore")?.takeIf { find("route to the store") == null && find("Route to the store") == null } }
    }

    /**
     * In one test, because taking the permission away again would stop the app together with the tests.
     * No other test turns the location on.
     */
    @Test
    fun theLocationButtonNeedsThePermission() {
        val context = instrumentation.targetContext
        val app = context.packageName
        // Still granted if the app stayed installed after an earlier run.
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            press("[MY LOCATION]")
            Thread.sleep(2000)
            assertNull("Shown without the permission", find("My Location"))
            press("[MY LOCATION]") // off
        }
        automation.grantRuntimePermission(app, Manifest.permission.ACCESS_FINE_LOCATION)
        press("[MY LOCATION]")
        waitFor("the button") { find("My Location") }
        dump()
        // The camera goes to the user, once. This needs a device that knows where it is.
        waitFor("the camera to zoom in") { find("zoom=15.0") }
        press("[ZOOM OUT]")
        waitFor("the zoom") { find("zoom=14.0") }
        Thread.sleep(3000)
        assertNotNull("The camera went back to the user", find("zoom=14.0"))
        press("[MY LOCATION]")
        waitFor("the button to be gone") { find("Places in Lahore")?.takeIf { find("My Location") == null } }
        theButtonsStayClearOfTheSystemBars()
    }

    /** Part of the test above, as it needs the permission too. */
    private fun theButtonsStayClearOfTheSystemBars() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        automation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        openFromMenu("Edge cases")
        press("[FULL SCREEN]")
        val metrics = instrumentation.targetContext.getSystemService(WindowManager::class.java).maximumWindowMetrics
        val bars = metrics.windowInsets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        fun boundsOf(name: String) = Rect().also(waitFor(name) { find(name) }::getBoundsInScreen)
        val location = boundsOf("My Location")
        val zoomOut = boundsOf("Zoom out")
        dump()
        assertTrue("$location is under the bar of ${bars.top}", location.top >= bars.top)
        assertTrue("$zoomOut is under the bar of ${bars.bottom}", zoomOut.bottom <= metrics.bounds.bottom - bars.bottom)
        assertTrue("$zoomOut cannot be pressed", zoomOut.height() > 40)
    }

    /**
     * Looks at the screen, as the tree says nothing about the line itself. Google's own icons are
     * nearly the same blue, so this looks at how much of it the line adds.
     */
    @Test
    fun theRouteIsDrawn() {
        val blue = 0xFF1A73E8.toInt()
        press("[NEXT ROUTE]") // magenta, changed in place
        waitForPixels("a magenta line") { pixels(Color.MAGENTA) > 2000 }
        press("[NEXT ROUTE]") // removes it
        waitForPixels("no line") { pixels(Color.MAGENTA) < 50 }
        Thread.sleep(3000) // for the icons of the map to be there
        val without = pixels(blue)
        press("[NEXT ROUTE]") // adds it again
        waitForPixels("a blue line") { pixels(blue) > without + 2000 }
        press("[NEXT ROUTE]")
        waitForPixels("the blue line turned magenta") { pixels(Color.MAGENTA) > 2000 && pixels(blue) < without + 1000 }
    }

    @Test
    fun aMarkerCanHaveAnImage() {
        press("[PIN IMAGE]") // changes the marker in place
        waitForColor("Home, Lahore", hue = 180f)
        activate("Home, Lahore")
        waitFor("the click") { find("last=home") }
        press("[PIN IMAGE]")
        waitForColor("Home, Lahore", hue = 0f)
    }

    /** Its colour is that of a marker without an image. */
    @Test
    fun aBrokenImageIsShownAsANormalPin() {
        automation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        openFromMenu("Edge cases")
        waitForColor("Shop", hue = 120f)
        press("[GOOD IMAGE]")
        waitForColor("Shop", hue = 180f)
        press("[BROKEN IMAGE]")
        waitForColor("Shop", hue = 120f)
        press("[GOOD IMAGE]")
        waitForColor("Shop", hue = 180f)
        press("[EMPTY IMAGE]")
        waitForColor("Shop", hue = 120f)
    }

    /** Looks at the screen: how much of the map is nearly white, and how much is dark. */
    @Test
    fun theMapCanBeDarkAndASatelliteImage() {
        waitForPixels("a light map") { lightShare() > 0.6f }
        press("[DARK]")
        waitForPixels("a dark map") { darkShare() > 0.6f }
        press("[DARK]")
        waitForPixels("a light map again") { lightShare() > 0.6f }
        press("[SATELLITE]")
        waitForPixels("photos") { lightShare() < 0.3f }
        press("[SATELLITE]")
        waitForPixels("streets again") { lightShare() > 0.6f }
    }

    private fun lightShare() = mapShare { hsv -> hsv[2] > 0.8f }

    private fun darkShare() = mapShare { hsv -> hsv[2] < 0.45f }

    /** The share of the map's pixels, looking at every fourth one. */
    private fun mapShare(matches: (FloatArray) -> Boolean): Float {
        val bounds = Rect().also { waitFor("the map") { find("Places in Lahore") }.getBoundsInScreen(it) }
        val screen = automation.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false)
        if (!bounds.intersect(0, 0, screen.width, screen.height)) return 0f
        val hsv = FloatArray(3)
        var count = 0
        var all = 0
        for (x in bounds.left until bounds.right step 4) {
            for (y in bounds.top until bounds.bottom step 4) {
                Color.colorToHSV(screen.getPixel(x, y), hsv)
                all++
                if (matches(hsv)) count++
            }
        }
        return count.toFloat() / all
    }

    @Test
    fun longPressAndCameraIdleAreReported() {
        waitFor("the camera to stop") { find("idle=true") }
        exploreByTouch(false)
        val map = Rect().also { waitFor("the map") { find("Places in Lahore") }.getBoundsInScreen(it) }
        val x = map.left + map.width() / 5
        val y = map.top + map.height() * 3 / 5
        shell("input swipe $x $y $x $y 1200") // held in one place
        waitFor("the long press") { find("event=long press") }
        assertNotNull("A long press counted as a tap", find("taps=0"))
    }

    /** Twice, for the second image does not stand on its position with its middle. */
    @Test
    fun aMarkerWithAnImageCanBeDragged() {
        automation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        openFromMenu("Edge cases")
        fun shop() = Rect().also { waitFor("the marker") { find("Shop") }.getBoundsInScreen(it) }
        listOf("[GOOD IMAGE]", "[CORNER IMAGE]").forEachIndexed { i, image ->
            press(image)
            Thread.sleep(1000)
            val before = shop()
            exploreByTouch(false)
            holdAndDrag(before.centerX(), before.centerY(), byX = 150, byY = 150)
            waitFor("the drop") { find("drops=${i + 1} clicks=0") }
            exploreByTouch(true)
            waitFor("the marker at its new place") {
                find("Shop")?.takeIf {
                    val now = Rect().also(it::getBoundsInScreen)
                    now.centerX() > before.centerX() + 75 && now.centerY() > before.centerY()
                }
            }
            Log.i("EasyMapsDrag", "$image $before to ${shop()}, ${find("drops=")?.text}")
        }
    }

    @Test
    fun aMarkerCanBeDragged() {
        val pin = Rect().also { waitFor("the marker") { find("Home, Lahore") }.getBoundsInScreen(it) }
        exploreByTouch(false)
        holdAndDrag(pin.centerX(), pin.centerY(), byX = 250, byY = 150)
        waitFor("the drop") { find("event=dragged home") }
        exploreByTouch(true)
        waitFor("the pin at its new place") {
            find("Home, Lahore")?.takeIf { Rect().also(it::getBoundsInScreen).centerX() > pin.centerX() + 100 }
        }
    }

    @Test
    fun closeMarkersAreGroupedAndOpenedByATap() {
        press("[CLUSTER]")
        press("[ZOOM OUT]")
        waitFor("the zoom") { find("zoom=13.0") }
        press("[ZOOM OUT]")
        waitFor("the group") { find("2 places") }
        assertNull("A grouped marker is still there", find("Home, Lahore"))
        dump()
        activate("2 places")
        waitFor("a marker again") { find("Home, Lahore") }
        waitFor("the other one") { find("Store, open") }
        assertNull(find("2 places"))
        // Google's SDK often forgot the markers that changed while the camera moved, but not always.
        repeat(3) {
            repeat(4) {
                if (find("2 places") == null) press("[ZOOM OUT]")
                Thread.sleep(700)
            }
            waitFor("the group again") { find("2 places") }
            press("[FIT]")
            waitFor("a marker after fitting") { find("Home, Lahore") }
            waitFor("the other one after fitting") { find("Store, open") }
        }
    }

    @Test
    fun areasAndCirclesAreDrawnAndDescribed() {
        press("[SHAPES]")
        waitFor("the descriptions") { find("Delivery area. Delivery radius") }
        waitForPixels("the area and the circle") { pixels(Color.MAGENTA) > 2000 && pixels(Color.CYAN) > 2000 }
        press("[SHAPES]")
        waitForPixels("neither") { pixels(Color.MAGENTA) < 50 && pixels(Color.CYAN) < 50 }
    }

    @Test
    fun markersCanBeActivated() {
        activate("Home, Lahore")
        waitFor("the click") { find("last=home") }
        activate("Store, open")
        waitFor("the click") { find("last=store") }
    }

    @Test
    fun summaryIsOneElement() {
        waitFor("a marker") { find("Home, Lahore") }
        press("[SUMMARY]")
        waitFor("the description") { find("Map of our store in Lahore") }
        assertNull("A marker is still exposed", find("Home, Lahore"))
        press("[MAP]")
        waitFor("the marker to return") { find("Home, Lahore") }
    }

    @Test
    fun hiddenMapIsNotFound() {
        waitFor("a marker") { find("Home, Lahore") }
        press("[HIDDEN]")
        waitFor("the screen") { find("screen=HIDDEN") }
        assertNull(find("Places in Lahore"))
        assertNull(find("Home, Lahore"))
    }

    @Test
    fun contentOverTheMapStaysReachable() {
        press("[OVERLAY]")
        waitFor("a marker") { find("Home, Lahore") }
        press("[OVER THE MAP]")
        waitFor("the press") { find("pressed=1") }
    }

    @Test
    fun clickableCardKeepsItsTitle() {
        press("[CARD]")
        waitFor("a marker") { find("Home, Lahore") }
        assertNotNull("The title is gone", find("Card title"))
        dump()
    }

    @Test
    fun zoomButtonsWork() {
        press("[ZOOM IN]")
        waitFor("the zoom") { find("zoom=15.0") }
        // Google's own buttons are the map's answer to pinching.
        val zoomOut = waitFor("the map's zoom button") { find("Zoom out") }
        assertTrue(zoomOut.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        waitFor("the zoom") { find("zoom=14.0") }
    }

    @Test
    fun theCameraFliesAwayAndFitsTheMarkersAgain() {
        waitFor("a marker") { find("Home, Lahore") }
        press("[FLY]")
        waitFor("the other city") { find("zoom=10.0") }
        assertNull("A marker is still exposed", find("Home, Lahore"))
        press("[FIT]")
        waitFor("a marker") { find("Home, Lahore") }
        waitFor("the other marker") { find("Store, open") }
    }

    @Test
    fun tapsBesideTheMarkersReachTheLatestHandler() {
        exploreByTouch(false) // it takes single taps for itself
        val map = Rect().also { waitFor("the map") { find("Places in Lahore") }.getBoundsInScreen(it) }
        repeat(3) { i ->
            val x = map.left + map.width() / 5
            val y = map.top + map.height() * 3 / 5
            tap(x, y)
            waitFor("tap ${i + 1}") { find("taps=${i + 1}") }
            Thread.sleep(1000) // apart, so that they are not double taps
        }
        assertEquals(null, find("taps=4"))
    }

    /** The number of pixels of the map that have this colour. */
    private fun pixels(color: Int): Int {
        val map = Rect().also { waitFor("the map") { find("Places in Lahore") }.getBoundsInScreen(it) }
        val screen = automation.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false)
        if (!map.intersect(0, 0, screen.width, screen.height)) return 0
        val row = IntArray(map.width())
        var matches = 0
        for (y in map.top until map.bottom) {
            screen.getPixels(row, 0, row.size, map.left, y, row.size, 1)
            matches += row.count {
                abs(Color.red(it) - Color.red(color)) < 8 &&
                    abs(Color.green(it) - Color.green(color)) < 8 &&
                    abs(Color.blue(it) - Color.blue(color)) < 8
            }
        }
        return matches
    }

    private fun waitForPixels(what: String, isThere: () -> Boolean) {
        val end = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < end) {
            if (isThere()) return
            Thread.sleep(500)
        }
        throw AssertionError("Did not see $what")
    }

    /** Waits until a good part of the marker's bounds has this hue. */
    private fun waitForColor(marker: String, hue: Float) {
        var share = 0f
        val end = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < end) {
            val bounds = Rect().also(waitFor(marker) { find(marker) }::getBoundsInScreen)
            share = shareOfHue(bounds, hue)
            if (share > 0.25f) return
            Thread.sleep(500)
        }
        throw AssertionError("$marker does not have the hue $hue, only ${(share * 100).toInt()}% of its bounds")
    }

    private fun shareOfHue(bounds: Rect, hue: Float): Float {
        val screen = automation.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false)
        if (!bounds.intersect(0, 0, screen.width, screen.height)) return 0f
        val hsv = FloatArray(3)
        var matches = 0
        for (x in bounds.left until bounds.right) {
            for (y in bounds.top until bounds.bottom) {
                Color.colorToHSV(screen.getPixel(x, y), hsv)
                val distance = abs(hsv[0] - hue).let { minOf(it, 360f - it) }
                if (distance < 14f && hsv[1] > 0.5f && hsv[2] > 0.4f) matches++
            }
        }
        return matches.toFloat() / (bounds.width() * bounds.height())
    }

    /** As while TalkBack runs. */
    private fun exploreByTouch(isOn: Boolean) {
        val info = automation.serviceInfo
        val flag = AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE
        info.flags = if (isOn) info.flags or flag else info.flags and flag.inv()
        automation.serviceInfo = info
        Thread.sleep(500)
    }

    /** In the menu of the demo, where the whole row is what can be clicked. */
    private fun openFromMenu(name: String) {
        var row: AccessibilityNodeInfo? = waitFor("the menu") { find(name) }
        while (row != null && !row.isClickable) row = row.parent
        assertTrue("The menu cannot be pressed", row?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true)
    }

    private fun press(text: String) {
        val node = waitFor(text) { find(text) }
        assertTrue("$text cannot be pressed", node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }

    /**
     * As a double tap does while TalkBack runs. Google's markers refuse the click action, and then
     * Android touches the middle of the element instead.
     */
    private fun activate(text: String) {
        val node = waitFor(text) { find(text) }
        if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return
        val bounds = Rect().also(node::getBoundsInScreen)
        exploreByTouch(false) // it takes single taps for itself
        tap(bounds.centerX(), bounds.centerY())
        exploreByTouch(true)
    }

    /** `input draganddrop` holds too briefly for Google to pick the pin up. */
    private fun holdAndDrag(x: Int, y: Int, byX: Int, byY: Int) {
        val start = SystemClock.uptimeMillis()
        fun send(action: Int, atX: Float, atY: Float) {
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, atX, atY, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            automation.injectInputEvent(event, true)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, x.toFloat(), y.toFloat())
        Thread.sleep(1200)
        for (step in 1..30) {
            send(MotionEvent.ACTION_MOVE, x + byX * step / 30f, y + byY * step / 30f)
            Thread.sleep(30)
        }
        send(MotionEvent.ACTION_UP, (x + byX).toFloat(), (y + byY).toFloat())
    }

    private fun tap(x: Int, y: Int) = shell("input tap $x $y")

    private fun shell(command: String) = automation.executeShellCommand(command).close()

    /** The first node that says [text]. */
    private fun find(text: String): AccessibilityNodeInfo? = nodes().firstOrNull { text in it.speech() }

    private fun AccessibilityNodeInfo.speech() = "${contentDescription ?: ""}|${this.text ?: ""}"

    private fun nodes(): Sequence<AccessibilityNodeInfo> {
        // Older versions can only refresh one node at a time.
        val canClearCache = Build.VERSION.SDK_INT >= 34
        if (canClearCache) automation.clearCache()
        val root = automation.rootInActiveWindow ?: return emptySequence()
        fun walk(node: AccessibilityNodeInfo): Sequence<AccessibilityNodeInfo> = sequence {
            if (!canClearCache && !node.refresh()) return@sequence // It is gone.
            yield(node)
            for (i in 0 until node.childCount) node.getChild(i)?.let { yieldAll(walk(it)) }
        }
        return walk(root)
    }

    private fun waitFor(what: String, look: () -> AccessibilityNodeInfo?): AccessibilityNodeInfo {
        val end = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < end) {
            look()?.let { return it }
            Thread.sleep(200)
        }
        dump()
        throw AssertionError("Did not find $what")
    }

    /** To Logcat, for reading by people. */
    private fun dump() = nodes().forEach { node ->
        val bounds = Rect().also(node::getBoundsInScreen)
        Log.i("EasyMapsTree", "${node.className} $bounds ${node.speech()} clickable=${node.isClickable} children=${node.childCount}")
    }
}
