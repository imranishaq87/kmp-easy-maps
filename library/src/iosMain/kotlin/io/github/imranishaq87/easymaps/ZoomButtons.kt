@file:OptIn(ExperimentalForeignApi::class)

package io.github.imranishaq87.easymaps

import kotlinx.cinterop.ExperimentalForeignApi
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
import platform.UIKit.safeAreaLayoutGuide
import platform.UIKit.setAccessibilityLabel
import platform.UIKit.systemBackgroundColor
import platform.UIKit.translatesAutoresizingMaskIntoConstraints
import platform.UIKit.trailingAnchor
import platform.UIKit.widthAnchor

private const val BUTTON_SIZE = 44.0
private const val MARGIN = 10.0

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
    val area = parent.safeAreaLayoutGuide
    NSLayoutConstraint.activateConstraints(
        listOf(
            stack.trailingAnchor.constraintEqualToAnchor(area.trailingAnchor, constant = -MARGIN),
            stack.bottomAnchor.constraintEqualToAnchor(area.bottomAnchor, constant = -MARGIN),
        ),
    )
    return stack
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
