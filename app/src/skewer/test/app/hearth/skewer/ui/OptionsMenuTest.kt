package app.hearth.skewer.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireControllerMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The menu on X behaves as the Start menu: the page's bar stays, X closes it again, and both end on one line. In the library, the search and on a game's page, on every shape of screen, also with large letters. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class OptionsMenuTest : Shots() {
    private var keys = Keys()
    private var w = 1245; private var h = 700
    @Before fun pad() { keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal) }
    @After fun clean() { RuntimeEnvironment.setFontScale(1f); HomeState.options = null; HomeState.start = false; HomeState.search = false; HomeState.words = ""; SkewerLook.prefs(activity).edit().clear().commit() }
    private fun hints(v: View) = Room.labels(v).filter { Regex("(A|B|X|Y|Start|Select|L1|R1|L1 or R1|L2 or R2), .*|Builds.*").matches(it) }.distinct()   // the Start menu draws its own hint a second time, unseen, to know where it stands
    private fun frames(v: View) = repeat(4) { settle(150); v.draw(Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))) }
    private fun drawn() = repeat(3) { activity.findViewById<View>(android.R.id.content).draw(Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))); settle(200) }
    private val one get() = 1.5f * app.hearth.skewer.SkewerScale.of(activity)

    private fun all(form: String, w: Int, h: Int, large: Boolean) {
        this.w = w; this.h = h; if (large) RuntimeEnvironment.setFontScale(1.3f)
        val name = form + if (large) "-large" else ""
        // the library: with the longest menu and with the shortest one
        for ((id, short) in listOf("Copper Tides" to false, "Wren\u2019s Hollow" to true)) {
            fill(); SkewerLook.prefs(activity).edit().putBoolean("game_page_first", false).commit(); HomeState.at = id
            shot("xmenu-library-$name-${if (short) "short" else "long"}", w = w, h = h, before = { drawn(); keys.x!!.invoke() }, look = { v ->
                val open = hints(v); val ends = HomeState.menuEnds; assertNotNull(ends)
                assertEquals("$name: its lower edge", 60f, (v.height - ends!!) / one, 1f); assertFalse("no hints of its own", "A, Select" in open && "B, Back" in open)
                assertTrue("X Options is lit where the bar shows it", OptionsHint.at != null == open.any { it == "X, Options" })
                assertTrue("the focus is in the menu", Focused.bounds!!.bottom <= ends)
                keys.x!!.invoke(); frames(v); assertNull("X closes it", HomeState.options); assertEquals("the same hints", hints(v), open)
                keys.x!!.invoke(); frames(v); assertNotNull("X opens it", HomeState.options); assertEquals(open, hints(v)); assertEquals("in the same place", ends, HomeState.menuEnds!!, 0.5f)
                keys.b!!.invoke(); frames(v); assertNull("B closes it", HomeState.options)
                keys.start!!.invoke(); frames(v); assertEquals("the Start menu's bar too", open, hints(v)); assertEquals("and its lower edge", ends, Room.ends(v).max(), 1f); keys.start!!.invoke(); frames(v)
            }) { HomeScreen(home) { keys = it } }
        }
        // the search
        fill(); HomeState.words = "e"; HomeState.search = true
        shot("xmenu-search-$name", w = w, h = h, before = { keys.r1!!.invoke(); settle(600); drawn(); keys.x!!.invoke() }, look = { v ->
            val open = hints(v); assertEquals("$name, search", 60f, (v.height - HomeState.menuEnds!!) / one, 1f); assertTrue("$open", open.any { it.startsWith("A, ") && it != "A, Select" })
            keys.x!!.invoke(); frames(v); assertEquals("the same hints", hints(v), open); assertTrue("the search is still there", HomeState.search)
        }) { HomeScreen(home) { keys = it } }
        HomeState.search = false; HomeState.words = ""
        // a game's page
        fill(); shot("xmenu-page-$name", w = w, h = h, before = { keys.x!!.invoke() }, look = { v ->
            val open = hints(v); assertEquals("$name, page", 60f, (v.height - HomeState.menuEnds!!) / one, 1f)
            keys.x!!.invoke(); frames(v); assertEquals("the same hints", hints(v), open); assertFalse("closed", "Remove from list\u2026" in Room.texts(v))
            keys.x!!.invoke(); frames(v); assertTrue("open again", "Remove from list\u2026" in Room.texts(v)); keys.b!!.invoke(); frames(v); assertFalse("B closes only the menu", "Remove from list\u2026" in Room.texts(v)); assertEquals(open, hints(v))
        }) { GameScreen(GameShotsTest.facts("Lanternfall")) { keys = it } }
    }
    @Test fun wide() = all("wide", 1245, 700, false)
    @Test fun wideLarge() = all("wide", 1245, 700, true)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classic() = all("43", 960, 720, false)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classicLarge() = all("43", 960, 720, true)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() = all("square", 720, 720, false)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun squareLarge() = all("square", 720, 720, true)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sideways() = all("low", 1170, 540, false)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sidewaysLarge() = all("low", 1170, 540, true)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun upright() = all("up", 616, 1245, false)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun uprightLarge() = all("up", 616, 1245, true)

    /** A phone by touch: on a game's page it ends right above Play and the round buttons, as the library's menus do above theirs. */
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun aboveTheButtons() {
        w = 616; h = 1245; SkewerLook.controller(activity, FireControllerMode.Off.ordinal)
        for (large in listOf(false, true)) {
            RuntimeEnvironment.setFontScale(if (large) 1.3f else 1f); fill()
            shot("xmenu-page-touch${if (large) "-large" else ""}", w = w, h = h, before = { keys.x!!.invoke() }, look = { v ->
                val top = Room.called(v, "Options")!!.centerY() - 28 * one; assertEquals("12 above the buttons", 12f, (top - HomeState.menuEnds!!) / one, 1f)
            }) { GameScreen(GameShotsTest.facts("Lanternfall")) { keys = it } }
        }
    }

    /** The menu of a built game that is being built again has the most rows that fitted without scrolling before. */
    private fun building(form: String, w: Int, h: Int) {
        this.w = w; this.h = h
        for (large in listOf(false, true)) for (over in listOf(false, true)) {
            RuntimeEnvironment.setFontScale(if (large) 1.3f else 1f); fill(); HomeState.at = "Saltmarsh"; HomeState.menuOver = over
            Model.home(games().map { if (it.id != "Saltmarsh") it else HomeGame(it.id, it.name, it.state, it.kind, it.percent, it.failed, it.used, it.playedMs, it.found, true, it.actions, it.added, it.minutes) }, false, true, listOf("/storage/games"), false, null)
            shot("xmenu-building-$form${if (large) "-large" else ""}${if (over) "-over" else ""}", w = w, h = h, before = { drawn(); keys.x!!.invoke() }, look = { v -> println("STATE BUILDING $form $large $over ${Room.cut(v)} ${Room.texts(v).takeLast(9)}"); keys.x!!.invoke() }) { HomeScreen(home) { keys = it } }
        }
        HomeState.menuOver = false
    }
    @Test fun buildingWide() = building("wide", 1245, 700)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun buildingClassic() = building("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun buildingSquare() = building("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun buildingSideways() = building("low", 1170, 540)

    /** It stands in its place from the first picture on. */
    @Test fun firstPicture() {
        fill(); HomeState.at = "Copper Tides"
        shot("xmenu-first", keep = false, look = { v ->
            keys.x!!.invoke(); var first: Float? = null
            repeat(40) { settle(8); v.draw(Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))); HomeState.menuEnds?.let { e -> if (first == null) first = e; assertEquals("picture $it", first!!, e, 0f) } }
            assertNotNull(first)
        }) { HomeScreen(home) { keys = it } }
    }

    /** Opened with a finger nothing is lit; a tap on a hint, lit or not, and one beside the menu only close it. */
    @Test fun byFinger() {
        fill(); HomeState.at = "Lanternfall"
        shot("xmenu-finger", keep = false, look = { v ->
            for (word in listOf("X", "Y", "Options")) {
                keys.x!!.invoke(); frames(v); assertNotNull(HomeState.options); val was = Model.favorites.toList()
                val at = if (word == "X") OptionsHint.at!!.center.let { it.x to it.y } else Room.called(v, word)?.let { it.centerX() to it.centerY() } ?: OptionsHint.at!!.let { it.right - 8 to it.center.y }
                Room.finger(v, at.first, at.second) { settle(60) }; frames(v)
                assertNull("$word closes it", HomeState.options); assertEquals("and does nothing else", was, Model.favorites.toList())
            }
        }) { HomeScreen(home) { keys = it } }
    }
}
