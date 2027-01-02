@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package app.hearth.skewer.ui

import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireRow
import app.hearth.skewer.firelight.FireHintKey
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireBarTrack
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.border
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.sp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireAboutPanel
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireHeader
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireScreenTitle
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingBar
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSettingValue
import app.hearth.skewer.firelight.FireSettingsPage
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireSwitch
import app.hearth.skewer.firelight.FireTab
import app.hearth.skewer.firelight.FireTabs
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.FireType
import kotlinx.coroutines.delay

/** The row a found setting is on: its page opens there. */
internal var jumpTo: String? = null

/** Kept while the app runs: the row a page was left on. */
private val lastRow = HashMap<String, String>()

/** The pages of this [kind] open on their first row again: after L1, R1, a tap on a tab, or a press on the card or row that leads there. Coming back from a page inside keeps the row ([lastRow]), and a found setting its own ([jumpTo]). */
internal fun firstRow(kind: String) { lastRow.keys.removeAll { it.startsWith("$kind/") } }

private fun id(l: Line) = l.kind.toString() + l.item.title + if (l.kind == PageItem.BUTTON) l.item.line else ""

/** What a page of rows knows while it shows: its rows as Peanuts has them now, in Skewer's words, and the one with the focus. */
internal class RowsState(val p: RowsFacts, private val follows: () -> Boolean) {
    var items by mutableStateOf(p.read.get())
    /** On the page behind one of its rows ([Fold]). */
    var inside: Boolean get() = folded; set(v) { folded = v; Typed.inside = v }
    private var folded by mutableStateOf(false)
    /** The player whose card had the focus last: Peanuts shows the buttons of one. */
    private var chosen: String? = null
    var laid by mutableStateOf(lay(p, items, follows()))
    var at by mutableStateOf(jumpTo?.let { t -> PageItem.ROW.toString() + t } ?: lastRow[key(p)])
    private var types by mutableStateOf<PageItem?>(null)
    /** The text of a row that is typed now, on a page of its own. */
    var typing: PageItem? get() = types; set(v) { types = v; Typed.open = v != null }
    val start = FocusRequester()
    /** The row the page opens on: it is scrolled to once the list knows its height. */
    val near = androidx.compose.foundation.relocation.BringIntoViewRequester()
    private var looked = -1
    private var update = 0
    /** The focus is on the button that stands beside the list for the row in [now]. */
    var besideOn by mutableStateOf(false)
    /** The small menu a finger opened beside a row. */
    var menu by mutableStateOf<TouchMenu?>(null)
    /** What stands beside the list for a finger: the controller reaches the same with X. */
    var panel: List<Line> = emptyList()
    /** No rows yet: the focus waits on a button of the bar. */
    internal var bare = false

    fun again() {
        val now = p.read.get()
        if (looked == SkewerLook.version && update == SkewerUpdate.turn && now.size == items.size && now.indices.all { now[it].same(items[it]) }) return
        looked = SkewerLook.version; update = SkewerUpdate.turn
        items = now
        laid = lay(p, now, follows(), inside, chosen)
    }
    fun enter(on: Boolean) { inside = on; looked = -1; at = if (on) null else lastRow[key(p)]; again() }

    /** Its values are changed right in their rows ([LocalBars]). */
    val bars get() = p.key == "TouchPage"
    /** A page about saves or backups: its small menus are solid, as everything about them. */
    val saves get() = p.kind != "settings" && Regex("(?i)save|backup").containsMatchIn(p.key + " " + p.title)
    val all get() = laid.lines + laid.bar + laid.sideRows + laid.dots
    /** Worked out once for every change, not for every row that asks. */
    val now: Line? by androidx.compose.runtime.derivedStateOf { all.firstOrNull { it.stops && id(it) == at } ?: laid.lines.firstOrNull { it.stops } ?: (if (p.key == FIGURE) laid.lines.firstOrNull { it.kind == PageItem.TEXT } else null) ?: laid.bar.firstOrNull() }

    companion object { /** The row or button with the focus, for the walk test. */ internal var focused = ""; /** Whether a row or button of a page really has it. */ internal var held = false; /** Whether the row with the focus is where one can see it. */ internal var inSight: () -> Boolean = { true }; internal var where: () -> String = { "" }; /** How the row with the focus stands in the fade of its list, null when it is clear of it ([watched]). */ internal var fade: () -> String? = { null } }
    fun on(l: Line) {
        focused = l.title; held = true; at = id(l)
        if (!inside) lastRow[key(p)] = id(l)
        if (p.kind == "settings" && l.card && l.title != "Add" && chosen != l.item.title) { chosen = l.item.title; l.item.press(); looked = -1; again() }   // Peanuts shows this player's buttons then
    }
    fun press(l: Line) {
        if (l.item.pick) { SkewerPages.activity()?.let { a -> choose(a, l.name, l.acts.map { it.title to null }, l.acts.indexOfFirst { it.item.lit }) { i -> l.acts[i].item.press(); again() } }; return }
        when {
            l.locked -> {}   // A does nothing there; a tap says who sets it (ItemRow)
            l.item.idle -> {}
            door(p, l.item) && !inside -> enter(true)
            p.kind == "settings" && OwnPages.open(l.item) -> {}
            l.card && p.kind == "settings" && l.acts.isNotEmpty() -> (l.acts.firstOrNull { it.item.title.startsWith("Switch to") } ?: l.acts[0]).let { it.item.press(); again() }
            !l.item.does -> { l.acts.firstOrNull()?.let { if (it.item.enabled) it.item.press() else FireSounds.play(FireSound.Edge); again() } }
            !l.item.enabled -> FireSounds.play(FireSound.Edge)
            l.kind == PageItem.SLIDER -> if (!bars) SliderWindow.bar(l, { all.firstOrNull { it.item.view === l.item.view }?.value.orEmpty() }, ::again)
            l.kind == PageItem.FIELD -> typing = l.item
            else -> { l.item.press(); again() }
        }
    }
}

