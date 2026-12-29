package io.github.imranishaq87.easymaps

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** What [FakeEngine] cannot draw. */
internal val brokenBytes = "not an image".encodeToByteArray()

/** Writes down what it is told. */
internal class FakeEngine(override val size: DpSize = DpSize(400.dp, 600.dp)) : MapEngine {
    val calls = mutableListOf<String>()
    val markers = LinkedHashMap<String, MarkerSpec>()
    val polylines = LinkedHashMap<String, PolylineSpec>()
    var camera: EasyCamera? = null
    var isAnimated = false
    var label: String? = null

    var shownInsets = MapInsets()
        private set
    var insetsAtFirstMove: MapInsets? = null

    override fun setInsets(insets: MapInsets) {
        if (shownInsets != insets) calls += "insets"
        shownInsets = insets
    }

    override fun moveTo(camera: EasyCamera, isAnimated: Boolean, isNorthUp: Boolean) {
        insetsAtFirstMove = insetsAtFirstMove ?: shownInsets
        this.camera = camera
        this.isAnimated = isAnimated
    }

    var imageChecks = 0

    override fun canDraw(image: PinImage): Boolean {
        imageChecks++
        return image.isReadable()
    }

    private fun PinImage.isReadable() = data.isNotEmpty() && !data.contentEquals(brokenBytes)

    /** As the platforms do when they get such bytes. */
    private fun requireReadable(marker: MarkerSpec) =
        require(marker.icon?.isReadable() != false) { "A pin's data is no image" }

    override fun addMarker(marker: MarkerSpec) {
        requireReadable(marker)
        calls += "add ${marker.id}"
        markers[marker.id] = marker
    }

    override fun updateMarker(marker: MarkerSpec) {
        requireReadable(marker)
        calls += "update ${marker.id}"
        markers[marker.id] = marker
    }

    override fun removeMarker(id: String) {
        calls += "remove $id"
        markers.remove(id)
    }

    override fun addPolyline(polyline: PolylineSpec) {
        calls += "add ${polyline.id}"
        polylines[polyline.id] = polyline
    }

    override fun updatePolyline(polyline: PolylineSpec) {
        calls += "update ${polyline.id}"
        polylines[polyline.id] = polyline
    }

    override fun removePolyline(id: String) {
        calls += "remove $id"
        polylines.remove(id)
    }

    val shapes = LinkedHashMap<String, ShapeSpec>()

    override fun addShape(shape: ShapeSpec) {
        calls += "add ${shape.id}"
        shapes[shape.id] = shape
    }

    override fun updateShape(shape: ShapeSpec) {
        calls += "update ${shape.id}"
        shapes[shape.id] = shape
    }

    override fun removeShape(id: String) {
        calls += "remove $id"
        shapes.remove(id)
    }

    override fun setMyLocation(isEnabled: Boolean) = Unit

    override fun setAppearance(type: EasyMapType, colorScheme: EasyColorScheme) = Unit

    override fun setGestures(isScrollEnabled: Boolean, isZoomEnabled: Boolean) = Unit

    override fun setAccessibilityLabel(label: String?) {
        this.label = label
    }
}
