import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The demo: a menu with one screen for each feature.
 *
 * @param requestLocation Asks the user for the location permission, and says whether it was given.
 * @param backHandler Goes back to the menu with the platform's back gesture, where there is one.
 */
@Composable
fun App(
    requestLocation: (onResult: (Boolean) -> Unit) -> Unit,
    backHandler: @Composable (isEnabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> },
) {
    var demo by rememberSaveable { mutableStateOf<Demo?>(null) }
    var isTesting by rememberSaveable { mutableStateOf(false) }
    var isTestingEdges by rememberSaveable { mutableStateOf(false) }
    val back = {
        demo = null
        isTesting = false
        isTestingEdges = false
    }
    backHandler(demo != null || isTesting || isTestingEdges, back)
    val menuScroll = rememberScrollState() // here, so that the menu is where it was after going back

    val shown = demo
    WithLook {
        when {
            isTesting -> TestScreen()
            isTestingEdges -> EdgeTestScreen()
            shown != null -> DemoScreen(shown, requestLocation, back)
            else -> Menu(menuScroll, onDemo = { demo = it }, onTest = { isTesting = true }, onEdgeTest = { isTestingEdges = true })
        }
    }
}

@Composable
private fun Menu(scroll: ScrollState, onDemo: (Demo) -> Unit, onTest: () -> Unit, onEdgeTest: () -> Unit) {
    val look = LocalLook.current
    val sides = WindowInsets.safeDrawing
    BoxWithConstraints(Modifier.fillMaxSize().background(look.ground)) {
        val columns = if (maxWidth < 600.dp) 2 else 4
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth()) {
                TownPicture(Modifier.matchParentSize())
                // At the top, because the automated tests press it and do not scroll.
                TestButton("Test screen", Modifier.align(Alignment.TopEnd), onTest)
                TestButton("Edge cases", Modifier.align(Alignment.TopStart), onEdgeTest)
                Spacer(Modifier.windowInsetsPadding(sides.only(WindowInsetsSides.Top)).height(176.dp))
            }
            Column(
                Modifier.windowInsetsPadding(sides.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText(
                    "Easy Maps",
                    Modifier.semantics { heading() },
                    style = Title.copy(fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold, color = look.ink),
                )
                BasicText(
                    "Google Maps on Android and Apple Maps on iOS, from the same Kotlin code.",
                    Modifier.padding(bottom = 8.dp),
                    style = Body.copy(fontSize = 16.sp, lineHeight = 23.sp, color = look.soft),
                )
                for (row in Demo.entries.chunked(columns)) {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (demo in row) Tile(demo, Modifier.weight(1f).fillMaxHeight()) { onDemo(demo) }
                    }
                }
            }
        }
        // The picture may go under the clock, the text may not.
        if (scroll.value > 0) {
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(sides).background(look.ground.copy(alpha = 0.92f)))
        }
    }
}

@Composable
private fun TestButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    val look = LocalLook.current
    BasicText(
        text,
        modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(12.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(look.ground)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        style = Label.copy(color = look.ink),
    )
}

@Composable
private fun Tile(demo: Demo, modifier: Modifier, onClick: () -> Unit) {
    val look = LocalLook.current
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(look.card).clickable(role = Role.Button, onClick = onClick),
    ) {
        DemoPicture(demo, Modifier.fillMaxWidth().height(84.dp))
        Column(Modifier.heightIn(min = 72.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(demo.title, style = Label.copy(color = look.ink))
            BasicText(demo.summary, style = Body.copy(fontSize = 13.sp, lineHeight = 18.sp, color = look.soft))
        }
    }
}