@Composable
internal fun rememberRows(p: RowsFacts): RowsState {
    val c = LocalContext.current
    val s = remember(p) { RowsState(p) { SkewerLook.followsHearth(c) && SkewerLook.hearthThere(c) } }
    LaunchedEffect(s) { while (true) { delay(250L + s.items.size * 4); s.again() } }   // Peanuts' page writes its values when they are known, some a moment after a press
    androidx.compose.runtime.DisposableEffect(s) { onDispose { if (s.typing != null) Typed.open = false; if (s.inside) Typed.inside = false } }
    val view = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(p, s.inside, s.laid.title, s.laid.tabs.firstOrNull { it.item.lit }?.title) {
        val first = s.at == null || s.bare || s.all.none { id(it) == s.at }
        s.bare = false; jumpTo = null
        val keys = Focused.keys
        s.start.take(); repeat(3) { androidx.compose.runtime.withFrameNanos { } }; runCatching { s.near.bringIntoView() }
        // rows can come late (from the internet) or push in front of the first: until a button is pressed the focus belongs to the top row, or to the one the page was left on
        repeat(600) {
            if (Focused.keys != keys) return@LaunchedEffect
            s.bare = s.laid.lines.none { it.stops }
            delay(100)
            if (Focused.keys != keys) return@LaunchedEffect   // the player moved meanwhile
            if (view.isInTouchMode || !view.hasWindowFocus() || Popups.top(view.context as? android.app.Activity).let { if (p.kind == "popup") it?.whole == false else it != null }) return@repeat
            val to = (if (first) s.laid.lines.firstOrNull { it.stops } else null) ?: s.now ?: return@repeat
            if (RowsState.held && RowsState.focused == to.title) return@repeat
            if (id(to) != s.at) s.at = id(to)
                        androidx.compose.runtime.withFrameNanos { }
            var tries = 0
            while (tries++ < 60 && Focused.keys == keys && !(RowsState.held && RowsState.focused == to.title)) { runCatching { s.start.requestFocus() }; androidx.compose.runtime.withFrameNanos { } }
        }
    }
    return s
}

/** What A does on the row with the focus, null where it does nothing. */
private fun verb(l: Line?, word: String, bars: Boolean): String? = when { l?.kind == PageItem.TEXT || l?.item?.idle == true -> null; l != null && l.item.pick -> word; l == null || l.locked || (!l.item.does || !l.item.enabled) && l.acts.isEmpty() -> null; l.kind == PageItem.SLIDER -> if (bars) null else "Change"; l.kind == PageItem.BUTTON -> "Select"; !l.item.does -> l.acts[0].title; l.card && l.title == "Add" -> "Add"; l.card -> l.acts.firstOrNull { it.item.title.startsWith("Switch to") }?.let { "Play as" } ?: "Select"; else -> word }

/** The buttons of a row that A does not press. */
private fun more(l: Line?): List<Line> = if (l?.item?.pick == true) emptyList() else l?.acts.orEmpty().let { a -> if (l?.item?.does == false) a.drop(1) else a }.filter { it.item.enabled }

/** What a finger can do with a row besides pressing it: what X and Y do for a controller, and what A does where that has a name of its own. */
private fun menuOf(l: Line, s: RowsState, at: androidx.compose.ui.geometry.Rect): TouchMenu? {
    val acts = more(l)
    if (acts.isEmpty()) return null
    val word = verb(l, l.takeIf { it.kind == PageItem.ROW }?.let { s.laid.verbs?.invoke(it.item) } ?: s.laid.verb, s.bars)?.takeIf { it.isNotEmpty() && it != "Select" }
    return TouchMenu(l.name, listOfNotNull(word?.let { it to { s.press(l) } }) + acts.map { a -> a.title to { a.item.press(); s.again() } }, at)
}

/** A row, and where no button hints show the round button for the rest of what it does: "\u22EF" opens a small menu, a lone "Details" opens at once. */
@Composable
private fun ForFinger(l: Line, s: RowsState, row: @Composable () -> Unit) {
    val several = more(l).isNotEmpty()
    val details = !several && l.item.flip != null && l.item.view.hasOnClickListeners()
    if (hinted() || !several && !details) { row(); return }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { row() }
        if (details) Round(SkewerIcons.info, "Details") { l.item.more() } else Round(FireIcons.more, "Options") { at -> s.menu = menuOf(l, s, at) }
    }
}

/** The rows of a page, in the kit's list: every one a focus stop, and the ends scroll all the way ([FireScrollEnds]). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.RowList(s: RowsState, lines: List<Line>, state: ScrollState, empty: String, plain: Boolean = false) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val now = s.now
    RowsState.where = { "${lines.indexOf(now)} of ${lines.size}, scroll ${state.value} of ${state.maxValue}, ${state.viewportSize} high, ${Focused.bounds}" }
    RowsState.inSight = { val b = Focused.bounds; state.viewportSize > 0 && b != null && b.height > 30f && state.value <= state.maxValue }
    val none = !plain && lines.none { it.stops }   // plain: the panel itself is read ([reads])
    val stops = lines.filter { it.stops || none && it.kind == PageItem.TEXT }
    if (lines.isEmpty() && empty.isNotEmpty()) BasicText(empty.ifEmpty { "Nothing here yet" }, Modifier.padding(18.dp), style = fireText(FireType.BODY, pal.sub))
    var i = 0
    val seen = HashMap<String, Int>()
    while (i < lines.size) {
        val l = lines[i]
        val same = (seen[id(l)] ?: 0) + 1; seen[id(l)] = same
        androidx.compose.runtime.key(id(l), same) {
        val ends: @Composable (Boolean) -> Unit = { on -> FireScrollEnds(on, l === stops.firstOrNull(), l === stops.lastOrNull(), state, anim) }
        if (l.card) {
            var end = i
            while (end + 1 < lines.size && lines[end + 1].card) end++
            val group = lines.subList(i, end + 1)
            FlowRow(Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                group.forEach { c -> CardItem(c, s, if (now != null && id(c) == id(now)) s.start else null) { on -> FireScrollEnds(on, group.first() === stops.first(), group.last() === stops.last(), state, anim) } }
            }
            i = end
        } else when (l.kind) {
            PageItem.HEAD -> FireSettingGroup(l.title, pal)
            PageItem.TEXT -> if (none) Press({}, sound = null, focus = if (l === stops.first()) s.start else null) { on -> ends(on); Paragraph(l.title, on) }
                else BasicText(l.title, Modifier.padding(horizontal = 18.dp, vertical = 6.dp), style = fireText(if (plain) FireType.BODY else FireType.SMALL, pal.sub).copy(lineHeight = if (plain) 21.sp else 19.sp))
            PageItem.PROGRESS -> Progress(l.item)
            PageItem.PICTURE -> Drawing(l.item, Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().heightIn(max = 220.dp))
            PageItem.BUTTON -> {
                var end = i
                while (end + 1 < lines.size && lines[end + 1].kind == PageItem.BUTTON) end++
                val group = lines.subList(i, end + 1)
                FlowRow(Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { b -> Loose(b, s, if (b === now) s.start else null) { on -> FireScrollEnds(on, group.first() === stops.first(), group.last() === stops.last(), state, anim) } }
                }
                i = end
            }
            else -> if (l.item.title == "Accent" && s.p.key == "look") Box(if (l === now) Modifier.bringIntoViewRequester(s.near) else Modifier) { Column { Accents(l, if (l === now) s.start else null, { on -> ends(on) }) { s.on(l) } } }
            else Box(if (l === now) Modifier.bringIntoViewRequester(s.near) else Modifier) { ForFinger(l, s) { ItemRow(l, if (l === now) s.start else null, { s.press(l) }, { s.again() }, { on -> ends(on) }, { s.on(l) }) } }
        }
        }
        i++
    }
}

/** A list too long to be there all at once (every build kit there is): only the rows in sight are made. */
@Composable
private fun ColumnScope.LongList(s: RowsState, lines: List<Line>) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    val first = lines.firstOrNull { it.stops }
    val last = lines.lastOrNull { it.stops }
    RowsState.inSight = { true }
    LaunchedEffect(s, s.laid.title) { val i = lines.indexOfFirst { it === s.now }; if (i > 3) state.scrollToItem(i - 1) }
    // its rows can change by themselves (notes that open, a driver that arrives): the one with the focus then comes back into sight
    val air = with(androidx.compose.ui.platform.LocalDensity.current) { FireSpec.LIST_AIR.toPx() }
    val place = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    LaunchedEffect(lines) {
        repeat(4) {   // more than once: the focus may move, or a row grow, just while the list changes
            repeat(2) { androidx.compose.runtime.withFrameNanos { } }
            for (i in 0 until 60) { if (!state.isScrollInProgress) break; androidx.compose.runtime.withFrameNanos { } }
            val by = outOfSight(place[0], air)
            if (by != 0f) { if (anim) state.animateScrollBy(by) else state.scrollBy(by) }
            kotlinx.coroutines.delay(150)
        }
    }
    androidx.compose.foundation.lazy.LazyColumn(
        Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { place[0] = it }.watched({ if (state.canScrollBackward) 999 else 0 }, { if (state.canScrollForward) 999 else 0 }).fireListFade(state), state, verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(lines.size) { i ->
            val l = lines[i]
            when {
                l.kind == PageItem.HEAD -> FireSettingGroup(l.title, pal)
                !l.stops -> BasicText(l.title, Modifier.padding(horizontal = 18.dp, vertical = 6.dp), style = fireText(FireType.SMALL, pal.sub))
                else -> { val now = l === s.now; ForFinger(l, s) { ItemRow(l, if (now) s.start else null, { s.press(l) }, { s.again() }, { on -> FireScrollEnds(on, l === first, l === last, state, anim) }, { s.on(l) }) } }
            }
        }
    }
}
private const val LONG = 60

