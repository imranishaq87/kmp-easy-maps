import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

internal enum class Demo(val title: String, val summary: String, val code: String) {
    CAMERA(
        "Camera",
        "Zoom, fly and fit pins",
        "EasyMap(state, markers = listOf(EasyMarker(id, position, title, snippet)))\n" +
            "state.animateTo(camera)\nstate.fitTo(positions)",
    ),
    LOCATION(
        "My location",
        "The blue dot and a zoom to it",
        "EasyMap(state, isMyLocationEnabled = true)",
    ),
    PINS(
        "Pins",
        "Colours or your own image",
        "EasyMarker(id, position, color = PinColor.Green)\n" +
            "EasyMarker(id, position, icon = PinImage(pngBytes))",
    ),
    SHAPES(
        "Lines and areas",
        "Routes, zones and circles",
        "EasyMap(state,\n    polylines = listOf(EasyPolyline(id, points)),\n" +
            "    polygons = listOf(EasyPolygon(id, corners)),\n" +
            "    circles = listOf(EasyCircle(id, center, radiusMeters = 300.0)))",
    ),
    CLUSTERING(
        "Clustering",
        "Many pins as numbers",
        "EasyMap(state, markers = many, clustering = EasyClustering())",
    ),
    APPEARANCE(
        "Map styles",
        "Streets, satellite, dark",
        "EasyMap(state, mapType = EasyMapType.Satellite,\n    colorScheme = EasyColorScheme.Dark)",
    ),
    EVENTS(
        "Taps and drags",
        "Tap, press, move a pin",
        "EasyMap(state, onMapClick = {}, onMarkerClick = {},\n" +
            "    onMapLongClick = {}, onCameraIdle = {},\n    onMarkerDragEnd = { marker, position -> })",
    ),
    ACCESSIBILITY(
        "Screen readers",
        "What TalkBack and VoiceOver find",
        "EasyMap(state,\n    accessibility = MapAccessibility.Summary(\"Our store\"))",
    ),
}

private val lahore = LatLng(31.5204, 74.3587)
private val store = LatLng(31.5304, 74.3587)
private val karachi = LatLng(24.8607, 67.0011)

/** A small shop on an orange circle. */
private val shopImage = PinImage(
    Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAGAAAABgCAYAAADimHc4AAACdUlEQVR42u2d23XtMAhEzaw0kbZSaNq6Zej+5iuxLRAgbQo4lmY0" +
        "gB+HuS6CODmswyLHGOPV5swMAhaB3ZUUOwH0ymTYicBXIsJOBb0KGQbwuUQI8HPXbF028e/r2VI/v0cLNVhF8J+CvYKUKBKsCvBR" +
        "oHuT4U2EZYO/GngPIjxJsCzws4GfJcKLBFsNfjXgZ4jwIEGA/36NHl2erQC/A/AzaphRggB/fu0zShDg55IgwM8lQYCfS4Iyu4hd" +
        "SQgh4A6zO4P/ZI9PVCDAzyVBpJ3cPWuWyRPBv7v3Oyr4yHor5PnCpHKRHWOM3+6URerJJU0Zqafi6Z9Z10wq0kWkhlbLrurpj1bB" +
        "IwI6fkZyNf3MRZz+XBWI05+rAnH6c1VAF1SpCyL9rE9DIv3kpiFSUMcbsRNO/6r1o4AqCogowN1Pf9Q+fmItHjtfqY+pRe7P3Q81" +
        "IDk+Or3eow0l+iige11YpWAUQAqCAAICIICAANrQX9vH7BurN9fPbHvvXludBtztEj+xJgVRAyCA6EDAbs/3qzzzUrdJszsVYFJQ" +
        "txpAGvLHSB0HXu+Sfl6lIFTgi426jn3f4fS/LsKowA8TuqCqXdBfaQgV3Mci7J/ykDCPgbp7sHQfg6/ZHzhZBTOpx7UIn0iC156N" +
        "kWUx4N9N3/Kck3yCEjzBD7kP2JmEiL0pYmT7jiREzZFWlHnBTiREDvFWpI3HDiRET1BXtKlNZxJWjK83DBxyXTS00mOrgxpWW5hg" +
        "4rODiQ82Vhi5YeSGlSFmnph57mRnu+qFlE7xbq+6ZizNT7E0r0xGpkLtJPvwiqnRTvNyr1aPrPPk8R2LP0GcFf8BWheU+nugf6sA" +
        "AAAASUVORK5CYII=",
    ),
    anchorY = 0.5f,
)

/** Scattered around the city, the same every time. */
private val many = List(80) {
    EasyMarker(
        id = "place$it",
        position = LatLng(31.47 + (it * 37 % 80) * 0.0013, 74.30 + (it * 53 % 80) * 0.0015),
        title = "Place ${it + 1}",
    )
}

