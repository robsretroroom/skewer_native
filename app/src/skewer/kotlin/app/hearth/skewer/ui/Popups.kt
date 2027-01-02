package app.hearth.skewer.ui

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireType
import android.app.Activity
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireDialogCard
import app.hearth.skewer.firelight.FireDialogSpec
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireScrim
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireStillKeep
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireText
import kotlinx.coroutines.delay

/** A button of a popup. [main]: what the popup is about; [careful]: a yes that takes something away, so the focus starts on the other one. */
class PopupButton(@JvmField val label: String, @JvmField val main: Boolean, @JvmField val enabled: Boolean, @JvmField val careful: Boolean, @JvmField val run: Runnable) {
    fun same(o: PopupButton) = label == o.label && main == o.main && enabled == o.enabled
}

/** How the buttons of every window look, here and over a game: the main action has the accent, also one that takes something away; every other one is quiet, and so is one that stands alone and only closes. Never glass. */
object WindowButtons {
    private val closes = Regex("(?i)cancel|close|ok|got it|not now|later|hide|back|keep playing")
    private val alone = Regex("(?i)done")
    @JvmStatic fun accent(label: String, main: Boolean, lone: Boolean): Boolean = main && if (lone) !closes.matches(label.trim()) && !alone.matches(label.trim()) else !closes.matches(label.trim()) || label.trim().equals("ok", true)
    internal fun style(b: PopupButton, all: List<PopupButton>): FireButtonStyle = if (accent(b.label, b.main, all.size == 1)) FireButtonStyle.Accent else FireButtonStyle.Quiet
}

/** What a popup shows now. [chosen]: the place in [items] of the current choice, -1 without one. */
class PopupFacts(@JvmField val title: String, @JvmField val items: List<PageItem>, @JvmField val buttons: List<PopupButton>, @JvmField val chosen: Int) {
    /** Several of [items] can be chosen: A changes one and the popup stays, Start is the main button, and their number stands beside the buttons. */
    @JvmField var several = false
    fun same(o: PopupFacts) = title == o.title && chosen == o.chosen && items.size == o.items.size && buttons.size == o.buttons.size && items.indices.all { items[it].same(o.items[it]) } && buttons.indices.all { buttons[it].same(o.buttons[it]) }
}

/** One popup over a screen: what it says, asked again while it shows, and what B or a tap beside it does. */
class Popup(@JvmField val owner: Activity, @JvmField val read: java.util.function.Supplier<PopupFacts>, @JvmField val cancel: Runnable) {
    /** While it [waits] for a button of the controller (a mapping), every press and push is its own. */
    @JvmField internal var rawKey: java.util.function.Predicate<android.view.KeyEvent>? = null
    fun setRaw(p: java.util.function.Predicate<android.view.KeyEvent>) { rawKey = p }
    internal var rawMove: java.util.function.Predicate<android.view.MotionEvent>? = null
    fun setMoves(p: java.util.function.Predicate<android.view.MotionEvent>) { rawMove = p }
    private var asks: java.util.function.BooleanSupplier? = null
    fun setWaits(p: java.util.function.BooleanSupplier) { asks = p }
    internal val buttoned get() = runCatching { read.get().buttons.isNotEmpty() }.getOrDefault(false)
    internal val waits get() = asks?.asBoolean == true
    /** Its button is for a finger alone, so it never looks as if the controller had it ([ConfirmAsk]). */
    internal var plain = false
    internal val showing get() = this in Popups.open
    internal var opener: FocusRequester? = null
    internal var screen: String = ""
    /** Where its focus belongs at first, and where it is: the walk test reads both. */
    internal var first: String? = null
    internal var at: String? = null
    internal var title: String = ""
    /** Solid also with "See-through menus": everything about backups, saves, restoring, deleting and moving, and what asks for the confirm button. A window is glass only where it is nothing but a list to choose one thing from. */
    @JvmField var solid = false
    /** A page of Skewer's own in place of a card. */
    internal var page: (@Composable (Popup, (Keys?) -> Unit) -> Unit)? = null
    /** A card that draws itself (the update). */
    internal var draw: (@Composable (Popup, (Keys?) -> Unit) -> Unit)? = null
    /** Drawn as a whole page, not as a card. */
    internal val whole by lazy { page != null || isPage(read.get().title) }
}

