package dev.peanuts.local

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.runtime.State
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireField
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSettingValue
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireType
import app.hearth.skewer.firelight.FireWideRow
import app.hearth.skewer.firelight.FireWideSpec
import app.hearth.skewer.firelight.fireCaps
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.ui.Focused
import app.hearth.skewer.ui.GREYED
import app.hearth.skewer.ui.GameKeys
import app.hearth.skewer.ui.Ground
import app.hearth.skewer.ui.Keys
import app.hearth.skewer.ui.ListAndAside
import app.hearth.skewer.ui.LocalAnim
import app.hearth.skewer.ui.LocalFire
import app.hearth.skewer.ui.Model
import app.hearth.skewer.ui.PageFrame
import app.hearth.skewer.ui.Popup
import app.hearth.skewer.ui.PopupFacts
import app.hearth.skewer.ui.Popups
import app.hearth.skewer.ui.Press
import app.hearth.skewer.ui.WideAct
import app.hearth.skewer.ui.WideBar
import app.hearth.skewer.ui.elsewhere
import app.hearth.skewer.ui.hinted
import app.hearth.skewer.ui.pressed
import app.hearth.skewer.ui.say
import app.hearth.skewer.ui.side
import app.hearth.skewer.ui.take
import app.hearth.skewer.ui.upright
import dev.peanuts.ui.Feel
import dev.peanuts.users.UsersPage
import dev.peanuts.users.UsersPort
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * The pages of "Play together" in the frame of Skewer's other pages: Host a room, Join a room, the page of a room that was picked, and Play without Wi-Fi. What they do is
 * Peanuts' ([PlayTogether], whose own pages stay for a screen that Skewer does not cover): looking for rooms, the code, the check whether a room answers, and the start.
 */
object SkewerRooms {
    private val main = Handler(Looper.getMainLooper())
    internal fun later(ms: Long = 0, run: () -> Unit) { main.postDelayed(run, ms) }

    /** The game a page is for. [sheet]: the window "Play together" that the page came from. */
    internal class Game(val a: Activity, val id: String, val name: String, val gameDir: File, val packDir: File, val play: Runnable, val sheet: Runnable) { val words: Array<String>? get() = LdnGames.play(id) }

    @JvmStatic fun host(a: Activity, id: String, name: String, gameDir: File, packDir: File, play: Runnable, sheet: Runnable): Boolean {
        if (!Popups.hosts(a)) return false
        val h = Host(Game(a, id, name, gameDir, packDir, play, sheet))
        h.p = page(a, LocalText.HOST, { h.close(); sheet.run() }) { p, keys -> HostPage(h, p, keys) }
        h.look()
        Popups.open(h.p)
        return true
    }

    @JvmStatic fun join(a: Activity, id: String, name: String, gameDir: File, packDir: File, play: Runnable, sheet: Runnable): Boolean {
        if (!Popups.hosts(a)) return false
        val j = Join(Game(a, id, name, gameDir, packDir, play, sheet))
        j.p = page(a, LocalText.JOIN, { j.close(); sheet.run() }) { p, keys -> JoinPage(j, p, keys) }
        j.open()
        Popups.open(j.p)
        return true
    }

    /** The page about a phone's hotspot. */
    @JvmStatic fun hotspot(a: Activity): Boolean {
        if (!Popups.hosts(a)) return false
        var p: Popup? = null
        p = page(a, LocalText.NO_WIFI_TITLE, { p?.let { Popups.closed(it) } }) { x, keys -> HotspotPage(x, keys) }
        Popups.open(p)
        return true
    }

    private fun page(a: Activity, title: String, back: () -> Unit, draw: @Composable (Popup, (Keys?) -> Unit) -> Unit): Popup {
        val facts = PopupFacts(title, emptyList(), emptyList(), -1)
        return Popup(a, { facts }) { FireSounds.play(FireSound.Back); back() }.also { it.page = draw }
    }

    /** The user games start with (their name is the one others see). */
    internal fun user(a: Activity): UsersPort.User = UsersPort.defaultUid(a).let { uid -> UsersPort.list(a).let { all -> all.firstOrNull { it.uid == uid } ?: all[0] } }

    /** As PlayTogether.start: the mods' file hashes first, off the main thread, then the start is armed, the pages close ([done]) and the game starts. */
    internal fun start(g: Game, to: RoomCode.Endpoint?, busy: (Boolean) -> Unit, done: () -> Unit) {
        busy(true)
        Thread({
            try { LocalStart.modsForecast(g.a, g.id, g.gameDir.path, g.packDir.path) } catch (e: RuntimeException) { Log.w(LocalStart.TAG, "mods: $e") }
            main.post {
                if (g.a.isFinishing) return@post
                busy(false)
                if (!LocalStart.arm(g.a, g.id, to)) {
                    val d = dev.peanuts.ui.Sheet(g.a).setTitle("The game was not started").setMessage(LocalStart.NOT_ARMED.substringAfter(". ")).setNegativeButton("OK", null).create()
                    LocalPage.keys(d)
                    d.show()
                    return@post
                }
                done()
                g.play.run()
            }
        }, "pn-local-start").start()
    }

    /** Host a room: what it shows. */
    internal class Host(val g: Game, val at: RoomCode.Endpoint? = LocalStart.hostAddress(g.a)) {
        lateinit var p: Popup
        var me by mutableStateOf(user(g.a))
        var version by mutableStateOf<String?>(null)
        var mods by mutableStateOf<String?>(null)
        var busy by mutableStateOf(false)
        fun close() = Popups.closed(p)
        /** The game version from the pack at once, then the mods that are on (the first look hashes a large mod: minutes). */
        fun look() = Thread({
            val pack = RoomBrowser.local(g.a, g.id, false); main.post { version = pack.display }
            val all = RoomBrowser.local(g.a, g.id); main.post { mods = LocalText.modsOn(all.modsOn) }
        }, "pn-local-host").start()
        fun rename() {
            val d = UsersPage.nameDialog(g.a, LocalText.RENAME, me.name) { n -> UsersPort.rename(g.a, me.uid, n) }
            d.setOnDismissListener { me = user(g.a) }
            LocalPage.keys(d)
            d.show()
        }
        fun start() { if (at != null && !busy) start(g, null, { busy = it }, ::close) }
    }

