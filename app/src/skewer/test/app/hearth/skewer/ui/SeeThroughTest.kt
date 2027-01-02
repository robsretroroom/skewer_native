package app.hearth.skewer.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireControllerMode
import app.hearth.skewer.firelight.FireMode
import dev.peanuts.controllers.SkewerPads
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "See-through menus": what is glass with the switch on, and that everything else, AMOLED and the switch off are solid. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SeeThroughTest : Shots() {
    @Before fun pad() { keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal) }
    @After fun clean() { HomeState.start = false; HomeState.options = null; Popups.open.clear(); SkewerLook.prefs(activity).edit().clear().commit() }

    private fun seen(name: String, mode: FireMode, on: Boolean, keep: Boolean, open: () -> Unit): Bitmap {
        fill(); HomeState.at = "Copper Tides"; SkewerLook.prefs(activity).edit().putBoolean("see_through", on).commit(); solid()
        var b: Bitmap? = null
        shot("glass-$name-${mode.name.lowercase()}-${if (on) "on" else "off"}", mode, keep = keep, before = { glass(); open() }, look = { v -> b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) } }) {
            Box { Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) {} }
        }
        HomeState.start = false; HomeState.options = null; Popups.open.clear(); solid()
        return b!!
    }
    private fun facts(title: String, vararg rows: String, text: String? = null, button: String? = null, several: Boolean = false): Popup {
        val v = View(activity)
        val f = PopupFacts(title, listOfNotNull(text?.let { PageItem(PageItem.TEXT, it, "", v) }) + rows.map { PageItem(PageItem.ROW, it, "", v).also { r -> if (several) r.picked = true } }, listOfNotNull(button?.let { PopupButton(it, true, true, false) {} }), -1).also { it.several = several }
        return Popup(activity, { f }) {}
    }

    @Test fun surfaces() {
        val glass: Map<String, () -> Unit> = mapOf(
            "startmenu" to { HomeState.start = true }, "options" to { HomeState.options = Model.games.first { it.id == "Copper Tides" } }, "view" to { chooseView(activity, null) },
            "sort" to { choose(activity, "Sort by", listOf("Last played" to "Most recent first", "A to Z" to null, "Recently added" to "Newest in the library first", "Play time" to "Most hours first"), 1) {} },
        )
        val solid: Map<String, () -> Unit> = mapOf(
            "question" to { window(activity, "Remove Lanternfall?", "It goes off the list. Its file stays where it is.", "Remove", "Cancel", true) {} }, "letter" to { ConfirmAsk.letter(activity) }, "place" to { ConfirmAsk.place(activity) },
            "backup" to { choose(activity, "Backups of Lanternfall", listOf("Today" to null, "Yesterday" to null), -1) {} }, "several" to { Popups.open(facts("DLC that goes in", "One", "Two", button = "Done", several = true)) },
            "text" to { Popups.open(facts("Firmware", "Choose a folder", "Choose a zip", text = "It comes from your own console.")) },
            "behind" to { Popups.open(facts("A window", "One", button = "Done")); choose(activity, "Which one", listOf("One" to null, "Two" to null), 0) {} },
        )
        for (mode in listOf(FireMode.Dark, FireMode.Light, FireMode.Amoled)) {
            for ((n, open) in glass) { val off = seen(n, mode, false, true, open); val on = seen(n, mode, true, true, open); assertEquals("$n on $mode with the switch on", mode != FireMode.Amoled, !on.sameAs(off)) }
            for ((n, open) in solid) assertTrue("$n stays solid on $mode", seen(n, mode, true, n == "question" && mode != FireMode.Amoled, open).sameAs(seen(n, mode, false, false, open)))
        }
    }

    /** A list, a solid window from it, and back to the list: the same still of the page all the time. */
    @Test fun afterAWindow() {
        SkewerLook.prefs(activity).edit().putBoolean("see_through", true).commit(); fill()
        shot("glass-kept", keep = false, before = { glass(); choose(activity, "Sort by", listOf("One" to null, "Two" to null), 0) {} }, look = { v ->
            fun now() = repeat(4) { settle(200); v.draw(Canvas(Bitmap.createBitmap(1245, 700, Bitmap.Config.ARGB_8888))) }
            fun picture() = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { now(); v.draw(Canvas(it)) }
            val first = picture(); val list = Popups.open.last()
            Popups.closed(list); val p = facts("A window", text = "It says something.", button = "Close"); Popups.open(p); now(); assertFalse(first.sameAs(picture())); Popups.closed(p)
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(1))
            choose(activity, "Sort by", listOf("One" to null, "Two" to null), 0) {}; assertTrue("the list again, over the same page", first.sameAs(picture()))
        }) { Box { Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) {} } }
    }

    // ---- Where is that button?

    private fun answer(i: Int) { val p = Popups.open.last(); assertEquals("Where is that button?", p.read.get().title); p.read.get().items[i].act!!.run(); assertTrue(Popups.open.none { it === p }) }
    private fun lit(key: String) = SkewerPads.seated(activity, "generic", null, "").getValue(key)
    private fun places() = listOf("A", "B", "X", "Y").associateWith { lit("BUTTON_$it") }
    @Test fun places4() {
        assertNull(SkewerLook.place(activity)); val before = places(); assertEquals(mapOf("A" to "south", "B" to "east", "X" to "west", "Y" to "north"), before)
        val aRight = mapOf("A" to "east", "B" to "south", "X" to "north", "Y" to "west"); val aBottom = mapOf("A" to "south", "B" to "east", "X" to "west", "Y" to "north")
        for ((b, i, want) in listOf(Triple(false, 0, aRight), Triple(true, 0, aBottom), Triple(false, 1, aBottom), Triple(true, 1, aRight))) {
            val what = "${if (b) "B" else "A"} confirms, ${if (i == 0) "right" else "bottom"}"
            SkewerLook.prefs(activity).edit().clear().putBoolean("confirm_b", b).commit()
            ConfirmAsk.place(activity); answer(i)
            assertEquals(what, want, places()); assertEquals(what, if (i == 0) "right" else "bottom", SkewerLook.place(activity)); assertEquals("$what: the answer is the chosen one", i, run { ConfirmAsk.place(activity); Popups.open.last().read.get().chosen.also { Popups.back(Popups.open.last()) } })
            SkewerLook.put(activity, "confirm_b", !b); assertEquals("$what: another button confirms, and every button stays where it is", want, places()); assertEquals(if (i == 0) "bottom" else "right", SkewerLook.place(activity))
            assertEquals("$what: the set-up counts first", "east", SkewerPads.seated(activity, "generic", null, "BUTTON_Y=east,BUTTON_A=west").getValue("BUTTON_Y"))
            assertEquals("$what: another controller's picture stays", before["A"], SkewerPads.seated(activity, "xbox", null, "").getValue("BUTTON_A"))
        }
        ConfirmAsk.place(activity); val p = Popups.open.last(); val was = places(); Popups.back(p); assertEquals("B leaves it as it was", was, places()); assertTrue(Popups.open.isEmpty())
    }

    /** The button, its letter, its place, and then the message, once. */
    @Test fun learned() {
        SkewerMessage.gone(); ConfirmAsk.learn(activity); Popups.open.last().rawKey!!.test(KeyEvent(0, KeyEvent.KEYCODE_BUTTON_A))
        val p = Popups.open.last(); assertEquals("Which letter is on that button?", p.read.get().title); assertTrue(p.solid); p.read.get().items[0].act!!.run()
        assertTrue("not yet: ${SkewerMessage.says}", SkewerMessage.says.isNullOrEmpty()); answer(0); assertEquals("Confirm button set", SkewerMessage.says); assertEquals("right", SkewerLook.place(activity)); SkewerMessage.gone()
    }

    @Test fun window() {
        for (i in listOf(-1, 1)) for (mode in listOf(FireMode.Dark, FireMode.Light, FireMode.Amoled)) {
            SkewerLook.prefs(activity).edit().clear().commit(); if (i == 1) SkewerLook.setPlace(activity, "bottom"); pad()
            ConfirmAsk.place(activity); val p = Popups.open.last()
            shot("place-${if (i < 0) "first" else "again"}-${mode.name.lowercase()}", mode, keep = i == 1 || mode == FireMode.Dark, look = { v ->
                assertEquals(if (i == 1) "Bottom" else "Right", p.at); assertEquals(emptyList<String>(), Room.cut(v)); assertEquals(listOf("Select", "Back"), Room.labels(v).filter { ", " in it }.map { it.substringAfter(", ") })
            }) { Box { PopupHost(activity) {} } }; Popups.open.clear()
        }
    }
}

