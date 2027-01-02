package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.foundation.layout.RowScope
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
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireMark
import app.hearth.skewer.firelight.FireSkewerPiece
import app.hearth.skewer.firelight.FireSkewerProgress

@Composable
fun BuildScreen(b: BuildFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val runs = b.id != null
    val back = { FireSounds.play(FireSound.Back); b.back.run() }
    val first = remember { FocusRequester() }
    val add = { FireSounds.play(FireSound.Select); HomeState.tab = "build"; HomeState.at = null; b.back.run() }   // the games that can be built
    val can = Model.games.count { it.kind == 1 }
    var on by remember(runs) { mutableStateOf("main") }   // what has the focus, for the word of A: the main button or another one
    val main: Pair<String, Runnable>? = b.pause?.let { "Pause" to it } ?: b.resume?.let { "Resume" to it }
    SideEffect { setKeys(Keys(x = b.stop?.let { s -> { FireSounds.play(FireSound.Select); s.run() } }, y = if (runs) add else null, b = back)) }
    LaunchedEffect(runs) { first.take() }
    val flicker = if (anim && b.pause != null) {
        rememberInfiniteTransition(label = "fire").animateFloat(0f, 0f, infiniteRepeatable(keyframes { durationMillis = 1900; 0f at 0; 0.045f at 665; -0.025f at 1330; 0f at 1900 }, RepeatMode.Restart), label = "flame").value
    } else 0f
    Screen(
        head = {
            Press({ back() }, sound = null) { f -> FireIconButton(FireIcons.back, "Back", pal, f, animate = anim) }
            FireMark(FireApp.Skewer, pal, 30.dp, label = null)
            BasicText("Builds", style = fireText(FireType.HINT, pal.sub, FontWeight.SemiBold))
        },
        right = { Press({ b.history.run() }) { f -> if (upright()) FireIconButton(SkewerIcons.clock, "History", pal, f, animate = anim) else FireButton("History", pal, f, icon = SkewerIcons.clock, animate = anim) } },
        hints = listOfNotNull(if (on != "main") FireHint("A", "Select") else main?.let { m -> FireHint("A", m.first, onClick = { m.second.run() }) } ?: if (!runs && can > 0) FireHint("A", "Build all", onClick = { b.buildAll.run() }) else if (!runs) FireHint("A", "Select") else null, b.stop?.let { s -> FireHint("X", "Stop", onClick = { s.run() }) }, if (runs && !upright()) FireHint("Y", "Add a game", onClick = add) else null, FireHint("B", "Back", onClick = back)),
        barLeft = { if (barSwitches(runs)) Switches(b.charging, b.overnight, b.setCharging, b.setOvernight) },
        bar = if (hinted() || !runs) null else ({
            WideBar(over = if (upright()) null else ({ Over { Switches(b.charging, b.overnight, b.setCharging, b.setOvernight) } })) { WideAct("Add a game", sound = null, run = add) }
        }),
    ) {
        if (!runs) { NothingOn(b, can, first, add) { on = it }; return@Screen }
        Column(Modifier.fillMaxSize().padding(horizontal = side() + (if (upright()) 0.dp else 8.dp)).padding(top = 2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    BasicText((if (!runs) "Builds" else if (b.pause != null) "Building" else "Waiting").uppercase(), style = fireCaps(pal.accentText))
                    BasicText(if (runs) b.name else "Nothing on the fire", style = fireTitle(if (b.name.length > 26) FireType.SCREEN_TITLE_LONG else FireType.SCREEN_TITLE, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (b.with != null) BasicText(b.with, style = fireText(FireType.HINT, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (runs) Column(horizontalAlignment = Alignment.End) {
                    BasicText("${b.percent}%", style = fireTitle(36.sp, pal.text))
                    BasicText(b.left, style = fireText(FireType.HINT, pal.sub), maxLines = 1)
                }
            }
            val wide = logoWide(); val skewer = minOf(230.dp, wide)
            val logo = @Composable { m: Modifier ->
                Box(m, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        if (pal.warmth > 0f && runs) drawRect(Brush.radialGradient(0f to pal.ember.copy(alpha = 0.28f), 0.6f to pal.ember.copy(alpha = 0.07f), 1f to Color.Transparent, center = Offset(size.width / 2, size.height * 0.56f), radius = size.minDimension * 0.52f))
                    }
                    FireSkewerProgress(
                        if (runs) listOf(b.copy, b.code, b.shaders) else listOf(0f, 0f, 0f), pal, Modifier.size(skewer), flicker,
                        if (runs) "${b.name}: ${b.percent} percent built" else null,
                    )
                    if (runs) (Model.icons[b.id] ?: Model.icons[b.id!!.uppercase()])?.let { BallCover(it, b.code, Modifier.size(skewer)) }
                }
            }
            val steps = @Composable { m: Modifier ->
                Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText((if (runs) "On the fire" else "What a build does").uppercase(), style = fireCaps(pal.sub))
                    Step("Your copy", if (b.copy >= 1f) "Imported" else if (runs) b.detail else "From your game file", b.copy, false, runs)
                    Step("Code", if (b.code >= 1f) "For this chip" else if (b.copy >= 1f) b.detail else "Rewritten for this chip", b.code, true, runs)
                    Step("Shaders", if (b.shaders >= 1f) "Made for this device" else if (b.code >= 1f) b.detail else "Made for this device", b.shaders, false, runs)
                    Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (main != null) Press({ main.second.run() }, onFocus = { on = "main" }, focus = first) { f -> FireButton(main.first, pal, f, style = FireButtonStyle.Primary, animate = anim) }
                        if (b.goOn != null) Press({ b.goOn.run() }, onFocus = { on = "" }) { f -> FireButton("Go on anyway", pal, f, animate = anim) }
                        if (b.stop != null && (upright() || main == null)) Press({ b.stop.run() }, onFocus = { on = "" }) { f -> FireButton("Stop", pal, f, animate = anim) }
                        BasicText(b.after, Modifier.weight(1f), style = fireText(FireType.SMALL, pal.sub), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (!runs) Press({ b.buildAll.run() }, focus = first) { f -> FireButton("Build all", pal, f, style = FireButtonStyle.Primary, animate = anim) }
                    }
                }
            }
            val queue = @Composable { m: Modifier ->
                Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText("NEXT ON THE FIRE", style = fireCaps(pal.sub))
                    if (b.waiting.isEmpty()) BasicText("No game is waiting", style = fireText(FireType.HINT, pal.sub))
                    b.waiting.forEach { w ->
                        Press({ w.menu.run() }, onFocus = { on = "" }) { f ->
                            Box(Modifier.then(if (f) Modifier else Modifier.fireGlass(pal, RoundedCornerShape(FireSpec.ROW_RADIUS)))) {
                                FireRow(w.name, pal, f, animate = anim, leading = { Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))) { Model.games.find { it.id.equals(w.id, true) }?.let { Art(it) } } },
                                    trailing = { BasicText(w.time, style = fireText(FireType.HINT, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1) })
                            }
                        }
                    }
                }
            }
            val whole = rememberScrollState()
            if (upright()) Column(Modifier.fillMaxSize().fireListFade(whole).verticalScroll(whole).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                logo(Modifier.fillMaxWidth().height(240.dp)); steps(Modifier.fillMaxWidth()); queue(Modifier.fillMaxWidth())
                Press({ b.setCharging.run() }, onFocus = { on = "" }) { f -> Switchy("While charging", b.charging, f) }
                Press({ b.setOvernight.run() }, onFocus = { on = "" }) { f -> Switchy("Overnight", b.overnight, f) }
            } else Row(Modifier.fillMaxSize().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                logo(Modifier.width(wide).fillMaxHeight())
                val one = rememberScrollState(); val two = rememberScrollState()
                // 4:3 and square: no room for three beside each other, the queue stands under the steps
                if (wide < 240.dp) Column(Modifier.weight(1f).fillMaxHeight().wider(12.dp).fireListFade(one).verticalScroll(one).padding(12.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    steps(Modifier.fillMaxWidth()); queue(Modifier.fillMaxWidth())
                    if (!barSwitches(true) && hinted()) { Press({ b.setCharging.run() }, onFocus = { on = "" }) { f -> Switchy("While charging", b.charging, f) }; Press({ b.setOvernight.run() }, onFocus = { on = "" }) { f -> Switchy("Overnight", b.overnight, f) } }
                } else {
                    steps(Modifier.weight(1.1f).fillMaxHeight().wider(12.dp).fireListFade(one).verticalScroll(one).padding(12.dp))
                    queue(Modifier.weight(1f).fillMaxHeight().wider(12.dp).fireListFade(two).verticalScroll(two).padding(12.dp).padding(bottom = 12.dp))
                }
            }
        }
    }
}

