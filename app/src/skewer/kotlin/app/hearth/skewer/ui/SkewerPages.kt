package app.hearth.skewer.ui

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.LaunchedEffect
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import dev.peanuts.app.SkewerPort
import dev.peanuts.ui.SkewerBridge

/**
 * Skewer's screens over Peanuts' main screen: one Compose view on top of Peanuts' page, which stays underneath, out of sight, and keeps working. Peanuts'
 * classes say which page shows ([show], from their hooks); a page Skewer does not draw itself shows Peanuts' own, in Firelight's colours.
 */
object SkewerPages {
    private var layer: Layer? = null
    private val main = Handler(Looper.getMainLooper())

    /** NxApp.onCreate: Peanuts' deeper screens get Skewer's as they open, whichever is the first. */
    @JvmStatic fun app(a: android.app.Application) { app.hearth.skewer.SkewerSwitches.listen(a); Layers.watch(a) }

    /** MainActivity.onCreate, after its content is set. */
    @JvmStatic fun attach(a: Activity) {
        SkewerLook.changed(a)
        SkewerLook.onStyle = Runnable { if (layer?.a === a && !a.isFinishing) a.recreate() }
        SkewerLook.askHearth(a)
        FireSounds.init(a.applicationContext)
        Model.favorites.clear()
        Model.favorites.addAll(SkewerLook.prefs(a).getStringSet("favorites", emptySet())!!)
        trail = Trail()
        val l = Layer(a, { Model.page + Model.rows?.takeIf { Model.page == "rows" }?.let { it.kind + it.key }.orEmpty() + Model.game?.takeIf { Model.page == "game" }?.id.orEmpty() }, { trail.to(where()) }) { set -> Page(a, set) }
        l.view.visibility = if (Model.page.isEmpty()) View.GONE else View.VISIBLE
        l.gone = { if (layer === l) layer = null; if (a.isFinishing) { SettingsState.last = ""; SkewerTour.on = false } }   // closed: the settings begin at their first card again, and a tour that wasn't over is: the next start has the player's own view
        l.attach(1)
        layer = l
        if (a.window.callback !is Layers.Moves) a.window.callback = Layers.Moves(a.window.callback, a)
        // the time and the battery of Android's own bar read on Skewer's ground, whatever Android's own look is
        val bars = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        l.view.post { a.window.insetsController?.setSystemBarsAppearance(if (SkewerLook.light(a)) bars else 0, bars) }
        place(a)
    }

    private var trail = Trail()
    /** The page without what changes while it stays: the card of Settings and the part of a game's settings that is open are tabs. */
    private fun where(): String = when (Model.page) {
        "home" -> if (HomeState.search) "search" else Trail.HOME
        "settings" -> if (SettingsState.search) "settings search" else "settings"
        "game" -> "game " + Model.game?.id
        "rows" -> Model.rows.let { r -> "rows " + r?.kind + if (r?.kind == "page") r.key + r.title else "" }
        else -> Model.page
    }

    @androidx.compose.runtime.Composable
    private fun Page(a: Activity, set: (Keys) -> Unit) {
        when (Model.page) {
            "home" -> HomeScreen(HomeDo(a), set)
            "game" -> Model.game?.let { g -> androidx.compose.runtime.key(g.id) { GameScreen(g, set) } }
            "builds" -> Model.build?.let { BuildScreen(it, set) }
            "history" -> Model.history?.let { HistoryScreen(it, set) }
            "stopped" -> Model.stopped?.let { StoppedScreen(it, set) }
            "setup" -> Model.setup?.let { SetupScreen(it, set) }
            "rows" -> Model.rows?.let { androidx.compose.runtime.key(it.kind + it.key) { RowsPage(it, set) } }
            "licences" -> LicencesScreen(set) { SkewerBridge.section(a, "app") }
            "answers" -> AnswersScreen(set, { SkewerBridge.answersOnline(a) }) { show(a, "rows") }
            "settings" -> SettingsScreen(Model.cards, SettingsDo(a), set)
            else -> LaunchedEffect(Unit) { set(Keys()) }
        }
    }

