package app.hearth.skewer.ui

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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireAboutPanel
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireBottomBar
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
import app.hearth.skewer.firelight.FireSwatches
import app.hearth.skewer.firelight.FireSwitch
import app.hearth.skewer.firelight.FireTab
import app.hearth.skewer.firelight.FireTabs
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import kotlinx.coroutines.delay

/** The row a found setting is on: its page opens there. */
internal var jumpTo: String? = null

/** Kept while the app runs: the row a page was left on. */
private val lastRow = HashMap<String, String>()

private fun id(l: Line) = l.kind.toString() + l.item.title + if (l.kind == PageItem.BUTTON) l.item.line else ""

/** What a page of rows knows while it shows: its rows as Peanuts has them now, in Skewer's words, and the one with the focus. */
internal class RowsState(val p: RowsFacts, private val follows: () -> Boolean) {
    var items by mutableStateOf(p.read.get())
    var laid by mutableStateOf(lay(p, items, follows()))
    var at by mutableStateOf(jumpTo?.let { t -> PageItem.ROW.toString() + t } ?: lastRow[key(p)])
    var typing by mutableStateOf<PageItem?>(null)
    val start = FocusRequester()
    private var looked = -1

    fun again() {
        val now = p.read.get()
        if (looked == SkewerLook.version && now.size == items.size && now.indices.all { now[it].same(items[it]) }) return
        looked = SkewerLook.version
        items = now
        laid = lay(p, now, follows())
    }

    val all get() = laid.lines + laid.bar
    val now: Line? get() = all.firstOrNull { it.stops && id(it) == at } ?: laid.lines.firstOrNull { it.stops } ?: laid.bar.firstOrNull()

    companion object { /** The row or button with the focus, for the walk test. */ internal var focused = "" }
    fun on(l: Line) { focused = l.title; at = id(l); lastRow[key(p)] = id(l) }
    fun press(l: Line) {
        when {
            l.locked || !l.item.does -> {}
            !l.item.enabled -> FireSounds.play(FireSound.Edge)
            l.kind == PageItem.FIELD -> typing = l.item
            else -> { l.item.press(); again() }
        }
    }
}

@Composable
internal fun rememberRows(p: RowsFacts): RowsState {
    val c = LocalContext.current
    val s = remember(p) { RowsState(p) { SkewerLook.followsHearth(c) && SkewerLook.hearthThere(c) } }
    LaunchedEffect(s) { while (true) { delay(250); s.again() } }   // Peanuts' page writes its values when they are known, some a moment after a press
    LaunchedEffect(p.key) { jumpTo = null; s.start.take() }
    return s
}

/** What A does on the row with the focus, null where it does nothing. */
private fun verb(l: Line?, word: String): String? = when { l == null || l.locked || !l.item.does || l.kind == PageItem.SLIDER -> null; l.kind == PageItem.BUTTON -> "Select"; else -> word }