    /** Join a room: the rooms on this Wi-Fi, the one that was looked at, and the code. */
    internal class Join(val g: Game) {
        lateinit var p: Popup
        var here by mutableStateOf<RoomCompat.Local?>(null)
        /** The library's games, and the built ones of them. */
        var names by mutableStateOf<Map<String, String>>(emptyMap()); var built by mutableStateOf<Set<String>>(emptySet())
        var found by mutableStateOf<List<RoomBrowser.Found>>(emptyList())
        /** Long enough for a first answer: no room now means there is none. */
        var looked by mutableStateOf(false)
        /** The room that stands beside the list, and whether the code stands there instead. */
        var shown by mutableStateOf<RoomsView.Room?>(null); var coding by mutableStateOf(true)
        /** On a narrow screen the code opens below the list. */
        var opened by mutableStateOf(false)
        /** The room that is asked whether it answers; the one that did. */
        var checking by mutableStateOf<String?>(null); var reached by mutableStateOf<String?>(null)
        var busy by mutableStateOf(false)
        var code by mutableStateOf(""); var error by mutableStateOf<String?>(null)
        /** What has the focus, kept while another page lies over this one. */
        var at = ""
        private val browser = RoomBrowser(g.a) { found = it }
        private var open = false

        fun open() {
            open = true
            later(2000) { if (open) looked = true }
            Thread({
                val l = RoomBrowser.local(g.a, g.id); val n = RoomBrowser.library(g.a); val b = RoomBrowser.built(g.a)
                main.post { if (open) { here = l; names = n; built = b; browser.start() } }
            }, "peanuts-rooms-local").start()
        }
        fun close() { open = false; browser.stop(); Popups.closed(p) }

        fun gameName(id: String?): String? = id?.let { names[it] ?: RoomBrowser.profileName(it) }
        /** This game's rooms, then those of other games. */
        fun rooms(): Pair<List<RoomsView.Room>, List<RoomsView.Room>> {
            val l = here ?: return emptyList<RoomsView.Room>() to emptyList()
            return found.map { RoomsView.Room(it, RoomCompat.of(it.txt, l), gameName(it.txt.titleId), l) }.partition { it.titleId == g.id.uppercase(Locale.ROOT) }
        }
        fun why(r: RoomsView.Room): LocalText.Why? = LocalText.why(
            r.compat, r.name, r.game, r.titleId != null && r.titleId in names, r.titleId != null && r.titleId in built, r.display, if (r.here.titleId == r.titleId) r.here.display else null, r.count, r.max, newer(r))
        private fun newer(r: RoomsView.Room) = r.compat == RoomCompat.OTHER_PROTOCOL && r.version > RoomTxt.VERSION
        /** What stands in the way, in few words at the end of its row; null when nothing does (as RoomsView says it). */
        fun state(r: RoomsView.Room): String? = when (r.compat) {
            RoomCompat.OTHER_PROTOCOL -> if (newer(r)) "Needs a newer Skewer" else "Host needs to update"
            RoomCompat.OTHER_GAME -> if (r.titleId !in names) "Not in your games" else if (r.titleId in built) "Other game" else "Build first"
            RoomCompat.NOT_BUILT -> "Build first"
            RoomCompat.OTHER_VERSION -> LocalText.otherVersion(r.display, r.here.display)
            RoomCompat.OTHER_MODS -> "Different mods"
            else -> if (r.joinable()) null else "Full"
        }
        fun faint(r: RoomsView.Room) = r.compat == RoomCompat.OTHER_PROTOCOL || r.compat == RoomCompat.OTHER_GAME && r.titleId !in names

        fun show(r: RoomsView.Room) {
            val same = shown?.let { id(it) } == id(r)
            shown = r; coding = false
            if (same || !r.joinable() || !r.open()) return
            reached = null
            Thread({ val ok = RoomBrowser.reachable(r.host, r.port); main.post { if (ok && shown?.let { id(it) } == id(r)) reached = id(r) } }, "pn-local-reach").start()
        }

        /** A room is picked: an open one has to answer first, one that is not open yet has nothing that could. [direct]: its details were beside the list, so the game starts; else its page opens. */
        fun pick(r: RoomsView.Room, direct: Boolean) {
            if (busy || !p.showing) return
            val to = RoomCode.address(r.host + ":" + r.port) ?: return
            val go = { if (direct) start(g, to, { busy = it; checking = if (it) id(r) else null }, ::close) else room(this, r, r.open(), to) }
            if (!r.open()) { go(); return }
            busy = true; checking = id(r)
            Thread({
                val ok = RoomBrowser.reachable(r.host, r.port)
                main.post {
                    busy = false; checking = null
                    if (!p.showing || g.a.isFinishing) return@post
                    if (ok) go() else LocalPage.explain(g.a, LocalText.unreached(r.name)) { pick(r, direct) }
                }
            }, "peanuts-rooms-probe").start()
        }

        /** Join with the code or the address in the field. True when it can be one. */
        fun byCode(): Boolean {
            error = RoomCode.joinError(code)
            if (error != null) { Feel.refused(g.a); return false }
            if (!busy) probe(RoomCode.join(code))
            return true
        }
        private fun probe(to: RoomCode.Endpoint) {
            busy = true
            Thread({
                val ok = RoomBrowser.reachable(to.host(), to.port)
                main.post {
                    busy = false
                    if (g.a.isFinishing || !p.showing) return@post
                    if (ok) { rooms().let { it.first + it.second }.firstOrNull { it.host == to.host() && it.port == to.port }.let { room(this, it, true, to) }; return@post }
                    val d = dev.peanuts.ui.Sheet(g.a).setTitle("Couldn't reach the room").setMessage(LocalText.REACH)
                        .setPositiveButton(LocalText.TRY_AGAIN, Feel.confirm { _, _ -> probe(to) }).setNeutralButton("Start anyway") { _, _ -> start(g, to, { busy = it }, ::close) }.setNegativeButton(LocalText.BACK, null).create()
                    Feel.dialog(d)
                    LocalPage.keys(d)
                    d.show()
                }
            }, "pn-probe").start()
        }
    }
    internal fun id(r: RoomsView.Room) = r.host + ":" + r.port

