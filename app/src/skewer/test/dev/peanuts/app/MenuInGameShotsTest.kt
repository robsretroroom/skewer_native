package dev.peanuts.app

import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import dev.peanuts.ingame.Cards
import dev.peanuts.ingame.GameMenu
import dev.peanuts.ingame.GameRows
import dev.peanuts.ingame.Look
import dev.peanuts.ingame.Rail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The quick menu over a game with its real frame, rows and focus, and made-up tabs (the real ones need a running game). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
abstract class MenuShots : Shots() {
    protected fun menu(name: String, onGame: Boolean, last: Boolean? = null) {
        keysOnly()
        val a = activity
        dev.peanuts.ui.Themes.apply(a)
        SkewerMenuLook.load(a)
        val root = FrameLayout(a)
        root.setBackgroundColor(0xFF24485A.toInt())
        val sheet = LinearLayout(a)
        val tabs = LinearLayout(a)
        val scroll = android.widget.ScrollView(a)
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 12, 24, 24) }
        scroll.addView(box)
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofHours(1))
        val g = GameRows(a, 78)
        g.game("Lanternfall", "1.2.1", android.os.SystemClock.elapsedRealtime() - 42 * 60_000L - 5_000)
        g.items(listOf("play" to "Resume", "pause" to "Pause", "save-up" to "Back up the save", "history" to "Go back to a save", "camera" to "Screenshot", "hearth" to "Back to Hearth").map { (i, t) -> GameMenu.Item(i, t, i == "history") {}.also { x -> if (i == "save-up") x.value("14:02", false) } }, GameMenu.Item("stop", "Stop the game", false) {})
        val rail = Rail(a, sheet, tabs, scroll, {}, { false }, g)
        root.addView(sheet, FrameLayout.LayoutParams(675, FrameLayout.LayoutParams.MATCH_PARENT, android.view.Gravity.END))
        rail.tabs(arrayOf("Performance", "Display", "Mods and cheats", "Controls", "General", "Peanuts"), 0) {}
        val k = Cards(a, box, 1f, 78, 560) { }
        k.section("Speed")
        if (!onGame) k.add(dev.peanuts.ingame.NowCard(a))
        val first = k.notches(1, "gauge", "Limit", "", arrayOf("20", "30", "40", "45", "60"), 4, { arrayOf("20", "30", "40", "45", "60")[it] + " fps" }, {})
        k.toggle(2, "game", "Let the game decide", "", false) {}
        k.toggle(3, "speed", "Full speed below 60 fps", "", true) {}
        k.section("Picture")
        k.choice(4, "resolution", "Console mode", "", arrayOf("Docked", "Handheld"), 0) {}
        k.open(5, "sharpness", "Sharpening", "", "Medium") {}
        rail.help("The highest frame rate the game may reach")
        if (onGame) rail.game()
        a.setContentView(root, FrameLayout.LayoutParams(1245, 700))
        settle(1200)
        val fire = app.hearth.skewer.FireFocus()
        root.measure(View.MeasureSpec.makeMeasureSpec(1245, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY)); root.layout(0, 0, 1245, 700)
        fire.menu(if (onGame) rail.firstGameRow() else first, Look.dp(a, 16f).toFloat())
        if (last != null) {
            val stop = root.findViewWithText("Stop the game")!!; val back = root.findViewWithText("Back to Hearth")!!
            fire.menu(if (last) stop else back, Look.dp(a, 16f).toFloat())
            val c = ((stop.background as android.graphics.drawable.GradientDrawable).color!!.defaultColor)
            org.junit.Assert.assertEquals(if (last) SkewerMenuLook.dangerFocus else SkewerMenuLook.danger, c)
            org.junit.Assert.assertEquals(SkewerMenuLook.onDanger, words(stop)!!.currentTextColor)
            fire.off(); fire.menu(stop, 0f); fire.off()
            org.junit.Assert.assertEquals("red again without the focus", SkewerMenuLook.danger, (stop.background as android.graphics.drawable.GradientDrawable).color!!.defaultColor)
            org.junit.Assert.assertEquals(SkewerMenuLook.onDanger, words(stop)!!.currentTextColor)
            fire.menu(if (last) stop else back, Look.dp(a, 16f).toFloat())
        }
        settle(400)
        print(name, root, 1245, 700)
    }
    /** The way back out of a game: Hearth's own logo or the books, without the focus and with it. */
    protected fun wayBack(name: String) {
        keysOnly()
        val a = activity
        dev.peanuts.ui.Themes.apply(a)
        SkewerMenuLook.load(a)
        val g = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(SkewerMenuLook.solid); setPadding(24, 24, 24, 24) }
        for ((i, t) in listOf("hearth" to "Back to Hearth", "library" to "Back to library", "hearth" to "Back to Hearth ")) g.addView(GameRows(a, 78).apply { items(listOf(GameMenu.Item(i, t, false) {}), GameMenu.Item("stop", "Stop the game", false) {}) }.footer(), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 24 })
        a.setContentView(g, FrameLayout.LayoutParams(600, 400))
        settle(600)
        g.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY)); g.layout(0, 0, 600, 400)
        app.hearth.skewer.FireFocus().menu(g.findViewWithText("Back to Hearth "), Look.dp(a, 16f).toFloat())
        settle(400)
        print(name, g, 600, 400)
    }
    /** The short choices of a row without the focus and with it: they turn with the row. */
    protected fun choices(name: String) {
        keysOnly()
        val a = activity
        dev.peanuts.ui.Themes.apply(a)
        SkewerMenuLook.load(a)
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 24, 24, 24); setBackgroundColor(SkewerMenuLook.solid) }
        val k = Cards(a, box, 1f, 78, 640) { }
        k.section("Touch controls")
        val on = k.choice(1, "touch-controls", "Show", "", arrayOf("Auto", "On", "Off"), 0) {}
        k.choice(2, "touch-controls", "Show", "", arrayOf("Auto", "On", "Off"), 0) {}
        k.choice(3, "resolution", "Console mode", "", arrayOf("Docked", "Handheld"), 1) {}
        a.setContentView(box, FrameLayout.LayoutParams(700, 390))
        settle(600)
        box.measure(View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(390, View.MeasureSpec.EXACTLY)); box.layout(0, 0, 700, 390)
        app.hearth.skewer.FireFocus().menu(on, Look.dp(a, 16f).toFloat())
        print(name, box, 700, 390)
    }
    private fun words(v: View): android.widget.TextView? = v as? android.widget.TextView ?: (v as? android.view.ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { words(g.getChildAt(it)) } }
    /** The row of these words */
    private fun View.findViewWithText(t: String): View? = if (this is android.view.ViewGroup) { if (contentDescription == t && isFocusable) this else (0 until childCount).firstNotNullOfOrNull { getChildAt(it).findViewWithText(t) } } else null
}

