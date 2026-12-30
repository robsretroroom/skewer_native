package app.hearth.skewer

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.hearth.skewer.firelight.FireFontScale
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.FireSplashFrame
import app.hearth.skewer.firelight.FireSplashSpec
import app.hearth.skewer.firelight.LocalFireSerif
import dev.peanuts.PeanutsPrefs
import dev.peanuts.app.R

/** Fraunces, bundled (OFL), for the titles. */
val SkewerFraunces = FontFamily(
    Font(R.font.skewer_fraunces_medium, FontWeight.Medium),
    Font(R.font.skewer_fraunces_semibold, FontWeight.SemiBold),
)

/**
 * Skewer's splash over Home: the full one (5.2 s, two turns) each time the setup is finished, a short one (1.5 s, one turn) each time the
 * app is opened from its icon. Any tap or button skips it; with Android's animations off it is not shown. Peanuts' screens are
 * Java views in a plain Activity, so the splash is a view of its own on top and goes away completely.
 */
object SkewerSplash {
    private const val SHORT_MS = 1500
    private const val FULL_SEEN = "splash_full_seen"

    private var opened = false
    private var current: View? by androidx.compose.runtime.mutableStateOf(null)
    /** Whether the splash is on the screen: the tour waits for its end. */
    val shows: Boolean get() = current != null
    private var pressed = 0
    private val waiting = ArrayDeque<Runnable>()

    /** MainActivity.onCreate, made anew: the first time in this process, and only from the app's icon (not back from a game or from a frontend). */
    @JvmStatic
    fun onOpen(a: Activity) {
        if (opened) return
        opened = true
        val i = a.intent ?: return
        if (i.action != Intent.ACTION_MAIN || i.categories?.contains(Intent.CATEGORY_LAUNCHER) != true) return
        // an app that was set up before it had this splash shows the full one once
        play(a, full = PeanutsPrefs.setupDone(a) && !seen(a))
    }

    /** SetupPage.finish: the setup was finished, the first time or again from Settings. One that is left early does not come here. */
    @JvmStatic
    fun afterSetup(a: Activity) {
        play(a, full = true)
    }

    /** MainActivity.dispatchKeyEvent: while the splash shows, a button only skips it. True when the event is used up. */
    @JvmStatic
    fun key(e: KeyEvent): Boolean {
        val v = current ?: return false
        when (e.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE -> return false
        }
        // on the release, so Home gets neither half of the press; a button still held from the launcher does not count
        if (e.action == KeyEvent.ACTION_DOWN) pressed = e.keyCode else if (e.keyCode == pressed) end(v)
        return true
    }

    /** What Peanuts would open over Home by itself (a question, the update page): it waits until the splash is gone. False when none shows. */
    @JvmStatic
    fun later(what: Runnable): Boolean {
        if (current == null) return false
        waiting.add(what)
        return true
    }

    private fun gone(v: View) {
        if (current !== v) return
        current = null
        while (waiting.isNotEmpty()) v.post(waiting.removeFirst())
    }

    private fun prefs(c: Context) = c.getSharedPreferences("skewer", Context.MODE_PRIVATE)
    private fun seen(c: Context) = prefs(c).getBoolean(FULL_SEEN, false)

    private fun play(a: Activity, full: Boolean) {
        if (current != null || !SkewerLook.animations(a)) return
        val content = a.findViewById<FrameLayout>(android.R.id.content) ?: return
        val owner = SplashOwner()
        val view = ComposeView(a)
        view.setViewTreeLifecycleOwner(owner)
        view.setViewTreeSavedStateRegistryOwner(owner)
        view.elevation = 64f * a.resources.displayMetrics.density   // over every card of Home
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                gone(v)
                owner.end()
            }
        })
        view.setContent { Splash(if (full) FireSplashSpec.TOTAL_MS else SHORT_MS, if (full) 2 else 1, { if (current === view) SkewerSounds.play(full) }) { end(view) } }
        current = view
        pressed = 0
        content.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (full) prefs(a).edit().putBoolean(FULL_SEEN, true).apply()
    }

    private fun end(v: View) {
        if (current !== v) return
        gone(v)
        SkewerSounds.stop()
        v.animate().alpha(0f).setDuration(120).withEndAction { (v.parent as? ViewGroup)?.removeView(v) }.start()
    }
}

@Composable
private fun Splash(totalMs: Int, turns: Int, onStart: () -> Unit, onEnd: () -> Unit) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val pal = remember { SkewerLook.palOf(c) }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameMillis { it }
        // the library underneath is found and drawn first, so nothing else is being built while the splash moves; never longer than two seconds
        val from = last
        var calm = 0
        while (last - from < 2000 && calm < 4) withFrameMillis { now -> calm = if (!app.hearth.skewer.ui.Model.ready || now - last > 34) 0 else calm + 1; last = now }
        onStart()
        while (t < 100f) withFrameMillis { now ->
            // Home is being built underneath: a long frame holds the picture instead of skipping a part of it
            t = (t + minOf(now - last, 48L) * 100f / totalMs).coerceAtMost(100f)
            last = now
        }
        onEnd()
    }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onEnd() } }) { SkewerSplashPicture(pal, t, turns) }
}

/** The splash at time [t], 0 to 100 (SkewerShotsTest draws it too). */
@Composable
internal fun SkewerSplashPicture(pal: FirePal, t: Float, turns: Int) {
    CompositionLocalProvider(LocalFireSerif provides SkewerFraunces) {
        FireFontScale { FireSplashFrame("Skewer", pal, t) { Canvas(Modifier.fillMaxSize()) { skewerLogo(pal, t, turns) } } }
    }
}

/** What Compose needs from its surroundings and a plain Activity does not have. */
internal class SplashOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)

    init {
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    fun end() { registry.currentState = Lifecycle.State.DESTROYED }
}
