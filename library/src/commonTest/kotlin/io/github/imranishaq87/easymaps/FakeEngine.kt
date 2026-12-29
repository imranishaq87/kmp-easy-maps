package io.github.imranishaq87.easymaps

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** Writes down what it is told. */
internal class FakeEngine : MapEngine {
    val calls = mutableListOf<String>()
    val markers = LinkedHashMap<String, MarkerSpec>()
    val polylines = LinkedHashMap<String, PolylineSpec>()
    var camera: EasyCamera? = null
    var isAnimated = false
    override val size = DpSize(400.dp, 600.dp)

    override fun moveTo(camera: EasyCamera, isAnimated: Boolean, isNorthUp: Boolean) {
        this.camera = camera
        this.isAnimated = isAnimated
    }

    override fun addMarker(marker: MarkerSpec) {
        calls += "add ${marker.id}"
        markers[marker.id] = marker
    }

    override fun updateMarker(marker: MarkerSpec) {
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

    override fun setAccessibilityLabel(label: String?) = Unit
}