/** The one host of Skewer's popups, with Hearth's focus rules: a popup takes the focus until it has it, keeps it inside, and gives it back to what opened it. */
object Popups {
    internal val open = mutableStateListOf<Popup>()
    /** Lets the focus out of a popup that is closing; without it the way back would be refused. */
    internal var letsGo = false
    private val main = Handler(Looper.getMainLooper())
    /** When a window with buttons was there last: a list that opens from one is solid, as it is. */
    private var buttons = 0L

    /** Whether popups of this activity are drawn here: one of Skewer's screens covers it. */
    @JvmStatic fun hosts(a: Activity): Boolean { if (a.javaClass.simpleName == "ClearDataPage") Layers.cover(a); return Layers.of(a)?.let { it.shows || it.a.javaClass.simpleName == "ClearDataPage" } == true }   // that screen is only its question

    fun top(a: Activity?): Popup? = open.lastOrNull { it.owner === a }

    @JvmStatic fun open(p: Popup) {
        if (p in open) return
        p.opener = Focused.last
        p.screen = Layers.of(p.owner)?.place().orEmpty()
        if (android.os.SystemClock.uptimeMillis() - Focused.pressed > 300) FireSounds.play(FireSound.Open)
        if (open.any { it.owner === p.owner && !it.whole && it.buttoned } || android.os.SystemClock.uptimeMillis() - buttons < 300) p.solid = true
        open += p
    }

    /** It is gone: the focus goes back at once, before the popup leaves the screen, so it never lands on the first item on the way; and once more a moment later. */
    @JvmStatic fun closed(p: Popup) {
        if (p !in open) return
        val top = open.last() === p
        val back = p.opener
        val same = { open.none { it.owner === p.owner } && Layers.of(p.owner)?.place().orEmpty() == p.screen }
        if (top && android.os.SystemClock.uptimeMillis() - Focused.pressed > 300) FireSounds.play(FireSound.Close)
        if (p.buttoned) buttons = android.os.SystemClock.uptimeMillis()
        letsGo = true
        if (back != null && top) runCatching { back.requestFocus() }
        open -= p
        letsGo = false
        if (back != null && top) main.postDelayed({ if (same()) { Focused.moved = false; runCatching { back.requestFocus() } } }, 160)
    }

    internal fun back(p: Popup) { p.cancel.run() }
}

/** The popups of [a] over its screen; the screen's own keys rest while one shows ([Layer.key]). */
@Composable
/** [base]: the page below, as [Pages] has it. */
internal fun PopupHost(a: Activity, base: Any? = null, setKeys: (Keys?) -> Unit) {
    val p = Popups.top(a)
    if (p == null) LaunchedEffect(Unit) { setKeys(null) }
    // a card that a page opened lies over that page, which stays as it was and has its buttons again when the card is gone
    val page = Popups.open.lastOrNull { it.owner === a && it.whole }
    // one still of the page for all windows that follow each other over it, solid ones too
    if (p != null && p !== page) key(page) { FireStillKeep(LocalFire.current) }
    if (page != null) Pages(Spot(page to Typed.deep, Popups.open.count { it.owner === a && it.whole } * 4 + Typed.deep), 1) { androidx.compose.runtime.CompositionLocalProvider(LocalCovered provides (p !== page)) { key(page) {
        val held = remember { arrayOfNulls<Keys>(1) }
        val set: (Keys?) -> Unit = remember { { k -> held[0] = k; if (Popups.top(a) === page) setKeys(k) } }
        LaunchedEffect(p) { if (p === page) held[0]?.let(setKeys) }
        PopupPage(page, set)
    } } }
    app.hearth.skewer.firelight.FireOverlays(p?.takeIf { it !== page }, LocalAnim.current, page = listOf(base, page)) { if (p != null && p !== page) key(p) { p.draw?.invoke(p, setKeys) ?: androidx.compose.runtime.CompositionLocalProvider(LocalBars provides a.javaClass.simpleName.startsWith("Touch")) { PopupCard(p, setKeys) } } }
}

