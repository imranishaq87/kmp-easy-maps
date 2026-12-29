@file:OptIn(ExperimentalForeignApi::class)

package io.github.imranishaq87.easymaps

import kotlinx.cinterop.ExperimentalForeignApi
import platform.MapKit.MKCompassButton
import platform.MapKit.MKFeatureVisibility
import platform.MapKit.MKMapView
import platform.MapKit.MKUserTrackingButton
import platform.UIKit.NSLayoutConstraint
import platform.UIKit.UIAction
import platform.UIKit.UIButton
import platform.UIKit.UIButtonTypeSystem
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventTouchUpInside
import platform.UIKit.UIImage
import platform.UIKit.UILayoutConstraintAxisVertical
import platform.UIKit.UIStackView
import platform.UIKit.UIView
import platform.UIKit.accessibilityLabel
import platform.UIKit.bottomAnchor
import platform.UIKit.heightAnchor
import platform.UIKit.labelColor
import platform.UIKit.layoutMarginsGuide
import platform.UIKit.setAccessibilityLabel
import platform.UIKit.systemBackgroundColor
import platform.UIKit.topAnchor
import platform.UIKit.translatesAutoresizingMaskIntoConstraints
import platform.UIKit.trailingAnchor
import platform.UIKit.widthAnchor

private const val BUTTON_SIZE = 44.0

/** From the edge of the map to what lies on it. UIKit's own default. */
internal const val MAP_MARGIN = 8.0
private const val MORE_MARGIN = 2.0

/** MapKit has no zoom buttons on iOS, and not everyone can pinch. In the same corner as Google's. */
internal fun addZoomButtons(parent: UIView, onZoom: (Double) -> Unit): UIView {
    val stack = UIStackView()
    stack.axis = UILayoutConstraintAxisVertical
    stack.backgroundColor = UIColor.systemBackgroundColor.colorWithAlphaComponent(0.9)
    stack.layer.cornerRadius = 8.0
    stack.addArrangedSubview(zoomButton("plus", "plus.magnifyingglass", "Zoom in") { onZoom(1.0) })
    stack.addArrangedSubview(zoomButton("minus", "minus.magnifyingglass", "Zoom out") { onZoom(-1.0) })
    stack.translatesAutoresizingMaskIntoConstraints = false
    parent.addSubview(stack)
    val area = parent.layoutMarginsGuide
    NSLayoutConstraint.activateConstraints(
        listOf(
            stack.trailingAnchor.constraintEqualToAnchor(area.trailingAnchor, constant = -MORE_MARGIN),
            stack.bottomAnchor.constraintEqualToAnchor(area.bottomAnchor, constant = -MORE_MARGIN),
        ),
    )
    return stack
}

/**
 * MapKit has no such button of its own, unlike Google. In the same corner, at the top right. The compass,
 * which shows only on a turned map, comes below it.
 */
internal class LocationButton(private val map: MKMapView) {
    private val stack = UIStackView()
    private val compass = MKCompassButton.compassButtonWithMapView(map)

    init {
        stack.axis = UILayoutConstraintAxisVertical
        stack.spacing = MAP_MARGIN
        val button = MKUserTrackingButton.userTrackingButtonWithMapView(map)
        for (view in listOf(button, compass)) {
            view.widthAnchor.constraintEqualToConstant(BUTTON_SIZE).active = true
            view.heightAnchor.constraintEqualToConstant(BUTTON_SIZE).active = true
        }
        compass.compassVisibility = MKFeatureVisibility.MKFeatureVisibilityVisible
        stack.addArrangedSubview(button)
        stack.translatesAutoresizingMaskIntoConstraints = false
        map.addSubview(stack)
        val area = map.layoutMarginsGuide
        NSLayoutConstraint.activateConstraints(
            listOf(
                stack.trailingAnchor.constraintEqualToAnchor(area.trailingAnchor, constant = -MORE_MARGIN),
                stack.topAnchor.constraintEqualToAnchor(area.topAnchor, constant = MORE_MARGIN),
            ),
        )
        onCameraMoved()
    }

    /** Left to itself, the compass only turns transparent, and then VoiceOver still finds it. */
    fun onCameraMoved() {
        val isTurned = map.camera.heading in 1.0..359.0
        if (isTurned == (compass.superview != null)) return
        if (isTurned) stack.addArrangedSubview(compass) else compass.removeFromSuperview()
    }

    fun remove() = stack.removeFromSuperview()
}

/** Apple translates the name of the magnifying glass, so that is what screen readers say. */
private fun zoomButton(symbol: String, namedLike: String, name: String, onClick: () -> Unit): UIButton {
    val button = UIButton.buttonWithType(UIButtonTypeSystem)
    button.setImage(UIImage.systemImageNamed(symbol), forState = 0u)
    button.tintColor = UIColor.labelColor
    button.setAccessibilityLabel(UIImage.systemImageNamed(namedLike)?.accessibilityLabel() ?: name)
    button.addAction(
        UIAction.actionWithTitle("", image = null, identifier = null) { onClick() },
        forControlEvents = UIControlEventTouchUpInside,
    )
    button.widthAnchor.constraintEqualToConstant(BUTTON_SIZE).active = true
    button.heightAnchor.constraintEqualToConstant(BUTTON_SIZE).active = true
    return button
}
