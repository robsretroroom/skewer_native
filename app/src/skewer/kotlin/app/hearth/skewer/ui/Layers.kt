package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireController
import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SplashOwner
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import java.util.WeakHashMap

/** Skewer's view over one of Peanuts' screens, its popups, and what the controller's buttons do there. Peanuts' page lies under it, out of sight, and keeps working. */
internal class Layer(val a: Activity, private val where: () -> String, /** The page that shows, for its movement. */ private val spot: () -> Spot = { Spot("", 0) }, private val arrives: Int = 0, private val content: @Composable ((Keys) -> Unit) -> Unit) {
    /** How often the player came back to this screen from another of Skewer's: then its page comes from the left. */
    private var returned by androidx.compose.runtime.mutableStateOf(0)
    fun returned() { returned++ }
    private var seen: Any? = null
    @Composable private fun now(): Spot {
        val s = spot()
        val deep = Typed.deep
        // a page in the host of the windows lies over this one, which counts as another as long: afterwards it comes from the left
        val under = Popups.open.any { it.owner === a && it.whole }
        val page = listOf(s.page, if (under) -1 else deep, returned)
        // there at once: only as it comes, not when something over it closes
        val still = androidx.compose.runtime.remember(page) { s.still && seen != s.page || s.page == Trail.SETUP }.also { androidx.compose.runtime.SideEffect { seen = s.page } }
        return Spot(page, s.depth + (if (under) 1024 else deep * 256) - returned, still)
    }
    val view = ComposeView(a)
    private var keys = Keys()
    /** The buttons of the popup that shows, null without one. */
    private var popup: Keys? = null
    /** Every button goes to Peanuts' own screen (its button setup, where each press is an answer). */
    var through = false
    var gone: () -> Unit = {}
    private val main = Handler(Looper.getMainLooper())

    val shows get() = view.visibility == View.VISIBLE && view.isAttachedToWindow
    fun place() = where()

    fun attach(at: Int) {
        val frame = a.findViewById<FrameLayout>(android.R.id.content) ?: return
        val o = SplashOwner()
        view.setViewTreeLifecycleOwner(o)
        view.setViewTreeSavedStateRegistryOwner(o)
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(x: View) {}
            override fun onViewDetachedFromWindow(x: View) { o.end(); Layers.remove(this@Layer); gone() }
        })
        view.setContent { SkewerTheme { Box(Modifier.fillMaxSize()) { val at = now(); Covered(a) { Pages(at, arrives) { content { keys = it } } }; PopupHost(a, at.page) { popup = it }; SkewerMessage.Host(this) } } }
        frame.addView(view, at.coerceAtMost(frame.childCount), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        view.viewTreeObserver.addOnTouchModeChangeListener { on -> if (on) Focused.who = null else fromTouch() }
        Layers.add(this)
    }

    /** On top, with nothing of Peanuts' (the page of a new version) over it. */
    fun front(): Boolean = view.visibility == View.VISIBLE && (view.parent as? ViewGroup)?.let { it.indexOfChild(view) == it.childCount - 1 } == true

    /** A controller took over from the finger: the focus goes where the page wants it, not to the first thing at the top. */
    private fun fromTouch() {
        val to = Focused.wanted ?: return
        // Compose learns a moment later than Android that a controller is in use, and takes no focus before
        for (ms in longArrayOf(0, 40, 90, 160)) main.postDelayed({ if (Focused.wanted === to && Focused.who !== to) { Focused.moved = false; runCatching { to.requestFocus() } } }, ms)
    }

    private var held = 0
    private var fired = false
    private val hold = Runnable { Focused.hold?.let { fired = true; it() } }
    private var atEdge = false
    /** Another screen or app is in front: what is let go here later was pressed there, or is over. */
    fun forget() { held = 0; fired = false; main.removeCallbacks(hold) }

    /** The activity's dispatchKeyEvent: true when Skewer's page used the button. */
    fun key(e: KeyEvent): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN
        if (down) Focused.keys++
        // a popup that waits for a button takes the next press; the release of the press that asked for it is not one
        Popups.top(a)?.let { p -> if (p.waits && !(e.action == KeyEvent.ACTION_UP && held == SkewerLook.own(a, e).keyCode)) { p.rawKey?.test(e); return true } }
        if (through && popup == null) return false
        return pressed(SkewerLook.own(a, e))
    }

    /** The press as the button layout means it. */
    private fun pressed(e: KeyEvent): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN
        if (down && e.repeatCount == 0) Closing.pressed(e.keyCode) else if (!down && e.keyCode == KeyEvent.KEYCODE_BUTTON_B) Closing.released(e.isCanceled)
        // the first A after a touch only shows where the focus is, as Android's own first D-pad press does
        if (down && e.repeatCount == 0 && e.keyCode == KeyEvent.KEYCODE_BUTTON_A && view.isInTouchMode) { view.requestFocusFromTouch(); return true }
        if (e.keyCode == KeyEvent.KEYCODE_ENTER || e.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) GameKeys.enter?.let { if (down && (e.repeatCount == 0 || (popup ?: keys).held)) it(); return true }   // a real keyboard in a text of ours
        when (e.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (down && e.repeatCount == 0) { held = e.keyCode; fired = false; main.postDelayed(hold, 500) }
                else if (!down && held == e.keyCode) { held = 0; main.removeCallbacks(hold); if (!fired && !e.isCanceled) Focused.click?.invoke() }
                return true
            }
        }
        if (e.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || e.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) Focused.step?.let { s ->
            if (down) { s(if (e.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1); FireSounds.play(FireSound.Move) }   // after the step: a new volume is heard at once
            return true
        }
        if (down && (e.keyCode == KeyEvent.KEYCODE_DPAD_UP || e.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) && Focused.read?.invoke(if (e.keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1) == true) return true
        if (e.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT) return walk(e)
        GameKeys.letters?.let { type ->   // a real keyboard writes too
            val c = e.unicodeChar
            if (e.keyCode == KeyEvent.KEYCODE_DEL || c > 32 && !e.isCtrlPressed) { if (down) type(if (e.keyCode == KeyEvent.KEYCODE_DEL) "Delete" else c.toChar().toString()); return true }
            if (e.keyCode == KeyEvent.KEYCODE_SPACE) { if (down) type("Space"); return true }
        }
        val run = (popup ?: keys).of(e.keyCode)
        val own = run != null || e.keyCode in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_SELECT || popup != null && e.keyCode == KeyEvent.KEYCODE_BACK
        if (own && down && (e.repeatCount == 0 || (popup ?: keys).held && (e.keyCode == KeyEvent.KEYCODE_BUTTON_L2 || e.keyCode == KeyEvent.KEYCODE_BUTTON_R2))) run?.invoke()
        return own
    }

    /** The arrows. When a press led nowhere, neither to another item nor to anything that answered, it sounds like the end: once, also while it is held (as Hearth). */
    private fun walk(e: KeyEvent): Boolean {
        if (e.action != KeyEvent.ACTION_DOWN) { atEdge = false; view.dispatchKeyEvent(e); return true }
        if (!view.hasFocus()) view.requestFocus()
        Focused.moved = true
        main.postDelayed({ Focused.moved = false }, 120)
        val answered = Focused.answers
        val at = Focused.last
        view.dispatchKeyEvent(e)
        val nowhere = Focused.answers == answered && Focused.last === at && at != null
        if (nowhere && !atEdge) FireSounds.play(FireSound.Edge)
        atEdge = nowhere
        return true
    }
}

