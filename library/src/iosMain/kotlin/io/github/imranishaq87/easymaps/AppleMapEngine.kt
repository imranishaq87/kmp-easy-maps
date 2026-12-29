@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package io.github.imranishaq87.easymaps

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.tan
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGPointMake
import platform.CoreLocation.CLLocationCoordinate2D
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.Foundation.NSData
import platform.Foundation.NSLog
import platform.Foundation.NSSelectorFromString
import platform.Foundation.create
import platform.MapKit.MKAnnotationProtocol
import platform.MapKit.MKAnnotationView
import platform.MapKit.MKAnnotationViewDragState
import platform.MapKit.MKAnnotationViewDragStateCanceling
import platform.MapKit.MKAnnotationViewDragStateDragging
import platform.MapKit.MKAnnotationViewDragStateEnding
import platform.MapKit.MKAnnotationViewDragStateNone
import platform.MapKit.MKAnnotationViewDragStateStarting
import platform.MapKit.MKCircle
import platform.MapKit.MKCircleRenderer
import platform.MapKit.MKCompassButton
import platform.MapKit.MKMapCamera
import platform.MapKit.MKMapTypeHybrid
import platform.MapKit.MKMapTypeSatellite
import platform.MapKit.MKMapTypeStandard
import platform.MapKit.MKMapView
import platform.MapKit.MKMapViewDelegateProtocol
import platform.MapKit.MKMarkerAnnotationView
import platform.MapKit.MKOverlayProtocol
import platform.MapKit.MKOverlayRenderer
import platform.MapKit.MKPointAnnotation
import platform.MapKit.MKPolygon
import platform.MapKit.MKPolygonRenderer
import platform.MapKit.MKPolyline
import platform.MapKit.MKPolylineRenderer
import platform.MapKit.MKUserLocation
import platform.MapKit.MKUserTrackingButton
import platform.MapKit.addOverlay
import platform.MapKit.insertOverlay
import platform.MapKit.removeOverlay
import platform.MapKit.rendererForOverlay
import platform.UIKit.UIAccessibilityContainerTypeSemanticGroup
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityTraitButton
import platform.UIKit.UIAccessibilityTraitNone
import platform.UIKit.UIButton
import platform.UIKit.UIColor
import platform.UIKit.UIEdgeInsetsMake
import platform.UIKit.UIGestureRecognizer
import platform.UIKit.UIGestureRecognizerDelegateProtocol
import platform.UIKit.UIGestureRecognizerStateBegan
import platform.UIKit.UIImage
import platform.UIKit.UILongPressGestureRecognizer
import platform.UIKit.UITapGestureRecognizer
import platform.UIKit.UITouch
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIView
import platform.UIKit.layoutMargins
import platform.UIKit.overrideUserInterfaceStyle
import platform.UIKit.setAccessibilityContainerType
import platform.UIKit.setAccessibilityLabel
import platform.UIKit.setAccessibilityTraits
import platform.darwin.NSObject

internal class AppleMapEngine(private val mapView: MKMapView, private val listener: MapEngineListener) : MapEngine {
    private class Line(val overlay: MKPolyline, val spec: PolylineSpec)

    private val annotations = HashMap<String, MarkerAnnotation>()
    private val lines = HashMap<String, Line>()
    private val shapes = HashMap<String, Shape>()
    private val locationManager = CLLocationManager()
    private val locationPermission = LocationPermissionDelegate(::showMyLocation)
    private var isMyLocationEnabled = false
    private var isWaitingForMyLocation = false
    private var locationButton: LocationButton? = null
    private var insets = MapInsets()
    private var zoomButtons: UIView? = addZoomButtons(mapView, ::zoomBy)

    // MapKit and UIKit hold both weakly.
    private val delegate = MapDelegate(this)
    private val taps = TapHandler(this, mapView)

    init {
        mapView.delegate = delegate
        locationManager.delegate = locationPermission
        // VoiceOver says the label when it enters the map, and still reaches what is inside.
        mapView.setAccessibilityContainerType(UIAccessibilityContainerTypeSemanticGroup)
    }

    private val height: Double get() = mapView.bounds.useContents { size.height }

    override val size: DpSize
        get() = mapView.bounds.useContents {
            DpSize(size.width.dp - insets.left - insets.right, size.height.dp - insets.top - insets.bottom)
        }

