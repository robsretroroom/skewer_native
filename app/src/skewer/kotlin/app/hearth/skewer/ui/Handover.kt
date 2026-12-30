package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireGameCardSpec
import android.app.Activity
import android.app.ActivityOptions
import android.app.Application
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import app.hearth.skewer.SkewerAnswer
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireEmber
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.firePal

/** What Hearth sent along with a start: the game's name as it shows it, and its look. The whole start screen is drawn with these. */
class FromHearth(val title: String, mode: String, accent: String?) {
    val pal: FirePal = firePal(
        when (mode) { "light" -> FireMode.Light; "amoled" -> FireMode.Amoled; else -> FireMode.Dark },
        accent?.let { runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: FireEmber,
    )
}

/**
 * The handover from Hearth (docs/FIRELIGHT.md, "Handover to Skewer"). Peanuts' FrontendLaunch is see-through, so Hearth's Starting screen stays in sight while
 * the game is looked up. Once it can start, that screen shows Hearth's very picture and the game is started behind it; the game's own start screen goes on with
 * the same picture on the same clock. "hearthMode" says that a start comes from Hearth; without it everything is as in Peanuts.
 */
object Handover {
    private const val TITLE = "title"
    private const val MODE = "hearthMode"
    private const val ACCENT = "hearthAccentBase"
    private const val VOLUME = "hearthVolume"
    private const val START = "hearthStart"
    private const val COVER = "hearthCover"
    private const val ART = "hearthArt"
    private const val AT = "skewer_handover_at"
    private const val BACK = "skewer_handover_back"
    private const val SAID = "skewer_roost_said"

    /** When the skewer lands, and when the movement has ended (ms). */
    internal const val LANDS = 1450L
    internal const val ENDS = 1900L
    /** Nothing opened after this long: the see-through screen goes, and Hearth is there again. */
    private const val LOST = 15_000L
    private const val SHOWN = 1
    private const val OVER = 2

    private fun text(i: Intent?, key: String): String? = runCatching { i?.extras?.let { @Suppress("DEPRECATION") it.get(key) }?.toString() }.getOrNull()

    /** Hearth's look in a start, null when the start is not Hearth's. */
    @JvmStatic fun look(i: Intent?): FromHearth? {
        val mode = text(i, MODE)?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return FromHearth(text(i, TITLE).orEmpty(), mode, text(i, ACCENT))
    }
    /** Whether Hearth started the game for Roost, its lockscreen: then Roost's card stands on the screen, and Skewer goes on with it. */
    internal fun roost(i: Intent?) = look(i) != null && text(i, START)?.trim().equals("roost", true)
    /** The addresses Hearth sent: only those of a provider (content) are read, never a file's or the network's. */
    internal fun address(i: Intent?, cover: Boolean): android.net.Uri? = text(i, if (cover) COVER else ART)?.let { runCatching { android.net.Uri.parse(it.trim()) }.getOrNull() }?.takeIf { "content".equals(it.scheme, true) && !it.authority.isNullOrEmpty() }
    /**
     * Roost keeps its card over everything until it hears this: the card stands on the game's own screen, or something of Skewer's has to be seen instead (a start
     * that failed, a question, the library, the game that runs already). Once for each start, whichever process says it; nothing for a start that is not Roost's.
     */
    @JvmStatic fun shows(c: android.content.Context, start: Intent?) {
        if (start == null || !roost(start) || start.getBooleanExtra(SAID, false)) return
        start.putExtra(SAID, true)
        runCatching { c.sendBroadcast(Intent(FireGameCardSpec.SHOWS).setPackage(FireGameCardSpec.ROOST).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)) }.onFailure { android.util.Log.w("skewer", "Roost was not told", it) }
    }
    /** So long after the card is there Roost hears it at the latest, also when Android never says that its own change of the windows is over (ms). */
    internal const val SETTLED = 600L
    private val entered = java.util.Collections.newSetFromMap(java.util.WeakHashMap<Activity, Boolean>())
    private val stand = java.util.WeakHashMap<Activity, Runnable>()
    /** GameActivity.onEnterAnimationComplete: Android's change from the window before to this one is over. */
    @JvmStatic fun entered(a: Activity) { entered += a; stand.remove(a)?.run() }
    /** Roost's card is drawn on the game's own screen: Roost hears it once Android's change is over, for until then the picture could go dark for a moment. */
    internal fun stands(a: Activity) {
        if (a in entered) { shows(a, a.intent); return }
        val go = Runnable { stand.remove(a); shows(a, a.intent) }
        stand[a] = go
        Handler(Looper.getMainLooper()).postDelayed(go, SETTLED)
    }
    private var started: Boolean? = null
    /** Where "Back to Hearth" leads, in the game's own process: Hearth, when the game was started from there and Hearth is still installed. The first start of a run counts. */
    @JvmStatic fun home(game: Activity): Intent? {
        val hearths = started ?: (look(game.intent) != null).also { started = it }
        return if (hearths) game.packageManager.getLaunchIntentForPackage("app.hearth.home") else null
    }
    internal fun forget() { started = null }

