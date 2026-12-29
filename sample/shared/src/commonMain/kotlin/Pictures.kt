import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType

// Drawn here, so that the menu needs no files and no network. Every picture is a sheet of 170 by 96,
// scaled to fill its place.
private const val WIDE = 170f
private const val HIGH = 96f

private val Blue = Color(0xFF1A73E8)
private val Green = Color(0xFF2E9E4F)
private val Violet = Color(0xFF7B4BD8)
private val Orange = Color(0xFFF08A24)

/** A made-up town. Decoration, so it says nothing to screen readers. */
@Composable
internal fun TownPicture(modifier: Modifier) {
    val look = LocalLook.current
    Canvas(modifier) {
        sheet {
            town(look)
            // Lower, as the menu has a button above it.
            translate(top = 24f) {
                route()
                pin(48f, 44f, 6f, Violet)
                pin(121f, 41f, 6f, Green)
                pin(84f, 58f, 9f, PinRed)
            }
        }
    }
}

/** What a demo shows, as a small drawing. */
@Composable
internal fun DemoPicture(demo: Demo, modifier: Modifier) {
    val look = LocalLook.current
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        sheet {
            town(look)
            when (demo) {
                Demo.CAMERA -> {
                    pin(58f, 56f, 9f, PinRed)
                    pin(112f, 74f, 9f, PinRed)
                }

                Demo.LOCATION -> {
                    drawCircle(Blue.copy(alpha = 0.22f), 28f, Offset(85f, 50f))
                    drawCircle(Color.White, 9.5f, Offset(85f, 50f))
                    drawCircle(Blue, 7f, Offset(85f, 50f))
                }

                Demo.PINS -> {
                    pin(42f, 66f, 9f, Green)
                    pin(85f, 56f, 9f, Violet)
                    drawCircle(Color.White, 13f, Offset(128f, 52f))
                    drawCircle(Orange, 11f, Offset(128f, 52f))
                    drawRect(Color.White, Offset(122f, 50f), Size(12f, 8f))
                    drawPath(shape(120f to 50f, 123f to 45f, 133f to 45f, 136f to 50f), Color.White)
                }

                Demo.SHAPES -> {
                    val area = shape(22f to 70f, 34f to 30f, 66f to 38f, 60f to 78f)
                    drawPath(area, Green.copy(alpha = 0.35f))
                    drawPath(area, Green, style = Stroke(2.5f, join = StrokeJoin.Round))
                    drawCircle(Blue.copy(alpha = 0.2f), 25f, Offset(126f, 48f))
                    drawCircle(Blue, 25f, Offset(126f, 48f), style = Stroke(2.5f))
                    route()
                }

                Demo.CLUSTERING -> {
                    badge("12", 48f, 38f, 15f, measurer)
                    badge("5", 96f, 66f, 11f, measurer)
                    badge("31", 131f, 36f, 18f, measurer)
                }

                Demo.APPEARANCE -> {
                    val night = shape(104f to -40f, 260f to -40f, 260f to 140f, 62f to 140f)
                    clipPath(night) { town(if (look === NightLook) DayLook else NightLook) }
                    pin(85f, 62f, 9f, PinRed)
                }

                Demo.EVENTS -> {
                    drawOval(Color.Black.copy(alpha = 0.18f), Offset(39f, 67f), Size(12f, 5f))
                    val way = Path().apply {
                        moveTo(45f, 68f)
                        quadraticTo(74f, 22f, 112f, 56f)
                    }
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                    drawPath(way, look.ink, style = Stroke(2.5f, cap = StrokeCap.Round, pathEffect = dashes))
                    drawCircle(PinRed.copy(alpha = 0.25f), 14f, Offset(114f, 62f))
                    pin(114f, 62f, 10f, PinRed)
                }

                Demo.ACCESSIBILITY -> {
                    pin(62f, 66f, 9f, PinRed)
                    drawRoundRect(look.ink, Offset(44f, 32f), Size(36f, 40f), CornerRadius(5f), Stroke(3f))
                    drawRoundRect(look.ink, Offset(92f, 34f), Size(52f, 28f), CornerRadius(8f))
                    drawPath(shape(94f to 44f, 85f to 50f, 94f to 55f), look.ink)
                    drawRoundRect(look.ground, Offset(100f, 42f), Size(36f, 4f), CornerRadius(2f))
                    drawRoundRect(look.ground, Offset(100f, 50f), Size(24f, 4f), CornerRadius(2f))
                }
            }
        }
    }
}

