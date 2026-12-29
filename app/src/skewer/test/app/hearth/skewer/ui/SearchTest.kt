package app.hearth.skewer.ui

import app.hearth.skewer.SkewerLook
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The bar of the library and the search, by a controller's buttons and by a finger. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SearchTest : Shots() {
    @After fun clean() { SkewerLook.prefs(activity).edit().clear().commit(); HomeState.search = false; HomeState.words = "" }
    private fun hints(v: android.view.View) = Room.labels(v).filter { Regex("(L\\d|R\\d|A|B|X|Y|Select|Start)( or \\w+)?, .*").matches(it) }
    private fun type(s: String) { for (c in s) { if (c == ' ') keys!!.y!!.invoke() else GameKeys.letters!!.invoke("$c"); settle(200) } }
    private var keys: Keys? = null
    /** A list has its rows only once it was drawn: a few frames, as on a device. */
    private fun frames(v: android.view.View) { repeat(4) { settle(120); v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(1245, 1245, android.graphics.Bitmap.Config.ARGB_8888))) }; settle(300) }

    @Test fun library() {
        keysOnly(); fill(); HomeState.search = true
        var played = ""
        shot("home-search-focus", keep = false, look = { v ->
            assertTrue("the box while nothing is typed: ${Room.texts(v)}", "Search your games" in Room.texts(v))
            assertEquals(listOf("L1, Shift", "A, Type", "B, Back"), hints(v))
            Focused.click!!.invoke(); frames(v); assertEquals("the focus starts on Q", "q", HomeState.words)
            keys!!.select!!.invoke(); type(" "); assertEquals("no space before the first letter", "", HomeState.words)
            type("e "); type(" "); assertEquals("and only one after it", "e ", HomeState.words); keys!!.x!!.invoke(); frames(v)
            assertEquals("names that begin with it come first", "Echo Harbor", Room.texts(v).filter { t -> Model.games.any { it.name == t } }.first())
            assertEquals(listOf("L1, Shift", "R1, Results", "A, Type", "X, Delete", "Y, Space", "B, Back", "Select, Clear"), hints(v))
            print("home-search-typed", v, 1245, 700)
            keys!!.r1!!.invoke(); frames(v)
            assertEquals("Echo Harbor", HomeState.words.let { Room.texts(v).first { t -> t == "Echo Harbor" } })
            assertEquals(listOf("L1, Keys", "A, Open", "X, Options", "B, Back"), hints(v))
            print("home-search-result", v, 1245, 700)
            keys!!.x!!.invoke(); frames(v); assertTrue("X opens the options", "Mods and cheats" in Room.texts(v) || "Build" in Room.texts(v)); print("home-search-options", v, 1245, 700)
            keys!!.b!!.invoke(); frames(v); assertTrue("B closes only the options", HomeState.search); assertEquals("and the result has the focus again", "L1, Keys", hints(v).first())
            keys!!.l1!!.invoke(); frames(v); assertEquals("L1 leads back to the keys", "L1, Shift", hints(v).first())
            keys!!.r1!!.invoke(); frames(v); keys!!.b!!.invoke(); frames(v); assertFalse("B closes the search, also from a result", HomeState.search)
            assertEquals(played, "")
        }) { HomeScreen(home) { keys = it } }
    }

    @Test fun nothing() { keysOnly(); fill(); HomeState.search = true; HomeState.words = "zz"; shot("home-search-nothing", look = { v -> assertTrue("Nothing found" in Room.texts(v)); assertFalse(hints(v).any { it.startsWith("R1") }) }) { HomeScreen(home) { keys = it } } }

    @Test fun settings() {
        keysOnly(); SettingsState.search = true
        val act = object : SettingsActions {
            override fun open(key: String) {}; override fun back() {}
            override fun search(words: String) = listOf("Theme" to "Dark", "Sort by" to "A to Z").filter { it.first.contains(words, true) }.map { (t, l) -> PageItem(PageItem.ROW, t, l, android.view.View(activity)) }
        }
        shot("settings-search", look = { v ->
            assertTrue("Search the settings" in Room.texts(v)); assertEquals(listOf("L1, Shift", "A, Type", "B, Back"), hints(v))
            type("t"); frames(v); assertTrue("2 SETTINGS" in Room.texts(v)); keys!!.r1!!.invoke(); frames(v)
            assertEquals(listOf("L1, Keys", "A, Open", "B, Back"), hints(v)); print("settings-search-result", v, 1245, 700)
            keys!!.b!!.invoke(); frames(v); assertFalse(SettingsState.search)
        }) { SettingsScreen(emptyList(), act) { keys = it } }
        SettingsState.search = false
    }

    /** The hints go by what a button does: with an A and B that are printed the other way round they keep their places. */
    @Test fun order() {
        keysOnly(); fill()
        for ((letter, want) in listOf("A" to listOf("L2 or R2, Letter", "A, Play", "X, Options", "Y, Favorite", "Start, Menu"), "B" to listOf("L2 or R2, Letter", "B, Play", "Y, Options", "X, Favorite", "Start, Menu"))) {
            SkewerLook.setPrinted(activity, letter)
            shot("order-$letter", keep = false, look = { v -> assertEquals(want, hints(v)); assertTrue("Builds, 62%" in Room.labels(v)) }) { HomeScreen(home) {} }
        }
    }

    /** A 4:3 screen with a controller: the button and the hints share the bar. */
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun square() {
        keysOnly(); SkewerLook.controller(activity, app.hearth.skewer.firelight.FireControllerMode.On.ordinal); fill()
        shot("home-43", w = 960, h = 720, look = { v -> assertTrue("${Room.labels(v)}", Room.labels(v).any { it.startsWith("Builds") } && "A, Play" in hints(v) && "Start, Menu" in hints(v)) }) { HomeScreen(home) {} }
    }

    /** A phone without a controller: Builds, Search and Menu at the bottom, and the header has neither of the two. */
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun phone() {
        fill(); Hand.touched(); var built = 0
        val act = object : HomeActions by home { override fun builds() { built++ } }
        shot("up-home-touch", w = 616, h = 1245, look = { v ->
            assertEquals(1, Room.labels(v).count { it == "Search" }); assertEquals(1, Room.labels(v).count { it == "Menu" }); assertEquals(emptyList<String>(), hints(v))
            assertTrue(Room.tap(v, "Builds, 62%", v.height * 0.7f) { settle(80) }); settle(300); assertEquals(1, built)
            assertTrue(Room.tap(v, "Search", v.height * 0.7f) { settle(80) }); settle(600); assertTrue(HomeState.search)
        }) { HomeScreen(act) {} }
    }
}
