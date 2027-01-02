package app.hearth.skewer.ui

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import app.hearth.skewer.firelight.FireType
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.KeyEvent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.SkewerFraunces
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireBackdrop
import app.hearth.skewer.firelight.FireBottomBar
import app.hearth.skewer.firelight.FireFontScale
import app.hearth.skewer.firelight.FireHeader
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireMenuRows
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireStatus
import app.hearth.skewer.firelight.LocalFireBand
import app.hearth.skewer.firelight.LocalFireSerif
import app.hearth.skewer.firelight.fireClearOfCamera

/** What Skewer's screens draw with. */
val LocalFire = staticCompositionLocalOf { SkewerLook.pal }
val LocalAnim = staticCompositionLocalOf { true }

/** The item with the controller's focus: A presses it, a held A is its long press (as Hearth's FocusBox and LastFocus). */
internal object Focused {
    var click: (() -> Unit)? = null
    var hold: (() -> Unit)? = null
    /** A window lies over what has the focus: a tap on the hint "A" never presses it there. */
    var covered = false
    /** What left and right do on it instead of moving on (a slider). */
    var step: ((Int) -> Unit)? = null
    /** What up (-1) and down (1) do on a text that is read instead of moving on; false at its end ([reads]). */
    var read: ((Int) -> Boolean)? = null
    /** Focus that a page moves by itself (opening, a dialog that closed) is silent; only the player's own is heard. */
    var moved = false
    /** Whose requester has the focus ([take]). */
    var who: FocusRequester? = null
    /** Where the focus belongs on this page: the first button after a touch only shows it there. */
    var wanted: FocusRequester? = null
    /** The focus target that was focused last, so a popup that closes hands the focus back to what opened it; and where on the screen it is. */
    var last: FocusRequester? = null
    var bounds: androidx.compose.ui.geometry.Rect? = null
    /** The same item itself, for where it is now. */
    var place: androidx.compose.ui.layout.LayoutCoordinates? = null
    /** Counts what answered a button: a press of the D-pad after which it stands still led nowhere, and sounds like the end. */
    var answers = 0
    /** The buttons pressed so far, whatever they did. */
    var keys = 0
    /** When something was pressed last: a popup that the press opens or closes needs no sound of its own. */
    var pressed = 0L
}

/** The focus, the press, the held press and their sounds of one item, for the kit's parts that draw their own focus; [onFocus] hears whether it has it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun Modifier.pressed(
    onClick: () -> Unit, onHold: (() -> Unit)? = null, focus: FocusRequester? = null, sound: FireSound? = FireSound.Select, onStep: ((Int) -> Unit)? = null, onFocus: (Boolean) -> Unit = {},
): Modifier = composed {
    var on by remember { mutableStateOf(false) }
    val own = remember { FocusRequester() }
    val spot = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    val press = { Focused.answers++; Hand.used(); if (sound != null) { Focused.pressed = android.os.SystemClock.uptimeMillis(); FireSounds.play(sound) }; onClick() }
    val hold: (() -> Unit)? = onHold?.let { h -> { Hand.used(); Focused.pressed = android.os.SystemClock.uptimeMillis(); FireSounds.play(FireSound.Select); h() } }
    val covered = LocalCovered.current
    SideEffect { if (on) { Focused.click = press; Focused.hold = hold; Focused.step = onStep; Focused.covered = covered } }
    // the same button on the next page of a setup or a tour: it keeps the focus, but under a new requester. Without this [take] would ask for it on and on, and pull it back from where the player went
    SideEffect { if (on && focus != null && Focused.who !== focus && Focused.last === own) Focused.who = focus }
    DisposableEffect(Unit) { onDispose { if (on) { Focused.click = null; Focused.hold = null; Focused.step = null; if (Focused.who === own || Focused.who === focus) Focused.who = null; RowsState.held = false; onFocus(false) } } }
    this.then(if (focus != null) Modifier.focusRequester(focus) else Modifier).focusRequester(own)
        .onGloballyPositioned { spot[0] = it; if (on) { Focused.bounds = it.boundsInRoot(); Focused.place = it } }
        .onFocusChanged {
            if (it.isFocused && !on) {
                Focused.answers++
                Focused.who = focus ?: own
                Focused.last = own
                Focused.place = spot[0]
                Focused.bounds = spot[0]?.takeIf { c -> c.isAttached }?.boundsInRoot()
                if (focus != null) Focused.wanted = focus
                if (Focused.moved) { FireSounds.play(FireSound.Move); Focused.moved = false }
                on = true
                onFocus(true)
            } else if (!it.isFocused && on) { on = false; RowsState.held = false; onFocus(false) }
        }
        .combinedClickable(remember { MutableInteractionSource() }, indication = null, onLongClick = hold, onClick = { Focused.last = own; press() })
}

/**
 * Everything on Skewer's screens that takes the controller's focus or a tap. It draws nothing: [content] is told whether it is focused and shows
 * it with the kit's parts.
 */