class MenuInGameShotsTest : MenuShots() {
    @Test fun stopOn() = menu("menu-stop-focus", true, true)

    @Test fun game() = menu("menu-game", true)
    @Test fun performance() = menu("menu-performance", false)
    @Test fun choicesDark() = choices("menu-choices")
}

/** Hearth's logo turns with the focus: one picture for each class, as Compose draws anew only for a process' first test. */
class MenuBackTest : MenuShots() { @Test fun back() = wayBack("menu-back") }
class MenuBackFocusTest : MenuShots() { @Test fun back() = menu("menu-back-focus", true, false) }

/** The short choices on Light; a class of its own, as the menus read their colours once in a process. */
class MenuChoicesLightTest : MenuShots() {
    @Test fun light() {
        app.hearth.skewer.SkewerLook.prefs(activity).edit().putBoolean("follow_hearth", false).putString("mode", "light").commit()
        choices("menu-choices-light")
        app.hearth.skewer.SkewerLook.prefs(activity).edit().clear().commit()
    }
}

/** The same with the accent Flare: its surfaces are grey. A look for each class, as Peanuts' menus read their colours once in a process. */
abstract class MenuFlareShots(private val mode: String) : MenuShots() {
    @Test fun flare() {
        app.hearth.skewer.SkewerLook.prefs(activity).edit().putBoolean("follow_hearth", false).putString("mode", mode).putString("accent", "Flare").commit()
        app.hearth.skewer.SkewerLook.changed(activity)   // as a process does at its start
        menu("menu-flare-$mode", true)
        choices("menu-choices-flare-$mode")
        val v = object : View(activity) { override fun onDraw(c: android.graphics.Canvas) { c.drawColor(0xFF24485A.toInt()); app.hearth.skewer.SkewerChips.draw(c, activity, 622f, 40f, 1.5f, 1180f, true, arrayOf("D-pad", "Move"), arrayOf("X", "Hide"), arrayOf("Start", "Done")) } }
        print("chips-flare-$mode", v, 1245, 160)
        app.hearth.skewer.SkewerLook.prefs(activity).edit().clear().commit()
    }
}
class MenuFlareDarkTest : MenuFlareShots("dark")
class MenuFlareLightTest : MenuFlareShots("light")
class MenuFlareAmoledTest : MenuFlareShots("amoled")