    /** The page of a room that was picked or that a code led to. */
    internal class Picked(val j: Join, val r: RoomsView.Room?, val reached: Boolean, val to: RoomCode.Endpoint) {
        lateinit var p: Popup
        var busy by mutableStateOf(false)
        val title: String get() = r?.let { LocalText.room(it.name) } ?: LocalText.codeRoom(RoomCode.encode(to.ip, to.port))
        fun start() { if (!busy) start(j.g, to, { busy = it }) { Popups.closed(p); j.close() } }
    }
    internal fun room(j: Join, r: RoomsView.Room?, reached: Boolean, to: RoomCode.Endpoint) {
        val x = Picked(j, r, reached, to)
        x.p = page(j.g.a, x.title, { Popups.closed(x.p) }) { p, keys -> RoomPage(x, p, keys) }
        Popups.open(x.p)
    }
}

/** A part of the panel beside the list. What doesn't fit there any more stands at the end of the list; what [stays] always fits before anything else. */
internal class Part(val stays: Boolean, val title: String?, val text: String, /** How it is drawn in the panel, null for the words as they are. */ val draw: (@Composable () -> Unit)? = null, /** What a press on it opens. */ val open: (() -> Unit)? = null, /** Something that holds: its value, for its row in the list. */ val value: String? = null)

/** The parts below each other as long as the next one fits into the room there is ([high]) as well; [left] hears how many of them stand there. */
@Composable
private fun Fitting(parts: List<Part>, high: () -> Int, fits: (Int) -> Unit, one: @Composable (Part) -> Unit) {
    Layout(content = { parts.forEach { Box { one(it) } } }) { all, c ->
        val room = high()
        val gap = 10.dp.roundToPx()
        val p = all.map { it.measure(Constraints(maxWidth = c.maxWidth)) }
        var high = p.indices.filter { parts[it].stays }.sumOf { p[it].height + gap } - gap
        var full = false
        val there = p.indices.filter { i -> if (parts[i].stays) true else { if (!full && high + gap + p[i].height <= room) { high += gap + p[i].height; true } else { full = true; false } } }
        fits(there.count { !parts[it].stays })
        layout(c.maxWidth, high.coerceAtLeast(0)) { var y = 0; for (i in there) { p[i].place(0, y); y += p[i].height + gap } }
    }
}

/** A text that is only read: a stop for the controller, so it reaches everything; the focus is only a thin ring. */
@Composable
private fun Read(on: Boolean, title: String?, text: String, lead: (@Composable () -> Unit)? = null, size: Float = FireType.HINT.value) {
    val pal = LocalFire.current
    Row(
        Modifier.fillMaxWidth().fireFocus(on, FireFocusKind.Dense, 14.dp, pal, LocalAnim.current).padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = if (title != null) Alignment.Top else Alignment.CenterVertically,
    ) {
        lead?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (title != null) BasicText(title, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold))
            BasicText(text, style = fireText(size.sp, pal.sub).copy(lineHeight = (size * 1.45f).sp))
        }
    }
}

/** Whether what belongs to the page stands beside the list (Peanuts' rule for a wide screen). */
@Composable private fun besides() = LocalConfiguration.current.run { !upright() && screenWidthDp >= 600 && screenWidthDp >= screenHeightDp * 1.25f }

/** What the list of one of these pages is made of: every row is a stop, and the ends scroll all the way. */
private class Stops(val state: ScrollState, private val at: (String) -> Unit, private val keep: String, val start: FocusRequester) {
    /** The first and the last stop of the list, by their names; known once the list was drawn. */
    val all = ArrayList<String>()
    @Composable
    fun Row(name: String, press: (() -> Unit)? = null, hold: (() -> Unit)? = null, draw: @Composable (Boolean) -> Unit) {
        if (name !in all) all += name
        val anim = LocalAnim.current
        Press({ press?.invoke() }, onHold = hold, onFocus = { at(name) }, focus = if (name == keep) start else null, sound = if (press == null) null else FireSound.Select) { on ->
            // as the kit's FireScrollEnds, once the whole list is known
            LaunchedEffect(on) {
                if (!on) return@LaunchedEffect
                androidx.compose.runtime.withFrameNanos { }
                val end = if (name == all.firstOrNull()) 0 else if (name == all.lastOrNull()) state.maxValue else return@LaunchedEffect
                if (anim) state.animateScrollTo(end) else state.scrollTo(end)
            }
            draw(on)
        }
    }
}

/** The frame all of them have: the header, the list in its panel, what stands beside it, the large button and the hints. */
@Composable
private fun RoomFrame(
    title: String, sub: String?, p: Popup, keys: Keys, setKeys: (Keys?) -> Unit, hints: List<FireHint>, state: ScrollState,
    /** The panel beside the list: its heading, its parts, and the button at its foot. */
    panel: (@Composable () -> Unit)? = null,
    /** The large row below the list, where nothing stands beside it. */
    wide: (@Composable () -> Unit)? = null,
    list: @Composable () -> Unit,
) {
    val pal = LocalFire.current
    SideEffect { setKeys(keys); p.title = title }
    var backOn by remember { mutableStateOf(false) }
    val back = { keys.b?.invoke(); Unit }
    Ground {
        Box(Modifier.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.ime)) {   // above an open keyboard
            PageFrame(title, if (upright()) null else sub, backOn, Modifier.pressed({ back() }, sound = null) { backOn = it; if (it) p.at = "Back" }, if (backOn) elsewhere(hints) else hints, wide = if (hinted() || wide == null) null else ({ WideBar { wide() } })) {
                val view = remember { mutableStateOf(0) }
                val inner = with(LocalDensity.current) { 16.dp.roundToPx() }   // the panel's own air above and below its rows
                ListAndAside(state, panel, Modifier.layout { m, c -> view.value = c.maxHeight - inner; val b = m.measure(c); layout(b.width, b.height) { b.place(0, 0) } }) { Peek(view) { list() } }
                // with hints below it: the same row without the bar's place
                if (hinted() && wide != null) FireWideRow(Modifier.padding(start = FireWideSpec.EDGE, end = FireWideSpec.EDGE, bottom = 2.dp)) { wide() }
            }
        }
    }
}