@Composable
fun Press(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHold: (() -> Unit)? = null,
    onFocus: (() -> Unit)? = null,
    focus: FocusRequester? = null,
    sound: FireSound? = FireSound.Select,
    onStep: ((Int) -> Unit)? = null,
    content: @Composable BoxScope.(Boolean) -> Unit,
) {
    var on by remember { mutableStateOf(false) }
    Box(modifier.pressed(onClick, onHold, focus, sound, onStep) { on = it; if (it) onFocus?.invoke() }) { content(on) }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable private fun rememberAir(margin: Float) = remember(margin) { object : androidx.compose.foundation.gestures.BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = app.hearth.skewer.firelight.fireAirScroll(offset, size, containerSize, margin)
} }
/** The library's covers fade only above the bar, as low as the kit's edge: the ring needs no more room there than Hearth's own margin. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun CoversAir(content: @Composable () -> Unit) =
    CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides rememberAir(12f * androidx.compose.ui.platform.LocalDensity.current.density), content = content)
/** The palette, the fonts and the font size every Skewer screen starts with. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SkewerTheme(pal: FirePal = SkewerLook.pal, animate: Boolean = SkewerLook.animations(LocalContext.current), content: @Composable () -> Unit) {
    // Hearth's scale: a unit is as large on every screen as Hearth's own, and the screen's size is counted in those units
    val conf = LocalConfiguration.current
    val d = androidx.compose.ui.platform.LocalDensity.current
    val k = app.hearth.skewer.SkewerScale.of(conf.screenWidthDp, conf.screenHeightDp)
    val units = remember(conf, k) { android.content.res.Configuration(conf).apply { screenWidthDp = (conf.screenWidthDp / k).toInt(); screenHeightDp = (conf.screenHeightDp / k).toInt(); smallestScreenWidthDp = minOf(screenWidthDp, screenHeightDp) } }
    // every scrolling list leaves air around the focused item: it stands clear of the soft fade at the edge with its ring (the kit's room)
    val air = rememberAir(FireSpec.LIST_AIR.value * d.density * k)
    CompositionLocalProvider(
        androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides air, LocalConfiguration provides units, androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density * k, d.fontScale),
        app.hearth.skewer.firelight.LocalFireSeeThrough provides run { SkewerLook.version; SkewerLook.seeThrough(LocalContext.current) },
        LocalFire provides pal, LocalAnim provides animate, LocalFireSerif provides SkewerFraunces, LocalFireBand provides false,
    ) { FireFontScale(content) }
}

/**
 * Whether the button hints show, with the L1 and R1 keys beside tabs: always on a wide screen, on a narrow one only with a controller. Without them every action
 * has a touch button. The kit's rule (FireController), in Hearth's units.
 */
