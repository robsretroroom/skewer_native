package dev.peanuts.ingame

import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import app.hearth.skewer.FireFocus
import app.hearth.skewer.OwnLines
import app.hearth.skewer.SkewerFeel
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The quick menu's rows with a controller: left and right change nothing until A unlocks a row; a choice of three counts with the second A, a slider at once, B puts back what was. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class LockTest : Shots() {
    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())
    private fun words(v: View) = all(v).filterIsInstance<TextView>().filter { it.visibility == View.VISIBLE }.map { it.text.toString() }

    @Test fun rows() {
        keysOnly()
        val a = activity
        dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        val told = ArrayList<String>()
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 12, 24, 12); setBackgroundColor(SkewerMenuLook.solid) }
        val k = Cards(a, box, 1f, 78, 560) { }
        k.section(null)
        val three = k.choice(1, "aspect", "Shape", "", arrayOf("Fit", "Stretch", "Fill"), 1) { told += "shape $it" }
        val four = k.choice(2, "aim", "Method", "", arrayOf("Off", "LSFG", "ZeroFG", "By itself"), 0) { told += "method $it" }
        val two = k.choice(3, "docked", "Console mode", "", arrayOf("Docked", "Handheld"), 0) { told += "mode $it" }
        val bar = k.slider(4, "contrast", "Opacity", "", 90, 50, { "${it + 10}%" }) { told += "opacity $it" }
        a.setContentView(box, FrameLayout.LayoutParams(610, 700))
        settle(600)
        val fire = FireFocus()
        fun lay() { box.measure(View.MeasureSpec.makeMeasureSpec(610, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY)); box.layout(0, 0, 610, 700) }
        fun on(r: Row) { r.requestFocus(); lay(); fire.menu(r, Look.dp(a, 16f).toFloat()); assertTrue(r.isFocused) }
        fun Row.key(c: Int) = onKeyDown(c, KeyEvent(KeyEvent.ACTION_DOWN, c))
        val left = KeyEvent.KEYCODE_DPAD_LEFT; val right = KeyEvent.KEYCODE_DPAD_RIGHT
        fun picture(n: String) { settle(400); lay(); print(n, box, 610, 700) }

        on(three)
        assertFalse(three.key(right)); assertFalse(three.key(left))
        assertEquals("locked: left and right change nothing", 1, three.at())
        three.performClick(); assertTrue(three.free())
        assertTrue(three.key(right)); assertEquals(2, three.at()); assertTrue("nothing counts before the second A", told.isEmpty())
        assertTrue("the end keeps the focus", three.key(right)); assertTrue(three.key(KeyEvent.KEYCODE_DPAD_DOWN))
        assertTrue(words(three).toString(), "A to confirm" in words(three))
        picture("menu-unlocked-choice")
        three.cancel(); assertEquals("B: as it was", 1, three.at()); assertTrue(told.isEmpty()); assertFalse(three.free())
        assertFalse("A to confirm" in words(three))
        three.performClick(); three.key(left); three.performClick()
        assertEquals(listOf("shape 0"), told); assertFalse(three.free()); told.clear()

        on(four); four.performClick(); four.key(right); picture("menu-unlocked-wide")
        on(two)
        assertEquals("the focus left: as it was", 0, four.at()); assertFalse(four.free()); assertTrue(told.isEmpty())
        assertFalse(two.key(right)); assertEquals(0, two.at())
        two.performClick(); assertEquals("two options: A switches", listOf("mode 1"), told); assertFalse(two.free()); told.clear()

        on(bar); picture("menu-locked-slider")
        assertFalse(bar.key(right)); assertTrue(told.isEmpty())
        bar.performClick(); bar.key(right); bar.key(right)
        assertEquals("a slider shows it at once", listOf("opacity 55", "opacity 60"), told)
        picture("menu-unlocked-slider")
        bar.cancel(); assertEquals("opacity 50", told.last()); assertEquals(50, bar.at())
        told.clear(); bar.performClick(); bar.key(left); bar.performClick(); assertEquals(45, bar.at()); assertEquals(listOf("opacity 45"), told)
        fire.off()
    }

    @Test fun hints() {
        val a = activity
        dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        fun bar(x: String, back: String, free: Boolean) = Pop.menuHints(a, x, back, free, {}, {})
        assertEquals(listOf("L1", "R1", "Tab", "A", "Change", "B", "Back"), words(bar("Change", "Back", false)))
        assertEquals(listOf(Pop.ARROWS, "Change", "A", "Confirm", "B", "Cancel"), words(bar("Change", "Back", true)))
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 24, 24, 24); setBackgroundColor(SkewerMenuLook.solid) }
        box.addView(bar("Change", "Back", false)); box.addView(bar("Change", "Back", true))
        val h = Pop.hints(a); Pop.does(h, "Confirm", "Cancel", true); box.addView(h)
        print("menu-hints", box, 700, 260)
    }

    /** The game's process and the app's each write a file of their own; the choice made last counts. */
    @Test fun feel() {
        val app = activity.getSharedPreferences("feel_a", 0); val game = activity.getSharedPreferences("feel_g", 0)
        fun on() = SkewerFeel.newer(app, game, "sounds") { true }
        assertTrue(on())
        app.edit().putBoolean("sounds", false).commit(); assertFalse("a choice from before counts", on())
        game.edit().putBoolean("sounds", true).putLong("sounds_at", 5).commit(); assertTrue(on())
        app.edit().putBoolean("sounds", false).putLong("sounds_at", 9).commit(); assertFalse(on())
        SkewerFeel.set(activity, SkewerFeel.VIBRATION, false); assertTrue(dev.peanuts.PeanutsPrefs.hapticsOff(activity))
        SkewerFeel.set(activity, SkewerFeel.VIBRATION, true); assertFalse(dev.peanuts.PeanutsPrefs.hapticsOff(activity))
        SkewerLook.prefs(activity).edit().clear().commit()
    }

    /** The line the app writes itself is kept and not shown. */
    @Test fun ownLine() {
        val all = "DM_TOUCH=1\nPN_BUILD_ID=0123456789ABCDEF\n"
        assertEquals("DM_TOUCH=1", OwnLines.shown(all)); assertEquals("PN_BUILD_ID=0123456789ABCDEF", OwnLines.hidden(all))
        assertEquals("", OwnLines.shown(OwnLines.hidden(all)))
        assertEquals("A=1\n# a note\nPN_BUILD_ID=0123456789ABCDEF", OwnLines.with("A=1\n# a note\n", OwnLines.hidden(all)))
        assertEquals("PN_BUILD_ID=0123456789ABCDEF", OwnLines.with(" \n", OwnLines.hidden(all)))
        assertEquals("A=1", OwnLines.with("A=1", ""))
    }
}