/** The height of a row with one line, and how low it may get. */
private val ROW = 52.dp
private val LOW = 44.dp

/**
 * The rows below each other. Where more of them lie below the edge of the list, a part of the next line shows there, so one sees that it goes on: the rows with one line get a little lower
 * for that, or all stand a little further apart. The letters stay as they are. [view]: how much of the list shows.
 */
@Composable
private fun Peek(view: State<Int>, rows: @Composable () -> Unit) {
    val line = with(LocalDensity.current) { (FireType.HINT.value.sp.toPx() * 0.95f).toInt() }   // from the top of a line to its letters' foot
    Layout(content = rows) { all, c ->
        val w = c.copy(minWidth = 0, minHeight = 0)
        val gap = 2.dp.roundToPx(); val row = ROW.roundToPx(); val pad = 8.dp.roundToPx(); val top = 12.dp.roundToPx()
        val high = all.map { it.maxIntrinsicHeight(c.maxWidth) }
        fun plan(lower: Int, apart: Int) = high.map { if (it == row) it - lower else it } to gap + apart
        /** Whether the edge cuts a line so that it can be read that there is one, and doesn't look like the end. */
        fun shows(p: Pair<List<Int>, Int>): Boolean {
            val (h, g) = p
            if (h.sum() + g * (h.size - 1) <= view.value) return true
            var y = 0
            for (i in h.indices) {
                if (y + h[i] + g > view.value) {
                    val there = view.value - y; val head = all[i].layoutId == HEAD
                    val first = if (h[i] in row - 8.dp.roundToPx()..row) (h[i] - line) / 2 else if (head) top else pad   // where its first line begins
                    // a group's name right at the edge says it too, its rows are still to come
                    return there >= first + line && (head || there <= h[i] - first.coerceAtMost(pad)) || there < pad && i > 0 && all[i - 1].layoutId == HEAD
                }
                y += h[i] + g
            }
            return true
        }
        val step = 1.dp.roundToPx().coerceAtLeast(1)
        val best = (sequenceOf(plan(0, 0)) + (1..8).asSequence().map { plan(it * step, 0) } + (1..10).asSequence().map { plan(0, it * step) } + (1..8).asSequence().flatMap { l -> (1..10).asSequence().map { plan(l * step, it * step) } }).firstOrNull(::shows) ?: plan(0, 0)
        val placed = all.mapIndexed { i, m -> m.measure(if (best.first[i] < high[i]) w.copy(maxHeight = best.first[i]) else w) }
        layout(c.maxWidth, placed.sumOf { it.height } + best.second * (placed.size - 1).coerceAtLeast(0)) { var y = 0; for (p in placed) { p.place(0, y); y += p.height + best.second } }
    }
}
private const val HEAD = "head"
@Composable private fun Head(words: String) = Box(Modifier.layoutId(HEAD)) { FireSettingGroup(words, LocalFire.current) }

/** The panel beside the list: a heading, what fits of [parts], and a button that is always in sight. */
@Composable
private fun RoomPanel(head: String, parts: List<Part>, fits: (Int) -> Unit, foot: (@Composable () -> Unit)?) {
    val pal = LocalFire.current
    val state = rememberScrollState()
    val w = LocalConfiguration.current.screenWidthDp
    Column(Modifier.width(if (w < 700) 226.dp else if (w < 900) 250.dp else 280.dp).fillMaxHeight().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // no BoxWithConstraints: what stands in it is made only as it is laid out, too late for a focus that is asked for at once
        var room by remember { mutableStateOf(0) }
        Box(Modifier.weight(1f).fillMaxWidth().layout { m, c -> room = c.maxHeight; val b = m.measure(c); layout(b.width, b.height) { b.place(0, 0) } }) {
            Column(Modifier.fireListFade(state).verticalScroll(state).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(head.uppercase(), style = fireCaps(pal.sub))
                val taken = with(LocalDensity.current) { (FireType.CAPS.value.sp.toPx() * 1.5f + 8.dp.toPx()).toInt() }
                Fitting(parts, { room - taken }, fits) { x -> x.draw?.invoke() ?: PartText(x) }
            }
        }
        foot?.let { Box(Modifier.padding(horizontal = 20.dp)) { it() } }
    }
}

@Composable
private fun PartText(x: Part) {
    val pal = LocalFire.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        x.title?.let { BasicText(it, style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold)) }
        BasicText(x.text, style = fireText(FireType.HINT, pal.sub).copy(lineHeight = 19.sp))
    }
}

/** What stood in the panel no more, as rows at the end of the list. */
@Composable
private fun Stops.Rest(head: String, parts: List<Part>, fit: Int) {
    val rest = parts.filter { !it.stays }.drop(fit)
    if (rest.isEmpty()) return
    Head(head)
    rest.forEach { x -> if (x.open != null) Tip(x) else if (x.value != null) Held(x.text, x.value) else Row(x.title ?: x.text) { on -> Read(on, x.title, x.text) } }
}

/** Something that holds, as a row: an ember that is lit, and its value. */
@Composable
private fun Stops.Held(what: String, value: String) { val pal = LocalFire.current; val anim = LocalAnim.current; Row(what) { on -> FireSettingRow(what, pal, on, ember = true, animate = anim) { FireSettingValue(value, pal, on, opens = false, animate = anim) } } }

/** A text that opens a page: a row with an arrow. */
@Composable
private fun Stops.Tip(x: Part) = Row(x.text, press = x.open) { on -> TipRow(x.text, on) }
@Composable
private fun TipRow(text: String, on: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    Row(
        Modifier.fillMaxWidth().fireFocus(on, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).clip(shape).fireFocusFill(on, pal, shape, anim).padding(horizontal = 18.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(text, Modifier.weight(1f), style = fireText(FireType.SMALL, fireInk(on, pal.onFocusSub, pal.sub, anim)).copy(lineHeight = 18.sp))
        BasicText("\u203A", style = fireText(FireType.ARROW, fireInk(on, pal.onFocusSub, pal.sub, anim)))
    }
}

/** Something that holds, in the panel: a small lit ember, the words, its value at the end. */
@Composable
private fun Holds(what: String, value: String) {
    val pal = LocalFire.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        FireEmberDot(true, pal, Modifier.padding(start = 4.dp))
        BasicText(what, Modifier.weight(1f), style = fireText(FireType.HINT, pal.text))
        BasicText(value, style = fireText(FireType.HINT, pal.sub))
    }
}