    internal fun at(i: Intent?): Long = i?.getLongExtra(AT, 0L) ?: 0L

    /** FrontendLaunch.play: the game's start takes Hearth's name and look with it, whichever way it goes. */
    @JvmStatic fun sent(from: Activity, play: Intent): Intent {
        if (look(from.intent) != null) for (k in arrayOf(TITLE, MODE, ACCENT, START)) text(from.intent, k)?.let { play.putExtra(k, it) }
        if (roost(from.intent) && from.intent.getBooleanExtra(SAID, false)) play.putExtra(SAID, true)
        return play
    }

    /** From FrontendLaunch's first moment: no bars of Android's over Hearth's picture. */
    internal fun dress(a: Activity) {
        if (a.javaClass.simpleName != "FrontendLaunch" || look(a.intent) == null) return
        val w = a.window ?: return
        w.setDecorFitsSystemWindows(false)
        w.attributes = w.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        if (roost(a.intent)) FromRoost.read(a)   // while the game is looked up
        w.decorView; w.insetsController?.run { systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; hide(WindowInsets.Type.systemBars()) }
    }

    private var now: Session? = null
    /** Whether the handover holds this screen: it then goes by itself, once the game covers it. */
    @JvmStatic fun on(a: Activity): Boolean = now?.a === a

    /**
     * Screens.startGame, right before the game's screen starts on this display with nothing left to ask. True: the handover starts it. False: the start goes
     * Peanuts' own way (not from Hearth, the game runs already, or its start screen is turned off).
     */
    @JvmStatic fun open(a: Activity, play: Intent): Boolean {
        if (a.javaClass.simpleName != "FrontendLaunch") return false
        val look = look(a.intent) ?: return false
        if (!dev.peanuts.smooth.Smooth.hides(a, dev.peanuts.smooth.SmoothItems.START_LOG)) return false
        if (dev.peanuts.GameReturn.processAlive(a, ":game", -1)) return false
        now = Session(a, play, look).also { it.begin() }
        return true
    }

    /** One start by Hearth, in the launcher's process. The knock is played only here, so it can never be heard twice. */
    private class Session(val a: Activity, val play: Intent, val look: FromHearth) {
        private val main = Handler(Looper.getMainLooper())
        private val anim = SkewerLook.animations(a)
        /** The game's screen is always sideways, so a screen held upright only fades over. */
        private val upright = a.resources.configuration.run { screenHeightDp > screenWidthDp }
        private var left = false
        /** The game's window covers this one. */
        private var covered = false
        /** The game's own start screen shows; the start ended or the game itself came in. */
        private var shown = false
        private var over = false
        private val volume = (text(a.intent, VOLUME)?.toIntOrNull() ?: (FireSounds.DEFAULT_VOLUME * 100).toInt()).coerceIn(0, 100)
        private val roost = roost(a.intent)
        private val knocks = !roost && anim && !upright && volume > 0 && SkewerLook.sounds(a)
        @Volatile private var knock: AudioTrack? = null

        fun begin() {
            guard()
            if (roost) { FromRoost.read(a) { c -> card(c) }; return }
            if (upright) { start(SystemClock.uptimeMillis() - ENDS); return }
            val s = Starting(play.getStringExtra("name").orEmpty()).apply { from(a, picture(), 0, null, false); waits { start(SystemClock.uptimeMillis().also { t -> began(t) }) } }
            if (knocks) Thread({ knock = runCatching { track() }.getOrNull() }, "skewer-answer").start()
            a.setContentView(s.view(a))
            dress(a)
        }

        /** Roost's card, from the first picture on; until then Roost's own is still in sight through this screen. No sound: Roost has played it. */
        private fun card(c: FromRoost) {
            if (over || a.isFinishing) return
            c.put(play)
            val s = Starting(play.getStringExtra("name").orEmpty()).apply { from(a, null, 0, null, false); roost = c; waits { start(SystemClock.uptimeMillis().also { t -> began(t) }) } }
            a.setContentView(s.view(a))
            dress(a)
        }

