package app.hearth.skewer.ui

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What a game of the library can do; Peanuts' library does it (Library.skewer). */
interface GameActions {
    /** Its page. [area]: one of GameAreas' keys, null for the page itself. */
    fun page(area: String?)
    /** What Peanuts does with a press on its cover: start it, or first ask about an update or a newer kit. */
    fun start()
    /** The Builds page on this game. */
    fun builds()
    /** The controller stands on it: the second screen shows it. */
    fun focused()
    /** What its files say, read once and told on the main thread. */
    fun details(to: java.util.function.Consumer<GameDetails>) {}
    /** Off the list, after a question; its files, its build and its saves stay. */
    fun remove() {}
}

/** Version, publisher and size of a game, and how many of its mods are on. */
class GameDetails(@JvmField val version: String?, @JvmField val publisher: String?, @JvmField val size: String?, @JvmField val mods: Int, @JvmField val saves: Int = 0)

/** One game as the library shows it. */
class HomeGame @JvmOverloads constructor(
    @JvmField val id: String, @JvmField val name: String,
    /** Peanuts' words for its state: "Ready", "Build needed", "Queued, 3 of 5". */
    @JvmField val state: String,
    /** 0 ready, 1 needs a build, 2 is building or waits, 3 not supported yet. */
    @JvmField val kind: Int,
    /** The running build's percent, -1 when it is not this game's. */
    @JvmField val percent: Int,
    @JvmField val failed: Boolean,
    @JvmField val used: Long, @JvmField val playedMs: Long,
    /** "Update 1.3.0 found", null when there is nothing new. */
    @JvmField val found: String?,
    @JvmField val listed: Boolean,
    @JvmField val actions: GameActions,
    /** When the library first saw it. */
    @JvmField val added: Long = 0,
    /** About how long its build takes, in minutes; 0 when nobody can say. */
    @JvmField val minutes: Long = 0,
)

/** The queue behind the running build, for the card in the library. */
class HomeQueue(@JvmField val count: Int, @JvmField val minutes: Long, @JvmField val open: Runnable)

/** Skewer's screens read this; Peanuts' classes write it, on the main thread. */
object Model {
    /** Which page shows: "home", "game", "builds", "settings", or "" for one of Peanuts' own. */
    var page by mutableStateOf("")

    var games by mutableStateOf<List<HomeGame>>(emptyList())
    var scanning by mutableStateOf(false)
    var scanned by mutableStateOf(false)
    /** The first page stands: the library with its games, or the setup. */
    internal val ready get() = if (page == "home") scanned else page.isNotEmpty()
    var folders by mutableStateOf<List<String>>(emptyList())
    var accessNeeded by mutableStateOf(false)
    var queue by mutableStateOf<HomeQueue?>(null)
    val icons = mutableStateMapOf<String, Bitmap>()
    /** The game played last, of those that are ready. */
    val last: String? by androidx.compose.runtime.derivedStateOf { games.filter { it.kind == 0 && it.used > 0 && it.listed }.maxByOrNull { it.used }?.id }
    /** Counts up when a chosen picture changed, so a banner is read again. */
    var pictures by mutableStateOf(0)
    val favorites = mutableStateListOf<String>()
    val details = mutableStateMapOf<String, GameDetails>()

    var game by mutableStateOf<GameFacts?>(null)
    var build by mutableStateOf<BuildFacts?>(null)
    var setup by mutableStateOf<SetupFacts?>(null)
    var cards by mutableStateOf<List<SettingsCard>>(emptyList())
    var rows by mutableStateOf<RowsFacts?>(null)
    var history by mutableStateOf<HistoryFacts?>(null)
    var stopped by mutableStateOf<StoppedFacts?>(null)

    @JvmStatic fun home(list: List<HomeGame>, scan: Boolean, once: Boolean, dirs: List<String>, access: Boolean, q: HomeQueue?) {
        games = list; scanning = scan; scanned = once; folders = dirs; accessNeeded = access; queue = q
    }
    @JvmStatic fun icon(id: String, b: Bitmap?) { if (b == null) icons.remove(id) else icons[id] = b }
}