    override fun setInsets(insets: MapInsets) {
        if (this.insets == insets) return
        this.insets = insets
        // MapKit's own way is the safe area, but Compose does not hand it on.
        mapView.layoutMargins = UIEdgeInsetsMake(
            top = insets.top.value + MAP_MARGIN,
            left = insets.left.value + MAP_MARGIN,
            bottom = insets.bottom.value + MAP_MARGIN,
            right = insets.right.value + MAP_MARGIN,
        )
    }

    override fun moveTo(camera: EasyCamera, isAnimated: Boolean, isNorthUp: Boolean) {
        val distance = zoomToDistance(camera.zoom, camera.target.latitude, height)
        val current = mapView.camera
        mapView.setCamera(
            MKMapCamera.cameraLookingAtCenterCoordinate(
                centerCoordinate = camera.target.toApple(),
                fromDistance = distance,
                pitch = if (isNorthUp) 0.0 else current.pitch,
                heading = if (isNorthUp) 0.0 else current.heading,
            ),
            animated = isAnimated && !UIAccessibilityIsReduceMotionEnabled(),
        )
    }

    private fun zoomBy(levels: Double) {
        val camera = mapView.camera
        val target = camera.centerCoordinate.toEasyOrNull() ?: return
        val zoom = distanceToZoom(camera.centerCoordinateDistance, target.latitude, height) + levels
        if (zoom.isNaN()) return
        moveTo(EasyCamera(target, zoom.coerceIn(0.0, MAX_ZOOM)), isAnimated = true, isNorthUp = false)
    }

    override fun canDraw(image: PinImage): Boolean {
        val isReadable = image.toUIImage() != null
        if (!isReadable) NSLog("EasyMaps: " + brokenImageMessage(image))
        return isReadable
    }

    override fun addMarker(marker: MarkerSpec) {
        val annotation = MarkerAnnotation(marker)
        annotation.apply(marker)
        annotations[marker.id] = annotation
        mapView.addAnnotation(annotation)
    }

    override fun updateMarker(marker: MarkerSpec) {
        val annotation = annotations[marker.id] ?: return addMarker(marker)
        // Apple's pin and an image are different views, so MapKit has to ask for a new one.
        val isOtherKind = (annotation.spec.icon == null) != (marker.icon == null)
        if (isOtherKind) mapView.removeAnnotation(annotation)
        annotation.apply(marker)
        if (isOtherKind) {
            mapView.addAnnotation(annotation)
        } else {
            mapView.viewForAnnotation(annotation)?.apply(marker)
        }
    }

    override fun removeMarker(id: String) {
        annotations.remove(id)?.let(mapView::removeAnnotation)
    }

    override fun addPolyline(polyline: PolylineSpec) {
        val line = Line(polyline.toOverlay(), polyline)
        lines[polyline.id] = line // before MapKit asks for its renderer
        mapView.addOverlay(line.overlay)
    }

    override fun updatePolyline(polyline: PolylineSpec) {
        val old = lines[polyline.id] ?: return addPolyline(polyline)
        if (old.spec.points != polyline.points) {
            // MapKit's line cannot get other points, so a new one takes its place.
            val line = Line(polyline.toOverlay(), polyline)
            lines[polyline.id] = line
            mapView.insertOverlay(line.overlay, aboveOverlay = old.overlay)
            mapView.removeOverlay(old.overlay)
        } else {
            lines[polyline.id] = Line(old.overlay, polyline)
            (mapView.rendererForOverlay(old.overlay) as? MKPolylineRenderer)?.let {
                it.apply(polyline)
                it.setNeedsDisplay()
            }
        }
    }

    override fun removePolyline(id: String) {
        lines.remove(id)?.let { mapView.removeOverlay(it.overlay) }
    }

    override fun addShape(shape: ShapeSpec) {
        val overlay = shape.toOverlay()
        // The shapes are the lowest overlays, so that the lines stay above them.
        val index = shapes.size
        shapes[shape.id] = Shape(overlay, shape) // before MapKit asks for its renderer
        mapView.insertOverlay(overlay, atIndex = index.toULong())
    }

    override fun updateShape(shape: ShapeSpec) {
        removeShape(shape.id)
        addShape(shape)
    }

    override fun removeShape(id: String) {
        shapes.remove(id)?.let { mapView.removeOverlay(it.overlay) }
    }