/** The rows of a page, in the kit's list: every one a focus stop, and the ends scroll all the way ([FireScrollEnds]). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.RowList(s: RowsState, lines: List<Line>, state: ScrollState, empty: String) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val now = s.now
    val none = lines.none { it.stops }
    val stops = lines.filter { it.stops || none && it.kind == PageItem.TEXT }
    if (lines.isEmpty()) BasicText(empty.ifEmpty { "Nothing here yet" }, Modifier.padding(18.dp), style = fireText(15.sp, pal.sub))
    var i = 0
    while (i < lines.size) {
        val l = lines[i]
        val ends: @Composable (Boolean) -> Unit = { on -> FireScrollEnds(on, l === stops.firstOrNull(), l === stops.lastOrNull(), state, anim) }
        when (l.kind) {
            PageItem.HEAD -> FireSettingGroup(l.title, pal)
            PageItem.TEXT -> if (none) Press({}, sound = null, focus = if (l === stops.first()) s.start else null) { on -> ends(on); Paragraph(l.title, on) }
                else BasicText(l.title, Modifier.padding(horizontal = 18.dp, vertical = 6.dp), style = fireText(13.sp, pal.sub, FontWeight.Normal).copy(lineHeight = 19.sp))
            PageItem.PROGRESS -> FireLoadingLine(pal, Modifier.padding(horizontal = 18.dp, vertical = 12.dp), progress = l.item.at.takeIf { it >= 0 }, animate = anim)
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
            else -> ItemRow(l, if (l === now) s.start else null, { s.press(l) }, { s.again() }, { on -> ends(on) }, { s.on(l) })
        }
        i++
    }
}

/** A loose button of a page. */
@Composable
private fun Loose(b: Line, s: RowsState, focus: FocusRequester?, modifier: Modifier = Modifier, ends: @Composable (Boolean) -> Unit = {}) {
    Press({ s.press(b) }, modifier, onFocus = { s.on(b) }, focus = focus) { f -> ends(f); FireButton(b.title, LocalFire.current, f, Modifier.alpha(if (b.item.view.isEnabled) 1f else 0.45f), animate = LocalAnim.current) }
}

/** One row with the kit's own parts: a switch, a bar, swatches or a value at its right. */
@Composable
internal fun ItemRow(l: Line, focus: FocusRequester?, press: () -> Unit, changed: () -> Unit, ends: @Composable (Boolean) -> Unit = {}, onFocus: () -> Unit = {}) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val x = l.item
    val quiet = l.locked || !x.does
    Press(
        press, onFocus = onFocus, focus = focus, onHold = if (x.flip != null && x.view.hasOnClickListeners()) ({ x.more() }) else null,
        onStep = if (x.kind == PageItem.SLIDER) ({ by -> x.step(by); changed() }) else null, sound = if (x.kind == PageItem.SLIDER || quiet) null else FireSound.Select,
    ) { f ->
        ends(f)
        FireSettingRow(l.title, pal, f, Modifier.alpha(if (x.enabled || l.locked) 1f else 0.45f), sub = l.sub, ember = l.ember, animate = anim, locked = l.locked) {
            val b = x.picture
            when {
                x.kind == PageItem.SLIDER -> FireSettingBar(x.at, l.value.ifEmpty { "${(x.at * 100).toInt()}%" }, pal, f, anim)
                x.kind == PageItem.FIELD -> FireSettingValue(x.line.ifEmpty { "Write" }, pal, f, animate = anim)
                x.title == "Accent" -> FireSwatches(swatches(), 0, pal)
                x.title == "Sound volume" && l.value.endsWith("%") -> FireSettingBar((l.value.dropLast(1).toIntOrNull() ?: 0) / 100f, l.value, pal, f, anim)
                x.on != null -> FireSwitch(x.on == true, pal, onFocusFill = f)
                else -> { if (b != null) Image(b.asImageBitmap(), null, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop); FireSettingValue(l.value, pal, f, opens = x.opens && !l.locked, animate = anim) }
            }
        }
    }
}

/** The accent in use, ringed, and a few of the others. */
@Composable
private fun swatches(): List<androidx.compose.ui.graphics.Color> {
    val name = SkewerLook.accentName(LocalContext.current)
    val all = SkewerLook.ACCENTS
    return listOf(all.firstOrNull { it.first == name } ?: all[1]).plus(all.filter { it.first != name }.take(if (upright()) 2 else 4)).map { it.second }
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
    val more: (() -> Unit)? = n?.item?.takeIf { it.flip != null && it.view.hasOnClickListeners() }?.let { x -> { FireSounds.play(FireSound.Select); x.more() } }
    SideEffect { setKeys(Keys(x = more, b = back, l1 = step?.let { { it(-1) } }, r1 = step?.let { { it(1) } })) }
}

