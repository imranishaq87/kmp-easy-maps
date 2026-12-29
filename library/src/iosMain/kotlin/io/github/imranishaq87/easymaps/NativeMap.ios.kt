@file:OptIn(ExperimentalForeignApi::class)

package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectZero
import platform.MapKit.MKMapView
import platform.UIKit.UIView

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun NativeMap(
    isAccessible: Boolean,
    listener: MapEngineListener,
    onStatus: (EasyMapStatus) -> Unit,
    onEngine: (MapEngine) -> Unit,
) {
    UIKitView(
        factory = {
            MapContainer(listener) {
                onStatus(EasyMapStatus.Ready)
                onEngine(it)
            }
        },
        onRelease = { it.release() },
        properties = UIKitInteropProperties(
            // The map gets all touches at once, instead of after Compose has declined them.
            interactionMode = UIKitInteropInteractionMode.NonCooperative,
            // Off by default in Compose, and then assistive technology finds neither the map nor its
            // markers. Compose advises against it for views without good accessibility of their own,
            // which a MKMapView has.
            isNativeAccessibilityEnabled = isAccessible,
        ),
    )
}

/** Creates the engine once the map has a size, which converting the zoom needs. */
private class MapContainer(
    private val listener: MapEngineListener,
    private val onEngine: (MapEngine) -> Unit,
) : UIView(CGRectZero.readValue()) {
    private val mapView = MKMapView(CGRectZero.readValue())
    private var engine: AppleMapEngine? = null
    private var isReleased = false

    init {
        addSubview(mapView)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        mapView.setFrame(bounds)
        val hasSize = bounds.useContents { size.width > 0 && size.height > 0 }
        if (!hasSize || engine != null || isReleased) return
        engine = AppleMapEngine(mapView, listener).also(onEngine)
    }

    fun release() {
        isReleased = true
        engine?.release()
        engine = null
        mapView.removeFromSuperview()
    }
}