    fun rendererFor(overlay: MKOverlayProtocol): MKOverlayRenderer {
        shapes.values.firstOrNull { it.overlay == overlay }?.let { return it.renderer() }
        val line = lines.values.firstOrNull { it.overlay == overlay } ?: return MKOverlayRenderer(overlay)
        return MKPolylineRenderer(polyline = line.overlay).also { it.apply(line.spec) }
    }

    override fun setMyLocation(isEnabled: Boolean) {
        isMyLocationEnabled = isEnabled
        showMyLocation()
    }

    /** Also called when the user answers the question for the permission, or takes it back. */
    private fun showMyLocation() {
        val status = locationManager.authorizationStatus
        val isShown = isMyLocationEnabled &&
            (status == kCLAuthorizationStatusAuthorizedWhenInUse || status == kCLAuthorizationStatusAuthorizedAlways)
        if (isShown == (locationButton != null)) return
        isWaitingForMyLocation = isShown
        mapView.showsUserLocation = isShown
        mapView.showsCompass = !isShown // it would lie on the button, which brings its own
        if (!isShown) {
            locationButton?.remove()
            locationButton = null
            return
        }
        // MapKit has no such button of its own, unlike Google. In the same corner, at the top right.
        locationButton = LocationButton(mapView)
    }

    override fun setAppearance(type: EasyMapType, colorScheme: EasyColorScheme) {
        val mapType = when (type) {
            EasyMapType.Normal -> MKMapTypeStandard
            EasyMapType.Satellite -> MKMapTypeSatellite
            EasyMapType.Hybrid -> MKMapTypeHybrid
        }
        if (mapView.mapType != mapType) mapView.mapType = mapType
        mapView.overrideUserInterfaceStyle = when (colorScheme) {
            EasyColorScheme.System -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            EasyColorScheme.Light -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            EasyColorScheme.Dark -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
    }

    override fun setGestures(isScrollEnabled: Boolean, isZoomEnabled: Boolean) {
        mapView.scrollEnabled = isScrollEnabled
        mapView.zoomEnabled = isZoomEnabled
    }

    override fun setAccessibilityLabel(label: String?) = mapView.setAccessibilityLabel(label)

    fun viewFor(annotation: MarkerAnnotation): MKAnnotationView {
        val isImage = annotation.spec.icon != null
        val reuseId = if (isImage) IMAGE_REUSE_ID else REUSE_ID
        val view = mapView.dequeueReusableAnnotationViewWithIdentifier(reuseId)
            ?: if (isImage) MKAnnotationView(annotation, reuseId) else MKMarkerAnnotationView(annotation, reuseId)
        view.annotation = annotation
        // Otherwise MapKit leaves out pins that overlap, for everyone but without a word.
        view.displayPriority = DISPLAY_PRIORITY_REQUIRED
        view.apply(annotation.spec)
        return view
    }

    fun onRegionChanged() {
        locationButton?.onCameraMoved()
        val camera = mapView.camera
        val target = camera.centerCoordinate.toEasyOrNull() ?: return
        val zoom = distanceToZoom(camera.centerCoordinateDistance, target.latitude, height)
        if (zoom.isNaN()) return
        listener.onCameraMoved(EasyCamera(target, zoom.coerceIn(0.0, MAX_ZOOM)))
    }

    fun onSelected(annotation: MarkerAnnotation) {
        // A selected pin does not report the next tap, so only one with a callout stays selected.
        if (annotation.spec.title == null) mapView.deselectAnnotation(annotation, animated = false)
        // MapKit also selects a pin that was dropped, which is no click.
        if (!taps.isDragging) listener.onMarkerClick(annotation.spec.id)
    }

    fun onMapTap(point: CValue<CGPoint>) {
        val position = mapView.convertPoint(point, toCoordinateFromView = mapView).toEasyOrNull() ?: return
        listener.onMapClick(position)
    }

    fun onMapLongPress(point: CValue<CGPoint>) {
        val position = mapView.convertPoint(point, toCoordinateFromView = mapView).toEasyOrNull() ?: return
        listener.onMapLongClick(position)
    }

    fun onUserLocation(location: MKUserLocation) {
        if (!isWaitingForMyLocation || location.location == null) return
        val position = location.coordinate.toEasyOrNull() ?: return
        isWaitingForMyLocation = false
        listener.onMyLocationFound(position)
    }

    fun onRegionSettled() {
        taps.unmark()
        listener.onCameraIdle()
    }

    fun isSelected(annotation: MarkerAnnotation) = mapView.selectedAnnotations.any { it == annotation }

    fun onDragState(view: MKAnnotationView, annotation: MarkerAnnotation, state: MKAnnotationViewDragState) {
        when (state) {
            MKAnnotationViewDragStateStarting -> taps.isDragging = true
            MKAnnotationViewDragStateEnding -> onDropped(annotation)
            MKAnnotationViewDragStateNone -> taps.unmark()
        }
        // Apple's pin takes these two steps itself. For every other view MapKit leaves them to the app.
        if (view is MKMarkerAnnotationView) return
        when (state) {
            MKAnnotationViewDragStateStarting -> view.setDragState(MKAnnotationViewDragStateDragging, animated = true)
            MKAnnotationViewDragStateEnding, MKAnnotationViewDragStateCanceling ->
                view.setDragState(MKAnnotationViewDragStateNone, animated = true)
        }
    }

    private fun onDropped(annotation: MarkerAnnotation) {
        val position = annotation.coordinate.toEasyOrNull() ?: return
        annotation.spec = annotation.spec.copy(position = position)
        listener.onMarkerDragEnd(annotation.spec.id, position)
    }

    fun onSelectedMarkerTap(annotation: MarkerAnnotation) = listener.onMarkerClick(annotation.spec.id)

    fun release() {
        locationManager.delegate = null
        setMyLocation(false)
        zoomButtons?.removeFromSuperview() // its actions hold this engine
        zoomButtons = null
        taps.release()
        mapView.delegate = null
        mapView.removeAnnotations(annotations.values.toList())
        annotations.clear()
        lines.values.forEach { mapView.removeOverlay(it.overlay) }
        lines.clear()
        shapes.values.forEach { mapView.removeOverlay(it.overlay) }
        shapes.clear()
    }
}

private const val REUSE_ID = "marker"
private const val IMAGE_REUSE_ID = "image"

/** MKFeatureDisplayPriorityRequired. */
private const val DISPLAY_PRIORITY_REQUIRED = 1000f

internal class MarkerAnnotation(var spec: MarkerSpec) : MKPointAnnotation() {
    fun apply(marker: MarkerSpec) {
        spec = marker
        setCoordinate(marker.position.toApple())
        setTitle(marker.title)
        setSubtitle(marker.snippet)
    }
}

private fun MKAnnotationView.apply(marker: MarkerSpec) {
    canShowCallout = marker.title != null
    setDraggable(marker.isDraggable)
    // Views are reused, so a marker without a colour must reset it.
    (this as? MKMarkerAnnotationView)?.let {
        it.markerTintColor = marker.color?.toUIColor()
        // The number of a group, on Apple's own pin.
        it.glyphText = marker.count?.toString()
    }
    marker.icon?.let { icon ->
        val picture = icon.toUIImage() ?: return@let
        image = picture
        // The view is centred on the position unless it is moved.
        val (width, height) = picture.size.useContents { width to height }
        setCenterOffset(CGPointMake((0.5 - icon.anchorX) * width, (0.5 - icon.anchorY) * height))
    }
    setAccessibilityLabel(marker.accessibilityLabel)
    setAccessibilityTraits(if (marker.isActionable) UIAccessibilityTraitButton else UIAccessibilityTraitNone)
}

/** Scaled so that it is as many points wide as asked for. Null if the data is no image. */
internal fun PinImage.toUIImage(): UIImage? {
    if (data.isEmpty()) return null // it has no address to read from
    val bytes = data.usePinned { NSData.create(bytes = it.addressOf(0), length = data.size.toULong()) }
    val pixels = UIImage.imageWithData(bytes) ?: return null
    val scale = pixels.size.useContents { this.width } / this.width.value
    return UIImage.imageWithData(bytes, scale = scale)
}

private fun PinColor.toUIColor() =
    UIColor.colorWithHue(hue / 360.0, saturation = 1.0, brightness = 1.0, alpha = 1.0)

private class Shape(val overlay: MKOverlayProtocol, val spec: ShapeSpec) {
    fun renderer(): MKOverlayRenderer {
        val renderer = when (overlay) {
            is MKPolygon -> MKPolygonRenderer(polygon = overlay)
            else -> MKCircleRenderer(circle = overlay as MKCircle)
        }
        renderer.fillColor = spec.fillColor.toUIColor()
        renderer.strokeColor = spec.strokeColor.toUIColor()
        renderer.lineWidth = spec.strokeWidth.value.toDouble()
        return renderer
    }
}

private fun ShapeSpec.toOverlay(): MKOverlayProtocol = when (geometry) {
    is ShapeSpec.Area -> memScoped {
        val coordinates = allocArray<CLLocationCoordinate2D>(geometry.points.size)
        geometry.points.forEachIndexed { i, point ->
            coordinates[i].latitude = point.latitude
            coordinates[i].longitude = point.longitude
        }
        MKPolygon.polygonWithCoordinates(coordinates, geometry.points.size.toULong())
    }

    is ShapeSpec.Circle -> MKCircle.circleWithCenterCoordinate(geometry.center.toApple(), geometry.radiusMeters)
}

private fun PolylineSpec.toOverlay(): MKPolyline = memScoped {
    val coordinates = allocArray<CLLocationCoordinate2D>(points.size)
    points.forEachIndexed { i, point ->
        coordinates[i].latitude = point.latitude
        coordinates[i].longitude = point.longitude
    }
    MKPolyline.polylineWithCoordinates(coordinates, points.size.toULong())
}

private fun MKPolylineRenderer.apply(polyline: PolylineSpec) {
    strokeColor = polyline.color.toUIColor()
    lineWidth = polyline.width.value.toDouble()
}

private fun Color.toUIColor(): UIColor {
    val color = convert(ColorSpaces.Srgb)
    return UIColor.colorWithRed(
        color.red.toDouble(),
        green = color.green.toDouble(),
        blue = color.blue.toDouble(),
        alpha = color.alpha.toDouble(),
    )
}

private class LocationPermissionDelegate(private val onChange: () -> Unit) :
    NSObject(),
    CLLocationManagerDelegateProtocol {
    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) = onChange()
}