private fun DrawScope.sheet(draw: DrawScope.() -> Unit) {
    val scale = maxOf(size.width / WIDE, size.height / HIGH)
    withTransform({
        clipRect()
        translate((size.width - WIDE * scale) / 2, (size.height - HIGH * scale) / 2)
        scale(scale, scale, Offset.Zero)
    }) { draw() }
}

private fun DrawScope.town(look: Look) {
    val all = Offset(-200f, -200f)
    drawRect(look.land, all, Size(600f, 600f))
    for ((x, y) in listOf(12f to 8f, 40f to 8f, 98f to 20f, 12f to 78f, 70f to 74f, 98f to 76f, 128f to 76f)) {
        drawRoundRect(look.block, Offset(x, y), Size(20f, 13f), CornerRadius(2f))
    }
    drawPath(
        Path().apply {
            moveTo(66f, 6f)
            cubicTo(82f, 0f, 98f, 4f, 94f, 20f)
            cubicTo(92f, 32f, 76f, 34f, 68f, 26f)
            close()
        },
        look.park,
    )
    drawPath(
        Path().apply {
            moveTo(150f, -40f)
            cubicTo(132f, 10f, 168f, 34f, 152f, 62f)
            cubicTo(142f, 80f, 158f, 100f, 150f, 150f)
        },
        look.water,
        style = Stroke(17f),
    )
    val streets = listOf(
        Offset(-20f, 28f) to Offset(200f, 16f),
        Offset(-20f, 70f) to Offset(200f, 72f),
        Offset(36f, -40f) to Offset(30f, 150f),
        Offset(92f, -40f) to Offset(94f, 150f),
    )
    for ((from, to) in streets) drawLine(look.road, from, to, 3f)
    drawPath(
        Path().apply {
            moveTo(-20f, 56f)
            cubicTo(40f, 40f, 70f, 62f, 110f, 48f)
            cubicTo(140f, 38f, 170f, 52f, 210f, 40f)
        },
        look.road,
        style = Stroke(6.5f),
    )
}

/** The tip is at the given place. */
private fun DrawScope.pin(x: Float, y: Float, radius: Float, color: Color) {
    drawOval(Color.Black.copy(alpha = 0.18f), Offset(x - radius * 0.6f, y - radius * 0.2f), Size(radius * 1.2f, radius * 0.4f))
    val middle = y - radius * 2.1f
    drawPath(
        Path().apply {
            moveTo(x, y)
            cubicTo(x - radius * 0.3f, y - radius * 0.8f, x - radius, middle + radius * 0.8f, x - radius, middle)
            cubicTo(x - radius, middle - radius * 1.33f, x + radius, middle - radius * 1.33f, x + radius, middle)
            cubicTo(x + radius, middle + radius * 0.8f, x + radius * 0.3f, y - radius * 0.8f, x, y)
            close()
        },
        color,
    )
    drawCircle(Color.White, radius * 0.38f, Offset(x, middle))
}

private fun DrawScope.route() {
    val way = Path().apply {
        moveTo(48f, 44f)
        cubicTo(52f, 60f, 70f, 58f, 84f, 58f)
        cubicTo(104f, 58f, 104f, 42f, 121f, 41f)
    }
    drawPath(way, Color.White, style = Stroke(5.5f, cap = StrokeCap.Round))
    drawPath(way, Blue, style = Stroke(3.5f, cap = StrokeCap.Round))
}

private fun DrawScope.badge(text: String, x: Float, y: Float, radius: Float, measurer: TextMeasurer) {
    drawCircle(Color.White, radius, Offset(x, y))
    drawCircle(Blue, radius - 2f, Offset(x, y))
    // In the units of the sheet, whatever text size the user has set.
    val size = TextUnit(radius * 0.95f / density / fontScale, TextUnitType.Sp)
    val number = measurer.measure(text, TextStyle(color = Color.White, fontSize = size, fontWeight = FontWeight.Bold))
    drawText(number, topLeft = Offset(x - number.size.width / 2f, y - number.size.height / 2f))
}

private fun shape(vararg corners: Pair<Float, Float>) = Path().apply {
    corners.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
    close()
}