/** A loose button of a page. */
@Composable
private fun Loose(b: Line, s: RowsState, focus: FocusRequester?, modifier: Modifier = Modifier, ends: @Composable (Boolean) -> Unit = {}) {
    Press({ s.press(b) }, modifier, onFocus = { s.on(b) }, focus = focus) { f -> ends(f); FireButton(b.title, LocalFire.current, f, Modifier.alpha(if (b.item.view.isEnabled && b.item.enabled) 1f else GREYED), icon = if (b.title == "From a file") FireIcons.folder else null, animate = LocalAnim.current) }
}

/** "60%", "12" or "Off" as a number; null for other words ("Set in Hearth"). */
private fun amount(s: String): Int? = if (s == "Off") 0 else s.removeSuffix("%").toIntOrNull()

/** What the row of a field of several lines says: how many there are. */
private fun linesOf(text: String): String = text.lines().count { it.isNotBlank() }.let { if (it == 0) "Write" else if (it == 1) "1 line" else "$it lines" }

/** Whether a value is changed on a bar right in its row: only where its effect stands beside it (the touch controls). Everywhere else the row opens the window for it ([SliderWindow]). */
internal val LocalBars = androidx.compose.runtime.compositionLocalOf { false }

/** How a button that can't be pressed now is drawn (the guide). */
internal const val GREYED = 0.4f

/** One row with the kit's own parts: a switch, a bar, swatches or a value at its right. */
@Composable
internal fun ItemRow(l: Line, focus: FocusRequester?, press: () -> Unit, changed: () -> Unit, ends: @Composable (Boolean) -> Unit = {}, onFocus: () -> Unit = {}) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val x = l.item
    val quiet = l.locked || x.idle || !x.does && l.acts.isEmpty()
    val bar = x.kind == PageItem.SLIDER && LocalBars.current
    Press(
        press, onFocus = onFocus, focus = focus, onHold = if (x.flip != null && x.view.hasOnClickListeners()) ({ x.more() }) else null,
        onStep = if (bar) ({ by -> x.step(by); changed() }) else null, sound = if (bar || quiet) null else FireSound.Select,
    ) { f ->
        ends(f)
        val b = x.picture
        val end: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            when {
                x.kind == PageItem.FIELD -> FireSettingValue(if (x.example != null) linesOf(x.line) else x.line.ifEmpty { "Write" }, pal, f, animate = anim)
                x.kind == PageItem.SLIDER -> FireSettingBar(x.at, l.value.ifEmpty { "${(x.at * 100).toInt()}%" }, pal, f, anim)
                (x.title == "Sound volume" || x.title == BLUR_ROW) && !l.locked && amount(l.value) != null -> FireSettingBar(amount(l.value)!! / (if (x.title == BLUR_ROW) 30f else 100f), l.value, pal, f, anim)
                x.on != null && l.ember != null -> FireSettingValue(l.value, pal, f, opens = false, animate = anim)
                x.on != null && l.locked && l.value.isNotEmpty() -> FireSettingValue(l.value, pal, f, opens = false, animate = anim)
                x.on != null -> FireSwitch(x.on == true, pal, onFocusFill = f)
                else -> { if (x.kind == PageItem.ROW && x.at > 0f) FireBarTrack(x.at, pal, (if (f) pal.onFocus else pal.text).copy(alpha = 0.16f), Modifier.width(120.dp)); if (l.cap) FireHintKey(l.value, pal) else FireSettingValue(l.value.ifEmpty { if (!x.does) l.acts.firstOrNull()?.title.orEmpty() else "" }, pal, f, opens = (x.opens || !x.does && l.acts.isNotEmpty()) && !l.locked, animate = anim, ember = if (x.mark) true else null) }
            }
        }
        val m = Modifier.alpha(if (x.enabled || l.locked || f) 1f else FireSpec.LOCKED_ALPHA)   // with the focus its words are read at full strength, as in FireSettingRow
        if (x.title == "Check for updates") app.hearth.skewer.firelight.FireUpdateRow(SkewerUpdate.now(LocalContext.current), pal, f, animate = anim)
        else if (bar) BarRow(l.title, l.value.ifEmpty { "${(x.at * 100).toInt()}%" }, x.at, f, m)
        else if (l.icon != null) FireRow(l.title, pal, f, m, sub = l.sub, icon = l.icon, animate = anim)
        else if (b == null) FireSettingRow(l.title, pal, f, sub = l.sub, ember = l.ember, animate = anim, locked = l.locked || !x.enabled, lock = l.locked, onLockedTap = if (l.locked) ({ SkewerMessage.tell(HEARTH_SETS) }) else null, download = x.loads?.let { d -> app.hearth.skewer.firelight.FireDownload(d.takeIf { it >= 0 }) }, right = end)
        else FireRow(l.title, pal, f, m, sub = l.sub, ember = l.ember, animate = anim, leading = { Image(b.asImageBitmap(), null, Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop) }, trailing = end)
    }
}