        /** Its first picture is on the screen (or it needs none): the game starts, and the clock with it. */
        private fun start(at: Long) {
            if (over || a.isFinishing) return
            play.putExtra(AT, at).putExtra(BACK, Messenger(object : Handler(Looper.getMainLooper()) {
                override fun handleMessage(m: Message) { if (m.what == SHOWN) shown = true else if (m.what == OVER) over = true }
            }))
            val v = a.window.decorView
            // as Hearth opens Skewer: at full size at once. The game's screen lives in a task of its own, and between two tasks Android plays none of an app's own animations
            // (DefaultTransitionHandler.loadAnimation, Android 14 and 15): makeCustomAnimation, a "hold" too, would bring Android's slide in place of this one
            val o = if (upright) ActivityOptions.makeCustomAnimation(a, android.R.anim.fade_in, android.R.anim.fade_out) else ActivityOptions.makeScaleUpAnimation(v, 0, 0, v.width, v.height)
            try { a.startActivity(play, o.toBundle()) } catch (e: RuntimeException) { android.util.Log.w("skewer", "the game's screen did not open", e); failed(); return }
            if (knocks) main.postAtTime({ land() }, at + LANDS)
            main.postDelayed({ if (!covered) gone() }, LOST)
        }

        /** The skewer lands: heard only while the landing is seen, here or on the game's own start screen. */
        private fun land() {
            val t = knock; knock = null
            if (t == null) return
            if (over || covered && !shown) { t.release(); return }
            t.runCatching { play() }
            main.postDelayed({ t.runCatching { release() } }, 1600)
        }

        private fun track(): AudioTrack {
            val pcm = SkewerAnswer.make().let { f -> ShortArray(f.size) { (f[it] * 32767).toInt().toShort() } }
            return AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(44100).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build().apply { write(pcm, 0, pcm.size); setVolume(volume / 100f) }
        }

        /** The game's cover, as Peanuts' start screen takes it. */
        private fun picture() = play.getStringExtra("title_id")?.takeIf { it.isNotEmpty() }?.let { id -> java.io.File(a.filesDir, "icons/$id.png").takeIf { it.isFile } }?.let { f ->
            val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, b)
            val want = 352 * a.resources.displayMetrics.density
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 1; while (inSampleSize < 16 && b.outWidth / (inSampleSize * 2) >= want && b.outHeight / (inSampleSize * 2) >= want) inSampleSize *= 2 })
        }

        /** This screen goes as soon as the game covers it, and also when the game went away before it ever did: Hearth never finds a Starting screen again. */
        private fun guard() {
            a.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(x: Activity, s: Bundle?) {}
                override fun onActivityStarted(x: Activity) {}
                override fun onActivityResumed(x: Activity) { if (left) gone() }
                override fun onActivityPaused(x: Activity) { left = true }
                override fun onActivityStopped(x: Activity) { covered = true; end() }
                override fun onActivitySaveInstanceState(x: Activity, s: Bundle) {}
                override fun onActivityDestroyed(x: Activity) { if (!covered) over = true; if (now === this@Session) now = null }
            })
            val was = a.window.callback
            // a press here belongs to no screen yet: the game's own start screen, a moment later, takes B
            a.window.callback = object : Window.Callback by was {
                override fun dispatchKeyEvent(e: KeyEvent): Boolean = if (over || e.keyCode in KeyEvent.KEYCODE_VOLUME_UP..KeyEvent.KEYCODE_VOLUME_DOWN || e.keyCode == KeyEvent.KEYCODE_VOLUME_MUTE) was.dispatchKeyEvent(e) else true
                override fun dispatchTouchEvent(e: MotionEvent): Boolean = if (over) was.dispatchTouchEvent(e) else true
                override fun onPointerCaptureChanged(has: Boolean) = was.onPointerCaptureChanged(has)
                override fun onProvideKeyboardShortcuts(l: MutableList<android.view.KeyboardShortcutGroup>?, m: android.view.Menu?, id: Int) = was.onProvideKeyboardShortcuts(l, m, id)
            }
        }
        private fun gone() { over = true; end() }
        private fun end() { if (!a.isFinishing) { a.finish(); @Suppress("DEPRECATION") a.overridePendingTransition(0, 0) } }

        /** Android refused the game's screen: the picture goes, the message stays until it is read, then this screen goes too. */
        private fun failed() {
            over = true
            a.setContentView(View(a))
            shows(a, a.intent)
            dev.peanuts.ui.Sheet(a, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Cannot start the game").setMessage("Android did not open the game's screen. Start it again.")
                .setPositiveButton("OK", null).setOnDismissListener { end() }.show()
        }
    }

    // ---- The game's own start screen, in the game's process ----

    /** Tells the launcher's process what the game's start screen does. */
    internal class Line(i: Intent?) {
        @Suppress("DEPRECATION") private val to: Messenger? = runCatching { i?.getParcelableExtra<Messenger>(BACK) }.getOrNull()
        private var said = 0
        private fun say(what: Int) { if (said < what) { said = what; to?.runCatching { send(Message.obtain(null, what)) } } }
        fun shown() = say(SHOWN)
        fun over() = say(OVER)
    }
}