/** The layers of the activities that run now, and the deeper pages of Peanuts' that get one as they open. */
object Layers {
    private val all = WeakHashMap<Activity, Layer>()
    internal fun of(a: Activity?): Layer? = a?.let { all[it] }
    internal fun add(l: Layer) { all[l.a] = l }
    internal fun remove(l: Layer) { if (all[l.a] === l) all.remove(l.a) }

    /** Peanuts' screens Skewer draws anew, by their classes; the others (the editors on the game's picture, the game itself) keep their own drawing. */
    internal val COVERED = setOf(
        "DriverActivity", "KitsPage", "ControllersActivity", "MiiActivity", "MiiEditor", "PictureActivity", "TouchPage", "TouchColors", "TouchSkins", "ReadinessActivity", "GameCatalogPage", "UpdatePage", "WhoPlaysActivity", "ClearDataPage", "ModShareActivity", "SelftestActivity",
    )

    private var inFront: java.lang.ref.WeakReference<Activity>? = null
    /** The screen in front now; null while another app is. */
    internal val front: Activity? get() = inFront?.get()
    private var watching = false
    /** NxApp.onCreate (through SkewerPages): from the first activity on. */
    @JvmStatic fun watch(app: Application) {
        if (watching) return
        watching = true
        FireController.start(app)
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityPostCreated(a: Activity, s: Bundle?) { cover(a, s != null); still(a); Handover.dress(a); a.window?.let { w -> w.callback?.let { if (it !is Hand.Ear) w.callback = Hand.Ear(it, a) } } }
            override fun onActivityCreated(a: Activity, s: Bundle?) {}
            override fun onActivityStarted(a: Activity) { if (left?.get()?.let { it !== a && it.isFinishing && it.javaClass.simpleName in COVERED } == true) { all[a]?.returned(); left = null } }
            override fun onActivityResumed(a: Activity) { inFront = java.lang.ref.WeakReference(a); cover(a); Selftest.resumed(a); if (a.javaClass.simpleName == "MainActivity") SkewerUpdate.resumed(a); SkewerMessage.resumed(a) }
            override fun onActivityPaused(a: Activity) { left = java.lang.ref.WeakReference(a); if (a.isFinishing) still(a); Closing.forget(); all[a]?.forget(); if (inFront?.get() === a) inFront = null }
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
            override fun onActivityDestroyed(a: Activity) { all.remove(a) }
        })
    }

    private var left: java.lang.ref.WeakReference<Activity>? = null
    /** Android's own movement between two screens and Peanuts' (from 94 %, with a spring) are off for the screens Skewer draws: the page moves by itself. */
    @Suppress("DEPRECATION") private fun still(a: Activity) {
        if (a.javaClass.simpleName !in COVERED) return
        if (android.os.Build.VERSION.SDK_INT >= 34) { a.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0); a.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0) }
        else a.overridePendingTransition(0, 0)
    }

    /** [again]: made anew (the screen was turned): its page is there at once. */
    internal fun cover(a: Activity, again: Boolean = false) {
        val name = a.javaClass.simpleName
        if (name !in COVERED || all[a] != null || a.isFinishing) return
        val frame = a.findViewById<FrameLayout>(android.R.id.content) ?: return
        val under = frame.getChildAt(0) as? ViewGroup ?: if (name == "ClearDataPage") FrameLayout(a).also { frame.addView(it) } else return
        SkewerLook.changed(a)
        FireSounds.init(a.applicationContext)
        val facts = DeepPages.facts(a, name, under)
        val l = Layer(a, { if (name == "MiiEditor") name + miiPlace else name }, { Spot(name, 0) }, if (again) 0 else 1) { set -> if (name == "SelftestActivity") Selftest.Page(a, under, set) else if (name == "ClearDataPage") Ground {} else if (name == "MiiEditor") MiiEditPage(androidx.compose.runtime.remember { dev.peanuts.mii.SkewerMiiEdit(a) }, set) else if (name == "ControllersActivity") ControllersPage(a, facts, set) else DeepPage(facts, set) }
        l.attach(frame.childCount)
        // a list of hundreds is read, never shown: Android need not measure it. The others draw pictures, which need their size
        if (name == "SelftestActivity") Selftest.prepare(under)
        else under.visibility = if (name == "KitsPage" || name == "ReadinessActivity") View.GONE else View.INVISIBLE
        val w = a.window
        if (w.callback !is Taps) w.callback = Taps(w.callback, l)
        l.view.post { if (!l.view.isInTouchMode) l.view.requestFocus() }
        val bars = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        l.view.post { w.insetsController?.setSystemBarsAppearance(if (SkewerLook.light(a)) bars else 0, bars) }
    }

    /** A trigger or a D-pad that comes as axes, for a popup that waits for a button. */
    internal fun waited(a: Activity, e: android.view.MotionEvent): Boolean { val p = Popups.top(a) ?: return false; if (!p.waits) return false; p.rawMove?.test(e); return true }
    internal class Moves(val was: Window.Callback, val a: Activity) : Window.Callback by was {
        override fun dispatchGenericMotionEvent(e: android.view.MotionEvent): Boolean = waited(a, e) || Stick.moves(e) || was.dispatchGenericMotionEvent(e)
    }

    /** The buttons go to the layer first; everything else stays the activity's. */
    private class Taps(val was: Window.Callback, val l: Layer) : Window.Callback by was {
        private val pads = l.a.javaClass.simpleName == "ControllersActivity"
        override fun dispatchKeyEvent(e: KeyEvent): Boolean {
            if (pads) { if (Popups.top(l.a) == null && dev.peanuts.controllers.SkewerPads.takes(l.a)) return was.dispatchKeyEvent(e); dev.peanuts.controllers.SkewerPads.lights(l.a, e) }
            return (l.front() && l.key(e)) || was.dispatchKeyEvent(e)
        }
        private var hatX = 0; private var hatY = 0
        override fun dispatchGenericMotionEvent(e: android.view.MotionEvent): Boolean {
            if (waited(l.a, e) || Stick.moves(e)) return true
            if (!pads || dev.peanuts.controllers.SkewerPads.takes(l.a)) return was.dispatchGenericMotionEvent(e)
            // the sticks only light the drawing here; a D-pad that comes as axes still moves the focus
            dev.peanuts.controllers.SkewerPads.moves(l.a, e)
            val x = Math.round(e.getAxisValue(android.view.MotionEvent.AXIS_HAT_X)); val y = Math.round(e.getAxisValue(android.view.MotionEvent.AXIS_HAT_Y))
            if (x != hatX) { if (hatX != 0) press(KeyEvent.ACTION_UP, if (hatX < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT); hatX = x; if (x != 0) press(KeyEvent.ACTION_DOWN, if (x < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT) }
            if (y != hatY) { if (hatY != 0) press(KeyEvent.ACTION_UP, if (hatY < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN); hatY = y; if (y != 0) press(KeyEvent.ACTION_DOWN, if (y < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN) }
            return true
        }
        private fun press(action: Int, code: Int) { l.key(KeyEvent(action, code)) }
    }
}