/** A setting that is an amount: its name and value, and the bar under them over the whole row. */
@Composable
internal fun BarRow(title: String, value: String, at: Float, f: Boolean, modifier: Modifier = Modifier) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    Column(
        modifier.fillMaxWidth().heightIn(min = 54.dp).fireFocus(f, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).clip(shape).fireFocusFill(f, pal, shape, anim).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            BasicText(title, Modifier.weight(1f), style = fireText(app.hearth.skewer.firelight.FireType.ROW, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(value, style = fireText(FireType.HINT, fireInk(f, pal.onFocusSub, pal.sub, anim), FontWeight.SemiBold), maxLines = 1)
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.CenterStart) {
            FireBarTrack(at, pal, if (f) pal.onFocusSub.copy(alpha = 0.25f) else pal.text.copy(alpha = 0.16f))
            Box(Modifier.padding(start = (maxWidth - 16.dp) * at.coerceIn(0f, 1f)).size(16.dp).background(if (f) pal.onFocus else pal.accent, RoundedCornerShape(50)))
        }
    }
}

/** A drawing of one of Peanuts' own views (a controller, a Mii), drawn again while it shows. */
@Composable
internal fun Drawing(x: PageItem, modifier: Modifier = Modifier) {
    val v = x.view
    if (dev.peanuts.controllers.SkewerPads.`is`(v)) PadPicture(v, modifier) { ViewPicture(x, modifier) } else ViewPicture(x, modifier)
}

@Composable
private fun ViewPicture(x: PageItem, modifier: Modifier) {
    val v = x.view
    if (v.width <= 0 || v.height <= 0) return
    var frame by remember(v) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(v) {
        val two = arrayOfNulls<Bitmap>(2)
        var n = 0
        while (true) {
            val b = two[n].takeIf { it?.width == v.width && it.height == v.height } ?: Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { two[n] = it }
            b.eraseColor(0)
            runCatching { v.draw(Canvas(b)) }
            frame = b
            n = 1 - n
            delay(if (v.javaClass.simpleName == "PadView") 40 else 250)
        }
    }
    frame?.let { Image(it.asImageBitmap(), x.title.ifEmpty { null }, modifier.aspectRatio(v.width / v.height.toFloat()), contentScale = ContentScale.Fit) }
}

@Composable
private fun rowKeys(s: RowsState, setKeys: (Keys) -> Unit, back: () -> Unit, step: ((Int) -> Unit)?) {
    val n = s.now
    val c = LocalContext.current
    val acts = more(n)
    val copy = acts.firstOrNull { it.title == "Copy" }   // two buttons of a card: Copy on Y, the other on X, no list between
    val rest = acts.filter { it !== copy }
    val more: (() -> Unit)? = byX(s, rest).let { all -> if (all.isEmpty()) null else ({ options(c, s, n, all) }) } ?: n?.item?.takeIf { it.flip != null && it.view.hasOnClickListeners() }?.let { x -> { FireSounds.play(FireSound.Select); x.more() } }
    val y: (() -> Unit)? = if (copy != null) ({ FireSounds.play(FireSound.Select); copy.item.press(); s.again() }) else s.laid.y?.let { { FireSounds.play(FireSound.Select); if (it.kind == PageItem.FIELD) s.typing = it.item else it.item.press(); s.again() } } ?: if (s.laid.all) ({ tickAll(s) }) else null
    val go = s.laid.bar.firstOrNull { it.title == SEND && it.item.enabled }
    SideEffect { setKeys(Keys(x = more, y = y, b = back, start = go?.let { { FireSounds.play(FireSound.Select); it.item.press() } }, l1 = step?.let { { it(-1) } }, r1 = step?.let { { it(1) } })) }
}

/** What X does: the row's own buttons ([rest]), else the page's, and in both cases what stands beside the list for a finger. */
private fun byX(s: RowsState, rest: List<Line>): List<Line> = rest.ifEmpty { listOfNotNull(s.laid.x.takeIf { s.laid.bare == null }) } + s.panel.filter { it.item.enabled }

/** One button: it is pressed; several: they are listed, a switch with how it stands. */
private fun options(c: android.content.Context, s: RowsState, l: Line?, acts: List<Line>) {
    if (acts.size == 1) { FireSounds.play(FireSound.Select); acts[0].item.press(); s.again() }
    else choose(c, l?.takeIf { it.kind == PageItem.ROW }?.name ?: s.laid.title, acts.map { a -> a.title to (a.item.on?.let { if (it) "On" else "Off" } ?: a.value.ifEmpty { null }) }, -1, solid = s.saves) { acts[it].item.press(); s.again() }
}

/** Y on a list of ticks: all of them, or none when all are on already. */
private fun tickAll(s: RowsState) {
    val rows = s.laid.lines.filter { it.item.on != null }
    val to = rows.any { it.item.on == false }
    FireSounds.play(FireSound.Select)
    rows.filter { it.item.on != to }.forEach { it.item.press() }
    s.again()
}

private fun hintsOf(c: android.content.Context, s: RowsState, back: () -> Unit, step: ((Int) -> Unit)?): List<FireHint> {
    val n = s.now
    val copy = more(n).firstOrNull { it.title == "Copy" }
    return listOfNotNull(
        (if (s.besideOn || n != null && (n in s.laid.bar || n in s.laid.sideRows) || s.laid.bare != null) "Select" else verb(n, n?.takeIf { it.kind == PageItem.ROW }?.let { s.laid.verbs?.invoke(it.item) } ?: s.laid.verb, s.bars)?.ifEmpty { null })?.let { v -> FireHint("A", v, onClick = { n?.let { s.press(it) } }) }, if (n?.kind == PageItem.SLIDER && s.bars && !n.locked && n.item.enabled) FireHint("D-pad", "Change") else null,
        copy?.let { FireHint("Y", "Copy", onClick = { it.item.press(); s.again() }) },
        byX(s, more(n).filter { it !== copy }).let { a -> if (a.size == 1) FireHint("X", a[0].title, onClick = { options(c, s, n, a) }) else if (a.size > 1) FireHint("X", "Options", onClick = { options(c, s, n, a) }) else null }
            ?: if (n?.item?.flip != null && n.item.view.hasOnClickListeners()) FireHint("X", "Details", onClick = { n.item.more() }) else null,
        s.laid.y.takeIf { s.laid.bare == null }?.let { FireHint("Y", it.title, onClick = { if (it.kind == PageItem.FIELD) s.typing = it.item else it.item.press() }) } ?: if (s.laid.all) FireHint("Y", "All", onClick = { tickAll(s) }) else null,
        s.laid.bar.firstOrNull { it.title == SEND && it.item.enabled }?.let { FireHint("Start", SEND, onClick = { it.item.press() }) },
        FireHint("B", "Back", onClick = back), if (step != null) FireHint("L1/R1", if (s.p.kind == "settings" || s.p.kind == "area") "Page" else s.laid.tabWord, onFirst = { step(-1) }, onClick = { step(1) }) else null,
    )
}

