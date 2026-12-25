package app.hearth.skewer.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireIconButton
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireRow
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireCaps
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelightextra.FireSkewerMark
import app.hearth.skewer.firelightextra.FireSkewerPiece
import app.hearth.skewer.firelightextra.FireSkewerProgress

@Composable
fun BuildScreen(b: BuildFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val runs = b.id != null
    val back = { FireSounds.play(FireSound.Back); b.back.run() }
    val first = remember { FocusRequester() }
    val main: Pair<String, Runnable>? = b.pause?.let { "Pause" to it } ?: b.resume?.let { "Resume" to it }
    SideEffect { setKeys(Keys(x = b.stop?.let { s -> { FireSounds.play(FireSound.Select); s.run() } }, b = back)) }
    LaunchedEffect(runs) { first.take() }
    val flicker = if (anim && b.pause != null) {
        rememberInfiniteTransition(label = "fire").animateFloat(0f, 0f, infiniteRepeatable(keyframes { durationMillis = 1900; 0f at 0; 0.045f at 665; -0.025f at 1330; 0f at 1900 }, RepeatMode.Restart), label = "flame").value
    } else 0f
    Screen(
        head = {
            Press({ back() }, sound = null) { f -> FireIconButton(FireIcons.back, "Back", pal, f, animate = anim) }
            FireSkewerMark(pal, 30.dp, label = null)
            BasicText("Builds", style = fireText(14.sp, pal.sub, FontWeight.SemiBold))
        },
        right = { Press({ b.history.run() }) { f -> FireButton("History", pal, f, animate = anim) } },
        hints = listOfNotNull(main?.let { m -> FireHint("A", "Select") }, b.stop?.let { s -> FireHint("X", "Stop", onClick = { s.run() }) }, FireHint("B", "Back", onClick = back)),
        barLeft = {
            if (!upright()) {
                Press({ b.setCharging.run() }) { f -> Switchy("Only while charging", b.charging, f) }
                Press({ b.setOvernight.run() }) { f -> Switchy("Overnight", b.overnight, f) }
            }
        },
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = side() + (if (upright()) 0.dp else 12.dp)).padding(top = 8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    BasicText((if (!runs) "Builds" else if (b.pause != null) "Building" else "Waiting").uppercase(), style = fireCaps(pal.accent))
                    BasicText(if (runs) b.name else "Nothing on the fire", style = fireTitle(if (b.name.length > 26) 26.sp else 36.sp, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (b.with != null) BasicText(b.with, style = fireText(14.sp, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (runs) Column(horizontalAlignment = Alignment.End) {
                    BasicText("${b.percent}%", style = fireTitle(36.sp, pal.text))
                    BasicText(b.left, style = fireText(14.sp, pal.sub), maxLines = 1)
                }
            }
            val logo = @Composable { m: Modifier ->
                Box(m, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        if (pal.warmth > 0f && runs) drawRect(Brush.radialGradient(0f to pal.ember.copy(alpha = 0.28f), 0.6f to pal.ember.copy(alpha = 0.07f), 1f to Color.Transparent, center = Offset(size.width / 2, size.height * 0.56f), radius = size.minDimension * 0.52f))
                    }
                    FireSkewerProgress(
                        if (runs) listOf(b.copy, b.code, b.shaders) else listOf(0f, 0f, 0f), pal, Modifier.size(230.dp), flicker,
                        if (runs) "${b.name}: ${b.percent} percent built" else null,
                    )
                }
            }
            val steps = @Composable { m: Modifier ->
                Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText((if (runs) "On the fire" else "What a build does").uppercase(), style = fireCaps(pal.sub))
                    Step("Your copy", if (b.copy >= 1f) "Read" else if (runs) b.detail else "From your game file", b.copy, false, runs)
                    Step("Code", if (b.code >= 1f) "Rewritten for this chip" else if (b.copy >= 1f) b.detail else "Rewritten for this chip", b.code, true, runs)
                    Step("Shaders", if (b.shaders >= 1f) "Made for this device" else if (b.code >= 1f) b.detail else "Made for this device", b.shaders, false, runs)
                    if (runs && (upright() || androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp >= 540)) BasicText(b.after, Modifier.padding(horizontal = 2.dp), style = fireText(13.sp, pal.sub), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (main != null) Press({ main.second.run() }, focus = first) { f -> FireButton(main.first, pal, f, style = FireButtonStyle.Primary, animate = anim) }
                        if (b.goOn != null) Press({ b.goOn.run() }) { f -> FireButton("Go on anyway", pal, f, animate = anim) }
                        if (b.stop != null) Press({ b.stop.run() }) { f -> FireButton("Stop", pal, f, animate = anim) }
                        if (!runs) Press({ b.buildAll.run() }, focus = first) { f -> FireButton("Build all", pal, f, style = FireButtonStyle.Primary, animate = anim) }
                    }
                }
            }
            val queue = @Composable { m: Modifier ->
                Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText("NEXT ON THE FIRE", style = fireCaps(pal.sub))
                    if (b.waiting.isEmpty()) BasicText("No game is waiting", style = fireText(14.sp, pal.sub))
                    b.waiting.forEach { w ->
                        Press({ w.menu.run() }) { f ->
                            Box(Modifier.then(if (f) Modifier else Modifier.fireGlass(pal, RoundedCornerShape(FireSpec.ROW_RADIUS)))) {
                                FireRow(w.name, pal, f, animate = anim, leading = { Box(Modifier.size(34.dp).clip(RoundedCornerShape(7.dp))) { Model.games.find { it.id.equals(w.id, true) }?.let { Art(it) } } },
                                    trailing = { BasicText(w.time, style = fireText(14.sp, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1) })
                            }
                        }
                    }
                }
            }
            if (upright()) Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                logo(Modifier.fillMaxWidth().height(240.dp)); steps(Modifier.fillMaxWidth()); queue(Modifier.fillMaxWidth())
                Press({ b.setCharging.run() }) { f -> Switchy("Only while charging", b.charging, f) }
                Press({ b.setOvernight.run() }) { f -> Switchy("Overnight", b.overnight, f) }
            } else Row(Modifier.fillMaxSize().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                logo(Modifier.width(240.dp).fillMaxHeight())
                steps(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()))
                queue(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 12.dp))
            }
        }
    }
}

/** One step of the build beside the piece of the skewer it stands for. */
@Composable
private fun Step(name: String, text: String, done: Float, round: Boolean, runs: Boolean) {
    val pal = LocalFire.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    val now = runs && done > 0f && done < 1f
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).fireGlass(pal, shape).then(if (now) Modifier.border(1.dp, pal.ember.copy(alpha = 0.55f), shape) else Modifier).padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        FireSkewerPiece(done, round, pal)
        Column(Modifier.weight(1f)) {
            BasicText(name, style = fireText(15.sp, pal.text, FontWeight.SemiBold), maxLines = 1)
            BasicText(text, style = fireText(13.sp, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (runs) BasicText(if (done >= 1f) "Done" else if (now) "${(done * 100).toInt()}%" else "", style = fireText(14.sp, if (now) pal.accent else pal.sub, FontWeight.SemiBold))
    }
}

/** A switch as a pill in the bar: an ember and its name. */
@Composable
private fun Switchy(name: String, on: Boolean, focused: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.fireFocus(focused, FireFocusKind.Dense, 20.dp, pal, anim).height(40.dp).clip(shape).fireFocusFill(focused, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically,
    ) { FireEmberDot(on, pal); BasicText(name, style = fireText(14.sp, fireInk(focused, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1) }
}