private class MapDelegate(private val engine: AppleMapEngine) :
    NSObject(),
    MKMapViewDelegateProtocol {
    override fun mapViewDidChangeVisibleRegion(mapView: MKMapView) = engine.onRegionChanged()

    @ObjCSignatureOverride
    override fun mapView(mapView: MKMapView, regionDidChangeAnimated: Boolean) = engine.onRegionSettled()

    override fun mapView(
        mapView: MKMapView,
        annotationView: MKAnnotationView,
        didChangeDragState: MKAnnotationViewDragState,
        fromOldState: MKAnnotationViewDragState,
    ) {
        (annotationView.annotation as? MarkerAnnotation)?.let {
            engine.onDragState(annotationView, it, didChangeDragState)
        }
    }

    override fun mapView(mapView: MKMapView, viewForAnnotation: MKAnnotationProtocol): MKAnnotationView? =
        (viewForAnnotation as? MarkerAnnotation)?.let(engine::viewFor)

    override fun mapView(mapView: MKMapView, rendererForOverlay: MKOverlayProtocol): MKOverlayRenderer =
        engine.rendererFor(rendererForOverlay)

    override fun mapView(mapView: MKMapView, didUpdateUserLocation: MKUserLocation) =
        engine.onUserLocation(didUpdateUserLocation)

    override fun mapView(mapView: MKMapView, didSelectAnnotationView: MKAnnotationView) {
        (didSelectAnnotationView.annotation as? MarkerAnnotation)?.let(engine::onSelected)
    }
}