/** The same window in the other shapes, with the usual letters and with large ones: both pictures whole, and nothing of it cut. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w640dp-h480dp-land-hdpi")
open class PlaceShapesTest : Shots() {
    protected open val form = "43"; protected open val w = 960; protected open val h = 720
    @After fun clean() { Popups.open.clear(); SkewerLook.prefs(activity).edit().clear().commit() }
    @Test fun place() {
        keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal)
        for (big in listOf(false, true)) {
            org.robolectric.RuntimeEnvironment.setFontScale(if (big) 1.3f else 1f)
            try {
                ConfirmAsk.place(activity)
                shot((if (big) "letters-" else "") + "place-$form", w = w, h = h, look = { v ->
                    assertEquals(emptyList<String>(), Room.cut(v)); assertEquals(emptyList<String>(), Room.squashed(v))
                    for (n in listOf("Right", "Bottom")) assertTrue("$n: ${Room.box(v, n)}", Room.box(v, n)!!.let { it.bottom <= h && it.top >= 0 && it.width() > 80 })
                }) { Box { PopupHost(activity) {} } }
            } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f); Popups.open.clear() }
        }
    }
    /** The cards of the settings with the largest letters: no word of any is cut, and the last one stands there whole once it has the focus. */
    @Test fun cards() {
        keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal)
        val all = dev.peanuts.ui.CardsTest.cards()
        for (scale in listOf(1.3f, 2f)) {
            org.robolectric.RuntimeEnvironment.setFontScale(scale); SettingsState.last = all.last().key
            try {
                shot("cards-$form-$scale", w = w, h = h, keep = scale > 1.5f, look = { v ->
                    assertEquals("$form, $scale: cut", emptyList<String>(), Room.cut(v))
                    val b = Room.box(v, all.last().title)!!; println("STATE cards $form $scale: $b"); assertTrue("$form, $scale: the last card $b", b.top >= 0 && b.bottom <= h - 58 * v.resources.displayMetrics.density * 0.9f && b.height() > 100)
                }) { SettingsScreen(all, object : SettingsActions { override fun open(key: String) {}; override fun search(words: String) = emptyList<PageItem>(); override fun back() {} }) {} }
            } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f); SettingsState.last = "" }
        }
    }
}
@Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") class PlaceSquareTest : PlaceShapesTest() { override val form = "square"; override val w = 720; override val h = 720 }
@Config(qualifiers = "w780dp-h360dp-land-hdpi") class PlaceSidewaysTest : PlaceShapesTest() { override val form = "low"; override val w = 1170; override val h = 540 }
@Config(qualifiers = "w360dp-h780dp-port-hdpi") class PlaceUprightTest : PlaceShapesTest() { override val form = "up"; override val w = 540; override val h = 1170 }
@Config(qualifiers = "w830dp-h467dp-land-hdpi") class PlaceWideTest : PlaceShapesTest() { override val form = "wide"; override val w = 1245; override val h = 700 }
