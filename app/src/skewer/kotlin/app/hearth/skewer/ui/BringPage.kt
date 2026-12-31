package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import android.app.Activity
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSettingValue
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireControllerInUse
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import dev.peanuts.app.BringSaves
import java.io.File
import java.util.concurrent.Executors

/** The page's state and its questions. Nothing is copied before the last answer; every question can stop it all. */
object Bring {
    internal const val PEANUTS_APP = "dev.nxnative.android.peanuts"
    internal var found by mutableStateOf<BringSaves.Found?>(null)
    /** Counts up when a tick or a choice changed. */
    internal var turn by mutableStateOf(0)
    private var close: () -> Unit = {}
    internal var busy = false
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    @JvmStatic fun installed(a: Activity) = runCatching { a.packageManager.getPackageInfo(PEANUTS_APP, 0) }.isSuccess

    /** The row in Settings and in the setup. [folder]: one that was picked already. */
    @JvmStatic fun open(a: Activity, folder: String?) {
        look(a, folder?.let(::File))
        if (Popups.open.any { it.owner === a && it.title == BRING }) return
        var p: Popup? = null
        val shut = { p?.let { Popups.closed(it) }; Unit }
        p = Popup(a, { PopupFacts(BRING, emptyList(), emptyList(), -1) }) { FireSounds.play(FireSound.Back); shut() }
        p.title = BRING
        close = shut
        Popups.open(p)
    }

    internal fun names(): Map<String, String> = Model.games.associate { it.id.uppercase() to it.name }
    private fun look(a: Activity, folder: File?) {
        found = null
        val names = names()
        io.execute { val f = BringSaves.look(a.applicationContext, folder, names); main.post { found = f; turn++ } }
    }
    internal fun compare(a: Activity, r: BringSaves.Row, tick: Boolean) = io.execute { BringSaves.compare(a.applicationContext, r); if (!tick) r.ticked = false; main.post { turn++ } }

    internal fun peanuts(a: Activity) { a.packageManager.getLaunchIntentForPackage(PEANUTS_APP)?.let { a.startActivity(it) } }

    // ---- The questions ----

    /** A card with a text, rows to choose from (or to read, with no [pick]) and buttons; the first of [buttons] marked main has the focus. */
    private fun card(a: Activity, title: String, text: String, rows: List<Triple<String, String, Boolean?>>, pick: ((Int) -> Unit)?, buttons: List<Triple<String, Boolean, () -> Unit>>, back: () -> Unit) {
        val v = a.window.decorView
        var p: Popup? = null
        val shut = { p?.let { Popups.closed(it) }; Unit }
        val items = listOf(PageItem(PageItem.TEXT, text, "", v)) + rows.mapIndexed { i, (t, l, on) -> PageItem(PageItem.ROW, t, l, v).also { it.picked = on; if (pick == null) { it.does = false; it.act = Runnable {} } else it.act = Runnable { shut(); pick(i) } } }
        val facts = PopupFacts(title, items, buttons.map { (l, on, run) -> PopupButton(l, on, true, !on, Runnable { if (!on) FireSounds.play(FireSound.Select); shut(); run() }) }, -1)
        p = Popup(a, { facts }) { FireSounds.play(FireSound.Back); shut(); back() }
        Popups.open(p)
    }

    /** "B stops.", where the player sees hints and uses them. */
    private fun stops(a: Activity) = if (fireControllerInUse(SkewerLook.controller(a))) " ${SkewerLook.letter(a, false)} stops." else ""

