import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The colours of a printed city map, by day and by night. */
@Immutable
internal class Look(
    val ground: Color,
    val card: Color,
    val quiet: Color,
    val ink: Color,
    val soft: Color,
    val accent: Color,
    val onAccent: Color,
    val land: Color,
    val water: Color,
    val park: Color,
    val road: Color,
    val block: Color,
)

internal val DayLook = Look(
    ground = Color(0xFFFFFFFF),
    card = Color(0xFFF3F4F0),
    quiet = Color(0xFFE6E8E1),
    ink = Color(0xFF17212B),
    soft = Color(0xFF52606B),
    accent = Color(0xFF155FB8),
    onAccent = Color.White,
    land = Color(0xFFEFEDE3),
    water = Color(0xFF93CBE3),
    park = Color(0xFFBCDDA9),
    road = Color.White,
    block = Color(0xFFE2DFD2),
)

internal val NightLook = Look(
    ground = Color(0xFF12181C),
    card = Color(0xFF1D262C),
    quiet = Color(0xFF2B373F),
    ink = Color(0xFFF0F3F4),
    soft = Color(0xFFAAB7BF),
    accent = Color(0xFF8CC0F8),
    onAccent = Color(0xFF0B1D30),
    land = Color(0xFF26323A),
    water = Color(0xFF15485F),
    park = Color(0xFF29503E),
    road = Color(0xFF46565F),
    block = Color(0xFF2F3D46),
)

internal val PinRed = Color(0xFFE23D2B)

internal val LocalLook = staticCompositionLocalOf { DayLook }

@Composable
internal fun WithLook(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLook provides if (isSystemInDarkTheme()) NightLook else DayLook, content = content)
}

internal val Title = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
internal val Label = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
internal val Body = TextStyle(fontSize = 15.sp, lineHeight = 21.sp)

/** Something to press that does one thing. */
@Composable
internal fun ActionButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val look = LocalLook.current
    Box(
        modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(look.quiet)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = Label.copy(color = look.ink, textAlign = TextAlign.Center))
    }
}

internal class Option<T>(val text: String, val value: T, val dot: Color? = null)

/** One of a few. */
@Composable
internal fun <T> Options(options: List<Option<T>>, selected: T, onSelect: (T) -> Unit) {
    val look = LocalLook.current
    Row(
        Modifier.fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(look.quiet)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        for (option in options) {
            val isSelected = option.value == selected
            Column(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) look.accent else Color.Transparent)
                    .selectable(isSelected, role = Role.RadioButton) { onSelect(option.value) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                option.dot?.let { Spacer(Modifier.size(14.dp).clip(CircleShape).background(Color.White).padding(2.dp).clip(CircleShape).background(it)) }
                BasicText(
                    option.text,
                    style = Label.copy(
                        fontSize = 14.sp,
                        color = if (isSelected) look.onAccent else look.ink,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        }
    }
}

/** On or off. The whole row can be pressed. */
@Composable
internal fun SwitchRow(text: String, isOn: Boolean, onChange: (Boolean) -> Unit) {
    val look = LocalLook.current
    val position by animateFloatAsState(if (isOn) 1f else 0f)
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .toggleable(isOn, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(text, Modifier.weight(1f), style = Label.copy(fontSize = 16.sp, color = look.ink))
        Spacer(
            Modifier.size(52.dp, 32.dp).drawBehind {
                drawRoundRect(lerp(look.soft, look.accent, position), cornerRadius = CornerRadius(size.height / 2))
                val x = size.height / 2 + position * (size.width - size.height)
                drawCircle(look.ground, size.height / 2 - 4.dp.toPx(), Offset(x, size.height / 2))
            },
        )
    }
}