@Composable internal fun hinted(): Boolean {
    val c = LocalContext.current
    SkewerLook.version   // the setting is read again after a change
    return app.hearth.skewer.firelight.fireShowsHints(LocalConfiguration.current.screenWidthDp.dp, app.hearth.skewer.firelight.fireControllerInUse(SkewerLook.controller(c)))
}
/** The hints as they show: none where touch buttons do their work, in the kit's order, which goes by what a button does, and only then with the letters of the button layout. "Back" opens the quick menu, as Select does elsewhere. */
@Composable internal fun shownHints(l: List<FireHint>): List<FireHint> {
    if (!hinted() || LocalCovered.current) return emptyList()
    val c = LocalContext.current
    SkewerLook.version
    return app.hearth.skewer.firelight.fireInOrder(answers(l)) { if (it.key == "Back") "Select" else it.key }.map { h -> SkewerLook.printed(c, h.key).let { if (it == h.key) h else h.copy(key = it) } }
}
/** Every hint takes a finger: A presses what has the focus, the D-pad moves its slider or its text on. [mute] keeps what is left without an answer, for the tests. */
private fun answers(l: List<FireHint>): List<FireHint> = l.map { h ->
    if (h.onClick != null) h else if (h.key == "A") h.copy(onClick = pressFocused) else if (h.key == "D-pad" || h.key == "\u25C0\u25B6") h.copy(onClick = moveFocused) else h.also { mute += "${h.key} ${h.label}" }
}
private val pressFocused: () -> Unit = { if (!Focused.covered) Focused.click?.invoke() }
private val moveFocused: () -> Unit = { Focused.step?.invoke(1) ?: Focused.read?.invoke(1) }
internal val mute = java.util.TreeSet<String>()
/** The outline of the tour's veil round something that stands over the veil: a hint in the bar. */
private fun Modifier.outlined(pal: FirePal) = this.drawBehind {
    val out = 7.dp.toPx(); val r = 27.dp.toPx()
    val glow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = pal.glow.toArgb(); maskFilter = android.graphics.BlurMaskFilter(app.hearth.skewer.firelight.FireSpec.GLOW.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL) }
    val edge = androidx.compose.ui.graphics.Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(-out, -out, size.width + out, size.height + out, androidx.compose.ui.geometry.CornerRadius(r))) }
    clipPath(edge, androidx.compose.ui.graphics.ClipOp.Difference) { drawIntoCanvas { it.nativeCanvas.drawRoundRect(-out, -out, size.width + out, size.height + out, r, r, glow) } }
    drawPath(edge, pal.ring, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
}
/** The bar at the bottom of every screen: touch buttons at the left, the hints at the right. [lit]: the key of a hint that the tour outlines. */
@Composable internal fun SkewerBar(pal: FirePal, hints: List<FireHint>, side: Dp = side(), lit: String? = null, left: @Composable RowScope.() -> Unit = {}) =
    FireBottomBar(pal, shownHints(hints), side = side, left = if (LocalCovered.current && hinted()) ({}) else left, item = { h ->   // the word takes a finger too, not only its key
        val go by androidx.compose.runtime.rememberUpdatedState(h.onClick)
        val tap = remember { { go?.invoke(); Unit } }   // the same one all along: a tap is not lost when the bar is drawn anew under the finger
        app.hearth.skewer.firelight.FireHintItem(h, pal, (if (h.key == "X" && h.label == "Options") Modifier.optionsHint() else Modifier).then(if (h.onClick != null) Modifier.tapOnly(tap) else Modifier).then(if (h.key == lit) Modifier.outlined(pal) else Modifier))
    })