/** The map with everything that belongs to it: its name above, and what can be tried below. */
@Composable
private fun Page(
    demo: Demo,
    onBack: () -> Unit,
    hint: String,
    map: @Composable (Modifier) -> Unit,
    controls: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val look = LocalLook.current
    val sides = WindowInsets.safeDrawing
    var isCodeShown by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(look.ground)) {
        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(sides.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(
                Modifier.size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = "Back" }
                    .drawBehind {
                        val arrow = Path().apply {
                            moveTo(size.width * 0.57f, size.height * 0.32f)
                            lineTo(size.width * 0.39f, size.height * 0.5f)
                            lineTo(size.width * 0.57f, size.height * 0.68f)
                        }
                        drawPath(arrow, look.ink, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    },
            )
            BasicText(
                demo.title,
                Modifier.weight(1f).padding(horizontal = 4.dp).semantics { heading() },
                style = Title.copy(color = look.ink),
            )
            BasicText(
                if (isCodeShown) "Hide code" else "Show code",
                Modifier.clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { isCodeShown = !isCodeShown }
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                style = Label.copy(color = look.accent),
            )
        }
        if (isCodeShown) {
            BasicText(
                demo.code,
                Modifier.fillMaxWidth()
                    .background(look.card)
                    .horizontalScroll(rememberScrollState())
                    .windowInsetsPadding(sides.only(WindowInsetsSides.Horizontal))
                    .padding(16.dp),
                style = Body.copy(fontSize = 13.sp, lineHeight = 20.sp, fontFamily = FontFamily.Monospace, color = look.ink),
            )
        }
        // Beside the panel and not under it: the logos of Google and Apple have to stay visible.
        Box(Modifier.fillMaxWidth().weight(1f)) { map(Modifier.fillMaxSize()) }
        Column(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(sides.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Always two lines, so that the map keeps its size when the text changes.
            BasicText(hint, style = Body.copy(color = look.soft), minLines = 2)
            controls?.invoke(this)
        }
    }
}

