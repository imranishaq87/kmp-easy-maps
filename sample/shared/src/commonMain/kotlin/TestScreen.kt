import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.imranishaq87.easymaps.EasyCamera
import io.github.imranishaq87.easymaps.EasyCircle
import io.github.imranishaq87.easymaps.EasyClustering
import io.github.imranishaq87.easymaps.EasyColorScheme
import io.github.imranishaq87.easymaps.EasyMap
import io.github.imranishaq87.easymaps.EasyMapType
import io.github.imranishaq87.easymaps.EasyMarker
import io.github.imranishaq87.easymaps.EasyPolygon
import io.github.imranishaq87.easymaps.EasyPolyline
import io.github.imranishaq87.easymaps.LatLng
import io.github.imranishaq87.easymaps.MapAccessibility
import io.github.imranishaq87.easymaps.PinColor
import io.github.imranishaq87.easymaps.PinImage
import io.github.imranishaq87.easymaps.rememberEasyMapState
import kotlin.io.encoding.Base64

private val home = LatLng(31.5204, 74.3587)
private val karachi = LatLng(24.8607, 67.0011)

/** East of the straight way, so that the pins do not cover it. */
private val route = listOf(home, LatLng(31.5254, 74.3637), LatLng(31.5304, 74.3587))

/** A cyan square, which nothing on the map looks like. */
internal val square = PinImage(
    Base64.decode("iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAIAAAD8GO2jAAAAKElEQVR42u3NQQEAAAQEsKN/Z0rw2wqsMpNPnWcCgUAgEAgEAoHgygK0XAI+ncEECQAAAABJRU5ErkJggg=="),
    anchorY = 0.5f,
)

private val area = EasyPolygon(
    id = "area",
    points = listOf(LatLng(31.517, 74.345), LatLng(31.517, 74.353), LatLng(31.524, 74.349)),
    fillColor = Color.Magenta,
    contentDescription = "Delivery area",
)
private val radius = EasyCircle(
    id = "radius",
    center = LatLng(31.520, 74.368),
    radiusMeters = 400.0,
    fillColor = Color.Cyan,
    contentDescription = "Delivery radius",
)

private enum class Screen { MAP, SUMMARY, HIDDEN, OVERLAY, CARD }

