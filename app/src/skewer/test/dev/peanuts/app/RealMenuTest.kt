package dev.peanuts.app

import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Peanuts' own menu opened as in a game, as far as that goes without one: every tab is built, walked over with the controller and drawn. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class RealMenuTest : Shots() {
    private fun say(what: String, e: Throwable) = println("STATE real $what: " + generateSequence(e) { it.cause }.joinToString(" / ") { "$it at " + it.stackTrace.filter { s -> "peanuts" in s.className || "skewer" in s.className }.take(5).joinToString(" ") { s -> s.fileName + ":" + s.lineNumber } }.replace('<', '(').replace('&', '+'))

    @Test fun menu() {
        keysOnly()
        val a = activity
        a.intent.putExtra("title_id", "0100000000010000").putExtra("name", "Lanternfall")
        dev.peanuts.ui.Themes.apply(a)
        SkewerMenuLook.load(a)
        val root = FrameLayout(a)
        root.setBackgroundColor(0xFF24485A.toInt())
        a.setContentView(root, FrameLayout.LayoutParams(1245, 700))
        val touch = TouchControls.withoutHost(a)
        try {
            val p = SidePanel(a) { touch }
            root.addView(p, FrameLayout.LayoutParams(-1, -1))
            InGamePanel.attach(a, root, p)
            InGamePanel.openRight(a, true, true)
        } catch (e: Throwable) { say("open", e); return }
        settle(1200)
        val panel = (0 until root.childCount).map { root.getChildAt(it) }.filterIsInstance<SidePanel>().last()
        println("STATE real open=${panel.isOpen} tabs=${SidePanel.TAB_NAMES.joinToString()}")
        fun draw(n: String) = try {
            root.measure(MeasureSpec.makeMeasureSpec(1245, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(700, MeasureSpec.EXACTLY)); root.layout(0, 0, 1245, 700)
            print(n, root as View, 1245, 700)
        } catch (e: Throwable) { say("draw $n", e) }
        draw("real-game")
        val rail = (InGamePanel::class.java.getDeclaredField("rails").apply { isAccessible = true }.get(null) as Map<*, *>)[panel] as dev.peanuts.ingame.Rail
        for (t in SidePanel.TAB_NAMES) try {
            rail.step(1); settle(700)
            for (k in listOf(android.view.KeyEvent.KEYCODE_DPAD_DOWN, android.view.KeyEvent.KEYCODE_DPAD_DOWN)) for (act in 0..1) panel.padKey(android.view.KeyEvent(act, k))
            settle(400)
            draw("real-" + t.lowercase())
        } catch (e: Throwable) { say(t, e) }
    }
}
