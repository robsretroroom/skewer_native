package dev.peanuts.app

import android.view.KeyEvent
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.SkewerScale
import app.hearth.skewer.ui.Shots
import dev.peanuts.ingame.GameMenu
import dev.peanuts.ingame.GameRows
import dev.peanuts.ingame.Rail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The two ways out of a game, "Back to Hearth" (or "Back to library") and Stop, in the last line of the quick menu's Game. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi", shadows = [NoNative::class])
class WaysOutTest : Shots() {
    private fun words(v: View): List<TextView> = if (v is TextView) listOf(v) else (v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { words(g.getChildAt(it)) } }.orEmpty()
    private fun named(v: View, t: String): View? = if (v.contentDescription == t && v.isFocusable) v else (v as? ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { named(g.getChildAt(it), t) } }

    /** Every size of the menu on every screen, with Android's usual and its largest letters: side by side, in full height, and no word is cut. */
    private fun fits() {
        val a = activity
        SkewerMenuLook.load(a)
        PanelLook.fit = SkewerScale.of(a)
        val m = a.resources.displayMetrics
        val wrong = ArrayList<String>()
        for (size in 0..2) for (back in listOf("hearth" to "Back to Hearth", "library" to "Back to library")) {
            val row = PanelLook.rowPx(size, m.density)
            val g = GameRows(a, row)
            g.items(listOf(GameMenu.Item("play", "Resume", false) {}, GameMenu.Item(back.first, back.second, false) {}), GameMenu.Item("stop", "Stop the game", false) {})
            val room = Rail.rowsRoom(a, if (Rail.upright(a)) m.widthPixels else PanelLook.widthPx(size, m.density, m.widthPixels))
            val f = g.footer(); a.setContentView(f, FrameLayout.LayoutParams(room, -2)); settle(200)
            f.measure(MeasureSpec.makeMeasureSpec(room, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)); f.layout(0, 0, room, f.measuredHeight)
            val l = named(f, back.second)!!; val r = named(f, "Stop the game")!!
            val at = "${m.widthPixels}x${m.heightPixels}, letters ${a.resources.configuration.fontScale}, menu size $size, ${back.second}"
            println("STATE WAYS $at: room $room, ${l.width} + ${r.width}, letters ${words(l).first { it.text.isNotEmpty() }.textSize}, its symbol ${(l as ViewGroup).getChildAt(0).visibility == View.VISIBLE}")
            if (l.right > r.left || r.right > room || l.top != r.top) wrong += "$at: not side by side: ${l.left}..${l.right}, ${r.left}..${r.right} of $room"
            for (b in listOf(l, r)) {
                if (b.height < row) wrong += "$at: ${b.height} high instead of $row"
                val t = words(b).first { it.text.isNotEmpty() }
                if (t.layout.lineCount != 1 || t.layout.getEllipsisCount(0) > 0 || t.width - t.paddingLeft - t.paddingRight < t.layout.getLineWidth(0)) wrong += "$at: \"${t.text}\" is cut: ${t.layout.getLineWidth(0)} in ${t.width - t.paddingLeft - t.paddingRight}"
            }
            if ((r as ViewGroup).getChildAt(0).visibility != View.VISIBLE) wrong += "$at: Stop lost its symbol"
        }
        assertEquals(wrong.joinToString("\n"), 0, wrong.size)
    }
    private fun large(f: () -> Unit) { for (s in listOf(1f, 1.3f, 2f)) { RuntimeEnvironment.setFontScale(s); try { f() } finally { RuntimeEnvironment.setFontScale(1f) } } }
    @Test fun wide() = large { fits() }
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun square() = large { fits() }
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun narrow() = large { fits() }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun phone() = large { fits() }

    /** The real menu: it opens on Resume, and the D-pad goes to the two and back. */
    private fun walk(name: String, w: Int, h: Int, letters: Float = 1f) {
        RuntimeEnvironment.setFontScale(letters)
        try {
            keysOnly()
            val a = activity
            a.intent.putExtra("title_id", "0100000000010000").putExtra("name", "Lanternfall")
            dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
            val root = FrameLayout(a); root.setBackgroundColor(0xFF24485A.toInt())
            a.setContentView(root, FrameLayout.LayoutParams(w, h))
            val touch = TouchControls.withoutHost(a)
            val p = SidePanel(a) { touch }
            root.addView(p, FrameLayout.LayoutParams(-1, -1))
            InGamePanel.attach(a, root, p)
            InGamePanel.openRight(a, true, true)
            settle(1200)
            val panel = (0 until root.childCount).map { root.getChildAt(it) }.filterIsInstance<SidePanel>().last()
            fun lay() { root.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)); root.layout(0, 0, w, h) }
            lay(); settle(300)
            fun at() = panel.findFocus()?.contentDescription?.toString()
            fun go(k: Int, to: String, why: String) { for (act in 0..1) panel.padKey(KeyEvent(act, k)); settle(400); lay(); assertEquals("$name: $why", to, at()) }
            val up = KeyEvent.KEYCODE_DPAD_UP; val down = KeyEvent.KEYCODE_DPAD_DOWN; val left = KeyEvent.KEYCODE_DPAD_LEFT; val right = KeyEvent.KEYCODE_DPAD_RIGHT
            assertEquals("$name: it opens on Resume", "Resume", at())
            go(up, "Back to library", "up from Resume"); print("menu-way-$name-back", root, w, h)
            go(right, "Stop the game", "right from there"); print("menu-way-$name-stop", root, w, h)
            val stop = panel.findFocus()!!; val r = android.graphics.Rect(0, 0, stop.width, stop.height); root.offsetDescendantRectToMyCoords(stop, r)
            assertTrue("$name: in sight, whole: $r of $w x $h", stop.width > 0 && r.left >= 0 && r.right <= w && r.top > h / 2 && r.bottom <= h)
            go(left, "Back to library", "and back"); go(up, "Screenshot", "up from it: the last row"); go(down, "Back to library", "down from the last row")
            go(right, "Stop the game", "again"); go(up, "Screenshot", "up from Stop: the last row too")
            go(down, "Back to library", "down"); go(down, "This session", "further down: the card at the top"); go(down, "Resume", "and Resume"); go(up, "Back to library", "up from Resume again")
            val fire = panel.fire; go(right, "Stop the game", "to Stop")
            assertEquals("Stop stays red", SkewerMenuLook.dangerFocus, (panel.findFocus()!!.background as android.graphics.drawable.GradientDrawable).color!!.defaultColor)
            // the question stays, on Keep playing
            panel.findFocus()!!.performClick(); settle(600)
            val d = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog()!!
            assertTrue("$name: it asks", d.isShowing); assertEquals("Keep playing", d.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).text.toString()); assertTrue("the focus is on Keep playing", d.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).isFocused)
            d.dismiss(); fire.off()
        } finally { RuntimeEnvironment.setFontScale(1f) }
    }
    @Test fun pad() = walk("wide", 1245, 700)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun padSquare() = walk("43", 960, 720)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun padSquareLetters() = walk("43-letters", 960, 720, 1.3f)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun padPhone() = walk("phone", 540, 1170)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun padPhoneLetters() = walk("phone-letters", 540, 1170, 1.3f)
}