/** "X Options" in the page's bar, which stays lit while the menu on X is open. */
internal object OptionsHint {
    internal class Spot { var at by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    internal val spots = androidx.compose.runtime.mutableStateListOf<Spot>()
    /** Where it is now on the page in front, null where the bar doesn't show it. */
    val at get() = spots.lastOrNull()?.at
    /** The button X opened the menu, not a finger. */
    var byKey = false
}
@Composable private fun Modifier.optionsHint(): Modifier {
    val spot = remember { OptionsHint.Spot() }
    DisposableEffect(spot) { OptionsHint.spots += spot; onDispose { OptionsHint.spots -= spot } }
    return this.onGloballyPositioned { spot.at = it.boundsInRoot().takeIf { r -> r.width > 0f } }
}
/** [hints] while the focus is on something beside the page's own content (the back button, a button of the bar): A does what that one does, the page's other buttons stay. */
internal fun elsewhere(hints: List<FireHint>, word: String = "Select"): List<FireHint> = listOf(FireHint("A", word)) + hints.filter { it.key != "A" }
/** How high the row is that a page has in place of the bar, 0 without one: what floats above the bar stands above it. */
internal var wideHigh by mutableStateOf(0.dp)
/** Something that stands in place of the bar. */
@Composable internal fun Modifier.isBar(): Modifier {
    val d = androidx.compose.ui.platform.LocalDensity.current
    DisposableEffect(Unit) { onDispose { wideHigh = 0.dp } }
    return this.onGloballyPositioned { wideHigh = with(d) { it.size.height.toDp() } }
}
/** The actions of a page on a narrow screen without a controller: one large row ([WideAct]) in place of the bar, the main one last. [end]: the round search. [over]: what stands above the row. */
@Composable internal fun WideBar(end: (@Composable () -> Unit)? = null, over: (@Composable () -> Unit)? = null, buttons: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().isBar()) {
        over?.invoke()
        app.hearth.skewer.firelight.FireWideRow(app.hearth.skewer.firelight.FireWideSpec.run { Modifier.padding(start = EDGE, end = EDGE, top = TOP, bottom = EDGE) }, end = end, buttons = buttons)
    }
}
/** One of them. [main]: in the accent, never for what can't be undone. */
@Composable internal fun WideAct(label: String, main: Boolean = false, able: Boolean = true, focus: FocusRequester? = null, sound: FireSound? = FireSound.Select, onFocus: (() -> Unit)? = null, run: () -> Unit) =
    Press(run, Modifier.graphicsLayer { alpha = if (able) 1f else GREYED }, focus = focus, sound = sound, onFocus = onFocus) { f -> app.hearth.skewer.firelight.FireWideButton(label, LocalFire.current, f, main = main, animate = LocalAnim.current) }
/** The same on a screen whose controller buttons are not Compose's (over a game that starts, at the end of a build). */
@Composable internal fun WideTap(label: String, main: Boolean = false, sound: FireSound? = FireSound.Select, run: () -> Unit) =
    app.hearth.skewer.firelight.FireWideButton(label, LocalFire.current, false, Modifier.tapOnly { if (sound != null) FireSounds.play(sound); run() }, main = main, animate = LocalAnim.current)
/** The round search at the end of the row. */
@Composable internal fun WideSearch(label: String, sound: FireSound? = FireSound.Select, run: () -> Unit) =
    Press(run, sound = sound) { f -> app.hearth.skewer.firelight.FireIconButton(app.hearth.skewer.firelight.FireIcons.search, label, LocalFire.current, f, size = app.hearth.skewer.firelight.FireWideSpec.BUTTON, animate = LocalAnim.current) }
