package app.hearth.skewer.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.Base64
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.hearth.skewer.SplashOwner
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.firelight.FireStill
import app.hearth.skewer.firelight.FireTestStill
import app.hearth.skewer.firelight.fireAccent
import app.hearth.skewer.firelight.firePal
import java.io.ByteArrayOutputStream
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.launch
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

/** The colours the app has on its own, without Hearth: its first accent. */
internal var shotAccent = Color(0xFFFFB454)
internal fun amber(mode: FireMode) = firePal(mode, fireAccent(mode, shotAccent))

/** The same time in every picture of a real screen. */
internal fun setStill() { stillClock = Clock("16:48", 82) }

/** Draws Skewer's screens with the app's own code and sample games, into the log (SHOT lines). Every test class is a group of its own and runs beside the others. */
abstract class Shots {
    @get:org.junit.Rule(order = -1) val quick = QuickClock()
    /** An open menu is solid in every picture; only [glass] gives it a still of the page behind. */
    @org.junit.Before fun solid() { FireStill.test = FireTestStill(null) }
    private var screen: org.robolectric.android.controller.ActivityController<Activity>? = null
    /** The screen a test opened is closed again: what it still runs makes the next test slower. */
    @org.junit.After fun shut() { FireStill.test = null; app.hearth.skewer.firelight.FireAboutFit.cut = null; screen?.let { c -> runCatching { c.pause().stop().destroy() } }; screen = null }
    internal val activity: Activity by lazy { Robolectric.buildActivity(Activity::class.java).setup().also { screen = it }.get().also { android.provider.Settings.System.putString(it.contentResolver, android.provider.Settings.System.TIME_12_24, "24") } }