/** One of Settings' cards or an area of a game: the tabs, the rows, and beside them what the row with the focus does. */
@Composable
fun RowsPage(p: RowsFacts, setKeys: (Keys) -> Unit) {
    if (p.kind == "area" && p.key == "amiibo") FiguresFacts.now?.let { FiguresPage(it, p, setKeys); return }
    if (p.kind == "page" && p.tabs.isEmpty()) { DeepPage(p, setKeys); return }   // Advanced: a page of its own, not one of a game's
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val s = rememberRows(p)
    s.typing?.let { f -> TextEntry(f.title, f.line, setKeys, { t -> (f.view as? android.widget.EditText)?.setText(t); s.typing = null }, { s.typing = null }, f.example); return }
    val back = { FireSounds.play(FireSound.Back); if (s.menu != null) s.menu = null else p.back.run() }
    val real = p.tabs.filter { it.second.isNotEmpty() }
    fun step(by: Int) { val i = real.indexOfFirst { it.first == p.key }; if (i >= 0 && real.size > 1) { FireSounds.play(FireSound.Tab); firstRow(p.kind); p.go.accept(real[(i + by + real.size) % real.size].first) } }
    val turns: ((Int) -> Unit)? = if (real.size > 1) ::step else null
    rowKeys(s, setKeys, back, turns)
    var backOn by remember { mutableStateOf(false) }
    val onBack = Modifier.pressed({ back() }, sound = null) { backOn = it }
    val state = remember(key(p)) { ScrollState(0) }   // another tab starts at its top
    val tabs = p.tabs.map { if (it.second.isEmpty()) FireTab("", separator = true) else FireTab(it.second) }
    val active = p.tabs.indexOfFirst { it.first == p.key }.coerceAtLeast(0)
    val tab: (Int) -> Modifier = { i ->
        val t = p.tabs[i]
        if (t.second.isEmpty()) Modifier else Modifier.tapOnly { if (t.first != p.key) { FireSounds.play(FireSound.Tab); firstRow(p.kind); p.go.accept(t.first) } }
    }
    val wide = !upright() && LocalConfiguration.current.screenWidthDp >= 700
    val about: (@Composable () -> Unit)? = if (!wide) null else ({
        val n = s.now
        // on one of the four themes its small picture stands there; while Hearth sets the theme there is one locked row, with the usual words
        val theme = if (p.key == "look" && n != null && !n.locked) app.hearth.skewer.firelight.FireTheme.entries.firstOrNull { it.word == n.item.title } else null
        if (theme != null) app.hearth.skewer.firelight.FireThemePanel(FireApp.Skewer, theme, SkewerLook.accentColor(LocalContext.current), pal, width = 244.dp)
        else FireAboutPanel(n?.name ?: p.title, n?.about ?: p.line, pal, Modifier.width(244.dp), extra = if (!LocalInputModeManager.current.inputMode.let { it == androidx.compose.ui.input.InputMode.Touch } || s.laid.bar.isEmpty() && n?.acts.isNullOrEmpty()) null else ({   // for a finger: with a controller X opens the same, and the panel never has the focus
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (s.laid.bar + n?.acts.orEmpty()).forEach { b -> Loose(b, s, if (b === n) s.start else null) } }
        }))
    })
    val hints = hintsOf(LocalContext.current, s, back, turns)
    val rows: @Composable ColumnScope.() -> Unit = { RowList(s, if (wide) s.laid.lines else s.all, state, p.line) }
    if (p.kind == "settings") Ground(over = { TouchMenuHost(s.menu, s.saves) { s.menu = null } }) {
        FireSettingsPage(
            FireApp.Hearth, "Skewer", p.title, tabs, active, pal, side = side(), animate = anim, headerRight = { Status() }, hints = shownHints(if (backOn) elsewhere(hints) else hints), keys = hinted(), tabModifier = tab,
            onBack = {}, backFocused = backOn, backModifier = onBack, listState = state, onL1 = { step(-1) }, onR1 = { step(1) }, about = about, rows = rows,
        )
    } else Ground(over = { TouchMenuHost(s.menu, s.saves) { s.menu = null } }) {
        val g = Model.game
        PageFrame(g?.name ?: "", if (upright()) null else p.title, backOn, onBack, hints, tabs = { FireTabs(tabs, active, pal, Modifier.padding(start = side(), end = side(), bottom = 6.dp), focused = false, keys = hinted(), animate = anim, tabModifier = tab, onL1 = { step(-1) }, onR1 = { step(1) }, scrolls = true) }) {
            ListAndAside(state, about, rows = rows)
        }
    }
}