private fun hintsOf(s: RowsState, back: () -> Unit, step: ((Int) -> Unit)?): List<FireHint> {
    val n = s.now
    return listOfNotNull(
        verb(n, s.laid.verb)?.let { v -> FireHint("A", v, onClick = { n?.let { s.press(it) } }) }, if (n?.kind == PageItem.SLIDER) FireHint("D-pad", "Change") else null,
        if (n?.item?.flip != null && n.item.view.hasOnClickListeners()) FireHint("X", "Details", onClick = { n.item.more() }) else null, FireHint("B", "Back", onClick = back), if (step != null) FireHint("L1/R1", "Page", onClick = { step(1) }) else null,
    )
}

/** One of Settings' cards or an area of a game: the tabs, the rows, and beside them what the row with the focus does. */
@Composable
fun RowsPage(p: RowsFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val s = rememberRows(p)
    s.typing?.let { f -> TextEntry(f.title, f.line, setKeys, { t -> (f.view as? android.widget.EditText)?.setText(t); s.typing = null }) { s.typing = null }; return }
    val back = { FireSounds.play(FireSound.Back); p.back.run() }
    val real = p.tabs.filter { it.second.isNotEmpty() }
    fun step(by: Int) { val i = real.indexOfFirst { it.first == p.key }; if (i >= 0 && real.size > 1) { FireSounds.play(FireSound.Tab); p.go.accept(real[(i + by + real.size) % real.size].first) } }
    val turns: ((Int) -> Unit)? = if (real.size > 1) ::step else null
    rowKeys(s, setKeys, back, turns)
    var backOn by remember { mutableStateOf(false) }
    val onBack = Modifier.pressed({ back() }, sound = null) { backOn = it }
    val state = rememberScrollState()
    val tabs = p.tabs.map { if (it.second.isEmpty()) FireTab("", separator = true) else FireTab(it.second) }
    val active = p.tabs.indexOfFirst { it.first == p.key }.coerceAtLeast(0)
    val tab: (Int) -> Modifier = { i ->
        val t = p.tabs[i]
        if (t.second.isEmpty()) Modifier else Modifier.tapOnly { if (t.first != p.key) { FireSounds.play(FireSound.Tab); p.go.accept(t.first) } }
    }
    val wide = !upright() && LocalConfiguration.current.screenWidthDp >= 700
    val about: (@Composable () -> Unit)? = if (!wide) null else ({
        val n = s.now
        FireAboutPanel(n?.name ?: p.title, n?.about ?: p.line, pal, Modifier.width(244.dp), extra = if (s.laid.bar.isEmpty()) null else ({
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { s.laid.bar.forEach { b -> Loose(b, s, if (b === n) s.start else null) } }
        }))
    })
    val hints = hintsOf(s, back, turns)
    val rows: @Composable ColumnScope.() -> Unit = { RowList(s, if (wide) s.laid.lines else s.all, state, p.line) }
    if (p.kind == "settings") Ground {
        FireSettingsPage(
            FireApp.Hearth, "Skewer", p.title, tabs, active, pal, side = side(), animate = anim, headerRight = { Status() }, hints = hints, tabModifier = tab,
            onBack = {}, backFocused = backOn, backModifier = onBack, listState = state, onL1 = { step(-1) }, onR1 = { step(1) }, about = about, rows = rows,
        )
    } else Ground {
        val g = Model.game
        PageFrame(g?.name ?: "", if (upright()) null else p.title, backOn, onBack, hints, tabs = { FireTabs(tabs, active, pal, Modifier.padding(start = side(), end = side(), bottom = 6.dp), focused = false, animate = anim, tabModifier = tab, onL1 = { step(-1) }, onR1 = { step(1) }, scrolls = true) }) {
            ListAndAside(state, about, rows)
        }
    }
}