/** A tile of the game page: an area of Peanuts' page ([key]), its name and what is set in it. */
data class GameTile @JvmOverloads constructor(@JvmField val key: String, @JvmField val label: String, @JvmField val line: String?, @JvmField val lit: Boolean = false)

/** What the page of one game shows. */
class GameFacts(
    @JvmField val id: String, @JvmField val name: String, @JvmField val built: Boolean,
    /** What A does and says: "Play", "Build", "Add to queue", "Open Builds", "Add your keys"; null when the game can do nothing here. */
    @JvmField val action: String?, @JvmField val run: Runnable?,
    /** A sentence why it cannot be played, or null. */
    @JvmField val note: String?,
    @JvmField val status: String, @JvmField val lit: Boolean,
    @JvmField val played: String?, @JvmField val lastPlayed: String?, @JvmField val size: String?, @JvmField val builtOn: String?,
    @JvmField val tiles: List<GameTile>,
    @JvmField val open: java.util.function.Consumer<String>, @JvmField val back: Runnable,
) {
    /** The first of its tabs that is no tile (Game options, else Controls or Help): what Options and X open. */
    @JvmField var more: String? = null
    /** The rows of what goes into its build, beside Build; null for a game that is built. */
    @JvmField var parts: RowsFacts? = null
    /** "Switch 2 Edition", "Unsigned kit"; null for most games. */
    @JvmField var marks: String? = null
    /** A newer kit, once Peanuts has looked for one: the tile over the others. */
    @JvmField var notice: java.util.function.Supplier<GameTile?>? = null
    var version by mutableStateOf<String?>(null)
    var publisher by mutableStateOf<String?>(null)
}

/** A game waiting in the build queue. */
class Waiting(@JvmField val id: String, @JvmField val name: String, @JvmField val time: String, @JvmField val menu: Runnable)

/** What the build screen shows; null fields are not there. */
class BuildFacts(
    @JvmField val id: String?, @JvmField val name: String, @JvmField val percent: Int, @JvmField val left: String,
    /** The three pieces: the player's copy, the code, the shaders, each 0 to 1. */
    @JvmField val copy: Float, @JvmField val code: Float, @JvmField val shaders: Float, @JvmField val detail: String,
    /** "Then it finishes up", "Finishing up", why it waits. */
    @JvmField val after: String, @JvmField val with: String?,
    @JvmField val waiting: List<Waiting>,
    @JvmField val pause: Runnable?, @JvmField val resume: Runnable?, @JvmField val stop: Runnable?, @JvmField val goOn: Runnable?,
    @JvmField val buildAll: Runnable, @JvmField val history: Runnable, @JvmField val back: Runnable,
    @JvmField val charging: Boolean, @JvmField val overnight: Boolean, @JvmField val setCharging: Runnable, @JvmField val setOvernight: Runnable,
)

/** A card of Settings: [key] is the section it opens. */
class SettingsCard(@JvmField val key: String, @JvmField val title: String, @JvmField val sub: String)