/** One of Peanuts' popups that is a whole page here: the same rows and buttons, on the page's own ground. */
@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
private fun PopupPage(p: Popup, setKeys: (Keys?) -> Unit) {
    val title = remember(p) { p.read.get().title }
    val facts = remember(p) { RowsFacts("popup", title, title, "", emptyList(), {}, { p.cancel.run() }) { p.read.get().let { f -> f.items + f.buttons.filter { it.label != "Cancel" && it.label != "Close" }.map { b -> PageItem(PageItem.BUTTON, b.label, "", p.owner.window.decorView).also { it.act = b.run; it.enabled = b.enabled } } } } }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }.focusProperties { exit = { if (Popups.letsGo || Popups.top(p.owner) !== p) FocusRequester.Default else FocusRequester.Cancel } }.focusGroup()) {
        val own = p.page
        if (own != null) own(p) { setKeys(it) } else if (title == BRING) BringPage(p) { setKeys(it) } else if (title == CHANGES) ChangesPage(p, { setKeys(it) }) else if (title == MAPPING) MappingPage(facts, { setKeys(it) }, p) else DeepPage(facts, { setKeys(it) }, p)
    }
}

@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
private fun PopupCard(p: Popup, setKeys: (Keys?) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var f by remember { mutableStateOf(p.read.get()) }
    LaunchedEffect(p) { while (true) { delay(200); val n = p.read.get(); if (!n.same(f)) f = n } }
    sayPopup(f).let { w -> sliderOf(f, w)?.let { bar -> SheetSlider(p, f, bar, { f = p.read.get() }, w, setKeys); return } }
    val cancel = { Popups.back(p) }
    val left = remember { p.at }   // another window lay over this one: the focus is back on the row it came from
    var typing by remember { mutableStateOf<PageItem?>(null) }
    typing?.let { x -> Pages(Spot("typing", 0), 1) { TextEntry(x.title, x.line, { setKeys(it) }, { t -> (x.view as? android.widget.EditText)?.setText(t); typing = null }, { typing = null }, x.example) }; return }
    LaunchedEffect(Unit) { setKeys(Keys(b = cancel, start = if (f.several) ({ f.buttons.lastOrNull { it.main && it.enabled }?.let { FireSounds.play(FireSound.Select); it.run.run() } }) else null)) }
    var has by remember { mutableStateOf(false) }
    val start = remember { FocusRequester() }
    val fm = LocalFocusManager.current
    // whatever had the focus before is let go, and the popup asks again and again until it really has it (as Hearth's host)
    LaunchedEffect(p) {
        delay(60)
        var tries = 0
        while (tries < 30) {
            if (!has) { runCatching { fm.clearFocus(true) }; runCatching { start.requestFocus() } }
            tries++
            delay(if (tries < 8) 80 else 200)
        }
    }
    val say = remember(f) { sayPopup(f) }
    val rows = say.rows
    val texts = rows.filter { it.kind == PageItem.TEXT }
    // the text stands over the rows as the kit's own; a long one scrolls, a paragraph at a time
    val low = LocalConfiguration.current.screenHeightDp / androidx.compose.ui.platform.LocalDensity.current.fontScale < 460   // there the rows need the room
    val long = texts.sumOf { it.title.length } > (if (low && rows.any { it.stops }) 120 else 320) || rows.any { it.kind == PageItem.PICTURE } || rows.indexOfLast { it.kind == PageItem.TEXT } > rows.indexOfFirst { it.stops }.let { if (it < 0) 999 else it }
    val head = if (long || texts.isEmpty()) null else texts.joinToString("\n\n") { it.title }
    val body = if (head != null) rows.filter { it.kind != PageItem.TEXT } else rows
    val stops = body.filter { it.stops || it.kind == PageItem.TEXT }
    val first = body.firstOrNull { it.stops && it.title == left } ?: say.chosen ?: body.firstOrNull { it.item.picked == true && !f.several } ?: body.firstOrNull { it.stops && (it.item.does || f.buttons.none { b -> b.careful }) }
    val number = "${body.count { it.item.picked == true }} selected"
    val narrow = upright()   // there the buttons need the whole width: the number stands over them
    val main = f.buttons.lastOrNull { it.main }
    val button = if (first != null && first.stops) null else if (main != null && !main.careful && !long) main else f.buttons.firstOrNull { !it.main } ?: main   // careful: Cancel first
    SideEffect { p.title = say.title; if (p.first == null) p.first = button?.label ?: first?.title ?: f.buttons.lastOrNull()?.label ?: texts.firstOrNull()?.title }
    // Peanuts asks for a button there, or only a finger answers: then no button of the controller has a word
    // a window to read, with one button: A presses it wherever the focus is, and that is its one hint
    val shut = f.buttons.singleOrNull()?.takeIf { body.none { x -> x.stops } }
    var on by remember { mutableStateOf<String?>(null) }   // the button with the focus
    val grey = (if (shut != null) shut else f.buttons.firstOrNull { it.label == on })?.enabled == false
    val view = androidx.compose.ui.platform.LocalView.current
    val hints = if (p.waits || p.plain) emptyList() else if (shut != null) (if (grey) emptyList() else listOf(FireHint("A", shut.label, onClick = { shut.run.run() }))) else listOfNotNull(
        if (grey || f.buttons.isEmpty() && body.none { it.stops }) null else FireHint("A", "Select", onClick = { Focused.click?.invoke() }), FireHint("B", if (f.several) "Cancel" else "Back", onClick = cancel),   // what was ticked is taken back
        f.buttons.lastOrNull { it.main && it.enabled }?.takeIf { f.several }?.let { b -> FireHint("Start", b.label, onClick = { FireSounds.play(FireSound.Select); b.run.run() }) },
    )
    WindowPlace(cancel, hints) {
        FireDialogCard(
            say.title, pal,
            Modifier.align(Alignment.Center).pointerInput(Unit) { detectTapGestures { } }
                .focusProperties { exit = { if (Popups.letsGo) FocusRequester.Default else FocusRequester.Cancel } }.onFocusChanged { has = it.hasFocus }.focusGroup(),
            text = head, glass = glassy(p, f, body, head), animate = anim, maxWidth = if (long || f.several || body.any { (it.sub?.length ?: 0) > 40 || it.title.length > 34 }) FireDialogSpec.WIDE else FireDialogSpec.MAX_WIDTH,
            content = if (body.isEmpty()) null else ({
                val state = rememberScrollState()
                // the buttons keep their height and the rows get what is left (the kit's window)
                Column(Modifier.weight(1f, fill = false).wider(12.dp).fireListFade(state).verticalScroll(state).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    body.forEach { x ->
                        val ends: @Composable (Boolean) -> Unit = { on -> FireScrollEnds(on, x === stops.first(), x === stops.last(), state, anim) }
                        when (x.kind) {
                            PageItem.HEAD -> FireSettingGroup(x.title, pal)
                            PageItem.TEXT -> Press({ if (!view.isInTouchMode) shut?.takeIf { it.enabled }?.run?.run() }, sound = null, onFocus = { p.at = x.title }, focus = if (button == null && x === first) start else null) { on -> ends(on); Paragraph(x.title, on) }
                            PageItem.PROGRESS -> Progress(x.item)
                            PageItem.PICTURE -> Drawing(x.item, Modifier.fillMaxWidth().heightIn(max = 220.dp))
                            else -> ItemRow(x, if (x === first && button == null) start else null, {
                                if (x.kind == PageItem.FIELD) typing = x.item
                                else if (x.kind == PageItem.SLIDER) SliderWindow.bar(x, { sayPopup(p.read.get()).rows.firstOrNull { it.item.view === x.item.view }?.value.orEmpty() }) { f = p.read.get() }
                                else { x.item.press(); f = p.read.get() }
                            }, { f = p.read.get() }, ends) { p.at = x.title }
                        }
                    }
                }
                if (f.several && narrow) BasicText(number, Modifier.padding(top = 10.dp), style = fireText(FireType.HINT, pal.sub), maxLines = 1)
            }),
            buttons = if (f.buttons.isEmpty()) null else ({
            if (f.several && !narrow) BasicText(number, Modifier.weight(1f), style = fireText(FireType.HINT, pal.sub), maxLines = 1)
            f.buttons.forEach { b ->
                Press({ if (b.enabled) b.run.run() else FireSounds.play(FireSound.Edge) }, Modifier.onFocusChanged { if (it.hasFocus) on = b.label else if (on == b.label) on = null }, onFocus = { p.at = b.label }, focus = if (b === button || button == null && first == null && b === f.buttons.last()) start else null, sound = if (b.main) FireSound.Select else null) { on ->
                    FireButton(b.label, pal, on && !p.plain, Modifier.alpha(if (b.enabled) 1f else GREYED), style = WindowButtons.style(b, f.buttons), animate = anim)
                }
            }
            }),
        )
    }
}