/** Reports what MapKit does not: taps beside the pins, and taps on a pin that is already selected. */
private class TapHandler(private val engine: AppleMapEngine, private val mapView: MKMapView) :
    NSObject(),
    UIGestureRecognizerDelegateProtocol {
    private val doubleTap = UITapGestureRecognizer(this, null)
    private val tap = UITapGestureRecognizer(this, NSSelectorFromString("handleTap:"))
    private val longPress = UILongPressGestureRecognizer(this, NSSelectorFromString("handleLongPress:"))
    private var touched: MKAnnotationView? = null
    private var isLongPressOnPin = false
    private var wasSelected = false

    /** The pin that only looks selected, see [mark]. */
    private var marked: MKAnnotationView? = null

    /** Whether the current touch has picked up a pin. */
    var isDragging = false

    init {
        doubleTap.numberOfTapsRequired = 2u
        // A double tap zooms, so it must not count as a click.
        tap.requireGestureRecognizerToFail(doubleTap)
        // Otherwise a long press of about a second is reported as a click too.
        tap.requireGestureRecognizerToFail(longPress)
        for (recognizer in listOf(doubleTap, tap, longPress)) {
            recognizer.delegate = this
            recognizer.cancelsTouchesInView = false
            mapView.addGestureRecognizer(recognizer)
        }
    }

    @ObjCAction
    fun handleTap(recognizer: UITapGestureRecognizer) {
        val view = touched ?: return engine.onMapTap(recognizer.locationInView(mapView))
        // The callout is part of the pin's view, but outside its bounds.
        val isOnPin = view.pointInside(recognizer.locationInView(view), withEvent = null)
        val annotation = view.annotation as? MarkerAnnotation
        if (wasSelected && isOnPin && annotation != null) engine.onSelectedMarkerTap(annotation)
    }

    @ObjCAction
    fun handleLongPress(recognizer: UILongPressGestureRecognizer) {
        // A pin that is held is being dragged.
        if (recognizer.state != UIGestureRecognizerStateBegan || isLongPressOnPin) return
        engine.onMapLongPress(recognizer.locationInView(mapView))
    }

    /** Remembers what was under the finger before MapKit reacts to it. */
    @ObjCSignatureOverride
    override fun gestureRecognizer(gestureRecognizer: UIGestureRecognizer, shouldReceiveTouch: UITouch): Boolean {
        val views = generateSequence(shouldReceiveTouch.view) { it.superview }
        if (views.any { it is MKUserTrackingButton || it is MKCompassButton || it is UIButton }) return false
        if (gestureRecognizer == longPress) {
            isLongPressOnPin = views.any { (it as? MKAnnotationView)?.annotation is MarkerAnnotation }
        }
        if (gestureRecognizer == tap) {
            touched = views.firstNotNullOfOrNull { view ->
                (view as? MKAnnotationView)?.takeIf { it.annotation is MarkerAnnotation }
            }
            wasSelected = (touched?.annotation as? MarkerAnnotation)?.let(engine::isSelected) == true
            isDragging = false
            unmark()
            touched?.takeIf { it.draggable && !wasSelected }?.let(::mark)
        }
        return true
    }

    /** MapKit drags only a pin that is selected. Selecting it on the map would count as a click. */
    private fun mark(view: MKAnnotationView) {
        view.setSelected(true, animated = false)
        marked = view
    }

    /** Unless MapKit has selected the pin in the meantime. */
    fun unmark() {
        val view = marked ?: return
        marked = null
        val annotation = view.annotation as? MarkerAnnotation
        if (annotation == null || !engine.isSelected(annotation)) view.setSelected(false, animated = false)
    }

    @ObjCSignatureOverride
    override fun gestureRecognizer(
        gestureRecognizer: UIGestureRecognizer,
        shouldRecognizeSimultaneouslyWithGestureRecognizer: UIGestureRecognizer,
    ): Boolean = true

    fun release() {
        mapView.removeGestureRecognizer(tap)
        mapView.removeGestureRecognizer(longPress)
        mapView.removeGestureRecognizer(doubleTap)
        touched = null
        marked = null
    }
}