/** The main button in the panel's foot. */
@Composable
private fun Foot(label: String, able: Boolean, focus: FocusRequester?, onFocus: () -> Unit, run: () -> Unit) =
    Press({ if (able) run() }, Modifier.fillMaxWidth().alpha(if (able) 1f else GREYED), onFocus = onFocus, focus = focus, sound = if (able) FireSound.Select else null) { on -> FireButton(label, LocalFire.current, on, Modifier.fillMaxWidth(), style = FireButtonStyle.Primary, animate = LocalAnim.current) }

// ---- Host a room

/** Peanuts' sentence without its name: the others may play in either app. */
internal fun hostNow(words: Array<String>?) = LocalText.hostNow(words).replace(" in Peanuts", "")

private const val START = "start"

@Composable
internal fun HostPage(h: SkewerRooms.Host, p: Popup, setKeys: (Keys?) -> Unit) {
    val g = h.g
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val state = rememberScrollState()
    val start = remember { FocusRequester() }
    var at by remember { mutableStateOf(if (h.at != null) START else "") }
    val to = { name: String -> at = name; p.at = name }
    val able = h.at != null && !h.busy
    LaunchedEffect(Unit) { start.take() }
    SideEffect { if (p.first == null) p.first = if (h.at != null) START else LocalStart.NO_WIFI }
    val beside = besides()
    val parts = listOf(
        Part(true, null, g.name, { BasicText(g.name, style = fireTitle(FireType.CARD_TITLE, pal.text)) }),
        Part(false, null, hostNow(g.words)), Part(false, null, say(LocalText.KEEP_ON)),
    )
    var fit by remember { mutableStateOf(9) }
    val rename = { FireSounds.play(FireSound.Select); h.rename() }
    val play = { h.start() }   // made here and not inside the "when" below: Compose then loses its place as the focus moves, and builds the whole page anew
    val name = LocalText.YOUR_NAME
    val hints = listOfNotNull(
        when (at) { START -> if (able) FireHint("A", LocalText.START, onClick = play) else null; name -> FireHint("A", LocalText.CHANGE); else -> null },
        FireHint("X", LocalText.RENAME, onClick = rename), FireHint("B", "Back", onClick = { Popups.back(p) }),
    )
    val stops = Stops(state, to, if (h.at == null) LocalStart.NO_WIFI else "", start)
    RoomFrame(
        LocalText.HOST, g.name, p, Keys(b = { Popups.back(p) }, x = rename), setKeys, hints, state,
        panel = if (!beside) null else ({ RoomPanel(LocalText.READY_TO_HOST, parts, { fit = it }) { Foot(LocalText.START, able, if (h.at != null) start else null, { to(START) }, play) } }),
        wide = if (beside) null else ({ WideAct(LocalText.START, main = true, able = able, focus = if (h.at != null) start else null, sound = if (able) FireSound.Select else null, onFocus = { to(START) }) { h.start() } }),
    ) {
        if (upright()) Head(g.name)
        val e = h.at
        if (e != null) {
            val code = RoomCode.encode(e.ip, e.port)
            Head(LocalText.ROOM_CODE)
            stops.Row(LocalText.ROOM_CODE, hold = { copy(g.a, code) }) { on ->
                Column(Modifier.fillMaxWidth().fireFocus(on, FireFocusKind.Dense, 14.dp, pal, anim).padding(horizontal = 18.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(code, style = fireText(38.sp, pal.text, FontWeight.Bold).copy(fontFamily = FontFamily.Monospace, letterSpacing = 3.sp), maxLines = 1)
                    BasicText(say(if (beside) LocalText.CODE_LINE_WIDE else LocalText.CODE_LINE), style = fireText(FireType.SMALL, pal.sub).copy(lineHeight = 18.sp))
                    BasicText(LocalText.address(e.host()), style = fireText(FireType.SMALL, pal.sub))
                }
            }
        } else stops.Row(LocalStart.NO_WIFI) { on -> Read(on, null, LocalStart.NO_WIFI) }
        Head("What the others see")
        stops.Row(name, press = h::rename) { on -> FireSettingRow(name, pal, on, animate = anim) { FireSettingValue(h.me.name, pal, on, animate = anim) } }
        listOf(LocalText.GAME_VERSION to h.version, LocalText.MODS to h.mods, LocalText.PLAYERS to LocalText.UP_TO).forEach { (what, value) ->
            if (value != null) stops.Row(what) { on -> FireSettingRow(what, pal, on, animate = anim) { FireSettingValue(value, pal, on, opens = false, animate = anim) } }
        }
        stops.Row(LocalText.SAME_NEEDED) { on -> Read(on, null, LocalText.SAME_NEEDED, lead = { FireEmberDot(true, pal, Modifier.padding(start = 2.dp)) }) }
        stops.Rest(LocalText.READY_TO_HOST, parts, if (beside) fit else 0)
    }
}

/** Holding the code copies it, as the text could be marked on Peanuts' page. */
private fun copy(a: Activity, code: String) { a.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText(LocalText.ROOM_CODE, code)) }

// ---- Join a room

