package dev.peanuts.app

import android.media.SoundPool
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import app.hearth.skewer.MenuSounds
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.ui.Shots
import app.hearth.skewer.ui.SkewerPaused
import dev.peanuts.ingame.Pop
import dev.peanuts.ui.MenuFeel
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowApplication
import org.robolectric.shadows.ShadowDialog

/** The sounds over a game: loaded in the game's own process, and each press of the quick menu and of a small window makes one. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi", shadows = [NoHost::class])
class MenuSoundsTest : Shots() {
    @Suppress("UNCHECKED_CAST") private fun kept(name: String) = FireSounds::class.java.getDeclaredField(name).apply { isAccessible = true }.get(FireSounds) as ConcurrentHashMap<FireSound, Any>
    private val none = emptySet<FireSound>()
    /** What is heard of [run] and of all that comes of it, a good while after the press before. */
    private fun heard(run: () -> Unit): Set<FireSound> { settle(1600); Thread.sleep(75); kept("last").clear(); run(); settle(1200); return kept("last").keys.toSet() }
    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())

    @Before fun game() { ShadowApplication.setProcessName("app.hearth.skewer:game") }
    @After fun app() { ShadowApplication.setProcessName("app.hearth.skewer"); SkewerLook.prefs(activity).edit().clear().commit(); SkewerLook.changed(activity) }

    @Test fun loaded() {
        assertTrue("the game's screen asks for them", "MenuSounds.load(this)" in File("src/main/java/dev/peanuts/app/GameActivity.java").readText().substringAfter("void onCreate(Bundle").substringBefore("setContentView"))
        assertTrue("and runs in a process of its own", Regex("android:name=\"\\.GameActivity\"[^>]*android:process=\":game\"").containsMatchIn(File("src/main/AndroidManifest.xml").readText()))
        fun pool() = FireSounds::class.java.getDeclaredField("pool").apply { isAccessible = true }.get(FireSounds) as SoundPool?
        ShadowApplication.setProcessName("app.hearth.skewer"); MenuSounds.load(activity); Thread.sleep(200); assertEquals("only there", null, pool()); ShadowApplication.setProcessName("app.hearth.skewer:game")
        MenuSounds.load(activity)
        var n = 0; while (kept("ids").size < FireSound.entries.size && n++ < 400) Thread.sleep(50)
        assertNotNull(pool()); assertEquals("every sound", FireSound.entries.toSet(), kept("ids").keys.toSet())
        assertTrue("one can play", org.robolectric.Shadows.shadowOf(pool()!!).let { s -> kept("last").clear(); FireSounds.play(FireSound.Select); s.wasPathPlayed(File(activity.cacheDir, "firelight-sounds-${FireSounds.VERSION}/select.wav").path) })
    }

    private fun open(): Pair<FrameLayout, SidePanel> {
        val a = activity; keysOnly(); a.intent.putExtra("title_id", "0100000000010000").putExtra("name", "Lanternfall")
        dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        val root = FrameLayout(a); a.setContentView(root, FrameLayout.LayoutParams(1245, 700)); root.isFocusableInTouchMode = true
        val touch = TouchControls.withoutHost(a); val p = SidePanel(a) { touch }
        root.addView(p, FrameLayout.LayoutParams(-1, -1)); InGamePanel.attach(a, root, p)
        return root to p
    }
    private fun panel(root: FrameLayout) = (0 until root.childCount).map { root.getChildAt(it) }.filterIsInstance<SidePanel>().last()
    private fun key(k: Int) { for (act in 0..1) InGamePanel.menuKey(activity, KeyEvent(act, k), true) }

    @Test fun menu() {
        val a = activity; val (root, _) = open()
        assertEquals("it opens", setOf(FireSound.Select), heard { InGamePanel.openRight(a, true, true) })
        val p = panel(root); assertTrue(p.isOpen); keysOnly()
        println("STATE sounds focus ${p.findFocus()} touch ${p.isInTouchMode}")
        assertEquals("down", setOf(FireSound.Move), heard { key(KeyEvent.KEYCODE_DPAD_DOWN) })
        assertEquals("another tab", setOf(FireSound.Tab), heard { key(KeyEvent.KEYCODE_BUTTON_R1) })
        assertEquals("and the next", setOf(FireSound.Tab), heard { key(KeyEvent.KEYCODE_BUTTON_R1) })
        // every row of every tab that only switches or chooses
        var pressed = 0
        for (t in 0..4) {
            val rows = all(p).filterIsInstance<dev.peanuts.ingame.Row>().filter { it.isShown && it.isFocusable }
            for (r in rows.take(6)) { val name = all(r).filterIsInstance<android.widget.TextView>().firstOrNull()?.text; if (!FireSounds.enabled) app.hearth.skewer.SkewerFeel.set(a, "sounds", true); r.requestFocus(); settle(100); if (!r.isFocused || name == "Connected controllers") continue; assertTrue("the menu is open before $name", p.isOpen); val h = heard { key(KeyEvent.KEYCODE_BUTTON_A) }; val d = ShadowDialog.getLatestDialog(); println("STATE sounds row $name: $h window=${d?.isShowing}"); assertEquals("A on $name", setOf(FireSound.Select), h); pressed++
                if (d != null && d.isShowing) { d.dismiss(); settle(200) } else if (r.free()) assertEquals("B locks it again", setOf(FireSound.Back), heard { key(KeyEvent.KEYCODE_BUTTON_B) }) }
            heard { key(KeyEvent.KEYCODE_BUTTON_R1) }
        }
        assertTrue("rows were pressed: $pressed", pressed > 5)
        var n = 0; var h = none; while (h != setOf(FireSound.Edge) && n++ < 30) { h = heard { key(KeyEvent.KEYCODE_DPAD_UP) }; assertTrue("up: $h", h == setOf(FireSound.Move) || h == setOf(FireSound.Edge) || h == setOf(FireSound.Tab)) }
        assertEquals("at the end", setOf(FireSound.Edge), h)
        n = 0; while (p.isOpen && n++ < 4) assertEquals("B leads back, and out", setOf(FireSound.Back), heard { key(KeyEvent.KEYCODE_BUTTON_B) })
        assertFalse("closed", p.isOpen)
        // closed: nothing
        assertEquals("a step beside the menu", none, heard { val m = Class.forName("dev.peanuts.ui.Haptics").declaredMethods.first { it.name == "play" && it.parameterCount == 2 }.apply { isAccessible = true }; m.invoke(null, root, m.parameterTypes[1].enumConstants[0]) })
        assertEquals("a message of Peanuts'", none, heard { Class.forName("dev.peanuts.ui.Popups").getDeclaredMethod("sound", android.app.Activity::class.java).apply { isAccessible = true }.invoke(null, a) })
        assertEquals("the chime", none, heard { SkewerLook.word("DONE"); SkewerLook.word("REJECT"); SkewerLook.chime() })
        assertEquals("the game's own buttons", none, heard { for (k in listOf(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_DOWN)) key(k) })
    }

    @Test fun settings() {
        val a = activity; val (root, _) = open(); val file = SkewerLook.prefs(a)
        fun opened(): Set<FireSound> { val h = heard { InGamePanel.openRight(a, true, true) }; panel(root).close(); settle(1200); return h }
        file.edit().putInt("sound_volume", 20).commit(); opened(); assertEquals("as the app has it now", 0.2f, FireSounds.volume, 0.001f)
        file.edit().putBoolean("follow_hearth", true).putString("hearth_mode", "dark").putInt("hearth_volume", 80).commit(); val match = SkewerLook.volume(a); opened(); assertEquals("with Match Hearth", match / 100f, FireSounds.volume, 0.001f); assertEquals("Hearth's", 80, match)
        file.edit().putBoolean("sounds", false).putLong("sounds_at", System.currentTimeMillis() + 5000).commit(); assertEquals("off in the app", none, opened()); assertFalse(FireSounds.enabled)
        file.edit().putLong("sounds_at", 1).commit(); app.hearth.skewer.SkewerFeel.set(a, "sounds", true); assertEquals("on again in the menu", setOf(FireSound.Select), opened())
    }

    @Test fun windows() {
        val a = activity; keysOnly(); a.setTheme(R.style.Theme_Skewer_Game); dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a); SkewerLook.changed(a)
        var got = -1
        fun show() = Pop.choose(a, "window", "Resolution", arrayOf("Handheld", "Docked", "Half"), null, 0) { got = it }
        assertEquals("it comes by itself", setOf(FireSound.Select), heard { show() })
        val d = ShadowDialog.getLatestDialog(); val w = d.window!!; fun send(act: Int, k: Int) = w.callback.dispatchKeyEvent(KeyEvent(act, k))
        println("STATE sounds window focus ${d.currentFocus}"); if (d.currentFocus == null) all(w.decorView).first { it.hasOnClickListeners() && it.isSelected }.requestFocusFromTouch()
        // as Android moves it, after the window had the key
        assertEquals("a step", setOf(FireSound.Move), heard { if (!send(0, KeyEvent.KEYCODE_DPAD_DOWN)) d.currentFocus!!.focusSearch(View.FOCUS_DOWN)!!.requestFocus() })
        assertEquals("no further", setOf(FireSound.Edge), heard { send(0, KeyEvent.KEYCODE_DPAD_LEFT) })
        assertEquals("B", setOf(FireSound.Back), heard { send(0, KeyEvent.KEYCODE_BUTTON_B); send(1, KeyEvent.KEYCODE_BUTTON_B) }); assertFalse(d.isShowing)
        show(); settle(300); val e = ShadowDialog.getLatestDialog(); val c = e.window!!.callback
        if (e.currentFocus == null) all(e.window!!.decorView).first { it.hasOnClickListeners() && it.isSelected }.requestFocusFromTouch()
        assertEquals("A", setOf(FireSound.Select), heard { c.dispatchKeyEvent(KeyEvent(0, KeyEvent.KEYCODE_BUTTON_A)); c.dispatchKeyEvent(KeyEvent(1, KeyEvent.KEYCODE_BUTTON_A)) }); assertEquals(0, got); assertFalse(e.isShowing)
    }

    @Test fun paused() {
        SkewerPaused.make(activity, "Lanternfall", {}, { MenuFeel.open(activity.window.decorView) })
        fun key(k: Int) { for (act in 0..1) SkewerPaused.key(KeyEvent(act, k), KeyEvent.KEYCODE_BUTTON_A) }
        assertEquals(setOf(FireSound.Move), heard { key(KeyEvent.KEYCODE_DPAD_RIGHT) }); assertEquals(setOf(FireSound.Edge), heard { key(KeyEvent.KEYCODE_DPAD_RIGHT) })
        assertEquals("the menu it opens has no second one", setOf(FireSound.Select), heard { key(KeyEvent.KEYCODE_BUTTON_A) })
    }
}

/** The game's own side, which no test has: it says as little as it can, everything else of it does nothing. */
@org.robolectric.annotation.Implements(Native::class)
class NoHost {
    companion object {
        @JvmStatic @org.robolectric.annotation.Implementation fun fpsCapStatus(): String = "0 0 0 0"
        @JvmStatic @org.robolectric.annotation.Implementation fun frameGenStatus(): String = "0 0 0 0"
    }
}