private fun LatLng.toApple(): CValue<CLLocationCoordinate2D> = CLLocationCoordinate2DMake(latitude, longitude)

/** Null for the invalid coordinates MapKit returns for points beside the map. */
private fun CValue<CLLocationCoordinate2D>.toEasyOrNull(): LatLng? = useContents {
    if (latitude in -90.0..90.0 && longitude in -180.0..180.0) LatLng(latitude, longitude) else null
}

private const val EARTH_CIRCUMFERENCE_METERS = 40_075_016.686

/** Half of the 30 degrees that MapKit's camera sees from top to bottom. */
private val HALF_VIEW = tan(15 * PI / 180)

/** Zoom levels as in Google Maps, where level 0 shows the world 256 points wide. */
internal fun zoomToDistance(zoom: Double, latitude: Double, viewHeight: Double): Double =
    viewHeight * circumferenceAt(latitude) / (TILE_SIZE * 2.0.pow(zoom)) / 2 / HALF_VIEW

internal fun distanceToZoom(distance: Double, latitude: Double, viewHeight: Double): Double =
    log2(viewHeight * circumferenceAt(latitude) / (TILE_SIZE * distance * 2 * HALF_VIEW))

private fun circumferenceAt(latitude: Double) = EARTH_CIRCUMFERENCE_METERS * cos(latitude * PI / 180)