/** One thing of a page of rows; [view] is Peanuts' own on the hidden page, which a press goes to. */
class PageItem(@JvmField val kind: Int, @JvmField val title: String, @JvmField val line: String, @JvmField val view: android.view.View) {
    @JvmField var on: Boolean? = null
    /** The switch when it is pressed for itself; the row then opens something of its own. */
    @JvmField var flip: android.widget.CompoundButton? = null
    @JvmField var opens = false
    @JvmField var does = true
    @JvmField var enabled = true
    @JvmField var lit = false
    @JvmField var at = 0f
    @JvmField var help: String? = null
    /** In a choice: whether this is the one chosen; null outside a choice. */
    @JvmField var picked: Boolean? = null
    /** An entry of a list Android draws: its press goes to the list. */
    @JvmField var act: Runnable? = null
    @JvmField var picture: Bitmap? = null
    /** A colour to choose, drawn as a dot; 0 for none. */
    @JvmField var tint = 0
    /** The buttons that belong to this row: A or X press them. */
    @JvmField var acts: List<PageItem> = emptyList()
    /** Of [acts] one is on: A lists them; [value] is its name. */
    @JvmField var pick = false
    @JvmField var value = ""
    /** A does nothing on it, though it has buttons of its own. */
    @JvmField var idle = false
    /** Its value has a lit ember in front ("In use"). */
    @JvmField var mark = false
    /** Its button in the panel beside the list. */
    @JvmField var beside: PageItem? = null
    /** What it stands for is being downloaded: how far, 0 to 1, under 0 while the size is not known; null: no download. */
    @JvmField var loads: Float? = null
    /** A field of several lines, and what stands quietly in it while it is empty; null: one line. */
    @JvmField var example: String? = null
    /** Whether the same thing says the same as before: then nothing is drawn anew. */
    fun same(o: PageItem) = kind == o.kind && loads == o.loads && title == o.title && line == o.line && view === o.view && on == o.on && opens == o.opens && enabled == o.enabled && lit == o.lit && at == o.at && picture === o.picture && picked == o.picked && does == o.does && value == o.value && idle == o.idle && mark == o.mark && acts.size == o.acts.size

    /** The same thing under another name. */
    fun named(title: String, line: String) = PageItem(kind, title, line, view).also { it.on = on; it.flip = flip; it.opens = opens; it.does = does; it.enabled = enabled; it.lit = lit; it.help = help; it.act = act; it.acts = acts; it.picture = picture; it.loads = loads; it.example = example }

    fun copy() = PageItem(kind, title, line, view).also { it.example = example; it.loads = loads; it.on = on; it.flip = flip; it.opens = opens; it.does = does; it.enabled = enabled; it.lit = lit; it.at = at; it.help = help; it.picture = picture; it.picked = picked; it.act = act; it.tint = tint; it.acts = acts; it.pick = pick; it.value = value; it.idle = idle; it.mark = mark; it.beside = beside }

    fun press() {
        act?.let { it.run(); return }
        val f = flip
        if (f != null) f.toggle() else view.performClick()
    }
    fun more() { if (flip != null) view.performClick() }
    /** Left or right on a slider: one step of its own. */
    fun step(by: Int) {
        val b = view as? android.widget.SeekBar ?: return
        val code = if (by < 0) android.view.KeyEvent.KEYCODE_DPAD_LEFT else android.view.KeyEvent.KEYCODE_DPAD_RIGHT
        b.onKeyDown(code, android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
    }

    /** A value of a bar at once, under a finger or back to the old one: as the player's own change, which is what Peanuts listens to. */
    fun slideTo(v: Int) {
        val b = view as? android.widget.SeekBar ?: return
        val by = v - b.progress
        if (by == 0) return
        val was = b.keyProgressIncrement
        b.keyProgressIncrement = kotlin.math.abs(by)
        step(by)
        b.keyProgressIncrement = was
    }

    companion object {
        const val HEAD = 0; const val ROW = 1; const val TEXT = 2; const val BUTTON = 3; const val SLIDER = 4; const val FIELD = 5
        /** How far something is: [at] from 0 to 1, below 0 when nobody knows. */
        const val PROGRESS = 6
        /** A drawing of Peanuts' own (a controller, a Mii): shown as it is. */
        const val PICTURE = 7
    }
}

/** A page of rows: one of Settings' cards, or an area of a game. */
class RowsFacts(
    /** "settings", "area" (a game's tab) or "page" (one of Peanuts' deeper pages). */
    @JvmField val kind: String, @JvmField val key: String, @JvmField val title: String, @JvmField val line: String,
    /** Its neighbours: key and name; an empty name is the thin line between two groups. */
    @JvmField val tabs: List<Pair<String, String>>, @JvmField val go: java.util.function.Consumer<String>, @JvmField val back: Runnable, @JvmField val read: java.util.function.Supplier<List<PageItem>>,
)