@Composable
internal fun DemoScreen(demo: Demo, requestLocation: (onResult: (Boolean) -> Unit) -> Unit, onBack: () -> Unit) {
    val start = when (demo) {
        Demo.CLUSTERING -> EasyCamera(lahore, zoom = 12.0)
        Demo.SHAPES -> EasyCamera(LatLng(31.5290, 74.3565), zoom = 14.0) // the whole way and the golf course
        else -> EasyCamera(lahore, zoom = 14.0)
    }
    val state = rememberEasyMapState(start)
    val home = EasyMarker("home", lahore, title = "Home", snippet = "Lahore")
    // Its own image, so that the destination does not look like the start.
    val shop = EasyMarker("store", store, title = "Store", snippet = "Open until 6 pm", icon = shopImage)

    @Composable
    fun Page(
        hint: String,
        map: @Composable (Modifier) -> Unit,
        controls: (@Composable ColumnScope.() -> Unit)? = null,
    ) = Page(demo, onBack, hint, map, controls)

    when (demo) {
        Demo.CAMERA -> Page(
            hint = "Move the map by hand or with the buttons. Tap a pin to see its name.",
            map = { EasyMap(state, it, markers = listOf(home, shop)) },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Zoom out", Modifier.weight(1f), state::zoomOut)
                ActionButton("Zoom in", Modifier.weight(1f), state::zoomIn)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Fly to Karachi", Modifier.weight(1f)) { state.animateTo(EasyCamera(karachi, zoom = 11.0)) }
                ActionButton("Show both pins", Modifier.weight(1f)) { state.fitTo(listOf(lahore, store)) }
            }
        }

        Demo.LOCATION -> {
            var isShown by rememberSaveable { mutableStateOf(false) }
            var isRefused by remember { mutableStateOf(false) }
            Page(
                hint = when {
                    isRefused -> "Location is not allowed. You can allow it in the settings of your phone."
                    isShown -> "The map goes to you once. The round button on the map takes you back."
                    else -> "The app asks you before it shows where you are. Then the map goes to you."
                },
                map = { EasyMap(state, it, isMyLocationEnabled = isShown) },
            ) {
                SwitchRow("Show my location", isShown) { isWanted ->
                    if (!isWanted) {
                        isShown = false
                    } else {
                        requestLocation { isAllowed ->
                            isShown = isAllowed
                            isRefused = !isAllowed
                        }
                    }
                }
            }
        }

        Demo.PINS -> {
            var color by remember { mutableStateOf<PinColor?>(PinColor.Green) }
            Page(
                hint = "Choose a colour for the home pin. The store has an image of its own.",
                map = { EasyMap(state, it, markers = listOf(home.copy(color = color), shop)) },
            ) {
                Options(
                    listOf(
                        Option("Red", null, Color(0xFFEA4335)),
                        Option("Green", PinColor.Green, Color(0xFF00C853)),
                        Option("Blue", PinColor.Azure, Color(0xFF0080FF)),
                        Option("Violet", PinColor.Violet, Color(0xFF8000FF)),
                    ),
                    color,
                ) { color = it }
            }
        }

        Demo.SHAPES -> {
            var hasRoute by remember { mutableStateOf(true) }
            var hasAreas by remember { mutableStateOf(true) }
            Page(
                hint = "The way by car from home to the store, a golf course, and 300 metres around the store.",
                map = {
                    EasyMap(
                        state,
                        it,
                        markers = listOf(home, shop),
                        polylines = if (hasRoute) listOf(route) else emptyList(),
                        polygons = if (hasAreas) listOf(golfArea) else emptyList(),
                        circles = if (hasAreas) listOf(delivery) else emptyList(),
                    )
                },
            ) {
                SwitchRow("Route", hasRoute) { hasRoute = it }
                SwitchRow("Golf course and delivery area", hasAreas) { hasAreas = it }
                val links = LocalUriHandler.current
                BasicText(
                    "Route and golf course: © OpenStreetMap",
                    Modifier.clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { links.openUri("https://www.openstreetmap.org/copyright") }
                        .padding(vertical = 14.dp),
                    style = Body.copy(color = LocalLook.current.accent),
                )
            }
        }

        Demo.CLUSTERING -> {
            var isClustering by remember { mutableStateOf(true) }
            Page(
                hint = "80 places. Tap a number to zoom in until its pins come apart.",
                map = { EasyMap(state, it, markers = many, clustering = if (isClustering) EasyClustering() else null) },
            ) {
                SwitchRow("Group close pins", isClustering) { isClustering = it }
            }
        }

        Demo.APPEARANCE -> {
            var type by remember { mutableStateOf(EasyMapType.Normal) }
            var scheme by remember { mutableStateOf(EasyColorScheme.System) }
            Page(
                hint = "System follows the light or dark mode of your phone. Photos have no dark mode.",
                map = { EasyMap(state, it, markers = listOf(home), mapType = type, colorScheme = scheme) },
            ) {
                Options(EasyMapType.entries.map { Option(if (it == EasyMapType.Normal) "Streets" else it.name, it) }, type) { type = it }
                Options(EasyColorScheme.entries.map { Option(it.name, it) }, scheme) { scheme = it }
            }
        }

        Demo.EVENTS -> {
            var position by remember { mutableStateOf(lahore) }
            var message by remember { mutableStateOf("Tap the map or the pin. Press and hold the pin to move it.") }
            Page(
                hint = message,
                map = {
                    EasyMap(
                        state,
                        it,
                        markers = listOf(home.copy(position = position, isDraggable = true)),
                        onMapClick = { place -> message = "You tapped the map at ${place.short()}." },
                        onMarkerClick = { marker -> message = "You tapped the pin ${marker.title}." },
                        onMapLongClick = { place -> message = "You pressed the map at ${place.short()}." },
                        onMarkerDragEnd = { marker, dropped ->
                            position = dropped
                            message = "You moved ${marker.title} to ${dropped.short()}."
                        },
                    )
                },
            )
        }

        Demo.ACCESSIBILITY -> {
            var mode by remember { mutableStateOf<MapAccessibility>(explore) }
            Page(
                hint = when (mode) {
                    explore -> "Screen readers find the map and every pin on it. Turn one on and swipe through."
                    summary -> "Screen readers find one picture with the text: Map of our store in Lahore."
                    else -> "Screen readers skip the map. Use this only if the same facts are beside it."
                },
                map = { EasyMap(state, it, markers = listOf(home, shop), accessibility = mode) },
            ) {
                Options(
                    listOf(Option("Explore", explore), Option("Summary", summary), Option("Hidden", MapAccessibility.Hidden)),
                    mode,
                ) { mode = it }
            }
        }
    }
}

private val explore = MapAccessibility.Interactive(label = "Places in Lahore")
private val summary = MapAccessibility.Summary("Map of our store in Lahore")

private val route = EasyPolyline("route", wayToTheStore, contentDescription = "Way by car from home to the store")
private val golfArea = EasyPolygon(
    "golf",
    golfCourse,
    fillColor = Color(0x552E7D32),
    strokeColor = Color(0xFF2E7D32),
    contentDescription = "Golf course",
)
private val delivery = EasyCircle("delivery", store, 300.0, contentDescription = "Delivery radius, 300 metres")

private fun LatLng.short() = "${(latitude * 10_000).toInt() / 10_000.0}, ${(longitude * 10_000).toInt() / 10_000.0}"