/** Pushes what follows to the right end of a bar with touch buttons; beside hints the buttons stay together, the hints need the room. */
@Composable internal fun RowScope.ToTheRight() { if (!hinted()) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
/** A round button for a finger, beside a row or on a tile, as large as a finger needs around a circle of [size]; the controller has a button of its own for it and never stops here. */
@Composable internal fun Round(icon: List<String>, label: String, modifier: Modifier = Modifier, size: Dp = 38.dp, sound: FireSound = FireSound.Select, run: (androidx.compose.ui.geometry.Rect) -> Unit) {
    val pal = LocalFire.current
    val spot = remember { arrayOfNulls<androidx.compose.ui.geometry.Rect>(1) }
    Box(modifier.size(44.dp).onGloballyPositioned { spot[0] = it.boundsInRoot() }.tapOnly { FireSounds.play(sound); run(spot[0] ?: androidx.compose.ui.geometry.Rect.Zero) }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(size).fireGlass(pal, androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) { app.hearth.skewer.firelight.FireIcon(icon, pal.text, size = 17.dp, label = label) }
    }
}

/** What a row or a tile can do, opened by its round button: a small menu beside it, the rest dimmed half. */
internal class TouchMenu(val title: String, val entries: List<Pair<String, () -> Unit>>, val at: androidx.compose.ui.geometry.Rect)
@Composable internal fun BoxScope.TouchMenuHost(m: TouchMenu?, /** On a page about saves. */ solid: Boolean = false, close: () -> Unit) {
    val anim = LocalAnim.current
    app.hearth.skewer.firelight.FireOverlays(m?.title, anim, from = m?.at) { if (m != null) TouchMenuCard(m, solid, close) }
}
@Composable private fun BoxScope.TouchMenuCard(m: TouchMenu, solid: Boolean, close: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val d = androidx.compose.ui.platform.LocalDensity.current
    app.hearth.skewer.firelight.FireScrim(pal, Modifier.tapOnly { FireSounds.play(FireSound.Back); close() }, light = true)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = app.hearth.skewer.firelight.FireMenuSpec.POPUP_WIDTH.coerceAtMost(maxWidth - 24.dp)
        var high by remember(m) { mutableStateOf(0.dp) }
        val left = with(d) { m.at.right.toDp() - w }.coerceIn(12.dp, (maxWidth - w - 12.dp).coerceAtLeast(12.dp))
        val below = with(d) { m.at.bottom.toDp() } + 6.dp
        val room = maxHeight - maxOf(app.hearth.skewer.firelight.FireSpec.BAR, wideHigh) - stripHigh() - 24.dp
        val top = if (below + high <= maxHeight - maxOf(app.hearth.skewer.firelight.FireSpec.BAR, wideHigh)) below else (with(d) { m.at.top.toDp() } - high - 6.dp).coerceAtLeast(stripHigh() + 12.dp)
        Box(Modifier.offset(left, top).width(w).heightIn(max = room).onGloballyPositioned { high = with(d) { it.size.height.toDp() } }) {
            CompositionLocalProvider(app.hearth.skewer.firelight.LocalFireSeeThrough provides (!solid && app.hearth.skewer.firelight.LocalFireSeeThrough.current)) { app.hearth.skewer.firelight.FirePopupMenu(pal, animate = anim) {
                androidx.compose.foundation.text.BasicText(m.title, Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 6.dp), style = app.hearth.skewer.firelight.fireTitle(FireType.MENU_TITLE, pal.text), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                FireMenuRows(m.entries.size) { i -> val (name, run) = m.entries[i]; Press({ close(); run() }) { f -> app.hearth.skewer.firelight.FireRow(name, pal, f, animate = anim) } }
            } }
        }
    }
}

@Composable fun upright(): Boolean = LocalConfiguration.current.run { screenHeightDp > screenWidthDp }
/** 28 from the sides, 16 on compact screens. */
@Composable fun side(): Dp = if (LocalConfiguration.current.screenWidthDp < 640) 16.dp else 28.dp

/** How high the kit's strip beside the camera is ([FireCameraStrip]), 0 on a screen that is not held upright. Android's own bar is hidden (SystemBars). */
@Composable internal fun stripHigh(): Dp {
    if (!upright()) return 0.dp
    val d = androidx.compose.ui.platform.LocalDensity.current
    val top = WindowInsets.displayCutout.union(WindowInsets.statusBars).getTop(d)
    return maxOf(24.dp, with(d) { top.toDp() })
}
/** What lies over a page, a window or a menu, keeps clear of that strip. */
@Composable internal fun Modifier.underTop(): Modifier = if (upright()) this.padding(top = stripHigh()) else this.windowInsetsPadding(WindowInsets.statusBars)
/** Held upright the first thing of every screen: the time and the battery beside the camera, and nowhere else. The strip holds the camera's room itself. */
@Composable internal fun Strip(pal: FirePal = LocalFire.current) { if (upright()) { val t = clock(); app.hearth.skewer.firelight.FireCameraStrip(t.time, t.battery, pal) } }

data class Clock(val time: String, val battery: Int?)

/** The time as the device writes it and the battery, followed while a screen shows. Pictures give their own through [LocalClock]. */
val LocalClock = staticCompositionLocalOf<Clock?> { null }
/** The same for the tests that open the app's real screens: a time that stands still, so two pictures of one screen are equal. */
internal var stillClock: Clock? = null