    /** Bring over: first who gets the saves of players Skewer doesn't have, then each game with two saves, then the copy. */
    internal fun start(a: Activity) {
        val rows = found?.rows?.filter { it.ticked && it.chosen() != null }.orEmpty()
        if (rows.isEmpty() || busy) { FireSounds.play(FireSound.Edge); return }
        busy = true
        val c = a.applicationContext
        val live = found?.live == true
        io.execute {
            val blocked = BringSaves.blocked(c)
            val strange = rows.filter { !BringSaves.player(c, it.uid) }.groupBy { it.uid }.toList()
            val mine = BringSaves.players(c)
            val hold = strange.associate { (uid, l) -> uid to mine.map { m -> l.count { r -> BringSaves.has(c, r.id, m[0]) } } }
            main.post {
                if (blocked != null) { busy = false; SkewerMessage.show(blocked, 5000, ok = false); return@post }
                val to = HashMap<String, String?>()   // whose saves go to whom; null: left out
                fun who(i: Int) {
                    if (i == strange.size) { twice(a, rows, to, live); return }
                    val (uid, l) = strange[i]
                    val name = l.firstNotNullOfOrNull { it.who.ifEmpty { null } }
                    val n = if (l.size == 1) l[0].name else "${l.size} games"
                    card(
                        a, if (name != null) "Who gets $name\u2019s saves?" else "Who gets this player\u2019s saves?",
                        "$n. " + (if (name != null) "Skewer has no player called $name, or a different one." else "The backup doesn\u2019t say who that is.") + " Nothing is copied before your last answer." + stops(a),
                        listOf(Triple(if (l.size == 1) "Leave it out" else "Leave them out", "Nothing changes", true)) + mine.mapIndexed { k, m ->
                            val has = hold.getValue(uid)[k]
                            Triple(m[1], if (has == 0) "No save yet" else if (l.size == 1) "Has a save of ${l[0].name}" else "Has a save of $has of them", false)
                        },
                        { k -> to[uid] = if (k == 0) null else mine[k - 1][0]; who(i + 1) },
                        listOf(Triple("Cancel", false) { busy = false }),
                    ) { busy = false }
                }
                who(0)
            }
        }
    }

    private class Job(val row: BringSaves.Row, val uid: String?) { var keep = false; var same = false; var why: String? = null; var changed = 0L }

    private fun twice(a: Activity, rows: List<BringSaves.Row>, to: Map<String, String?>, live: Boolean) {
        val c = a.applicationContext
        io.execute {
            val jobs = rows.map { r -> Job(r, if (r.uid in to) to[r.uid] else r.uid) }
            val two = jobs.filter { j -> j.uid != null && BringSaves.has(c, j.row.id, j.uid).also { if (it) { j.same = BringSaves.sameFor(c, j.row, j.uid); j.changed = BringSaves.changed(c, j.row.id, j.uid) } } && !j.same }
            main.post {
                fun ask(i: Int) {
                    if (i == two.size) { copy(a, jobs, live); return }
                    val j = two[i]; val o = j.row.chosen()!!
                    val newer = j.changed > o.time
                    card(
                        a, "${j.row.name} has two saves",
                        "Game ${i + 1} of ${two.size}. Nothing is copied before your last answer." + stops(a) + "\n\nIf you replace it, the one in Skewer is backed up first. You find it on the game\u2019s page under \u201CBring one back\u201D.",
                        listOf(
                            Triple("In Skewer now", "Last changed ${dated(a, j.changed)}" + if (newer) " \u00B7 Newer" else "", null),
                            Triple("From Peanuts", (if (live) "Last changed " else "Backup of ") + dated(a, o.time) + if (!newer) " \u00B7 Newer" else "", null),
                        ), null,
                        listOf(Triple("Cancel", false) { busy = false }, Triple("Take Peanuts\u2019 save", false) { ask(i + 1) }, Triple("Keep Skewer\u2019s save", true) { j.keep = true; ask(i + 1) }),
                    ) { busy = false }
                }
                ask(0)
            }
        }
    }