/** Whether a window only offers a list to choose one thing from: then it is glass with "See-through menus". */
private fun glassy(p: Popup, f: PopupFacts, body: List<Line>, head: String?) =
    !p.solid && !p.waits && !f.several && head == null && f.buttons.isEmpty() && body.any { it.stops } && body.all { it.kind == PageItem.ROW || it.kind == PageItem.HEAD } && !SOLID.containsMatchIn(f.title)
/** The lists of Peanuts' about saves and backups, and the one that resets a game's layout: solid, by their titles. */
private val SOLID = Regex("(?i)\\b(saves?|backups?|restore|import which|games with their own layout|firmware|add a folder|delete|remove|replace|move)\\b")

/** A page and the windows over it. */
@Composable
internal fun Covered(a: Activity, page: @Composable () -> Unit) = androidx.compose.runtime.CompositionLocalProvider(LocalCovered provides (Popups.top(a) != null), content = page)

/** Whether a window lies over this page: its bar then belongs to the window. */
internal val LocalCovered = androidx.compose.runtime.compositionLocalOf { false }

/** Whether a window here lies right over the setup, not over a page that the setup opened. */
@Composable
private fun overSetup(): Boolean { val a = activityOf(androidx.compose.ui.platform.LocalContext.current); return a != null && setupOf === a && Popups.open.none { it.owner === a && it.whole } }

