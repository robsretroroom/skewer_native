package app.hearth.skewer.ui

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SplashOwner
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import dev.peanuts.app.SkewerPort
import dev.peanuts.ui.SkewerBridge

/**
 * Skewer's screens over Peanuts' main screen: one Compose view on top of Peanuts' page, which stays underneath, out of sight, and keeps working. Peanuts'
 * classes say which page shows ([show], from their hooks); a page Skewer does not draw itself shows Peanuts' own, in Firelight's colours.
 */
object SkewerPages {
    private var view: ComposeView? = null
    private var owner: Activity? = null
    private var keys = Keys()
    private val main = Handler(Looper.getMainLooper())

    /** MainActivity.onCreate, after its content is set. */
    @JvmStatic fun attach(a: Activity) {
        val content = a.findViewById<FrameLayout>(android.R.id.content) ?: return
        owner = a
        SkewerLook.changed(a)
        SkewerLook.onStyle = Runnable { if (owner === a && !a.isFinishing) a.recreate() }
        SkewerLook.askHearth(a)
        FireSounds.init(a.applicationContext)
        Model.favorites.clear()
        Model.favorites.addAll(SkewerLook.prefs(a).getStringSet("favorites", emptySet())!!)
        val o = SplashOwner()
        val v = ComposeView(a)
        v.setViewTreeLifecycleOwner(o)
        v.setViewTreeSavedStateRegistryOwner(o)
        v.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(x: View) {}
            override fun onViewDetachedFromWindow(x: View) { o.end(); if (view === v) { view = null; owner = null } }
        })
        v.visibility = if (Model.page.isEmpty()) View.GONE else View.VISIBLE
        v.setContent { SkewerTheme { Page(a) } }
        content.addView(v, 1.coerceAtMost(content.childCount), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        view = v
        v.viewTreeObserver.addOnTouchModeChangeListener { on -> if (on) Focused.who = null else fromTouch() }
        // the time and the battery of Android's own bar read on Skewer's ground, whatever Android's own look is
        val bars = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        v.post { a.window.insetsController?.setSystemBarsAppearance(if (SkewerLook.light(a)) bars else 0, bars) }
        place(a)
    }

    @androidx.compose.runtime.Composable
    private fun Page(a: Activity) {
        val set: (Keys) -> Unit = { keys = it }
        when (Model.page) {
            "home" -> HomeScreen(HomeDo(a), set)
            "game" -> Model.game?.let { g -> androidx.compose.runtime.key(g.id) { GameScreen(g, set) } }
            "builds" -> Model.build?.let { BuildScreen(it, set) }
            "history" -> Model.history?.let { HistoryScreen(it, set) }
            "stopped" -> Model.stopped?.let { StoppedScreen(it, set) }
            "setup" -> Model.setup?.let { SetupScreen(it, set) }
            "rows" -> Model.rows?.let { androidx.compose.runtime.key(it.kind + it.key) { RowsPage(it, set) } }
            "settings" -> SettingsScreen(Model.cards, SettingsDo(a), set)
            else -> LaunchedEffect(Unit) { keys = Keys() }
        }
    }

    private class HomeDo(val a: Activity) : HomeActions {
        override fun settings() = SkewerPort.settings(a)
        override fun builds() = dev.peanuts.ui.BuildsPage.open(a, null)
        override fun buildAll() = SkewerBridge.buildAll(a)
        override fun addGames() { SkewerPort.settings(a); main.post { SkewerBridge.section(a, "library") } }
        override fun access() = SkewerBridge.access(a)
        override fun rescan() = SkewerBridge.rescan(a)
    }

    private class SettingsDo(val a: Activity) : SettingsActions {
        override fun open(key: String) = SkewerBridge.section(a, key)
        override fun search(words: String) = SkewerBridge.search(a, words)
        override fun back() = SkewerPages.back(a)
    }

    @JvmStatic fun show(a: Activity, page: String) {
        if (owner != null && owner !== a) return
        if (Model.page != page) { Model.page = page; Focused.moved = false; Focused.step = null }
        place(a)
    }

    /** Peanuts' page and Skewer's take turns; the hidden one can take neither focus nor touch. */
    private fun place(a: Activity) {
        val v = view ?: return
        val content = a.findViewById<FrameLayout>(android.R.id.content) ?: return
        val mine = Model.page.isNotEmpty()
        val peanuts = content.getChildAt(0)
        if (peanuts != null && peanuts !== v) peanuts.visibility = if (mine) View.INVISIBLE else View.VISIBLE
        if (v.visibility != (if (mine) View.VISIBLE else View.GONE)) v.visibility = if (mine) View.VISIBLE else View.GONE
        if (mine && !v.isInTouchMode && !v.hasFocus()) v.post { if (Model.page.isNotEmpty()) v.requestFocus() }
    }

    /** As the Back button: a game's page or Settings to the library, a card's page to the cards. */
    @JvmStatic @Suppress("DEPRECATION") fun back(a: Activity) = SkewerPort.back(a)

    /** On top, with nothing of Peanuts' (the page of a new version) over it. */
    private fun front(a: Activity): Boolean {
        val v = view ?: return false
        val p = v.parent as? ViewGroup ?: return false
        return owner === a && v.visibility == View.VISIBLE && p.indexOfChild(v) == p.childCount - 1
    }

    /** A controller took over from the finger: the focus goes where the page wants it, not to the first thing at the top. */
    private fun fromTouch() {
        val to = Focused.wanted ?: return
        // Compose learns a moment later than Android that a controller is in use, and takes no focus before
        for (ms in longArrayOf(0, 40, 90, 160)) main.postDelayed({ if (Focused.wanted === to && Focused.who !== to) { Focused.moved = false; runCatching { to.requestFocus() } } }, ms)
    }
    private var held = 0
    private var fired = false
    private val hold = Runnable { Focused.hold?.let { fired = true; it() } }

    /** MainActivity.dispatchKeyEvent: true when Skewer's page used the button. */
    @JvmStatic fun key(a: Activity, e: KeyEvent): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN
        if (down && e.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT) { Focused.moved = true; main.postDelayed({ Focused.moved = false }, 120) }
        if (!front(a)) {
            // a card's page of Settings: L1 and R1 go to the card before or after
            if (Model.page.isEmpty() && SkewerPort.inSettings(a) && (e.keyCode == KeyEvent.KEYCODE_BUTTON_L1 || e.keyCode == KeyEvent.KEYCODE_BUTTON_R1)) {
                if (down && e.repeatCount == 0 && SkewerBridge.step(if (e.keyCode == KeyEvent.KEYCODE_BUTTON_L1) -1 else 1)) FireSounds.play(FireSound.Tab)
                return true
            }
            return false
        }
        // the first A after a touch only shows where the focus is, as Android's own first D-pad press does
        if (down && e.repeatCount == 0 && e.keyCode == KeyEvent.KEYCODE_BUTTON_A && view?.isInTouchMode == true) { view?.requestFocusFromTouch(); return true }
        when (e.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (down && e.repeatCount == 0) { held = e.keyCode; fired = false; main.postDelayed(hold, 500) }
                else if (!down && held == e.keyCode) { held = 0; main.removeCallbacks(hold); if (!fired) Focused.click?.invoke() }
                return true
            }
        }
        if (e.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || e.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) Focused.step?.let { s ->
            if (down) { FireSounds.play(FireSound.Move); s(if (e.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1) }
            return true
        }
        GameKeys.letters?.let { type ->   // a real keyboard writes too
            val c = e.unicodeChar
            if (e.keyCode == KeyEvent.KEYCODE_DEL || c > 32 && !e.isCtrlPressed) { if (down) type(if (e.keyCode == KeyEvent.KEYCODE_DEL) "Delete" else c.toChar().toString()); return true }
            if (e.keyCode == KeyEvent.KEYCODE_SPACE) { if (down) type("Space"); return true }
        }
        val run = keys.of(e.keyCode)
        val own = run != null || e.keyCode in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_SELECT
        if (own && down && e.repeatCount == 0) run?.invoke()
        return own
    }

    /** Where Hearth keeps Switch games, by its own names for the platform's folder: the ones to look for in the folder of the games it told. */
    @JvmStatic fun hearthGames(a: Activity): List<java.io.File> = SkewerLook.prefs(a).getString("hearth_roms", "").orEmpty().takeIf { it.isNotBlank() }
        ?.let { r -> java.io.File(r).listFiles()?.filter { it.isDirectory && it.name.lowercase() in setOf("switch", "nx", "nswitch", "nintendo switch", "ns") } }.orEmpty()

    @JvmStatic fun hours(ms: Long): String? = app.hearth.skewer.ui.hours2(ms)
    @JvmStatic fun ago(ms: Long): String = app.hearth.skewer.ui.ago2(ms)
}

internal fun hours2(ms: Long) = hours(ms)
internal fun ago2(ms: Long) = ago(ms)