    private fun copy(a: Activity, jobs: List<Job>, live: Boolean) {
        val c = a.applicationContext
        val v = a.window.decorView
        val all = jobs.filter { it.uid != null && !it.keep && !it.same }
        var now = 0
        val p = Popup(a, { PopupFacts("Bringing saves over", listOf(PageItem(PageItem.TEXT, all.getOrNull(now)?.let { "${it.row.name}, ${now + 1} of ${all.size}" } ?: "Almost done", "", v)), emptyList(), -1) }) { }
        if (all.isNotEmpty()) Popups.open(p)
        io.execute {
            for ((i, j) in all.withIndex()) { now = i; j.why = BringSaves.bring(c, j.row, j.uid) }
            main.post {
                busy = false
                Popups.closed(p)
                val good = all.count { it.why == null }
                val lines = jobs.sortedBy { if (it in all && it.why == null) 0 else 1 }.map { j ->
                    val o = j.row.chosen()!!
                    when {
                        j in all && j.why == null -> Triple(j.row.label(), "Brought over \u00B7 from ${dated(a, o.time)}", null)
                        j.keep -> Triple(j.row.label(), "Not changed \u00B7 you kept the one in Skewer", null)
                        j.same -> Triple(j.row.label(), "Not changed \u00B7 the same save is in Skewer already", null)
                        j.uid == null -> Triple(j.row.label(), "Left out", null)
                        else -> Triple(j.row.label(), "Not changed \u00B7 ${j.why}", null)
                    }
                }
                if (all.isNotEmpty()) SkewerLook.chime()
                val done = { Bring.close(); Unit }
                card(
                    a, if (good == 0) "Nothing was brought over" else if (good == 1) "1 save brought over" else "$good saves brought over",
                    (if (good > 0) "Each file was checked. " else "") + if (live) "The saves in the other folder are as they were." else "Peanuts\u2019 backups are as they were.",
                    lines, null, listOf(Triple("Done", true, done)), done,
                )
            }
        }
    }

    // ---- A folder that can't hold the saves ----

    /** The saves folder that was picked has games or builds in it: why it doesn't work, and both ways on. True when this said so. */
    @JvmStatic fun wrong(a: Activity, path: String, again: Runnable, done: Runnable): Boolean {
        if (!Popups.hosts(a)) return false
        card(
            a, "Saves can\u2019t go in this folder", place(path) + "\n\nThere are games or builds in it, and Skewer would copy them each time a game opens its save.", emptyList(), null,
            listOf(Triple("Cancel", false) { done.run() }, Triple("Bring its saves over", false) { done.run(); open(a, path) }, Triple("Choose another folder", true) { done.run(); again.run() }),
        ) { done.run() }
        return true
    }
}

private fun made(o: BringSaves.One) = when (o.made) { BringSaves.PEANUTS -> "Made by Peanuts"; BringSaves.SKEWER -> "Made by Skewer"; else -> "Can\u2019t tell which app" }