/** Where a window stands: over the dimmed page, in the middle of what the hint bar leaves, so it never reaches into the bar; a tap beside it closes it. [hints] are the window's own; over the setup there are none, as it has none itself. */
@Composable
internal fun WindowPlace(beside: () -> Unit, hints: List<FireHint>, card: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    val pal = LocalFire.current
    Box(Modifier.fillMaxSize()) {
        FireScrim(pal, Modifier.focusProperties { canFocus = false }.clickable(remember { MutableInteractionSource() }, null, onClick = beside))
        Box(Modifier.fillMaxSize().underTop().windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = FireSpec.BAR), content = card)
        Box(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars)) { SkewerBar(pal, if (overSetup()) emptyList() else hints) }
    }
}

/** A paragraph of a longer text: a focus stop, so a controller can read down to it; the focus is only a thin ring. */
@Composable
internal fun Paragraph(text: String, on: Boolean, size: Float = FireType.BODY.value) {
    val pal = LocalFire.current
    BasicText(text, Modifier.fillMaxWidth().fireFocus(on, FireFocusKind.Dense, 14.dp, pal, LocalAnim.current).padding(horizontal = 18.dp, vertical = 8.dp), style = fireText(size.sp, pal.sub).copy(lineHeight = (size * 1.5f).sp))
}