/** The frame of a page that is no settings card: the kit's header with the page's name, and its hint bar. */
@Composable
internal fun PageFrame(title: String, sub: String?, backOn: Boolean, back: Modifier, hints: List<FireHint>, barLeft: @Composable RowScope.() -> Unit = {}, tabs: (@Composable () -> Unit)? = null, /** The large row in place of the bar ([WideBar]). */ wide: (@Composable () -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) {
    val pal = LocalFire.current
    Column(Modifier.fillMaxSize()) {
        FireHeader(side = side(), right = { Status() }) {
            FireScreenTitle(title, pal, sub = sub, onBack = {}, backFocused = backOn, backModifier = back, animate = LocalAnim.current)
        }
        tabs?.invoke()
        body()
        if (wide != null) wide() else SkewerBar(pal, if (backOn) elsewhere(hints) else hints, side = side(), left = barLeft)
    }
}

/** Whether what has the focus stands in the list at [p]; a button of the bar below it doesn't, however near it is. */
private fun within(p: androidx.compose.ui.layout.LayoutCoordinates, c: androidx.compose.ui.layout.LayoutCoordinates) = generateSequence(c) { it.parentCoordinates }.any { it === p }
/** Lets the walk test see whether the row with the focus stands clear of this list's fade; [above] and [below]: how much more of the list lies there. */
@Composable
internal fun Modifier.watched(above: () -> Int, below: () -> Int): Modifier {
    val reach = with(androidx.compose.ui.platform.LocalDensity.current) { FireSpec.LIST_FADE.toPx() }
    return this.onGloballyPositioned { p ->
        RowsState.fade = {
            val c = Focused.place
            if (!p.isAttached || c == null || !c.isAttached || !RowsState.held || !within(p, c)) null else {
                val b = p.localBoundingBoxOf(c, clipBounds = false); val high = p.size.height
                if (b.center.x !in 0f..p.size.width.toFloat() || b.center.y < 0 && above() == 0 || b.center.y > high && below() == 0 || b.height + 2 * reach > high) null
                else if (b.top < minOf(reach, above().toFloat()) - 1f || high - b.bottom < minOf(reach, below().toFloat()) - 1f) "from ${b.top} to ${b.bottom} of $high, ${above()} above, ${below()} below" else null
            }
        }
    }
}
/** How far the list at [p] has to scroll so that the row with the focus stands clear of its ends; 0 when it does, or when the focus is elsewhere. */
private fun outOfSight(p: androidx.compose.ui.layout.LayoutCoordinates?, air: Float): Float {
    val c = Focused.place
    if (p == null || c == null || !p.isAttached || !c.isAttached || !RowsState.held || !within(p, c)) return 0f
    val b = p.localBoundingBoxOf(c, clipBounds = false)
    return if (b.center.x !in 0f..p.size.width.toFloat() || b.height <= 0f) 0f else app.hearth.skewer.firelight.fireAirScroll(b.top, b.height, p.size.height.toFloat(), air)
}
/** The same for a list whose rows can grow or shrink by themselves (a download that ends, notes that open): the row with the focus then comes back into sight. */
@Composable internal fun Modifier.watched(s: ScrollState): Modifier {
    val air = with(androidx.compose.ui.platform.LocalDensity.current) { FireSpec.LIST_AIR.toPx() }
    val anim = LocalAnim.current
    val list = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    LaunchedEffect(s.maxValue) {
        if (s.maxValue !in 1 until Int.MAX_VALUE) return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { }
        val by = outOfSight(list[0], air)
        if (by != 0f) { if (anim) s.animateScrollBy(by) else s.scrollBy(by) }
    }
    return watched({ s.value }, { s.maxValue - s.value }).onGloballyPositioned { list[0] = it }
}

/** The list in its glass panel, whose ends fade where more of it lies, and the panel beside it. */
@Composable
internal fun ColumnScope.ListAndAside(state: ScrollState?, aside: (@Composable () -> Unit)?, frame: Modifier = Modifier, rows: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.weight(1f).padding(start = side(), end = side(), top = 6.dp, bottom = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
        Column(
            Modifier.weight(1f).fillMaxHeight().then(frame).fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(8.dp).then(if (state != null) Modifier.watched(state).fireListFade(state).verticalScroll(state) else Modifier),
            verticalArrangement = Arrangement.spacedBy(2.dp), content = rows,
        )
        aside?.invoke()
    }
}

/** Only the panel with its list. */
@Composable
internal fun ColumnScope.ListPanel(state: ScrollState, rows: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.weight(1f).fillMaxWidth().fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(8.dp).watched(state).fireListFade(state).verticalScroll(state),
    verticalArrangement = Arrangement.spacedBy(2.dp), content = rows,
)

/** The panel beside a deeper page's list: a drawing, a serif title, texts, buttons. */
@Composable
internal fun Aside(modifier: Modifier = Modifier.width(280.dp), middle: Boolean = false, state: ScrollState = rememberScrollState(), frame: Modifier = Modifier, /** Its buttons: always in sight, what stands over them scrolls. */ foot: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val across = if (middle) Alignment.CenterHorizontally else Alignment.Start
    if (foot != null) {
        Column(modifier.fillMaxHeight().then(frame).fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp, if (middle) Alignment.CenterVertically else Alignment.Top), horizontalAlignment = across) {
            Column(Modifier.weight(1f, fill = false).fillMaxWidth().fireListFade(state).verticalScroll(state).padding(horizontal = 22.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = across, content = content)
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = across, content = foot)
        }
        return
    }
    Column(
        modifier.fillMaxHeight().then(frame).fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).fireListFade(state).verticalScroll(state).padding(22.dp),
        verticalArrangement = if (middle) Arrangement.spacedBy(10.dp, Alignment.CenterVertically) else Arrangement.spacedBy(10.dp), horizontalAlignment = if (middle) Alignment.CenterHorizontally else Alignment.Start, content = content,
    )
}