/** All games' saves at once: what was found, all ticked, and beside it what they are and the way on. */
@Composable
internal fun BringPage(p: Popup, setKeys: (Keys?) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val a = p.owner
    val f = Bring.found
    Bring.turn
    var backOn by remember { mutableStateOf(false) }
    var at by remember { mutableStateOf<BringSaves.Row?>(null) }
    val start = remember(f) { FocusRequester() }
    val back = { Popups.back(p) }
    val other = { dev.peanuts.ui.SkewerBridge.bringFolder(a) }
    val rows = f?.rows.orEmpty()
    val tickable = rows.filter { !it.same && it.chosen() != null }
    val chosen = rows.count { it.ticked }
    fun older(r: BringSaves.Row) {
        choose(a, "Backups of ${r.name}", r.all.mapIndexed { i, o -> (dated(a, o.time) + if (i == 0) " \u00B7 Newest" else "") to made(o) + " \u00B7 " + (if (o.from.isNotEmpty()) "from ${place(o.from)}" else (if (o.files == 1) "1 file" else "${o.files} files") + ", ${o.size()}") }, r.pick) { i -> r.pick = i; Bring.compare(a, r, true) }
    }
    val tap: (BringSaves.Row) -> Unit = { r -> if (r.same) FireSounds.play(FireSound.Edge) else if (r.chosen() == null) older(r) else { r.ticked = !r.ticked; Bring.turn++ } }
    val all: () -> Unit = { FireSounds.play(FireSound.Select); val on = tickable.any { !it.ticked }; tickable.forEach { it.ticked = on }; Bring.turn++ }
    val more = at?.takeIf { it.all.size > 1 && !backOn }
    val go = { Bring.start(a) }
    SideEffect { setKeys(Keys(x = more?.let { r -> { FireSounds.play(FireSound.Select); older(r) } }, y = if (tickable.isEmpty()) null else all, b = back)) }
    LaunchedEffect(f) { if (f != null) start.take() }
    val wide = !upright() && LocalConfiguration.current.screenWidthDp >= 700
    val none = f != null && rows.isEmpty()
    val head = if (f?.live == true) "Saves in this folder \u00B7 ${place(f.folder.path)}" else "Newest backups"
    val what = if (f?.live == true) "These are the saves in this folder now, not backups." to "Close the games in Peanuts first. Later play in Peanuts does not come along by itself."
    else "These are backups, not your current saves." to "Played in Peanuts since then? Make a new backup there first: the game\u2019s page, Saves, \u201CBack up saves\u201D."
    val hints = if (f == null) listOf(FireHint("B", "Back", onClick = back)) else if (none) listOf(FireHint("A", "Select"), FireHint("B", "Back", onClick = back)) else listOfNotNull(
        FireHint("A", if (at != null && !backOn) "Choose" else "Select"), more?.let { r -> FireHint("X", "Other backups", onClick = { older(r) }) },
        if (tickable.isNotEmpty()) FireHint("Y", "All", onClick = all) else null, FireHint("B", "Back", onClick = back),
    )
    Ground {
        PageFrame(
            if (upright()) "Bring saves over" else BRING, null, backOn, Modifier.pressed({ back() }, sound = null) { backOn = it; if (it) at = null }, hints,
            wide = if (hinted() || rows.isEmpty()) null else ({
                WideBar {
                    WideAct("Another folder") { other() }
                    if (tickable.isNotEmpty()) WideAct("All", sound = null, run = all)
                    WideAct("Bring over $chosen", main = true, able = chosen > 0, sound = if (chosen > 0) FireSound.Select else null, run = go)
                }
            }),
            barLeft = {
                if (!wide && rows.isNotEmpty()) {
                    Press({ other() }) { on -> FireButton("Another folder", pal, on, animate = anim) }
                    ToTheRight()
                    Press(go, Modifier.alpha(if (chosen > 0) 1f else 0.45f), sound = if (chosen > 0) FireSound.Select else null) { on -> FireButton("Bring over $chosen", pal, on, style = FireButtonStyle.Primary, animate = anim) }
                }
            },
        ) {
            if (f == null) { FireLoadingLine(pal, animate = anim); Box(Modifier.weight(1f)) }
            else if (none) Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = side()), verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText("No backups found", style = fireTitle(FireType.STATE_TITLE, pal.text))
                BasicText(if (f.folder == null) "Skewer looked in your game and build folders." else "There are no saves or backups in ${place(f.folder.path)}.", style = fireText(FireType.BODY, pal.sub).copy(textAlign = TextAlign.Center))
                for ((t, l) in listOf(
                    "One game" to "In Peanuts: the game\u2019s page, Saves, \u201CBack up saves\u201D. Then come back.",
                    "All games at once" to "In Peanuts: Settings, Library, \u201CSaves folder\u201D. Choose an empty folder there, then the same one here.",
                )) Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().fireGlass(pal, RoundedCornerShape(FireSpec.CARD_RADIUS)).padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    BasicText(t, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold)); BasicText(l, style = fireText(FireType.SMALL, pal.sub).copy(lineHeight = 18.sp))
                }
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Press({ other() }, focus = start) { on -> FireButton("Choose a folder", pal, on, style = FireButtonStyle.Primary, animate = anim) }
                    if (remember { Bring.installed(a) }) Press({ Bring.peanuts(a) }) { on -> FireButton("Open Peanuts", pal, on, animate = anim) }
                }
            } else {
                val state = rememberScrollState()
                val without = remember(f) { if (f.live) emptyList() else Bring.names().filter { (id, _) -> rows.none { it.id == id } }.values.sortedBy { it.lowercase() } }
                val list: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
                    FireSettingGroup(head, pal)
                    rows.forEachIndexed { i, r ->
                        val o = r.chosen()
                        Press({ tap(r) }, onFocus = { at = r; p.at = r.name }, focus = if (i == 0) start else null, sound = if (r.same) null else FireSound.Select) { on ->
                            FireScrollEnds(on, i == 0, i == rows.lastIndex, state, anim)
                            val sub = if (r.same) "The same save is in Skewer already" else if (o == null) "Only Skewer\u2019s own backups" else if (f.live) "Last changed ${dated(a, o.time)}" else "${dated(a, o.time)} \u00B7 ${made(o)}"
                            FireSettingRow(
                                r.label(), pal, on,
                                sub = sub + if (r.inLibrary) "" else " \u00B7 Not in your library yet", ember = r.ticked, animate = anim, locked = r.same, lock = false,
                            ) {
                                if (hinted()) { if (r.all.size > 1) FireSettingValue("${r.all.size} backups", pal, on, opens = false, animate = anim) }
                                else if (r.all.size > 1) Round(FireIcons.more, "Other backups") { older(r) }
                            }
                        }
                    }
                    if (without.isNotEmpty()) {
                        FireSettingGroup("No backup found", pal)
                        without.forEach { n -> FireSettingRow(n, pal, false, sub = "Not in the folders Skewer knows", animate = anim, locked = true, lock = false) }
                    }
                }
                if (wide) ListAndAside(state, {
                    Aside(Modifier.width(300.dp), middle = true) {
                        BasicText(if (chosen == 1) "1 game" else "$chosen games", style = fireTitle(FireType.CARD_TITLE, pal.text))
                        BasicText("chosen", style = fireText(FireType.HINT, pal.sub))
                        BasicText(what.first, Modifier.padding(top = 4.dp), style = fireText(FireType.HINT, pal.text, FontWeight.SemiBold).copy(textAlign = TextAlign.Center, lineHeight = 19.sp))
                        BasicText(what.second, style = fireText(FireType.SMALL, pal.sub).copy(textAlign = TextAlign.Center, lineHeight = 19.sp))
                        Press(go, Modifier.padding(top = 6.dp).alpha(if (chosen > 0) 1f else 0.45f), onFocus = { at = null; p.at = "Bring over" }, sound = if (chosen > 0) FireSound.Select else null) { on -> FireButton("Bring over", pal, on, style = FireButtonStyle.Primary, animate = anim) }
                        Press({ other() }, onFocus = { at = null; p.at = "Another folder" }) { on -> FireButton("Another folder", pal, on, animate = anim) }
                    }
                }, rows = list)
                else {
                    ListAndAside(state, null, rows = list)
                    Column(Modifier.padding(start = side(), end = side(), bottom = FireSpec.EDGE).fillMaxWidth().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BasicText(what.first, style = fireText(FireType.HINT, pal.text, FontWeight.SemiBold)); BasicText(what.second, style = fireText(FireType.SMALL, pal.sub).copy(lineHeight = 19.sp))
                    }
                }
            }
        }
    }
}

/** A save's day and time, in the phone's 12 or 24 hours. */
private fun dated(c: android.content.Context, t: Long): String = BringSaves.`when`(c, t)
