package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Immutable

/**
 * A pin on the map.
 *
 * Give every marker a [title] or a [contentDescription]. Without both, a screen reader user finds a
 * pin but not what it stands for. That includes what a [color] means: screen readers do not say it.
 *
 * @property id Identifies the marker when the list changes. It must be unique within one map.
 * @property title Shown in the platform's callout when the marker is tapped. Without it there is no callout.
 * @property snippet A second line in the callout. Shown only together with [title].
 * @property contentDescription What screen readers say for this marker. By default the title and the
 * snippet. Set it when these do not say enough, such as "Main Street store, open until 6 pm".
 * @property color The colour of the pin. Without it the pin has the platform's own red.
 * @property isDraggable Whether the user can move the pin: press and hold it, then drag. Keep the new
 * position from `onMarkerDragEnd` of [EasyMap], or the next change of the map puts the pin back. A
 * screen reader user cannot drag, so offer another way to move it.
 * @property icon An image of your own instead of the platform's pin. [color] is then used
 * only if the image cannot be read.
 */
@Immutable
public data class EasyMarker(
    val id: String,
    val position: LatLng,
    val title: String? = null,
    val snippet: String? = null,
    val contentDescription: String? = null,
    val color: PinColor? = null,
    val icon: PinImage? = null,
    val isDraggable: Boolean = false,
)

/**
 * The colour of a pin, as a hue. Black, white, grey, dark and pale colours are not possible, because
 * Google's pin takes only a hue.
 *
 * The same hue looks a little different on Google's and on Apple's pin.
 *
 * @property hue The angle on the colour wheel in degrees: 0 is red, 120 green and 240 blue. From 0
 * up to, but not including, 360.
 */
@Immutable
public data class PinColor(val hue: Float) {
    init {
        require(hue >= 0f && hue < 360f) { "The hue of a pin must be from 0 up to 360, but is $hue" }
    }

    public companion object {
        public val Red: PinColor = PinColor(0f)
        public val Orange: PinColor = PinColor(30f)
        public val Yellow: PinColor = PinColor(60f)
        public val Green: PinColor = PinColor(120f)
        public val Cyan: PinColor = PinColor(180f)
        public val Azure: PinColor = PinColor(210f)
        public val Blue: PinColor = PinColor(240f)
        public val Violet: PinColor = PinColor(270f)
        public val Magenta: PinColor = PinColor(300f)
        public val Rose: PinColor = PinColor(330f)
    }
}