private const val FIELD = "field"; private const val JOIN = "join"

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun JoinPage(j: SkewerRooms.Join, p: Popup, setKeys: (Keys?) -> Unit) {
    val g = j.g
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val state = rememberScrollState()
    val view = LocalView.current
    val beside = besides()
    val start = remember { FocusRequester() }; val field = remember { FocusRequester() }
    var at by remember { mutableStateOf(j.at) }
    val to = { name: String -> at = name; j.at = name; p.at = name }
    var typing by remember { mutableStateOf(false) }
    val (mine, other) = j.rooms()
    val rooms = mine + other
    val none = rooms.isEmpty() && j.looked
    val coding = if (beside) j.coding || j.shown == null else j.opened || none
    // the room beside the list as it is now: its players change while it stands there
    val shown = j.shown?.let { s -> rooms.firstOrNull { SkewerRooms.id(it) == SkewerRooms.id(s) } ?: s }
    val first = rooms.firstOrNull { SkewerRooms.id(it) == j.at } ?: rooms.firstOrNull()
    // until a button is pressed the focus belongs to the first room, which can come late; without one to the code, where that is all there is
    LaunchedEffect(Unit) {
        val keys = Focused.keys
        if (j.at == FIELD || j.at == JOIN) field.take()
        else {
            if (rooms.isEmpty() && beside) field.take()
            repeat(600) { if (Focused.keys != keys || view.isInTouchMode) return@LaunchedEffect; if (j.rooms().let { it.first.isNotEmpty() || it.second.isNotEmpty() }) { delay(60); if (Focused.keys == keys) start.take(); return@LaunchedEffect }; delay(100) }
        }
    }
    // the code is all there is now, or the room with the focus went away
    LaunchedEffect(none) { if (none && !view.isInTouchMode) { delay(60); field.take() } }
    LaunchedEffect(rooms.map { SkewerRooms.id(it) }) { if (':' in at && rooms.none { SkewerRooms.id(it) == at } && rooms.isNotEmpty() && !view.isInTouchMode) { delay(60); start.take() } }
    SideEffect { if (p.first == null) p.first = first?.let { SkewerRooms.id(it) } ?: FIELD }

    val go = { if (!j.byCode()) SkewerRooms.later(60) { runCatching { field.requestFocus() } } }
    val hotspot = { PlayTogether.hotspot(g.a) }
    var turns by remember { mutableStateOf(0) }
    var aim by remember { mutableStateOf<Pair<Int, FocusRequester>?>(null) }
    val turn = {   // Y: the code, and back to the rooms
        FireSounds.play(FireSound.Select)
        turns++
        if (!beside) { j.opened = true; aim = turns to field } else if (coding) { j.coding = false; aim = turns to start } else { j.coding = true; aim = turns to field }
    }
    LaunchedEffect(aim) { aim?.second?.take() }
    val y: (() -> Unit)? = if (if (beside) shown == null else coding) null else turn
    val room = rooms.firstOrNull { SkewerRooms.id(it) == at }
    val leave = { if (typing) typing = false else Popups.back(p) }
    val hints = listOfNotNull(
        when {
            at == FIELD -> FireHint("A", "Type")
            at == JOIN -> FireHint("A", LocalText.JOIN_BUTTON)
            at == LocalText.HOTSPOT -> FireHint("A", "Open")
            at == START -> if (shown?.joinable() == true) FireHint("A", "Start and join") else null
            room != null -> if (!beside) FireHint("A", "Select") else if (room.joinable()) FireHint("A", "Start and join") else null
            else -> null
        },
        y?.let { FireHint("Y", if (beside && coding) "Room" else LocalText.CODE_SHORT, onClick = it) }, FireHint("B", "Back", onClick = leave),
    )

    val tip = Part(false, null, LocalText.HOTSPOT, open = hotspot)
    val codeParts = listOfNotNull(
        Part(true, null, "", { CodeField(j, typing, { typing = it }, field, { to(FIELD) }, go) }),
        j.error?.let(::wrong),
        Part(true, null, say(LocalText.CODE_HINT)),
        Part(true, null, "", { Foot(LocalText.JOIN_BUTTON, !j.busy, null, { to(JOIN) }, go) }),
    )
    val roomParts = shown?.let { r -> roomParts(j, r) }.orEmpty()
    val parts = if (coding) codeParts else roomParts
    var fit by remember(coding) { mutableStateOf(9) }
    val head = if (coding) LocalText.CODE_FIELD else "This room"
    val stops = Stops(state, to, first?.let { SkewerRooms.id(it) } ?: "", start)

    RoomFrame(
        LocalText.JOIN, LocalText.JOIN_SUB, p, Keys(b = leave, y = y), setKeys, hints, state,
        panel = if (!beside) null else ({ key(coding) { RoomPanel(head, parts, { fit = it }, if (coding) null else ({ Foot(if (LocalDensity.current.fontScale > 1.1f) "Start and join" else LocalText.START_AND_JOIN, shown?.joinable() == true && !j.busy, null, { to(START) }) { shown?.let { j.pick(it, true) } } })) } }),
        wide = if (beside || coding || hinted()) null else ({ WideAct(LocalText.CODE_BUTTON, sound = null) { turn() } }),
    ) {
        fun press(r: RoomsView.Room) {
            if (beside) { j.show(r); if (!view.isInTouchMode && r.joinable()) j.pick(r, true) }   // a finger only looks: the button beside the list starts
            else if (r.joinable()) j.pick(r, false) else LocalPage.explain(g.a, j.why(r), null)
        }
        for ((title, l) in listOf((j.gameName(g.id.uppercase(Locale.ROOT)) ?: g.name) to mine, LocalText.OTHER_GAMES to other)) if (l.isNotEmpty()) {
            Head(title)
            l.forEach { r -> val id = SkewerRooms.id(r); key(id) {
                stops.Row(id, press = { press(r) }) { on -> if (beside) LaunchedEffect(on) { if (on) j.show(r) }; RoomRow(j, r, r in other, on) }
            } }
        }
        if (none) Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FireIcon(FireIcons.search, pal.sub, size = 30.dp)
            BasicText(LocalText.NO_ROOMS, style = fireTitle(FireType.CARD_TITLE, pal.text).copy(textAlign = TextAlign.Center))
            BasicText(LocalText.empty(j.gameName(g.id.uppercase(Locale.ROOT)) ?: g.name), style = fireText(FireType.HINT, pal.sub).copy(textAlign = TextAlign.Center, lineHeight = 19.sp))
        } else BasicText(LocalText.LOOKING, Modifier.padding(horizontal = 18.dp, vertical = 10.dp), style = fireText(FireType.HINT, pal.sub))
        // beside the list the way to the hotspot stands at its end, whatever the panel shows: on the way there the focus passes the rooms, and each of them takes the panel
        if (beside) { stops.Rest(head, parts, fit); stops.Tip(tip) }
        else if (coding) {
            Head(LocalText.CODE_FIELD)
            val near = remember { BringIntoViewRequester() }
            LaunchedEffect(at == FIELD) { if (at == FIELD) { repeat(3) { androidx.compose.runtime.withFrameNanos { } }; near.bringIntoView() } }   // the field with all that belongs to it
            Column(Modifier.bringIntoViewRequester(near).padding(horizontal = 18.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { codeParts.forEach { x -> x.draw?.invoke() ?: PartText(x) } }
            stops.Tip(tip)
        }
    }
}

// parts that are only there at times are made outside of the pages' own code, so that nothing in the page moves when they come and go
private fun wrong(e: String) = Part(true, null, e, { BasicText(e, style = fireText(FireType.SMALL, LocalFire.current.danger)) })
private fun holding(what: String, value: String) = Part(false, null, what, { Holds(what, value) }, value = value)

/** What is known of a room, or why it can't be joined. */
@Composable
private fun roomParts(j: SkewerRooms.Join, r: RoomsView.Room): List<Part> {
    val pal = LocalFire.current
    val g = j.g
    val line = (r.game ?: g.name) + ", " + LocalText.players(r.count, r.max).lowercase(Locale.ROOT)
    val head = Part(true, null, line, {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { BasicText(LocalText.room(r.name), style = fireTitle(FireType.CARD_TITLE, pal.text)); BasicText(line, style = fireText(FireType.HINT, pal.sub)) }
    })
    if (!r.joinable()) return listOfNotNull(head, j.why(r)?.let { Part(false, say(it.title), say(it.text)) })
    val version = r.display ?: r.here.display
    return listOfNotNull(
        head, version?.let { holding(LocalText.SAME_VERSION, it) }, holding(LocalText.SAME_MODS, LocalText.modsOn(r.here.modsOn)),
        if (r.open() && j.reached == SkewerRooms.id(r)) holding(LocalText.REACHED, LocalText.JUST_NOW) else null,
        if (!r.open()) Part(false, null, say(LocalText.notOpen(g.words, r.name))) else null, Part(false, null, say(LocalText.joinNow(g.words, r.name))),
    )
}

/** A room: its game's picture, its name in up to two lines, its players, and at the end what stands in the way. One that can be joined has no sign; only the one that was picked has an ember. */
@Composable
private fun RoomRow(j: SkewerRooms.Join, r: RoomsView.Room, other: Boolean, on: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    val players = LocalText.players(r.count, r.max)
    val sub = if (r.compat == RoomCompat.OTHER_PROTOCOL || other && r.titleId !in j.names) r.game ?: players else if (!other || r.game == null) players else r.game + ", " + if (r.open()) players else players.lowercase(Locale.ROOT)
    val asked = j.checking == SkewerRooms.id(r)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).fireFocus(on, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).clip(shape).fireFocusFill(on, pal, shape, anim).alpha(if (j.faint(r) && !on) 0.62f else 1f).padding(start = 12.dp, end = 16.dp, top = 7.dp, bottom = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        val b = r.titleId?.let { Model.icons[it] }
        if (b != null) Image(b.asImageBitmap(), null, Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
        else Box(Modifier.size(42.dp).background((if (on) pal.onFocus else pal.text).copy(alpha = 0.12f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            BasicText((r.game ?: r.name).take(1).uppercase(), style = fireTitle(FireType.CARD_TITLE, fireInk(on, pal.onFocus, pal.text, anim)))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(LocalText.room(r.name), style = fireText(FireType.ROW, fireInk(on, pal.onFocus, pal.text, anim), FontWeight.SemiBold).copy(lineHeight = 20.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            BasicText(sub, style = fireText(FireType.SMALL, fireInk(on, pal.onFocusSub, pal.sub, anim)), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val said = if (asked) LocalText.CHECKING else j.state(r)
        if (asked) FireEmberDot(true, pal)
        if (said != null) BasicText(said, Modifier.widthIn(max = 112.dp), style = fireText(FireType.SMALL, if (!asked && (r.compat == RoomCompat.OTHER_VERSION || r.compat == RoomCompat.OTHER_MODS) && !on) pal.danger else fireInk(on, pal.onFocusSub, pal.sub, anim)).copy(textAlign = TextAlign.End), maxLines = 3)
    }
}

/** The code: A, or a finger, opens Android's keyboard in it, as on Peanuts' page; "Go" there joins. */
@Composable
private fun CodeField(j: SkewerRooms.Join, typing: Boolean, type: (Boolean) -> Unit, focus: FocusRequester, onFocus: () -> Unit, go: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val edit = remember { arrayOfNulls<EditText>(1) }
    // a real keyboard writes too, without the field being opened
    DisposableEffect(typing) {
        val letters: (String) -> Unit = { k -> if (!typing) { j.code = if (k == "Delete") j.code.dropLast(1) else if (k == "Space") j.code + " " else j.code + k.uppercase(Locale.ROOT); j.error = null } }
        if (!typing) GameKeys.letters = letters
        onDispose { if (GameKeys.letters === letters) GameKeys.letters = null }
    }
    if (!typing) { Press({ type(true) }, Modifier.fillMaxWidth(), focus = focus, onFocus = onFocus) { on -> FireField(j.code, LocalText.CODE_SHORT, pal, on, Modifier.fillMaxWidth(), icon = null, height = 46.dp, textSize = 18f, animate = anim) }; return }
    LaunchedEffect(Unit) {
        var open = false
        while (true) {   // the keyboard went away by itself: so does the field that one writes in
            delay(120)
            val up = edit[0]?.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
            if (up) open = true else if (open) break
        }
        type(false)
    }
    DisposableEffect(Unit) {
        Focused.click = { edit[0]?.let(::keyboard) }
        onDispose {
            edit[0]?.let { it.context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(it.windowToken, 0) }
            SkewerRooms.later(60) { runCatching { focus.requestFocus() } }
        }
    }
    Box(Modifier.fillMaxWidth().height(46.dp).fireGlass(pal, RoundedCornerShape(50)).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
        AndroidView(factory = { c ->
            EditText(c).apply {
                edit[0] = this
                isSingleLine = true
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                imeOptions = EditorInfo.IME_ACTION_GO
                background = null
                setPadding(0, 0, 0, 0)
                textSize = 18f
                setTextColor(pal.text.toArgb())
                textCursorDrawable?.mutate()?.let { d -> d.setTint(pal.accent.toArgb()); textCursorDrawable = d }
                contentDescription = LocalText.CODE_FIELD
                setText(j.code)
                setSelection(text.length)
                addTextChangedListener(object : android.text.TextWatcher {
                    override fun afterTextChanged(s: android.text.Editable) { j.code = s.toString(); j.error = null }
                    override fun beforeTextChanged(s: CharSequence, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence, a: Int, b: Int, c: Int) {}
                })
                setOnEditorActionListener { _, id, _ -> if (id != EditorInfo.IME_ACTION_GO) false else { type(false); go(); true } }
                post { keyboard(this) }
            }
        }, modifier = Modifier.fillMaxWidth())
    }
}
private fun keyboard(e: EditText) { e.requestFocus(); e.requestFocusFromTouch(); e.context.getSystemService(InputMethodManager::class.java)?.showSoftInput(e, 0) }

// ---- A room that was picked

@Composable
internal fun RoomPage(x: SkewerRooms.Picked, p: Popup, setKeys: (Keys?) -> Unit) {
    val j = x.j; val g = j.g; val r = x.r
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val state = rememberScrollState()
    val start = remember { FocusRequester() }
    var at by remember { mutableStateOf(START) }
    val to = { name: String -> at = name; p.at = name }
    LaunchedEffect(Unit) { start.take() }
    SideEffect { if (p.first == null) p.first = START }
    val beside = besides()
    val sub = if (r != null) (r.game ?: g.name) + ", " + LocalText.players(r.count, r.max).lowercase(Locale.ROOT) else g.name
    val version = r?.let { it.display ?: it.here.display }
    val holds = if (r != null && r.joinable()) listOfNotNull(
        LocalText.SAME_GAME to LocalText.READY, version?.let { LocalText.SAME_VERSION to it }, LocalText.SAME_MODS to LocalText.modsOn(r.here.modsOn), if (x.reached) LocalText.REACHED to LocalText.JUST_NOW else null,
    ) else listOf(LocalText.REACHED to LocalText.JUST_NOW)
    val why = if (r != null && !r.joinable()) j.why(r) else null
    val texts = if (r != null && r.joinable()) (if (x.reached) emptyList() else listOf(null to LocalText.notOpen(g.words, r.name))) else listOfNotNull(why?.let { it.title to it.text }, null to LocalText.CHECKED_AT_JOIN)
    val parts = listOf(Part(true, null, sub, { BasicText(sub, style = fireText(FireType.HINT, pal.sub)) })) + holds.map { (a, b) -> holding(a, b) } + texts.map { (a, b) -> Part(false, a?.let(::say), say(b)) }
    var fit by remember { mutableStateOf(9) }
    val able = !x.busy
    val play = { x.start() }   // as on the page of a host: never made inside a condition
    val stops = Stops(state, to, "", start)
    RoomFrame(
        x.title, null, p, Keys(b = { Popups.back(p) }), setKeys, listOfNotNull(if (at == START && able) FireHint("A", LocalText.START, onClick = play) else null, FireHint("B", "Back", onClick = { Popups.back(p) })), state,
        panel = if (!beside) null else ({ RoomPanel("This room", parts, { fit = it }) { Foot(LocalText.START, able, start, { to(START) }, play) } }),
        wide = if (beside) null else ({ WideAct(LocalText.START, main = true, able = able, focus = start, onFocus = { to(START) }) { x.start() } }),
    ) {
        if (!beside) {
            Head(sub)
            holds.forEach { (a, b) -> stops.Held(a, b) }
            texts.forEach { (a, b) -> stops.Row(a ?: b) { on -> Read(on, a?.let(::say), say(b)) } }
        }
        Head("How to join")
        LocalText.joinSteps(g.words, r?.name, SkewerRooms.user(g.a).name).forEachIndexed { i, s -> stops.Row(s) { on -> Read(on, null, say(s), lead = { Number(i + 1) }, size = FireType.BODY.value) } }
        if (beside) stops.Rest("This room", parts, fit)
    }
}

/** The number of a step. */
@Composable
private fun Number(n: Int) { val pal = LocalFire.current; BasicText("$n", Modifier.width(18.dp), style = fireTitle(FireType.CARD_TITLE, pal.accentText).copy(textAlign = TextAlign.Center)) }

// ---- Play without Wi-Fi

@Composable
internal fun HotspotPage(p: Popup, setKeys: (Keys?) -> Unit) {
    val pal = LocalFire.current
    val state = rememberScrollState()
    val start = remember { FocusRequester() }
    LaunchedEffect(Unit) { start.take() }
    val intro = LocalText.NO_WIFI_INTRO
    // large letters on a square screen: the title beside the time and the battery
    val title = if (!upright() && !besides() && LocalDensity.current.fontScale > 1.1f) "Without Wi-Fi" else LocalText.NO_WIFI_TITLE
    SideEffect { if (p.first == null) p.first = intro }
    val stops = Stops(state, { p.at = it }, intro, start)
    RoomFrame(title, null, p, Keys(b = { Popups.back(p) }), setKeys, listOf(FireHint("B", "Back", onClick = { Popups.back(p) })), state) {
        stops.Row(intro) { on -> Read(on, null, intro, size = FireType.BODY.value) }
        LocalText.NO_WIFI_STEPS.forEachIndexed { i, s -> stops.Row(s[0]) { on -> Read(on, s[0], s[1], lead = { Number(i + 1) }) } }
        stops.Row(LocalText.NO_WIFI_NOTE) { on -> Read(on, null, LocalText.NO_WIFI_NOTE, lead = { FireIcon(listOf("M3 8h15v9H3z", "M21 11v3", "M6 11v3M9 11v3"), pal.sub, size = 20.dp) }) }
    }
}
