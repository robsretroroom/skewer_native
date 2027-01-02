package app.hearth.skewer.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import app.hearth.skewer.firelight.FireMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "About Skewer" and the licences, where there is room and where there is little. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
open class AboutWindowTest : Shots() {
    protected open val w = 1245
    protected open val h = 700
    protected open val pic = ""
    protected open val narrow = false

    private fun seen(v: View) = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }
    private fun press(v: View, code: Int) { v.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code)); v.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code)); settle(300); seen(v); settle(300) }

    /** What it is based on and who made the menu always stand there; the focus is on Close, and B closes too. */
    @Test fun about() {
        keysOnly()   // before the screen is there: a controller is in use
        for (mode in if (pic.isEmpty()) listOf(FireMode.Dark, FireMode.Light, FireMode.Amoled) else listOf(FireMode.Dark)) {
            AboutWindow.open(activity)
            val p = Popups.top(activity)!!
            var keys: Keys? = null
            shot("${pic}about" + if (mode == FireMode.Dark) "" else "-" + mode.name.lowercase(), mode, w, h, look = { v ->
                assertEquals("Close", p.at)
                val all = Room.texts(v).joinToString("\n")
                for (x in listOf("Version " + version(), "Based on Peanuts Native ${java.io.File("../VERSION").readText().trim()} by igawa6, davdxpx and contributors.", "Menu by davdxpx, design by Rob\u2019s Retro Room", "GPL 3.0")) assertTrue("$x in $all", x in all)
                val hints = Room.labels(v).filter { ", " in it }; assertTrue("only Close: $hints", hints.all { it.endsWith(", Close") } && (narrow || hints.size == 1))
                assertTrue("no button is squashed", Room.squashed(v).isEmpty())
                keys!!.b!!.invoke(); assertTrue("B closes it", Popups.top(activity) == null)
            }) { Box { PopupHost(activity) { keys = it } } }
            Popups.open.clear()
        }
    }

    /** Skewer first, then what it is based on; a narrow screen has the list alone, and a text on a page of its own. */
    @Test fun licences() {
        var keys = Keys()
        var left = 0
        shot("${pic}licences", w = w, h = h, look = { v ->
            assertTrue("Skewer stands first", Room.box(v, "Skewer")!!.top < Room.box(v, "Peanuts Native")!!.top)
            press(v, KeyEvent.KEYCODE_DPAD_DOWN)
            if (narrow) {
                Focused.click!!.invoke(); settle(600); seen(v); settle(600)
                assertFalse("the list is gone: ${Room.texts(v)}", "Banana Native" in Room.texts(v)); assertTrue("the text is there", "Peanuts Native" in Room.texts(v))
                Shots.put("${pic}licences-text", v)
                val was = seen(v); press(v, KeyEvent.KEYCODE_DPAD_DOWN); assertFalse("down scrolls the text", was.sameAs(seen(v)))
                keys.b!!.invoke(); settle(600); seen(v); settle(600)
                assertTrue("back in the list", "Banana Native" in Room.texts(v)); assertEquals(0, left)
            } else { val was = seen(v); keys.r1!!.invoke(); settle(600); assertFalse("R1 scrolls the text", was.sameAs(seen(v))) }
            keys.b!!.invoke(); assertEquals("and out", 1, left)
        }) { LicencesScreen({ keys = it }) { left++ } }
    }
}

/** On 4:3: too narrow for the list and the text. */
@Config(sdk = [34], qualifiers = "w640dp-h480dp-land-hdpi")
class AboutWindowSquareTest : AboutWindowTest() { override val w = 960; override val h = 720; override val pic = "43-"; override val narrow = true }

/** On a phone held upright. */
@Config(sdk = [34], qualifiers = "w360dp-h640dp-port-hdpi")
class AboutWindowUprightTest : AboutWindowTest() { override val w = 540; override val h = 960; override val pic = "up-"; override val narrow = true }

