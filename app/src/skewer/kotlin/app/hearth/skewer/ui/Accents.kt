package app.hearth.skewer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill

/** "Accent colour \u00B7 Blue"; only Flare says more, because its surfaces are grey and not tinted. While Hearth sets the colour ([hearth]) it says that, whichever has the focus. */
internal fun accentHeading(title: String, focused: String?, chosen: String, hearth: Boolean = false): String = title + " \u00B7 " + (if (hearth) "Set in Hearth" else focused ?: chosen).let { if (it == "Flare") "Flare, with grey surfaces" else it }

/** Tells [to] while the colour [own] has the focus, and that it has gone. */
@Composable
private fun Named(own: String, focused: Boolean, now: () -> String?, to: (String?) -> Unit) = LaunchedEffect(focused) { if (focused) to(own) else if (now() == own) to(null) }

/**
 * The accent as in Hearth's settings: every colour stands on the page, a circle of 38 with 7 around it, the chosen one with a check; A takes one at once.
 * The heading names the one with the focus, else the chosen one ([accentHeading]).
 * While Skewer matches Hearth the block is one locked stop, and the heading says "Set in Hearth"; "About this setting" names the colour.
 */
@Composable
internal fun Accents(l: Line, focus: FocusRequester?, ends: @Composable (Boolean) -> Unit, onFocus: () -> Unit) {
    val c = LocalContext.current
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val name = SkewerLook.accentName(c)
    var at by remember { mutableStateOf<String?>(null) }
    FireSettingGroup(accentHeading(l.title, at, name, l.locked), pal, lock = l.locked)
    if (l.locked) {
        Press({ if (Hand.touch) SkewerMessage.tell(HEARTH_SETS) }, onFocus = onFocus, focus = focus, sound = null) { f ->
            ends(f)
            val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
            // as every locked row of the kit: greyed, and at full strength while it has the focus
            Column(Modifier.fillMaxWidth().fireFocus(f, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).clip(shape).fireFocusFill(f, pal, shape, anim).padding(vertical = 6.dp).alpha(if (f) 1f else FireSpec.LOCKED_ALPHA)) {
                Circles { i, color -> Circle(color, SkewerLook.ACCENTS[i].first == name, pal.onAccent) }
            }
        }
        return
    }
    Circles { i, color ->
        val own = SkewerLook.ACCENTS[i].first
        Press({ SkewerLook.choose(c, "accent", own) }, onFocus = onFocus, focus = if (own == name) focus else null) { f ->
            ends(f)
            Named(own, f, { at }) { at = it }
            Box(Modifier.fireFocus(f, FireFocusKind.Dense, 26.dp, pal, anim).clip(CircleShape).fireFocusFill(f, pal, CircleShape, anim)) { Circle(color, own == name, pal.onAccent) }
        }
    }
}

/** Six in a row, as many as fit on a narrow screen. */
@Composable
private fun Circles(modifier: Modifier = Modifier.padding(horizontal = 12.dp), one: @Composable (Int, Color) -> Unit) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val per = ((maxWidth + 8.dp) / 60.dp).toInt().coerceIn(3, 6)
    Column {
        SkewerLook.ACCENTS.indices.chunked(per).forEach { row ->
            Row(Modifier.padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { i -> one(i, SkewerLook.ACCENTS[i].second) } }
        }
    }
}

@Composable
private fun Circle(color: Color, chosen: Boolean, ink: Color) = Box(Modifier.padding(7.dp).size(38.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
    if (chosen) FireIcon(FireIcons.check, ink, size = 20.dp, stroke = 3f)
}

/** The same in the setup: the heading and the colours. */
@Composable
internal fun AccentChoice() {
    val c = LocalContext.current
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val name = SkewerLook.accentName(c)
    var at by remember { mutableStateOf<String?>(null) }
    // the heading and the colours begin where the row of the themes does: a circle has 7 of air around it
    androidx.compose.foundation.text.BasicText(accentHeading("Accent colour", at, name).uppercase(), Modifier.padding(top = 4.dp, bottom = 4.dp), style = app.hearth.skewer.firelight.fireCaps(pal.sub))
    Circles(Modifier.offset(x = (-7).dp)) { i, color ->
        val own = SkewerLook.ACCENTS[i].first
        Press({ SkewerLook.choose(c, "accent", own) }) { f ->
            Named(own, f, { at }) { at = it }
            Box(Modifier.fireFocus(f, FireFocusKind.Dense, 26.dp, pal, anim)) { Circle(color, own == name, pal.onAccent) }
        }
    }
}