/** The kit's window "View" in the popup host. */
internal object ViewWindow {
    fun open(c: android.content.Context, now: Int, pick: (Int) -> Unit) {
        val a = activityOf(c) ?: return
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        val items = VIEWS.mapIndexed { i, v -> PageItem(PageItem.ROW, v.title, v.line, a.window.decorView).also { it.picked = i == now; it.act = Runnable { close(); pick(i) } } }
        val facts = PopupFacts("View", items, emptyList(), now)
        p = Popup(a, { facts }) { FireSounds.play(FireSound.Back); close() }.also { it.draw = { p, keys -> Card(p, now, keys) } }
        Popups.open(p)
    }

    @Composable
    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun Card(p: Popup, now: Int, setKeys: (Keys?) -> Unit) {
        val pal = LocalFire.current
        LaunchedEffect(Unit) { setKeys(Keys(b = { Popups.back(p) })) }
        var has by remember { mutableStateOf(false) }
        var on by remember { mutableStateOf(-1) }
        val start = remember { FocusRequester() }
        val fm = LocalFocusManager.current
        LaunchedEffect(p) {   // as every popup here: asked again until it really has the focus
            delay(60)
            for (i in 0 until 30) { if (!has) { runCatching { fm.clearFocus(true) }; runCatching { start.requestFocus() } }; delay(if (i < 8) 80 else 200) }
        }
        val there = VIEWS.getOrNull(on)?.title   // read here, so a new focus draws this again
        SideEffect { p.title = "View"; if (p.first == null) p.first = VIEWS[now].title; p.at = there }
        WindowPlace({ Popups.back(p) }, listOf(FireHint("A", "Select", onClick = { Focused.click?.invoke() }), FireHint("B", "Back", onClick = { Popups.back(p) }))) {
            app.hearth.skewer.firelight.FireViewWindow(
                VIEWS, VIEWS[now], on.takeIf { it >= 0 }, pal,
                Modifier.align(Alignment.Center).pointerInput(Unit) { detectTapGestures { } }
                    .focusProperties { exit = { if (Popups.letsGo) FocusRequester.Default else FocusRequester.Cancel } }.onFocusChanged { has = it.hasFocus }.focusGroup(),
                animate = LocalAnim.current,
                rowModifier = { i -> Modifier.pressed({ p.read.get().items[i].act?.run() }, focus = if (i == now) start else null) { if (it) on = i else if (on == i) on = -1 } },
            )
        }
    }
}

internal fun activityOf(c: android.content.Context): Activity? {
    var x: android.content.Context? = c
    while (x is android.content.ContextWrapper && x !is Activity) x = x.baseContext
    return x as? Activity
}

/** A choice of Skewer's own in the popup host: the names with their lines, the current one lit and under the focus. Choosing closes it, so it has no buttons. */
internal fun choose(c: android.content.Context, title: String, options: List<Pair<String, String?>>, now: Int, solid: Boolean = false, pick: (Int) -> Unit) {
    val a = activityOf(c) ?: return
    var p: Popup? = null
    val close = { p?.let { Popups.closed(it) }; Unit }
    val items = options.mapIndexed { i, (name, line) -> PageItem(PageItem.ROW, name, line.orEmpty(), a.window.decorView).also { it.picked = i == now; it.act = Runnable { close(); pick(i) } } }
    val facts = PopupFacts(title, items, emptyList(), now)
    p = Popup(a, { facts }) { FireSounds.play(FireSound.Back); close() }.also { it.solid = solid }
    Popups.open(p)
}

/** A question of Skewer's own in the popup host. [careful]: its yes takes something away or replaces it, so the focus starts on [no]. [asked]: it was answered, either way. */
internal fun window(a: Activity, title: String, text: String, yes: String, no: String, careful: Boolean, asked: () -> Unit = {}, go: () -> Unit) {
    var p: Popup? = null
    val close = { p?.let { Popups.closed(it) }; asked() }
    val back = { FireSounds.play(FireSound.Back); close() }
    val facts = PopupFacts(title, listOf(PageItem(PageItem.TEXT, text, "", a.window.decorView)), listOf(PopupButton(no, false, true, false) { back() }, PopupButton(yes, true, true, careful) { close(); go() }), -1)
    p = Popup(a, { facts }) { back() }
    Popups.open(p)
}