/** How wide the skewer and its flame stand beside the rest: smaller on a 4:3 and a square screen. */
@Composable
private fun logoWide() = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.let { if (upright() || it >= 700) 240.dp else if (it >= 600) 180.dp else 130.dp }
/** Whether the bar has room for the two switches beside the hints: not on a square screen while a build runs, which has four hints, and there never with large letters. */
@Composable
private fun barSwitches(runs: Boolean) = !upright() && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / androidx.compose.ui.platform.LocalDensity.current.fontScale >= (if (runs) 490 else 450)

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
            BasicText(name, style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold), maxLines = 1)
            BasicText(text, style = fireText(FireType.SMALL, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (runs) BasicText(if (done >= 1f) "Done" else if (now) "${(done * 100).toInt()}%" else "", style = fireText(FireType.HINT, if (now) pal.accentText else pal.sub, FontWeight.SemiBold))
    }
}

/** When a build may run by itself: the two switches of the bar. */
@Composable
private fun Switches(charging: Boolean, overnight: Boolean, setCharging: Runnable, setOvernight: Runnable) {
    Press({ setCharging.run() }) { f -> Switchy("While charging", charging, f) }
    Press({ setOvernight.run() }) { f -> Switchy("Overnight", overnight, f) }
}

/** What stands in a line of its own above the large row. */
@Composable
private fun Over(content: @Composable RowScope.() -> Unit) = Row(Modifier.fillMaxWidth().padding(horizontal = side()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically, content = content)

/** A switch as a pill in the bar: an ember and its name. */
@Composable
private fun Switchy(name: String, on: Boolean, focused: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.fireFocus(focused, FireFocusKind.Dense, 20.dp, pal, anim).height(40.dp).clip(shape).fireFocusFill(focused, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically,
    ) { FireEmberDot(on, pal); BasicText(name, style = fireText(FireType.HINT, fireInk(focused, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1) }
}

/** The skewer and the flame at the left, everything else beside it: no build runs, or one stopped. */
@Composable
private fun Beside(lit: Boolean, label: String, title: String, line: String, buttons: @Composable () -> Unit, rows: List<Triple<String, String, Boolean?>>) {
    val pal = LocalFire.current
    val wide = logoWide(); val skewer = minOf(230.dp, wide)
    val logo = @Composable { m: Modifier ->
        Box(m, contentAlignment = Alignment.Center) {
            if (pal.warmth > 0f) Canvas(Modifier.fillMaxSize()) { drawRect(Brush.radialGradient(0f to pal.ember.copy(alpha = 0.28f), 0.6f to pal.ember.copy(alpha = 0.07f), 1f to Color.Transparent, center = Offset(size.width / 2, size.height * 0.56f), radius = size.minDimension * 0.52f)) }
            FireSkewerProgress(listOf(0f, 0f, 0f), if (lit) pal else pal.copy(mark = pal.mark.copy(alpha = 0.4f)), Modifier.size(skewer))
        }
    }
    val words = @Composable { m: Modifier ->
        Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(label.uppercase(), style = fireCaps(pal.accentText))
            BasicText(title, style = fireTitle(if (title.length > 26) FireType.SCREEN_TITLE_LONG else FireType.SCREEN_TITLE, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
            BasicText(line, style = fireText(FireType.BODY, pal.sub), maxLines = 4, overflow = TextOverflow.Ellipsis)
            buttons()
            rows.forEach { (n, t, on) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).fireGlass(pal, RoundedCornerShape(FireSpec.ROW_RADIUS)).padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { BasicText(n, style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold)); BasicText(t, style = fireText(FireType.SMALL, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    if (on != null) FireEmberDot(on, pal)
                }
            }
        }
    }
    val whole = rememberScrollState()
    if (upright()) Column(Modifier.fillMaxSize().fireListFade(whole).verticalScroll(whole).padding(horizontal = side(), vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) { logo(Modifier.fillMaxWidth().height(240.dp)); words(Modifier.fillMaxWidth()) }
    else Row(Modifier.fillMaxSize().padding(horizontal = side() + 8.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) { logo(Modifier.width(wide).fillMaxHeight()); words(Modifier.weight(1f).fillMaxHeight().wider(12.dp).fireListFade(whole).verticalScroll(whole).padding(12.dp).padding(top = 4.dp, bottom = 10.dp)) }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun NothingOn(b: BuildFacts, can: Int, first: FocusRequester, choose: () -> Unit, on: (String) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    Beside(true, "Builds", "Nothing on the fire", if (Model.games.isEmpty()) "Your games show up here when they are in your game folder." else if (can == 0) "Every game that can be built is ready." else if (can == 1) "1 game can be built." else "$can games can be built.", {
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (can > 0) Press({ b.buildAll.run() }, onFocus = { on("main") }, focus = first) { f -> FireButton("Build all", pal, f, style = FireButtonStyle.Primary, icon = FireIcons.play, animate = anim) }
            Press(choose, onFocus = { on(if (can > 0) "" else "main") }, focus = if (can > 0) null else first, sound = null) { f -> FireButton("Choose games\u2026", pal, f, animate = anim) }
            if (!barSwitches(false) && !upright()) Switches(b.charging, b.overnight, b.setCharging, b.setOvernight)
        }
    }, listOf(Triple("Your copy", "Read from your game file", null), Triple("Code", "Rewritten for this chip", null), Triple("Shaders", "Made for this device", null)))
}

/** A build that ended (dev.peanuts.build.BuildHistory). */
class Finished(@JvmField val id: String, @JvmField val day: String, @JvmField val name: String, @JvmField val line: String, @JvmField val right: String, @JvmField val ready: Boolean, @JvmField val open: Runnable, @JvmField val remove: Runnable)
class HistoryFacts(@JvmField val list: List<Finished>, @JvmField val back: Runnable)
/** A build that stopped: [stage] the piece it was at, [buttons] what helps, from Peanuts. */
class StoppedFacts @JvmOverloads constructor(@JvmField val name: String, @JvmField val why: String, @JvmField val stage: Int, @JvmField val buttons: List<Pair<String, Runnable>>, @JvmField val dismiss: Runnable, @JvmField val history: Runnable, @JvmField val back: Runnable,
    /** The game needs an update that is not there. */
    @JvmField val update: Boolean = false,
    @JvmField val charging: Boolean = false, @JvmField val overnight: Boolean = false, @JvmField val setCharging: Runnable? = null, @JvmField val setOvernight: Runnable? = null)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun StoppedScreen(s: StoppedFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val back = { FireSounds.play(FireSound.Back); s.back.run() }
    val drop = { FireSounds.play(FireSound.Back); s.dismiss.run() }
    val first = remember { FocusRequester() }
    SideEffect { setKeys(Keys(x = drop, b = back)) }
    LaunchedEffect(Unit) { first.take() }
    Screen(
        head = {
            Press({ back() }, sound = null) { f -> FireIconButton(FireIcons.back, "Back", pal, f, animate = anim) }
            FireMark(FireApp.Skewer, pal, 30.dp, label = null)
            BasicText("Builds", style = fireText(FireType.HINT, pal.sub, FontWeight.SemiBold))
        },
        right = { Press({ s.history.run() }) { f -> if (upright()) FireIconButton(SkewerIcons.clock, "History", pal, f, animate = anim) else FireButton("History", pal, f, icon = SkewerIcons.clock, animate = anim) } },
        hints = listOf(FireHint("A", "Select"), FireHint("X", "Dismiss", onClick = drop), FireHint("B", "Back", onClick = back)),
        barLeft = { if (barSwitches(false) && s.setCharging != null && s.setOvernight != null) Switches(s.charging, s.overnight, s.setCharging, s.setOvernight) },
        bar = if (hinted()) null else ({
            WideBar(over = if (s.setCharging == null || s.setOvernight == null) null else ({ Over { Switches(s.charging, s.overnight, s.setCharging, s.setOvernight) } })) { WideAct("Dismiss", sound = null, run = drop) }
        }),
    ) {
        val names = listOf("Your copy", "Code", "Shaders")
        Beside(false, "Build stopped", s.name, s.why, {
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                s.buttons.forEachIndexed { i, (n, run) -> Press({ run.run() }, focus = if (i == 0) first else null) { f -> FireButton(n, pal, f, icon = if (n.startsWith("Add the update")) FireIcons.plus else null, style = if (i == 0) FireButtonStyle.Primary else FireButtonStyle.Glass, animate = anim) } }
                if (!barSwitches(false) && !upright() && s.setCharging != null && s.setOvernight != null) Switches(s.charging, s.overnight, s.setCharging, s.setOvernight)
            }
        }, names.mapIndexed { i, n -> if (s.update) Triple(n, if (i == 0) "Read, without the update" else "Waits", if (i == 0) false else null) else Triple(n, if (s.stage < 0) "Not finished" else if (i < s.stage) "Done" else if (i == s.stage) "It stopped here" else "Waits", if (i == s.stage) false else if (i < s.stage) true else null) })
    }
}

@Composable
fun HistoryScreen(h: HistoryFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var at by remember { mutableStateOf(0) }
    var clear by remember { mutableStateOf(false) }
    val back = { FireSounds.play(FireSound.Back); if (clear) clear = false else h.back.run() }
    val now = h.list.getOrNull(at.coerceAtMost(h.list.lastIndex))
    val drop: (() -> Unit)? = now?.let { n -> { FireSounds.play(FireSound.Back); n.remove.run() } }
    val first = remember { FocusRequester() }
    val ended = androidx.compose.foundation.lazy.rememberLazyListState()
    SideEffect { setKeys(if (clear) Keys(b = back) else Keys(x = drop, b = back)) }
    LaunchedEffect(h.list.size) { first.take() }
    Screen(
        head = {
            Press({ back() }, sound = null, focus = if (h.list.isEmpty()) first else null) { f -> FireIconButton(FireIcons.back, "Back", pal, f, animate = anim) }
            if (!upright()) FireMark(FireApp.Skewer, pal, 34.dp, label = null)
            BasicText("Finished builds", style = fireTitle(FireType.CARD_TITLE, pal.text), maxLines = 1)
        },
        hints = if (clear) emptyList() else listOfNotNull(now?.let { FireHint("A", if (it.ready) "Open" else "What helps", onClick = { it.open.run() }) }, drop?.let { FireHint("X", "Remove", onClick = it) }, FireHint("B", "Back", onClick = back)),
        barLeft = { if (h.list.size > 1 && !upright()) Press({ clear = true }) { f -> FireButton("Clear all", pal, f, animate = anim) } },
        bar = if (hinted() || h.list.size < 2) null else ({ WideBar { WideAct("Clear all") { clear = true } } }),
        over = {
            app.hearth.skewer.firelight.FireOverlays(if (clear) "clear" else null, anim) { if (clear) Ask("Clear the list?", "The builds themselves stay. Only this list of what ended is emptied.", "Clear all", { clear = false; h.list.forEach { it.remove.run() } }) { back() } }
        },
    ) {
        if (h.list.isEmpty()) EmptyPage("No finished builds yet", "Builds that end on this device show up here.", Modifier.fillMaxSize())
        else androidx.compose.foundation.lazy.LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = side(), vertical = FireSpec.EDGE).fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).clip(RoundedCornerShape(FireSpec.TILE_RADIUS)).fireListFade(ended), ended, contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            h.list.forEachIndexed { i, x ->
                if (i == 0 || h.list[i - 1].day != x.day) item(key = "day" + x.day) { app.hearth.skewer.firelight.FireSettingGroup(x.day, pal) }
                item(key = x.id) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Press({ x.open.run() }, Modifier.weight(1f), onFocus = { at = i }, focus = if (i == at.coerceAtMost(h.list.lastIndex)) first else null) { f ->
                        Row(Modifier.fillMaxWidth().fireFocus(f, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).clip(RoundedCornerShape(FireSpec.ROW_RADIUS)).fireFocusFill(f, pal, RoundedCornerShape(FireSpec.ROW_RADIUS), anim).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(8.dp))) { Model.games.find { it.name == x.name }?.let { Art(it) } }
                            Column(Modifier.weight(1f)) {
                                BasicText(x.name, style = if (f) fireTitle(FireType.LIST_NAME_FOCUSED, pal.onFocus) else fireText(FireType.LIST_NAME, pal.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                BasicText(x.line, style = fireText(FireType.SMALL, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            BasicText(x.right, style = fireText(FireType.HINT, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1)
                        }
                    }
                        Round(FireIcons.close, "Remove", sound = FireSound.Back) { x.remove.run() }
                    }
                }
            }
        }
    }
}

/** A question of Skewer's in the kit's dialog: it takes something away, so it starts on Cancel. */
@Composable
internal fun Ask(title: String, text: String, yes: String, go: () -> Unit, no: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.take() }
    WindowPlace(no, listOf(FireHint("A", "Select", onClick = { Focused.click?.invoke() }), FireHint("B", "Back", onClick = no))) {
        app.hearth.skewer.firelight.FireDialogCard(title, pal, Modifier.align(Alignment.Center).tapOnly { }, text = text) {
            Press(no, focus = first, sound = null) { f -> FireButton("Cancel", pal, f, style = FireButtonStyle.Quiet, animate = anim) }
            Press(go) { f -> FireButton(yes, pal, f, style = FireButtonStyle.Accent, animate = anim) }
        }
    }
}