/** A player, a Mii or a picture as a card: what it looks like, its name, a line. */
@Composable
private fun CardItem(l: Line, s: RowsState, focus: FocusRequester?, ends: @Composable (Boolean) -> Unit = {}) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Box {
    Press({ s.press(l) }, Modifier.width(118.dp).height(118.dp), onFocus = { s.on(l) }, focus = focus) { f ->
        ends(f)
        if (s.p.key == "MiiActivity") {   // a face, large in the middle
            Column(Modifier.fillMaxSize().fireFocus(f, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, anim).clip(shape).fireFocusFill(f, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                val b = l.item.picture
                if (b != null) Image(b.asImageBitmap(), null, Modifier.size(66.dp).clip(RoundedCornerShape(50)), contentScale = ContentScale.Crop)
                else if (l.title == "New") FireIcon(FireIcons.plus, fireInk(f, pal.onFocus, pal.text, anim), size = 24.dp)
                else Box(Modifier.size(66.dp).background(if (f) pal.onFocus.copy(alpha = 0.14f) else pal.glass, RoundedCornerShape(50)), contentAlignment = Alignment.Center) { BasicText(l.title.take(1).uppercase(), style = fireTitle(26.sp, fireInk(f, pal.onFocus, pal.text, anim))) }
                BasicText(l.title, style = fireText(FireType.BODY, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else Column(Modifier.fillMaxSize().fireFocus(f, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, anim).clip(shape).fireFocusFill(f, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            val b = l.item.picture
            val add = l.title == "Add" || l.title == "New"
            if (b != null) Image(b.asImageBitmap(), null, Modifier.size(46.dp).clip(RoundedCornerShape(50)), contentScale = ContentScale.Crop)
            else Box(Modifier.size(46.dp).then(if (add) Modifier else Modifier.background(if (f) pal.onFocus.copy(alpha = 0.14f) else pal.glass, RoundedCornerShape(50))), contentAlignment = Alignment.Center) {
                if (add) FireIcon(FireIcons.plus, fireInk(f, pal.onFocus, pal.sub, anim), size = 24.dp) else BasicText(l.title.take(1).uppercase(), style = fireTitle(20.sp, fireInk(f, pal.onFocus, pal.text, anim)))
            }
            Column {
                BasicText(l.title, style = fireText(FireType.BODY, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                l.sub?.let { BasicText(it, style = fireText(FireType.SMALL, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
    if (!hinted() && more(l).isNotEmpty()) Round(FireIcons.more, "Options", Modifier.align(Alignment.TopEnd), size = 32.dp) { at -> s.menu = menuOf(l, s, at) }
    }
}

/** The page's name where it has little room. */
private fun short(title: String) = if (title == "Leftovers and old files") "Leftovers" else title

/** Under the list of a narrow page: the number or the verdict that stands beside it on a wide one. */
@Composable
private fun Verdict(l: Laid) {
    val pal = LocalFire.current
    Column(Modifier.padding(start = side(), end = side(), bottom = FireSpec.EDGE).fillMaxWidth().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        l.asideTitle?.let { BasicText(it, style = fireTitle(FireType.CARD_TITLE, pal.text).copy(textAlign = TextAlign.Center)) }
        l.asideText?.takeIf { it.isNotBlank() }?.let { BasicText(it.replace(Regex("\n+"), " \u00B7 "), style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 21.sp, textAlign = TextAlign.Center)) }
    }
}

/** What a page's main action is called here; it stands at the right of the large row, in the accent. None of them takes something away. */
private val MAINS = setOf("Update all", SEND, "Use this", "Check again", "From a file", "Add a folder", "Test every button")

/** The large row of a page where no hints show: what belongs to the whole page, the main action last, with the search at its end. Null: nothing for it, or the buttons stand beside a picture. */
@Composable
private fun touchRow(l: Laid, s: RowsState, n: Line?, told: Boolean): (@Composable () -> Unit)? {
    if (hinted() || l.dots.isNotEmpty() || l.bar.isEmpty() && l.x == null && !(l.all && !told)) return null
    val y = if (told) null else l.y
    return { WideBar(end = y?.let { { WideSearch(it.title) { if (it.kind == PageItem.FIELD) s.typing = it.item else it.item.press(); s.again() } } }) {
        if (l.all && !told) WideAct(if (l.lines.any { it.item.on == false }) "Choose all" else "Choose none", sound = null) { tickAll(s) }
        l.x?.let { x -> WideAct(x.title) { x.item.press(); s.again() } }
        l.bar.sortedBy { it.title in MAINS }.forEach { b -> WideAct(b.title, main = b.title in MAINS, able = b.item.view.isEnabled && b.item.enabled, focus = if (b === n && l.bare?.help == null) s.start else null, onFocus = { s.on(b) }) { s.press(b) } }
    } }
}

/**
 * One of Peanuts' deeper pages (a screen or a popup of its own there): its rows at the left, or cards over the whole width; what it draws, counts or explains
 * at the right; its loose buttons in the bar.
 */
@Composable
internal fun DeepPage(p: RowsFacts, setKeys: (Keys) -> Unit, host: Popup? = null) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val s = rememberRows(p)
    if (host != null) androidx.compose.runtime.SideEffect { host.title = s.laid.title; if (host.first == null) host.first = s.now?.title; host.at = if (Focused.who === s.start || Focused.wanted === s.start) RowsState.focused else host.at }
    s.typing?.let { f -> TextEntry(f.title, f.line, setKeys, { t -> (f.view as? android.widget.EditText)?.setText(t); s.typing = null }, { s.typing = null }, f.example); return }
    val back = { FireSounds.play(FireSound.Back); if (s.menu != null) s.menu = null else if (s.inside) s.enter(false) else p.back.run() }
    val l = s.laid
    val lit = l.tabs.indexOfFirst { it.item.lit }.coerceAtLeast(0)
    val step: ((Int) -> Unit)? = if (l.tabs.size < 2) null else ({ by -> FireSounds.play(FireSound.Tab); l.tabs[(lit + by + l.tabs.size) % l.tabs.size].item.press(); s.again() })
    var backOn by remember { mutableStateOf(false) }
    // an empty page without a button: the focus is on the way back
    val alone = l.bare != null && l.bare.help == null && l.bar.isEmpty()
    val onBack = Modifier.pressed({ back() }, focus = if (alone) s.start else null, sound = null) { backOn = it }
    val state = rememberScrollState()
    val wide = !upright() && LocalConfiguration.current.screenWidthDp >= 700
    val n = s.now
    val picture = l.picture
    val told = p.key == FIGURE || p.key == SPACE && l.lines.none { it.stops }   // a text that is read: no line of it takes the focus
    if (told) StickScrolls(state)
    val about = n?.about?.takeIf { it.length > 24 && it != n.sub }
    val beside = wide && !l.grid && (picture != null || l.aside.isNotEmpty() || l.asideText != null || about != null || l.icon != null || l.big || l.sideRows.isNotEmpty())
    val tabRow: (@Composable () -> Unit)? = if (l.tabs.isEmpty() || !l.tabRow) null else ({
        FireTabs(l.tabs.map { FireTab(it.title) }, lit, pal, Modifier.padding(start = side(), end = side(), bottom = 6.dp), focused = false, keys = hinted(), animate = anim, tabModifier = { i -> Modifier.tapOnly { FireSounds.play(FireSound.Tab); l.tabs[i].item.press(); s.again() } }, onL1 = { step?.invoke(-1) }, onR1 = { step?.invoke(1) }, scrolls = true)
    })
    val finger = !hinted() && !told && l.dots.isEmpty()
    s.panel = if (l.bare != null) l.sideRows else if (!wide) emptyList() else if (l.dots.isNotEmpty()) l.bar else if (!beside) emptyList() else l.sideRows + (if (l.barBeside) l.bar else emptyList()) + listOfNotNull(n?.item?.beside?.let { Line(it, it.title) })
    rowKeys(s, setKeys, back, step)
    androidx.compose.runtime.CompositionLocalProvider(LocalBars provides s.bars) { Ground(over = { TouchMenuHost(s.menu, s.saves) { s.menu = null } }) {
        PageFrame(if (upright() || LocalConfiguration.current.screenWidthDp < 600) short(l.title) else l.title, if (upright()) null else l.sub, backOn, onBack, hintsOf(LocalContext.current, s, back, step), wide = touchRow(l, s, n, told), barLeft = { if ((wide || told) && !l.barBeside && l.dots.isEmpty()) l.bar.forEach { b -> if (told && !b.item.enabled) FireButton(b.title, pal, false, Modifier.alpha(GREYED), animate = anim) else Loose(b, s, if (b === n && l.bare?.help == null) s.start else null) } }, tabs = tabRow) {
            if (l.bare != null) {
                val help = l.bare.help?.let { h -> (l.sideRows + l.bar + l.lines).firstOrNull { it.item.title == h } }
                EmptyPage(l.bare.title, l.bare.text, Modifier.weight(1f).fillMaxWidth(), if (help == null) null else ({ Press({ s.press(help) }, onFocus = { s.on(help) }, focus = s.start) { f -> FireButton(help.title, pal, f, style = app.hearth.skewer.firelight.FireButtonStyle.Primary, animate = anim) } }))
            } else if (l.grid && l.dots.isNotEmpty()) PicturePage(l, s, n, state, !upright())   // a 4:3 and a square screen have room for both beside each other
            else if (l.grid) {
                Column(Modifier.weight(1f).fillMaxWidth().fireListFade(state).verticalScroll(state).padding(horizontal = side(), vertical = FireSpec.EDGE)) {
                    RowList(s, l.lines.map { if (it.kind == PageItem.ROW) Line(it.item, it.title, it.sub ?: it.value.ifEmpty { null }, "", it.about, it.name, it.ember, it.locked, it.acts, card = true) else it }, state, "")
                    if (picture != null || l.sideRows.isNotEmpty()) RowList(s, l.sideRows, state, "")
                }
            } else ListAndAside(if (l.lines.size > LONG) null else state, if (!beside) null else ({
                val middle = l.icon != null || l.big || picture != null
                val own = n?.item?.beside
                Aside(middle = middle, foot = if (!(l.barBeside && l.bar.isNotEmpty()) && own == null) null else ({
                    if (l.barBeside) l.bar.forEach { b -> Loose(b, s, if (b === n) s.start else null) }
                    own?.let { b -> Beside(b, s) }
                })) {
                    if (picture != null) Drawing(picture, Modifier.fillMaxWidth())
                    if (s.p.key == FIGURE) FigurePicture(s.items.firstOrNull { it.title.startsWith("figure:") }?.title?.substring(7).orEmpty(), 150.dp)
                    else if (s.p.key == TVS) TvPicture(s.items.any { it.title == "TV connected" })
                    else if (l.icon != null) FireIcon(l.icon, pal.accent, size = 44.dp)
                    val title = l.asideTitle ?: n?.name?.takeIf { about != null && picture == null && p.key != VERSIONS }
                    if (title != null) BasicText(title, style = fireTitle(if (l.big) FireType.STATE_TITLE else FireType.CARD_TITLE, pal.text).copy(textAlign = if (middle) TextAlign.Center else TextAlign.Start), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    l.sideRows.forEach { r -> SideRow(r, s, if (r === n) s.start else null) }
                    val say = if (picture != null && !dev.peanuts.controllers.SkewerPads.`is`(picture.view)) listOfNotNull(l.asideText) else if (picture != null) (l.aside.filter { it.title.startsWith("Connect a controller") }.map { it.title }.ifEmpty { listOf("What you press lights up") }) else listOfNotNull(about).plus(l.aside.map { it.title }).plus(if (about != null && l.icon != null) emptyList() else listOfNotNull(l.asideText))
                    say.flatMap { it.split("\n") }.filter { it.isNotBlank() }.forEach { t -> BasicText(t, style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 22.sp, textAlign = if (middle) TextAlign.Center else TextAlign.Start)) }
                }
            }), frame = if (told) Modifier.reads(state, s.start) { on -> if (on) s.laid.lines.firstOrNull { it.kind == PageItem.TEXT }?.let { s.on(it) } } else Modifier) {
                if (!wide && picture != null) Drawing(picture, Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(0.8f).heightIn(max = 240.dp))
                if (l.lines.size > LONG) LongList(s, if (wide) l.lines else l.sideRows + (if (finger) emptyList() else l.bar) + l.lines) else RowList(s, if (wide) l.lines else l.lines + l.sideRows + (if (told || finger) emptyList() else l.bar) + if (picture != null) emptyList() else l.aside, state, "", plain = told)
            }
            if (!wide && l.big && !l.grid) Verdict(l)
        }
    } }
}

/** The pictures to choose from as a grid of round ones; beside them the chosen one large, its background's colours and the button that takes it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.PicturePage(l: Laid, s: RowsState, n: Line?, state: ScrollState, wide: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val chosen = l.lines.firstOrNull { it.item.lit } ?: l.lines.firstOrNull { it.item.picture != null }
    val color = l.dots.firstOrNull { it.item.lit }?.item?.tint ?: l.dots[0].item.tint
    val panel: @Composable () -> Unit = {
        Aside(if (wide) Modifier.width(280.dp) else Modifier.fillMaxWidth(), middle = true, foot = { l.bar.forEach { b -> Loose(b, s, if (b === n) s.start else null) } }) {
            Box(Modifier.size(76.dp).background(androidx.compose.ui.graphics.Color(color), RoundedCornerShape(50)).clip(RoundedCornerShape(50)), contentAlignment = Alignment.Center) { chosen?.item?.picture?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
            BasicText("Background", style = fireText(FireType.HINT, pal.sub))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                l.dots.forEach { d -> Press({ s.press(d) }, onFocus = { s.on(d) }, focus = if (d === n) s.start else null) { f ->
                    Box(Modifier.size(30.dp).fireFocus(f, FireFocusKind.Dense, 15.dp, pal, anim).background(androidx.compose.ui.graphics.Color(d.item.tint), RoundedCornerShape(50)).then(if (d.item.tint == color) Modifier.border(2.dp, pal.accent, RoundedCornerShape(50)) else Modifier))
                } }
            }
        }
    }
    val grid: @Composable (Modifier) -> Unit = { m ->
        FlowRow(m.fireListFade(state).verticalScroll(state).padding(FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            l.lines.filter { it.kind == PageItem.ROW }.forEach { c ->
                Press({ s.press(c) }, onFocus = { s.on(c) }, focus = if (c === n) s.start else null) { f ->
                    Box(Modifier.size(72.dp).fireFocus(f, FireFocusKind.Grow, 36.dp, pal, anim).clip(RoundedCornerShape(50)).fireFocusFill(f, pal, RoundedCornerShape(50), anim, Modifier.fireGlass(pal, RoundedCornerShape(50))).padding(if (c.item.picture != null) 4.dp else 0.dp), contentAlignment = Alignment.Center) {
                        val b = c.item.picture
                        if (b != null) Image(b.asImageBitmap(), c.title, Modifier.fillMaxSize().clip(RoundedCornerShape(50)), contentScale = ContentScale.Crop)
                        else if (c.title == "New") FireIcon(FireIcons.plus, fireInk(f, pal.onFocus, pal.sub, anim), size = 24.dp)
                        else BasicText(c.title.take(1).uppercase(), style = fireTitle(22.sp, fireInk(f, pal.onFocus, pal.text, anim)))
                    }
                }
            }
        }
    }
    if (wide) Row(Modifier.weight(1f).padding(start = side(), end = side(), top = 6.dp, bottom = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) { grid(Modifier.weight(1f).fillMaxHeight()); panel() }
    else Column(Modifier.weight(1f).padding(horizontal = side(), vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) { grid(Modifier.weight(0.45f).fillMaxWidth()); Box(if (upright()) Modifier.height(330.dp) else Modifier.weight(0.55f)) { panel() } }
}

/** The button beside the list that belongs to the row with the focus: the row stays the chosen one. */
@Composable
private fun Beside(b: PageItem, s: RowsState) {
    var on by remember { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { s.besideOn = false } }
    Box(Modifier.pressed({ b.press() }) { on = it; s.besideOn = it; if (it) { RowsState.focused = b.title; RowsState.held = true } }) { FireButton(b.title, LocalFire.current, on, animate = LocalAnim.current) }
}

/** A row in the panel beside a list: its name, and its value under it. */
@Composable
private fun SideRow(l: Line, s: RowsState, focus: FocusRequester?) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    Press({ s.press(l) }, Modifier.fillMaxWidth(), onFocus = { s.on(l) }, focus = focus) { f ->
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).fireFocus(f, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).fireFocusFill(f, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(l.title, style = fireText(FireType.HINT, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (l.item.on == null) l.value.ifEmpty { l.sub }?.let { BasicText(it, style = fireText(FireType.SMALL, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            l.item.on?.let { FireSwitch(it, pal, onFocusFill = f) } ?: BasicText("\u203A", style = fireText(FireType.ARROW, fireInk(f, pal.onFocusSub, pal.sub, anim)))
        }
    }
}

/** Taps for a finger; the controller never stops here. */
internal fun Modifier.tapOnly(run: () -> Unit): Modifier = composed {
    val go by androidx.compose.runtime.rememberUpdatedState(run)   // the same gesture all along: a tap is not lost when the page is drawn anew under the finger
    Modifier.pointerInput(Unit) { detectTapGestures { go() } }
}
