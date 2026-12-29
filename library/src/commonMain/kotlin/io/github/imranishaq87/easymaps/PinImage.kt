package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * An image of your own as a pin, such as a shop's logo.
 *
 * Screen readers do not describe the image. Say what it means in the marker's title or content
 * description.
 *
 * @property data The bytes of a PNG or JPEG file, for example from `Res.readBytes` of Compose
 * resources. Do not change the array afterwards. If the data cannot be read as an image, the marker
 * is shown as the platform's pin, in its [EasyMarker.color], and a line is written to the log.
 * @property width How wide the pin is on the map. The height keeps the shape of the image.
 * @property anchorX Which point of the image stands on the marker's position, from 0 at the left to 1
 * at the right.
 * @property anchorY From 0 at the top to 1 at the bottom. By default the bottom centre stands on the
 * position, as with a pin. For a round badge use 0.5.
 */
@Immutable
public class PinImage(
    public val data: ByteArray,
    public val width: Dp = 40.dp,
    public val anchorX: Float = 0.5f,
    public val anchorY: Float = 1f,
) {
    init {
        require(width > 0.dp) { "The width of a pin must be above 0, but is $width" }
        require(anchorX in 0f..1f && anchorY in 0f..1f) { "An anchor must be from 0 to 1" }
    }

    private val hash = data.contentHashCode()

    override fun equals(other: Any?): Boolean = this === other ||
        other is PinImage && hash == other.hash && width == other.width && anchorX == other.anchorX &&
        anchorY == other.anchorY && data.contentEquals(other.data)

    override fun hashCode(): Int = 31 * hash + width.hashCode()
}
