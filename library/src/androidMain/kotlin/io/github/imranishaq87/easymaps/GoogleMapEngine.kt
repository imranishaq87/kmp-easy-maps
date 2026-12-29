package io.github.imranishaq87.easymaps

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.provider.Settings
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.MapColorScheme
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.gms.maps.model.RoundCap
import kotlin.math.roundToInt
import com.google.android.gms.maps.model.LatLng as GoogleLatLng

internal class GoogleMapEngine(
    private val map: GoogleMap,
    private val mapView: MapView,
    private val listener: MapEngineListener,
) : MapEngine {
    private class Entry(val marker: Marker, val spec: MarkerSpec)

    private val entries = HashMap<String, Entry>()

    /** Whether markers came or went since the camera last stopped. */
    private var haveMarkersChanged = false

    /**
     * When markers change while the camera moves, Google's SDK often leaves all of them out of the
     * accessibility tree. Setting the position of one, even to the same place, brings them all back.
     */
    private val refreshAccessibility = Runnable {
        if (!mapView.isAttachedToWindow) return@Runnable
        haveMarkersChanged = false
        entries.values.firstOrNull()?.marker?.let { it.position = it.position }
    }

    /** How to take each shape away again. */
    private val shapes = HashMap<String, () -> Unit>()
    private var shownScheme: Int? = null
    private var insets = MapInsets()

    /** So that markers with the same image share it. */
    private val icons = HashMap<PinImage, BitmapDescriptor>()
    private val polylines = HashMap<String, Polyline>()

    init {
        // Its buttons leave the app, and iOS has nothing like it.
        map.uiSettings.isMapToolbarEnabled = false
        // Pinching is not possible with TalkBack, and not for everyone without it.
        map.uiSettings.isZoomControlsEnabled = true
        map.setOnCameraMoveListener {
            mapView.removeCallbacks(refreshAccessibility)
            val position = map.cameraPosition
            listener.onCameraMoved(EasyCamera(position.target.toEasy(), position.zoom.toDouble().coerceIn(0.0, MAX_ZOOM)))
        }
        map.setOnMapClickListener { listener.onMapClick(it.toEasy()) }
        map.setOnMapLongClickListener { listener.onMapLongClick(it.toEasy()) }
        map.setOnCameraIdleListener {
            if (haveMarkersChanged) mapView.postDelayed(refreshAccessibility, REFRESH_DELAY_MILLIS)
            listener.onCameraIdle()
        }
        map.setOnMarkerDragListener(object : GoogleMap.OnMarkerDragListener {
            override fun onMarkerDragStart(marker: Marker) = Unit

            override fun onMarkerDrag(marker: Marker) = Unit

            override fun onMarkerDragEnd(marker: Marker) {
                val id = marker.tag as String
                val position = marker.position.toEasy()
                entries[id]?.let { entries[id] = Entry(marker, it.spec.copy(position = position)) }
                listener.onMarkerDragEnd(id, position)
            }
        })
        map.setOnMarkerClickListener { marker ->
            val id = marker.tag as String
            if (entries[id]?.spec?.title != null) marker.showInfoWindow()
            listener.onMarkerClick(id)
            true // Otherwise the camera moves to the marker, unlike on iOS.
        }
    }

    override val size: DpSize
        get() {
            val density = mapView.resources.displayMetrics.density
            return DpSize(
                (mapView.width / density).dp - insets.left - insets.right,
                (mapView.height / density).dp - insets.top - insets.bottom,
            )
        }

    override fun setInsets(insets: MapInsets) {
        if (this.insets == insets) return
        this.insets = insets
        val density = mapView.resources.displayMetrics.density
        fun px(length: Dp) = (length.value * density).roundToInt()
        val camera = map.cameraPosition
        map.setPadding(px(insets.left), px(insets.top), px(insets.right), px(insets.bottom))
        map.moveCamera(CameraUpdateFactory.newCameraPosition(camera))
    }

    override fun moveTo(camera: EasyCamera, isAnimated: Boolean, isNorthUp: Boolean) {
        val target = camera.target.toGoogle()
        val zoom = camera.zoom.toFloat()
        val update = if (isNorthUp) {
            CameraUpdateFactory.newCameraPosition(CameraPosition(target, zoom, 0f, 0f))
        } else {
            CameraUpdateFactory.newLatLngZoom(target, zoom)
        }
        if (isAnimated && areAnimationsOn()) map.animateCamera(update) else map.moveCamera(update)
    }

    private fun areAnimationsOn() =
        Settings.Global.getFloat(mapView.context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

    override fun canDraw(image: PinImage): Boolean {
        val isReadable = descriptorOf(image) != null
        if (!isReadable) Log.w("EasyMaps", brokenImageMessage(image))
        return isReadable
    }

    override fun addMarker(marker: MarkerSpec) {
        val options = MarkerOptions()
            .position(marker.position.toGoogle())
            .title(marker.title)
            .snippet(marker.snippet)
            .contentDescription(marker.accessibilityLabel)
            .icon(marker.descriptor())
            .draggable(marker.isDraggable)
        options.anchor(marker.anchorX, marker.anchorY)
        val added = map.addMarker(options) ?: return
        added.tag = marker.id
        entries[marker.id] = Entry(added, marker)
        haveMarkersChanged = true
    }

    override fun updateMarker(marker: MarkerSpec) {
        val old = entries[marker.id] ?: return addMarker(marker)
        val isCalloutShown = old.marker.isInfoWindowShown
        if (old.spec.accessibilityLabel != marker.accessibilityLabel) {
            // The SDK takes the content description only when a marker is created.
            removeMarker(marker.id)
            addMarker(marker)
        } else {
            old.marker.position = marker.position.toGoogle()
            old.marker.title = marker.title
            old.marker.snippet = marker.snippet
            old.marker.isDraggable = marker.isDraggable
            if (old.spec.color != marker.color || old.spec.icon != marker.icon || old.spec.count != marker.count) {
                // Null brings back Google's own pin.
                old.marker.setIcon(marker.descriptor())
                old.marker.setAnchor(marker.anchorX, marker.anchorY)
            }
            entries[marker.id] = Entry(old.marker, marker)
        }
        if (!isCalloutShown) return
        val current = entries[marker.id]?.marker ?: return
        if (marker.title != null) current.showInfoWindow() else current.hideInfoWindow()
    }

    /** A group is a round badge, centred on its place. */
    private val MarkerSpec.anchorX get() = icon?.anchorX ?: 0.5f
    private val MarkerSpec.anchorY get() = icon?.anchorY ?: if (count != null) 0.5f else 1f

    private fun badge(count: Int): BitmapDescriptor {
        val density = mapView.resources.displayMetrics.density
        val side = (40 * density).roundToInt()
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val centre = side / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.WHITE
        canvas.drawCircle(centre, centre, centre, paint)
        paint.color = CLUSTER_COLOR
        canvas.drawCircle(centre, centre, centre - 2 * density, paint)
        paint.color = Color.WHITE
        paint.textSize = 15 * density
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(count.toString(), centre, centre - (paint.ascent() + paint.descent()) / 2, paint)
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun MarkerSpec.descriptor(): BitmapDescriptor? =
        count?.let(::badge)
            ?: icon?.let(::descriptorOf)
            ?: color?.let { BitmapDescriptorFactory.defaultMarker(it.hue) }

    private fun descriptorOf(image: PinImage): BitmapDescriptor? =
        icons[image] ?: image.toDescriptor()?.also { icons[image] = it }

    private fun PinImage.toDescriptor(): BitmapDescriptor? {
        val image = BitmapFactory.decodeByteArray(data, 0, data.size) ?: return null
        val wide = (width.value * mapView.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)
        val high = (wide * image.height / image.width).coerceAtLeast(1)
        return BitmapDescriptorFactory.fromBitmap(Bitmap.createScaledBitmap(image, wide, high, true))
    }

    override fun removeMarker(id: String) {
        entries.remove(id)?.marker?.remove()
        haveMarkersChanged = true
    }

    override fun addPolyline(polyline: PolylineSpec) {
        // Rounded as MapKit draws its lines.
        val options = PolylineOptions()
            .addAll(polyline.points.map { it.toGoogle() })
            .color(polyline.color.toArgb())
            .width(polyline.pixels())
            .jointType(JointType.ROUND)
            .startCap(RoundCap())
            .endCap(RoundCap())
        polylines[polyline.id] = map.addPolyline(options)
    }

    override fun updatePolyline(polyline: PolylineSpec) {
        val line = polylines[polyline.id] ?: return addPolyline(polyline)
        line.points = polyline.points.map { it.toGoogle() }
        line.color = polyline.color.toArgb()
        line.width = polyline.pixels()
    }

    override fun removePolyline(id: String) {
        polylines.remove(id)?.remove()
    }

    override fun addShape(shape: ShapeSpec) {
        val width = shape.strokeWidth.value * mapView.resources.displayMetrics.density
        shapes[shape.id] = when (val geometry = shape.geometry) {
            is ShapeSpec.Area -> map.addPolygon(
                PolygonOptions()
                    .addAll(geometry.points.map { it.toGoogle() })
                    .fillColor(shape.fillColor.toArgb())
                    .strokeColor(shape.strokeColor.toArgb())
                    .strokeWidth(width)
                    .zIndex(SHAPE_Z),
            ).let { added -> added::remove }

            is ShapeSpec.Circle -> map.addCircle(
                CircleOptions()
                    .center(geometry.center.toGoogle())
                    .radius(geometry.radiusMeters)
                    .fillColor(shape.fillColor.toArgb())
                    .strokeColor(shape.strokeColor.toArgb())
                    .strokeWidth(width)
                    .zIndex(SHAPE_Z),
            ).let { added -> added::remove }
        }
    }

    override fun updateShape(shape: ShapeSpec) {
        removeShape(shape.id)
        addShape(shape)
    }

    override fun removeShape(id: String) {
        shapes.remove(id)?.invoke()
    }

    /** Google takes the width of a line in pixels. */
    private fun PolylineSpec.pixels() = width.value * mapView.resources.displayMetrics.density

    /** Google's button to go there comes with it. */
    @SuppressLint("MissingPermission") // Checked here. The app declares and asks for it.
    @Suppress("DEPRECATION") // Its successor is another library, for the same position as the dot has.
    override fun setMyLocation(isEnabled: Boolean) {
        val isShown = isEnabled && hasLocationPermission()
        if (map.isMyLocationEnabled == isShown) return
        map.setOnMyLocationChangeListener(
            if (isShown) {
                GoogleMap.OnMyLocationChangeListener {
                    map.setOnMyLocationChangeListener(null)
                    listener.onMyLocationFound(LatLng(it.latitude, it.longitude))
                }
            } else {
                null
            },
        )
        map.isMyLocationEnabled = isShown
    }

    private fun hasLocationPermission() =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .any { mapView.context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    override fun setAppearance(type: EasyMapType, colorScheme: EasyColorScheme) {
        val mapType = when (type) {
            EasyMapType.Normal -> GoogleMap.MAP_TYPE_NORMAL
            EasyMapType.Satellite -> GoogleMap.MAP_TYPE_SATELLITE
            EasyMapType.Hybrid -> GoogleMap.MAP_TYPE_HYBRID
        }
        if (map.mapType != mapType) map.mapType = mapType
        val scheme = when (colorScheme) {
            EasyColorScheme.System -> MapColorScheme.FOLLOW_SYSTEM
            EasyColorScheme.Light -> MapColorScheme.LIGHT
            EasyColorScheme.Dark -> MapColorScheme.DARK
        }
        // The SDK has no way to read it back.
        if (scheme != shownScheme) {
            map.setMapColorScheme(scheme)
            shownScheme = scheme
        }
    }

    override fun setGestures(isScrollEnabled: Boolean, isZoomEnabled: Boolean) {
        map.uiSettings.isScrollGesturesEnabled = isScrollEnabled
        map.uiSettings.isZoomGesturesEnabled = isZoomEnabled
    }

    override fun setAccessibilityLabel(label: String?) = map.setContentDescription(label)
}

/** Below the lines, which are at 0. */
private const val SHAPE_Z = -1f

/** Right after the camera stops, the SDK sometimes ignores the refresh. */
private const val REFRESH_DELAY_MILLIS = 500L

private const val CLUSTER_COLOR = 0xFF1A73E8.toInt()

private fun LatLng.toGoogle() = GoogleLatLng(latitude, longitude)

private fun GoogleLatLng.toEasy() = LatLng(latitude, longitude)