    protected fun print(name: String, v: View, w: Int, h: Int) {
        v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
        v.layout(0, 0, w, h)
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(b))
        val o = ByteArrayOutputStream()
        b.compress(Bitmap.CompressFormat.JPEG, 80, o)
        synchronized(System.out) { Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP).chunked(3000).forEachIndexed { i, s -> println("SHOT $name $i $s") } }
    }

    /** As after a press on the controller: the focus shows */
    internal fun keysOnly() { Class.forName("org.robolectric.shadows.ShadowWindowManagerGlobal").getDeclaredMethod("setInTouchMode", Boolean::class.javaPrimitiveType).apply { isAccessible = true }.invoke(null, false) }

    /** The page as it stands now is what a menu that opens next has behind its glass. */
    protected fun glass() { val v = activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0); val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); repeat(2) { v.draw(Canvas(b)); settle(16) }; FireStill.test = FireTestStill(b) }

    protected fun settle(ms: Long = 400) { repeat(8) { androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications(); shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(ms / 8)) } }

    protected fun shot(name: String, mode: FireMode = FireMode.Dark, w: Int = 1245, h: Int = 700, before: () -> Unit = {}, keep: Boolean = true, /** Everything moves, as in the app; the picture is taken at its end. */ moves: Boolean = false, look: (View) -> Unit = {}, content: @Composable () -> Unit) {
        keysOnly()
        val o = SplashOwner()
        val v = ComposeView(activity)
        v.setViewTreeLifecycleOwner(o)
        v.setViewTreeSavedStateRegistryOwner(o)
        // Compose's own dispatcher stays with the first test's main thread, so each picture brings its own
        val on = android.os.Handler(android.os.Looper.getMainLooper()).asCoroutineDispatcher() + androidx.compose.ui.platform.AndroidUiFrameClock(android.view.Choreographer.getInstance())
        val recomposer = androidx.compose.runtime.Recomposer(on)
        val running = CoroutineScope(on).launch(start = CoroutineStart.UNDISPATCHED) { recomposer.runRecomposeAndApplyChanges() }
        v.setParentCompositionContext(recomposer)
        v.setContent { CompositionLocalProvider(LocalClock provides Clock("16:48", 82)) { SkewerTheme(amber(mode), animate = moves, content = content) } }
        // what moves asks for a new frame all the time: only the test's own pictures are drawn then, or a minute of it takes ten
        if (moves) activity.setContentView(object : FrameLayout(activity) { override fun dispatchDraw(c: Canvas) {} }.apply { addView(v, FrameLayout.LayoutParams(w, h)) }) else activity.setContentView(v, FrameLayout.LayoutParams(w, h))
        v.isFocusableInTouchMode = true
        settle(); before(); settle(16)
        repeat(3) { v.draw(Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))); settle(16) }   // Compose lays out as it draws: a menu exists only after a frame
        settle(if (moves) 200 else 700)
        println("STATE $name touch=${v.isInTouchMode} focus=${v.hasFocus()} window=${v.hasWindowFocus()} got=${Focused.who === Focused.wanted}")
        if (keep) print(name, v, w, h)
        org.junit.Assert.assertNull("$name: beside the rows", Room.about(v))
        look(v)   // [keep]: false where a test only looks at what was drawn
        org.junit.Assert.assertEquals("every hint takes a finger", emptySet<String>(), mute.toSet().also { mute.clear() })
        running.cancel(); recomposer.cancel()
        activity.setContentView(View(activity))
        o.end()
    }

    companion object {
        /** A picture of one moment, for the eye: it isn't compared (dev-). */
        fun bitmap(name: String, b: Bitmap) { val o = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 80, o); synchronized(System.out) { Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP).chunked(3000).forEachIndexed { i, s -> println("SHOT dev-$name $i $s") } } }
        fun put(name: String, v: View) {
            if (v.width <= 0 || v.height <= 0) { println("STATE NOPIC $name"); return }
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            val o = ByteArrayOutputStream()
            b.compress(Bitmap.CompressFormat.JPEG, 72, o)
            synchronized(System.out) { Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP).chunked(3000).forEachIndexed { i, s -> println("SHOT $name $i $s") } }
        }
        private val none = object : GameActions { override fun page(area: String?) {}; override fun start() {}; override fun builds() {}; override fun focused() {} }
        private class G(val name: String, val a: Int, val b: Int, val c: Int, val x: Float, val y: Float, val kind: Int = 0, val used: Long = 0, val found: String? = null)
        private val now get() = System.currentTimeMillis()
        private val list get() = listOf(
            G("Saltmarsh", 0xFF3C5A5E.toInt(), 0xFFF1C9A5.toInt(), 0xFF203639.toInt(), 38f, 46f, 2), G("Lanternfall", 0xFF24485A.toInt(), 0xFFF0B36A.toInt(), 0xFF17323F.toInt(), 104f, 48f, 0, now - 7_200_000),
            G("Ashen Crown", 0xFF5E2A3C.toInt(), 0xFFD98A6A.toInt(), 0xFF3A1724.toInt(), 75f, 40f, 0, now - 86_400_000L * 2), G("Bramble & Bone", 0xFF2E4A3A.toInt(), 0xFFB8C48A.toInt(), 0xFF1B2E23.toInt(), 40f, 48f),
            G("Copper Tides", 0xFF6A3A26.toInt(), 0xFFF0C08A.toInt(), 0xFF42200F.toInt(), 108f, 46f, 0, now - 86_400_000L * 5, "Update 1.3.0 found"), G("Dustline Rally: Championship Edition", 0xFF7A5A2A.toInt(), 0xFFF2D59A.toInt(), 0xFF4A3413.toInt(), 42f, 44f),
            G("Glasswing", 0xFF2A5056.toInt(), 0xFFBFE0D6.toInt(), 0xFF153036.toInt(), 112f, 38f), G("Night Ferry", 0xFF1F3350.toInt(), 0xFFE9E2C8.toInt(), 0xFF101D30.toInt(), 110f, 42f),
            G("Echo Harbor", 0xFF2C3E5E.toInt(), 0xFFA9C1E0.toInt(), 0xFF18253C.toInt(), 34f, 40f, 1), G("Moth Parade", 0xFF5A3A6A.toInt(), 0xFFEBC7A0.toInt(), 0xFF331E40.toInt(), 46f, 46f, 1),
            G("Tin Pilgrims", 0xFF6A3040.toInt(), 0xFFEFB58E.toInt(), 0xFF3E1722.toInt(), 104f, 38f, 1), G("Wren’s Hollow", 0xFF35523A.toInt(), 0xFFDCE3A6.toInt(), 0xFF1C2F20.toInt(), 36f, 44f, 3),
        )

        fun picture(name: String, w: Int = 300, h: Int = 300): Bitmap {
            val g = list.first { it.name == name }
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            c.drawColor(g.a)
            p.color = g.b; c.drawCircle(g.x / 150f * w, g.y / 150f * h, h * 0.14f, p)
            p.color = g.c
            c.drawPath(Path().apply { moveTo(0f, h * .66f); lineTo(w * .27f, h * .45f); lineTo(w * .48f, h * .62f); lineTo(w * .7f, h * .48f); lineTo(w.toFloat(), h * .72f); lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close() }, p)
            return b
        }

        fun games(): List<HomeGame> = list.map { g ->
            HomeGame(g.name, g.name, if (g.kind == 2) "Building" else if (g.kind == 1) "Build needed" else if (g.kind == 3) "Not supported yet" else "Ready", g.kind, if (g.kind == 2) 62 else -1, false, g.used, if (g.name == "Lanternfall") 31L * 3_600_000 else 0, g.found, g.kind == 0, none, 0, if (g.kind == 1) 18 else 0)
        }

        /** The controller's mode first: a window made before that stays in touch mode. */
        fun Shots.view(v: Int) { keysOnly(); app.hearth.skewer.SkewerLook.view(activity, v) }

        fun fill() {
            Model.details.clear(); for (g in list) Model.details[g.name] = GameDetails(if (g.name == "Lanternfall") "1.2.1" else "2.0", "Cinder Lane", "9.4 GB", if (g.name == "Lanternfall") 2 else 0, if (g.name == "Lanternfall") 10 else 6)
            Model.home(games(), false, true, listOf("/storage/games"), false, HomeQueue(3, 55) {})
            for (g in list) if (g.name != "Tin Pilgrims") Model.icons[g.name] = picture(g.name)
            Model.favorites.clear(); Model.favorites.addAll(listOf("Ashen Crown", "Night Ferry", "Lanternfall"))
            HomeState.tab = "all"; HomeState.at = null; HomeState.options = null; HomeState.start = false; HomeState.search = false; HomeState.words = ""
        }

        /** The same game under another name. */
        fun named(g: HomeGame, name: String): HomeGame = HomeGame(g.id, name, g.state, g.kind, g.percent, g.failed, g.used, g.playedMs, g.found, g.listed, g.actions, g.added, g.minutes)

        val home = object : HomeActions { override fun settings() {}; override fun builds() {}; override fun buildAll() {}; override fun addGames() {}; override fun access() {}; override fun rescan() {} }
    }
}
