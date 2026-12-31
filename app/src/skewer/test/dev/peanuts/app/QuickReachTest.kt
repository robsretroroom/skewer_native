package dev.peanuts.app

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The quick menu's rows on the tab Game and on "This session", with Peanuts' own code: every action of 0.3.0-rc14 is on one of them. The rows are the same in every shape and by touch. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
abstract class QuickReachBase(private val mode: String) : Shots() {
    private fun rows(v: View): List<String> = (if (v.isClickable && v.visibility == View.VISIBLE) listOf(v.contentDescription?.toString() ?: words(v).firstOrNull().orEmpty()) else emptyList()) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { rows(g.getChildAt(it)) } }.orEmpty())
    private fun words(v: View): List<String> = if (v is TextView) listOf(v.text.toString()) else (v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { words(g.getChildAt(it)) } }.orEmpty()

    @Test fun rows() {
        keysOnly()
        val a = activity
        a.intent.putExtra("title_id", "0100000000010000").putExtra("name", "Lanternfall")
        app.hearth.skewer.SkewerLook.prefs(a).edit().putString("mode", mode).commit()
        dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        val root = FrameLayout(a); a.setContentView(root, FrameLayout.LayoutParams(1245, 700))
        val p = SidePanel(a) { TouchControls.withoutHost(a) }
        root.addView(p, FrameLayout.LayoutParams(-1, -1))
        InGamePanel.attach(a, root, p)
        val make = InGamePanel::class.java.declaredMethods.first { it.name == "gameRows" && it.parameterCount == 2 }.apply { isAccessible = true }
        val games = make.invoke(null, a, java.util.function.Supplier<SidePanel?> { null }) as dev.peanuts.ingame.GameRows
        val game = rows(games) + rows(games.footer())
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        assertTrue(InGamePeanuts.build(a, box, InGamePeanuts.TAB))
        settle(400)
        val session = rows(box)
        println("STATE REACH quick game | $game"); println("STATE REACH quick session | $session | ${words(box)}")
        val all = (game + session).joinToString("\n")
        val gone = listOf("Resume", "Pause", "Back up the save", "Go back to a save", "Screenshot", "Back to library", "Stop the game", "Save timeline", "Aim", "Play for", "Learn shaders while playing").filter { it !in all }
        assertEquals("every action of the quick menu", emptyList<String>(), gone)
        // "Screenshot" and "Go back to a save" stand on Game only; the rest of the session stays
        for (x in listOf("Screenshot", "Go back to a save")) { assertTrue("Game: $x", game.any { it.startsWith(x) }); assertTrue("not on the session: $x", x !in words(box)) }
        assertTrue("${words(box)}", listOf("Save timeline", "Right now", "Battery target", "Session report").all { it in words(box) })
        for ((shape, w) in listOf("" to 640, "-up" to 540)) {
            if (shape.isNotEmpty() && mode != "dark") continue
            val page = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(SkewerMenuLook.solid); setPadding(16, 16, 16, 16) }
            InGamePeanuts.build(a, page, InGamePeanuts.TAB); settle(300)
            print("menu-session$shape" + if (mode == "dark") "" else "-$mode", page, w, 1500)
        }
        app.hearth.skewer.SkewerLook.prefs(a).edit().clear().commit()
        root.removeAllViews()
    }
}

/** One look a class: the quick menu takes its colours once, with its process. */
class QuickReachTest : QuickReachBase("dark")
class QuickReachLightTest : QuickReachBase("light")
class QuickReachAmoledTest : QuickReachBase("amoled")