    private class HomeDo(val a: Activity) : HomeActions {
        override fun settings() = SkewerPort.settings(a)
        override fun builds() = dev.peanuts.ui.BuildsPage.open(a, null)
        override fun buildAll() = SkewerBridge.buildAll(a)
        override fun addGames() { SkewerPort.settings(a); main.post { SkewerBridge.section(a, "library") } }
        override fun access() = SkewerBridge.access(a)
        override fun rescan() = SkewerBridge.rescan(a)
        override fun setup() = SkewerBridge.setupAgain(a)
    }

    private class SettingsDo(val a: Activity) : SettingsActions {
        override fun open(key: String) = SkewerBridge.section(a, key)
        /** Found also by the names the rows have here; two of Peanuts' rows are not here. */
        override fun search(words: String): List<PageItem> {
            val found = SkewerBridge.search(a, words)
            val more = if (words.isBlank()) emptyList() else namedBy(words).filter { t -> found.none { it.title == t } }.flatMap { t -> SkewerBridge.search(a, t).filter { it.title == t } }
            return (found + more).filter { it.title != "App update" && it.title != "Saves folder" }
        }
        override fun back() = SkewerPages.back(a)
    }

    /** The button that confirms in the menus, for a sentence. */
    internal fun letter(): String = activity()?.let { app.hearth.skewer.SkewerLook.letter(it, true) } ?: "A"
    /** The activity of the library and Settings. */
    internal fun activity(): Activity? = layer?.a

    /** The view of Skewer's page while one shows in [a]. */
    internal fun shown(a: Activity): View? = layer?.takeIf { it.a === a && Model.page.isNotEmpty() }?.view

    @JvmStatic fun show(a: Activity, page: String) {
        if (layer != null && layer?.a !== a) return
        if (page == "rows") Model.rows?.takeIf { it.kind == "settings" }?.let { SettingsState.last = it.key }
        if (Model.page != page) { Model.page = page; Focused.moved = false; Focused.step = null }
        place(a)
    }

    /** Peanuts' page and Skewer's take turns; the hidden one can take neither focus nor touch. */
    private fun place(a: Activity) {
        val v = layer?.view ?: return
        val content = a.findViewById<FrameLayout>(android.R.id.content) ?: return
        val mine = Model.page.isNotEmpty()
        val peanuts = content.getChildAt(0)
        if (peanuts != null && peanuts !== v) peanuts.visibility = if (mine) View.INVISIBLE else View.VISIBLE
        if (v.visibility != (if (mine) View.VISIBLE else View.GONE)) v.visibility = if (mine) View.VISIBLE else View.GONE
        if (mine && !v.isInTouchMode && !v.hasFocus()) v.post { if (Model.page.isNotEmpty()) v.requestFocus() }
    }

    /** As the Back button: a game's page or Settings to the library, a card's page to the cards. */
    @JvmStatic @Suppress("DEPRECATION") fun back(a: Activity) { trail.back(); SkewerPort.back(a) }

    /** MainActivity.dispatchKeyEvent: true when Skewer's page used the button. */
    @JvmStatic fun key(a: Activity, e: KeyEvent): Boolean {
        val l = layer
        if (l == null || l.a !== a || !l.front()) {
            // a card's page of Settings: L1 and R1 go to the card before or after
            if (Model.page.isEmpty() && SkewerPort.inSettings(a) && (e.keyCode == KeyEvent.KEYCODE_BUTTON_L1 || e.keyCode == KeyEvent.KEYCODE_BUTTON_R1)) {
                if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0 && SkewerBridge.step(if (e.keyCode == KeyEvent.KEYCODE_BUTTON_L1) -1 else 1)) FireSounds.play(FireSound.Tab)
                return true
            }
            return false
        }
        return l.key(e)
    }

    /** Where Hearth keeps Switch games, by its own names for the platform's folder: the ones to look for in the folder of the games it told. */
    @JvmStatic fun hearthGames(a: Activity): List<java.io.File> = SkewerLook.prefs(a).getString("hearth_roms", "").orEmpty().takeIf { it.isNotBlank() }
        ?.let { r -> java.io.File(r).listFiles()?.filter { it.isDirectory && it.name.lowercase() in setOf("switch", "nx", "nswitch", "nintendo switch", "ns") } }.orEmpty()

    @JvmStatic fun hours(ms: Long): String? = app.hearth.skewer.ui.hours2(ms)
    @JvmStatic fun ago(ms: Long): String = app.hearth.skewer.ui.ago2(ms)
}

internal fun hours2(ms: Long) = hours(ms)
internal fun ago2(ms: Long) = ago(ms)