@Composable
fun clock(): Clock {
    (LocalClock.current ?: stillClock)?.let { return it }
    val c = LocalContext.current
    fun now(i: Intent?): Clock {
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return Clock(android.text.format.DateFormat.getTimeFormat(c).format(java.util.Date()), if (level < 0 || scale <= 0) null else level * 100 / scale)
    }
    var shown by remember { mutableStateOf(now(c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))) }
    DisposableEffect(c) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(x: Context, i: Intent) { shown = if (i.action == Intent.ACTION_BATTERY_CHANGED) now(i) else now(null).copy(battery = shown.battery) }
        }
        c.registerReceiver(r, IntentFilter(Intent.ACTION_TIME_TICK).apply { addAction(Intent.ACTION_BATTERY_CHANGED); addAction(Intent.ACTION_TIME_CHANGED) })
        onDispose { runCatching { c.unregisterReceiver(r) } }
    }
    return shown
}

/** A whole screen: the warm background, the header with [head] and the clock, the content, and the hints, which can all be tapped. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun Screen(
    head: @Composable RowScope.() -> Unit,
    hints: List<FireHint>,
    modifier: Modifier = Modifier,
    right: @Composable RowScope.() -> Unit = {},
    barLeft: @Composable RowScope.() -> Unit = {},
    background: (@Composable BoxScope.() -> Unit)? = null,
    headPal: FirePal = LocalFire.current,
    over: @Composable BoxScope.() -> Unit = {},
    /** A bar of its own instead of the hints. */
    bar: (@Composable () -> Unit)? = null,
    /** The clock stands right on a picture: it gets the glass of the round buttons there. */
    onPicture: Boolean = false,
    /** What A does on the button at the left of the bar. */
    leftVerb: String = "Select",
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = LocalFire.current
    // the hint of A says what it does where the focus is, also in the header and on the bar's own buttons
    var headOn by remember { mutableStateOf(false) }
    var leftOn by remember { mutableStateOf(false) }
    val said = if (headOn) elsewhere(hints) else if (leftOn) elsewhere(hints, leftVerb) else hints
    Box(modifier.fillMaxSize()) {
        FireBackdrop(pal, Modifier.fillMaxSize())
        background?.invoke(this)
        Column(Modifier.fillMaxSize().then(if (upright()) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars)).windowInsetsPadding(WindowInsets.navigationBars).fireClearOfCamera()) {
            Strip(headPal)
            Box(Modifier.onFocusChanged { headOn = it.hasFocus }) {
                FireHeader(side = side(), right = { right(); if (onPicture && !upright()) app.hearth.skewer.firelight.FireArtLabel(headPal, Modifier.padding(start = 8.dp)) { Status(headPal, plain = true) } else Status(headPal) }, left = head)
            }
            Column(Modifier.weight(1f).fillMaxWidth(), content = content)
            if (bar != null) Box(Modifier.isBar()) { bar() }
            else SkewerBar(pal, said, left = { Row(Modifier.onFocusChanged { leftOn = it.hasFocus }, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = barLeft) })
        }
        // a menu keeps the controller inside until it closes
        Box(Modifier.fillMaxSize().focusProperties { exit = { FocusRequester.Cancel } }.focusGroup(), content = over)
    }
}

/** The ground under one of the kit's whole screens (settings, setup, licences): the warm background, and room for the system's bars and the camera. */
@Composable
fun Ground(background: (@Composable BoxScope.() -> Unit)? = null, over: @Composable BoxScope.() -> Unit = {}, content: @Composable () -> Unit) {
    val pal = LocalFire.current
    Box(Modifier.fillMaxSize()) {
        FireBackdrop(pal, Modifier.fillMaxSize())
        background?.invoke(this)
        Column(Modifier.fillMaxSize().then(if (upright()) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars)).windowInsetsPadding(WindowInsets.navigationBars).fireClearOfCamera()) {
            Strip()
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
        over()
    }
}

/** The clock and the battery for the kit's headers; held upright they stand in the [Strip] instead. */
@Composable fun Status(pal: FirePal = LocalFire.current, /** In a label of its own, which has the room round it. */ plain: Boolean = false) { if (!upright()) { val t = clock(); FireStatus(t.time, t.battery, pal, if (!plain) Modifier else Modifier.layout { m, c -> val p = m.measure(c); val cut = 8.dp.roundToPx(); layout(p.width - cut, p.height) { p.place(-cut, 0) } }) } }