/** Every feature on one screen. The accessibility tests on both platforms look at this. */
@Composable
internal fun TestScreen() {
    var screen by remember { mutableStateOf(Screen.MAP) }
    var isOpen by remember { mutableStateOf(true) }
    var isRecoloured by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var routeStep by remember { mutableStateOf(0) }
    var hasImage by remember { mutableStateOf(false) }
    var mapType by remember { mutableStateOf(EasyMapType.Normal) }
    var isDark by remember { mutableStateOf(false) }
    var homePosition by remember { mutableStateOf(home) }
    var event by remember { mutableStateOf("none") }
    var idles by remember { mutableStateOf(0) }
    var isClustering by remember { mutableStateOf(false) }
    var hasShapes by remember { mutableStateOf(false) }
    var taps by remember { mutableStateOf(0) }
    var last by remember { mutableStateOf("none") }
    var pressed by remember { mutableStateOf(0) }
    val state = rememberEasyMapState(EasyCamera(home, zoom = 14.0))

    val markers = listOf(
        EasyMarker(
            id = "home",
            position = homePosition,
            isDraggable = !isClustering,
            title = "Home",
            snippet = "Lahore",
            color = if (isRecoloured) PinColor.Violet else null,
            icon = if (hasImage) square else null,
        ),
        EasyMarker(
            id = "store",
            position = LatLng(31.5304, 74.3587),
            contentDescription = if (isOpen) "Store, open" else "Store, closed",
            color = if (isOpen) PinColor.Green else PinColor.Orange,
        ),
    )
    // Blue, then magenta with another description, then gone.
    val polylines = when (routeStep) {
        0 -> listOf(EasyPolyline("route", route, contentDescription = "Route to the store"))
        1 -> listOf(EasyPolyline("route", route, Color.Magenta, width = 6.dp, contentDescription = "New route to the store"))
        else -> emptyList()
    }
    val seenTaps = taps // a plain value, so that an outdated handler would count wrong

    @Composable
    fun Map(accessibility: MapAccessibility, modifier: Modifier) = EasyMap(
        state = state,
        modifier = modifier,
        markers = markers,
        polylines = polylines,
        polygons = if (hasShapes) listOf(area) else emptyList(),
        circles = if (hasShapes) listOf(radius) else emptyList(),
        clustering = if (isClustering) EasyClustering() else null,
        isMyLocationEnabled = isLocating,
        mapType = mapType,
        colorScheme = if (isDark) EasyColorScheme.Dark else EasyColorScheme.Light,
        accessibility = accessibility,
        onMapClick = { taps = seenTaps + 1 },
        onMarkerClick = { last = it.id + (if (last == it.id) "+" else "") },
        onMapLongClick = { event = "long press" },
        onCameraIdle = { idles++ },
        onMarkerDragEnd = { marker, position ->
            homePosition = position
            event = "dragged " + marker.id
        },
    )

    Column(Modifier.fillMaxSize().background(Color.White).padding(top = 60.dp)) {
        FlowRow {
            for (it in Screen.entries) Button(it.name) { screen = it }
            Button("TOGGLE STORE") { isOpen = !isOpen }
            Button("ZOOM IN", state::zoomIn)
            Button("ZOOM OUT", state::zoomOut)
            Button("FLY") { state.animateTo(EasyCamera(karachi, zoom = 10.0)) }
            Button("FIT") { state.fitTo(markers.map { it.position }) }
            Button("RECOLOUR HOME") { isRecoloured = !isRecoloured }
            Button("NEXT ROUTE") { routeStep = (routeStep + 1) % 3 }
            Button("MY LOCATION") { isLocating = !isLocating }
            Button("PIN IMAGE") { hasImage = !hasImage }
            Button("CLUSTER") { isClustering = !isClustering }
            Button("SHAPES") { hasShapes = !hasShapes }
            Button("DARK") { isDark = !isDark }
            Button("SATELLITE") {
                mapType = if (mapType == EasyMapType.Normal) EasyMapType.Satellite else EasyMapType.Normal
            }
        }
        val zoom = (state.camera.zoom * 10 + 0.5).toInt() / 10.0
        BasicText("event=$event idle=${idles > 0}")
        BasicText("${state.status} screen=$screen taps=$taps last=$last pressed=$pressed zoom=$zoom")

        when (screen) {
            // One call, so that the accessibility of an existing map changes.
            Screen.MAP, Screen.SUMMARY, Screen.HIDDEN -> Map(
                accessibility = when (screen) {
                    Screen.SUMMARY -> MapAccessibility.Summary("Map of our store in Lahore")
                    Screen.HIDDEN -> MapAccessibility.Hidden
                    else -> MapAccessibility.Interactive(label = "Places in Lahore")
                },
                modifier = Modifier.fillMaxSize(),
            )

            Screen.OVERLAY -> Box {
                Map(MapAccessibility.Interactive(), Modifier.fillMaxSize())
                Button("OVER THE MAP", Modifier.background(Color.White)) { pressed++ }
            }

            Screen.CARD -> Column(Modifier.clickable { pressed++ }) {
                BasicText("Card title", Modifier.padding(16.dp))
                Map(MapAccessibility.Interactive(), Modifier.fillMaxWidth().height(300.dp))
            }
        }
    }
}

@Composable
private fun Button(text: String, onClick: () -> Unit) = Button(text, Modifier, onClick)

@Composable
private fun Button(text: String, modifier: Modifier, onClick: () -> Unit) =
    BasicText("[$text]", modifier.clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp))