/** The frame of a page that is no settings card: the kit's header with the page's name, and its hint bar. */
@Composable
internal fun PageFrame(title: String, sub: String?, backOn: Boolean, back: Modifier, hints: List<FireHint>, barLeft: @Composable RowScope.() -> Unit = {}, tabs: (@Composable () -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) {
    val pal = LocalFire.current
    Column(Modifier.fillMaxSize()) {
        FireHeader(side = side(), right = { Status() }) { FireScreenTitle(title, pal, sub = sub, onBack = {}, backFocused = backOn, backModifier = back, animate = LocalAnim.current) }
        tabs?.invoke()
        body()
        FireBottomBar(pal, hints, side = side(), left = barLeft)
    }
}

/** The list in its glass panel, whose ends fade where more of it lies, and the panel beside it. */
@Composable
internal fun ColumnScope.ListAndAside(state: ScrollState, aside: (@Composable () -> Unit)?, rows: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.weight(1f).padding(start = side(), end = side(), top = 6.dp, bottom = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
        Column(
            Modifier.weight(1f).fillMaxHeight().fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(8.dp).fireListFade(state).verticalScroll(state),
            verticalArrangement = Arrangement.spacedBy(2.dp), content = rows,
        )
        aside?.invoke()
    }
}

/** Only the panel with its list. */
@Composable
internal fun ColumnScope.ListPanel(state: ScrollState, rows: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.weight(1f).fillMaxWidth().fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(8.dp).fireListFade(state).verticalScroll(state),
    verticalArrangement = Arrangement.spacedBy(2.dp), content = rows,
)

/** The panel beside a deeper page's list: a drawing, a serif title, texts, buttons. */
@Composable
internal fun Aside(modifier: Modifier = Modifier.width(280.dp), content: @Composable ColumnScope.() -> Unit) {
    val state = rememberScrollState()
    Column(
        modifier.fillMaxHeight().fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).fireListFade(state).verticalScroll(state).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content,
    )
}

/** One of Peanuts' deeper pages (a screen of its own there): its rows at the left, what it draws or explains at the right, its loose buttons in the bar. */
@Composable
internal fun DeepPage(p: RowsFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val s = rememberRows(p)
    s.typing?.let { f -> TextEntry(f.title, f.line, setKeys, { t -> (f.view as? android.widget.EditText)?.setText(t); s.typing = null }) { s.typing = null }; return }
    val back = { FireSounds.play(FireSound.Back); p.back.run() }
    rowKeys(s, setKeys, back, null)
    var backOn by remember { mutableStateOf(false) }
    val onBack = Modifier.pressed({ back() }, sound = null) { backOn = it }
    val state = rememberScrollState()
    val l = s.laid
    val wide = !upright() && LocalConfiguration.current.screenWidthDp >= 700
    val n = s.now
    val picture = l.picture
    val about = n?.about?.takeIf { it.length > 24 && it != n.sub }
    Ground {
        PageFrame(l.title, if (upright()) null else l.sub, backOn, onBack, hintsOf(s, back, null), barLeft = { if (wide) l.bar.forEach { b -> Loose(b, s, if (b === n) s.start else null) } }) {
            ListAndAside(state, if (!wide || picture == null && l.aside.isEmpty() && l.asideText == null && about == null) null else ({
                Aside {
                    if (picture != null) Drawing(picture, Modifier.fillMaxWidth())
                    val title = l.asideTitle ?: n?.name?.takeIf { about != null }
                    if (title != null) BasicText(title, style = fireTitle(24.sp, pal.text), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    listOfNotNull(about).plus(l.aside.map { it.title }).plus(listOfNotNull(l.asideText)).forEach { t -> BasicText(t, style = fireText(14.sp, pal.sub, FontWeight.Normal).copy(lineHeight = 21.sp)) }
                }
            })) {
                if (!wide && picture != null) Drawing(picture, Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(0.8f).heightIn(max = 240.dp))
                RowList(s, if (wide) l.lines else l.lines + l.bar + l.aside, state, "")
            }
        }
    }
}

/** Taps for a finger; the controller never stops here. */
internal fun Modifier.tapOnly(run: () -> Unit): Modifier = this.pointerInput(run) { detectTapGestures { run() } }
