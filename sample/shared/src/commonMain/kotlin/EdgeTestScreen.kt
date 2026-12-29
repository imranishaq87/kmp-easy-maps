import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import io.github.imranishaq87.easymaps.EasyMap
import io.github.imranishaq87.easymaps.EasyMarker
import io.github.imranishaq87.easymaps.LatLng
import io.github.imranishaq87.easymaps.PinColor
import io.github.imranishaq87.easymaps.PinImage
import io.github.imranishaq87.easymaps.rememberEasyMapState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

private val shop = LatLng(31.5204, 74.3587)

/** Not the bytes of an image, as from a server that answers with an error page. */
private val brokenImage = PinImage("<html>Not found</html>".encodeToByteArray(), anchorY = 0.5f)

/** As from a server that answers with nothing. */
private val emptyImage = PinImage(ByteArray(0), anchorY = 0.5f)

/** Stands on its position with its lower left corner. */
private val cornerImage = PinImage(square.data, anchorX = 0f, anchorY = 1f)

/** What can go wrong in an app. The tests on both platforms look at this. */
@Composable
internal fun EdgeTestScreen() {
    var icon by remember { mutableStateOf<PinImage?>(brokenImage) }
    var position by remember { mutableStateOf(shop) }
    var drops by remember { mutableStateOf(0) }
    var clicks by remember { mutableStateOf(0) }
    val state = rememberEasyMapState(EasyCamera(shop, zoom = 14.0))
    var isFullScreen by remember { mutableStateOf(false) }
    if (isFullScreen) return FullScreenMap()
    Column(Modifier.fillMaxSize().background(Color.White).padding(top = 60.dp)) {
        Row {
            ImageButton("[BROKEN IMAGE]") { icon = brokenImage }
            ImageButton("[GOOD IMAGE]") { icon = square }
            ImageButton("[CORNER IMAGE]") { icon = cornerImage }
        }
        Row {
            ImageButton("[EMPTY IMAGE]") { icon = emptyImage }
            ImageButton("[FULL SCREEN]") { isFullScreen = true }
        }
        val image = when (icon) {
            square -> "good"
            cornerImage -> "corner"
            emptyImage -> "empty"
            else -> "broken"
        }
        BasicText("${state.status} image=$image")
        BasicText("drops=$drops clicks=$clicks moved=${pointsEast(position)},${pointsSouth(position)}")
        EasyMap(
            state = state,
            modifier = Modifier.fillMaxSize(),
            markers = listOf(
                EasyMarker("shop", position, title = "Shop", color = PinColor.Green, icon = icon, isDraggable = true),
            ),
            onMarkerClick = { clicks++ },
            onMarkerDragEnd = { _, newPosition ->
                position = newPosition
                drops++
            },
        )
    }
}

/** Reaches under the bars of the system. The buttons on the map must not. */
@Composable
private fun FullScreenMap() = EasyMap(
    state = rememberEasyMapState(EasyCamera(shop, zoom = 14.0)),
    modifier = Modifier.fillMaxSize(),
    markers = listOf(EasyMarker("shop", shop, title = "Shop")),
    isMyLocationEnabled = true,
)

/** How far the marker was moved, in points on the screen at the zoom of this map. */
private fun pointsEast(position: LatLng) = ((position.longitude - shop.longitude) * POINTS_PER_DEGREE).roundToInt()

private fun pointsSouth(position: LatLng) =
    ((shop.latitude - position.latitude) * POINTS_PER_DEGREE / cos(shop.latitude * PI / 180)).roundToInt()

private const val POINTS_PER_DEGREE = 256 * 16384 / 360.0 // at zoom 14

@Composable
private fun ImageButton(text: String, onClick: () -> Unit) =
    BasicText(text, Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp))