/** On a very low screen with Android's largest usual letters the window scrolls, and Close stays in sight. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w640dp-h300dp-land-hdpi")
class AboutWindowLowTest : Shots() {
    @org.junit.Before fun letters() = org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
    @org.junit.After fun usual() = org.robolectric.RuntimeEnvironment.setFontScale(1f)
    @Test fun scrolls() {
        keysOnly()
        AboutWindow.open(activity)
        shot("low-about", w = 960, h = 450, look = { v ->
            fun now() = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }
            assertTrue(Room.squashed(v).isEmpty())
            val was = now()
            repeat(5) { v.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)); v.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN)); settle(300); now() }
            assertFalse("down scrolls it", was.sameAs(now())); Shots.put("low-about-end", v)
        }) { Box { PopupHost(activity) {} } }
        Popups.open.clear()
    }
}

/** The order of the settings that every app has the same (the guide), and that nothing got lost on the way. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SettingsOrderTest : Shots() {
    private fun row(t: String, f: PageItem.() -> Unit = {}) = PageItem(PageItem.ROW, t, "", View(activity)).apply(f)
    private fun groups(key: String, vararg rows: String): List<Pair<String, List<String>>> {
        // in any order, as Peanuts' page may have them, under a heading of Peanuts'
        val l = lay(RowsFacts("settings", key, key, "", emptyList(), {}, {}, { emptyList() }), listOf(PageItem(PageItem.HEAD, "Skewer", "", View(activity))) + rows.reversed().map { row(it) }, true).lines
        val out = ArrayList<Pair<String, ArrayList<String>>>()
        for (x in l) if (x.kind == PageItem.HEAD) out += x.title to ArrayList() else out.last().second += x.title
        return out
    }

    @Test fun order() {
        assertEquals(listOf("Theme" to listOf("Theme", "See-through menus", "Accent colour"), "Small messages" to listOf("Show them"), "Sound and feel" to listOf("Interface sounds", "Sound volume", "Vibration", "Animations")),
            groups("look", "Look", GLASS_ROW, "Accent", "Pop-ups", "Interface sounds", "Sound volume", "Haptics", "Animations"))
        assertEquals(listOf("Buttons" to listOf("Controller", "Button layout", "Learn the confirm button", "Letter on the button", "Place of the button"), "Controllers" to listOf("Connected controllers", "Button mapping"), "Touch" to listOf("Touch controls"), "In a game" to listOf("Button for the quick menu")),
            groups("controls", "Controller", "Button layout", LEARN_ROW, LETTER_ROW, PLACE_ROW, "Controllers", "Button mapping", "Touch controls", "Quick menu button"))
        assertEquals(listOf("Hearth" to listOf("Match Hearth", "Use Hearth's button layout", "Hearth's game folder", "Show built games in Hearth", "Open Hearth")),
            groups("hearth", "Match Hearth", "Use Hearth's button layout", "Hearth's game folder", "Frontend folder", "Open Hearth"))
        val system = groups("app", "Check for updates", "Check automatically", "Beta updates", "Changelog", "Back up now", "Weekly backup", "Restore", "Tour of Skewer", "Setup again", "Readiness check", "Share log", "Graphics self-test", "Advanced", ABOUT_ROW, "Source code", "Licences")
        assertEquals(listOf("Updates", "Backup", "Help", "For finding faults", "About"), system.map { it.first })
        assertEquals(listOf("About Skewer", "Source code", "Licences"), system.last().second)
        assertEquals(listOf("Show the tour", "Run the setup again"), system[2].second.take(2))
    }

    /** A row that can't be used is dim, but its words are read at full strength while it has the focus: also a slider and a row with a picture. */
    @Test fun greyed() {
        val b = Bitmap.createBitmap(42, 42, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF446688.toInt()) }
        fun of(l: PageItem, on: Boolean): Int {   // the darkest of its words on the light fill
            var dark = 255
            shot("greyed", keep = false, h = 120, look = { v ->
                val p = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }
                for (y in 10 until 80) for (x in 80 until 400) dark = minOf(dark, android.graphics.Color.green(p.getPixel(x, y)))
            }) {
                val first = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
                androidx.compose.runtime.LaunchedEffect(Unit) { first.take() }
                ItemRow(Line(l.apply { enabled = on }), first, {}, {})
            }
            return dark
        }
        val slider = { PageItem(PageItem.SLIDER, "Brightness", "", View(activity)).apply { at = 0.6f } }
        val picture = { row("Lanternfall") { this.picture = b } }
        for ((name, x) in listOf("a slider" to slider, "a row with a picture" to picture)) assertEquals("$name with the focus", of(x(), true).toFloat(), of(x(), false).toFloat(), 3f)
    }
}