/** What a page of Skewer does with the controller's buttons besides A and the D-pad. */
class Keys(
    val x: (() -> Unit)? = null, val y: (() -> Unit)? = null, val b: (() -> Unit)? = null, val start: (() -> Unit)? = null, val select: (() -> Unit)? = null,
    val l1: (() -> Unit)? = null, val r1: (() -> Unit)? = null, val l2: (() -> Unit)? = null, val r2: (() -> Unit)? = null,
    /** L2 and R2 go on while they are held (the caret of a text). */
    val held: Boolean = false,
) {
    fun of(code: Int): (() -> Unit)? = when (code) {
        KeyEvent.KEYCODE_BUTTON_X -> x
        KeyEvent.KEYCODE_BUTTON_Y -> y
        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK -> b
        KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU -> start
        KeyEvent.KEYCODE_BUTTON_SELECT -> select
        KeyEvent.KEYCODE_BUTTON_L1 -> l1
        KeyEvent.KEYCODE_BUTTON_R1 -> r1
        KeyEvent.KEYCODE_BUTTON_L2 -> l2
        KeyEvent.KEYCODE_BUTTON_R2 -> r2
        else -> null
    }
}

/** Asks for the focus once it can be taken: the item may be laid out only in the next frame. */
suspend fun FocusRequester.take() {
    Focused.wanted = this
    repeat(240) {
        // a request can be refused without a word (the window has no focus yet): only the Press that got it says so
        runCatching { requestFocus() }
        if (Focused.who === this || Focused.wanted !== this) return   // there, or something newer wants it
        androidx.compose.runtime.withFrameNanos { }
    }
}

/** Up from a button of the bottom bar leads back to where the focus was, not to what happens to stand above it. */
internal fun Modifier.upTo(back: () -> Unit): Modifier = this.onPreviewKeyEvent {
    if (it.type != KeyEventType.KeyDown || it.key != Key.DirectionUp) return@onPreviewKeyEvent false
    Focused.answers++; back(); true
}

/** The focus and the press of one key of the search's grid, which draws itself. */
internal fun Modifier.searchKey(row: Int, col: Int, rows: List<String>, focus: FocusRequester?, at: (Pair<Int, Int>) -> Unit, type: (String) -> Unit, left: (Pair<Int, Int>) -> Unit = {}): Modifier = composed {
    val label = rows.getOrNull(row)?.getOrNull(col)?.toString() ?: if (row < rows.size) "Enter" else listOf("Shift", "Space", "Delete", "Clear").getOrElse(col) { "" }
    val now by rememberUpdatedState { type(label) }
    val press = remember { { now() } }
    this.then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
        .onFocusChanged {
            if (it.isFocused) {
                Focused.answers++
                Focused.who = focus
                at(row to col); Focused.click = press; Focused.hold = null
                if (Focused.moved) { FireSounds.play(FireSound.Move); Focused.moved = false }
            } else left(row to col)
        }
        .clickable(remember { MutableInteractionSource() }, null, onClick = press)
}

/** As large as its place and [by] more on every side, where only a glow lies: a list that scrolls and fades leaves the focus this room (12). */
internal fun Modifier.wider(by: Dp) = layout { m, room ->
    val e = by.roundToPx()
    val p = m.measure(room.copy(minWidth = 0, minHeight = 0, maxWidth = room.maxWidth + 2 * e, maxHeight = if (room.hasBoundedHeight) room.maxHeight + 2 * e else room.maxHeight))
    layout(p.width - 2 * e, (p.height - 2 * e).coerceAtLeast(0)) { p.place(-e, -e) }
}

/** One line in the longest of these [words] that stands there whole; the last one is for where none does. */
@Composable
internal fun OneThatFits(words: List<String>, style: androidx.compose.ui.text.TextStyle) {
    val measure = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints {
        val room = constraints.maxWidth
        val said = remember(words, room, style) { words.firstOrNull { measure.measure(it, style, softWrap = false, maxLines = 1).size.width <= room } ?: words.last() }
        androidx.compose.foundation.text.BasicText(said, style = style, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}
