package app.hearth.skewer.ui

import android.view.View
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.SkewerLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The menus as the guide has them for every app: which rows, in which order, and with which icons. On every shape of screen, by touch and with a controller, also with large letters. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class MenusTest : Shots() {
    private val a = object : GameActions { override fun page(area: String?) {}; override fun start() {}; override fun builds() {}; override fun focused() {} }
    private fun game(kind: Int, listed: Boolean) = HomeGame("Lanternfall", "Lanternfall", "", kind, if (kind == 2) 40 else -1, false, 1, 0, null, listed, a)
    private fun rows(kind: Int, listed: Boolean, leads: Boolean) = menuRows(game(kind, listed), leads) {}.map { it.label }

    @Test fun ofAGame() {
        fill()
        val rest = listOf("Mods and cheats", "Saves", "Picture and speed")
        assertEquals(listOf("Play", "Favorite") + rest + listOf("Build again", "Remove from list\u2026"), rows(0, true, true))
        assertEquals(listOf("Play", "Game page", "Favorite") + rest + listOf("Build again", "Remove from list\u2026"), rows(0, true, false))
        assertEquals(listOf("Show the build", "Game page", "Favorite") + rest + "Remove from list\u2026", rows(2, true, false))
        assertEquals(listOf("Show the build", "Game page", "Favorite"), rows(2, false, false))
        assertEquals(listOf("Build", "Favorite"), rows(1, false, true)); assertEquals(listOf("Favorite"), rows(3, false, true))
        val i = app.hearth.skewer.firelight.FireIcons
        val icons = menuRows(game(0, true), false) {}.associate { it.label to it.icon }
        for ((k, v) in mapOf("Play" to i.play, "Game page" to i.page, "Favorite" to i.star, "Mods and cheats" to areaIcon("mods"), "Saves" to areaIcon("saves"), "Picture and speed" to areaIcon("graphics"), "Build again" to SkewerIcons.kit, "Remove from list\u2026" to i.close)) assertEquals(k, v, icons[k])
    }

    private var keys = Keys()
    @org.junit.Before fun first() = keysOnly()   // before the window is made
    private fun letters(on: Boolean, run: () -> Unit) { RuntimeEnvironment.setFontScale(if (on) 1.3f else 1f); try { run() } finally { RuntimeEnvironment.setFontScale(1f) } }
    private fun whole(what: String, v: View, rows: List<String>) { val cut = Room.cut(v); assertEquals("$what: nothing is cut", emptyList<String>(), rows.filter { it in cut }) }

    /** Start: what belongs to the library and the app. No "Sort by" on Recent; "Build all" only held upright, while a game isn't built. */
    private fun start(form: String, w: Int, h: Int, mode: FireMode = FireMode.Dark) {
        for (large in listOf(false, true)) for (tab in listOf("all", "recent")) letters(large) {
            fill(); HomeState.tab = tab; HomeState.start = true
            shot("menu-start-$form", mode, w, h, keep = tab == "all" && !large, look = { v ->
                val want = listOfNotNull("Settings", "View", if (tab == "recent") null else "Sort by", "Look for new games", if (h > w) "Build all" else null)
                val said = Room.texts(v).dropWhile { it != "Menu" }.drop(1).filter { it !in listOf("Grid", "A to Z") }
                assertEquals("$form, $tab, large $large", want, said.dropWhile { it != "Settings" }.take(want.size)); assertFalse("$said", "Theme" in said || "Interface sounds" in said || "Game folder" in said)
                whole(form, v, want)
            }) { HomeScreen(home) {} }
            HomeState.start = false
        }
        fill(); Model.home(games().filter { it.kind == 0 }, false, true, listOf("/storage/games"), false, null); HomeState.start = true
        shot("menu-start", mode, w, h, keep = false, look = { v -> assertFalse("everything is built", "Build all" in Room.texts(v)) }) { HomeScreen(home) {} }
        HomeState.start = false
    }
    @Test fun startWide() { start("light", 1245, 700, FireMode.Light); start("amoled", 1245, 700, FireMode.Amoled) }
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun startClassic() = start("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun startSquare() = start("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun startSideways() = start("low", 1170, 540)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun startUpright() = start("up", 616, 1245)

    /** X on a game with "Open game page first" off, the longest menu: it ends above the bar, its first row has the focus, and nothing is cut, also with large letters. */
    private fun game(form: String, w: Int, h: Int, mode: FireMode = FireMode.Dark) {
        for (large in listOf(false, true)) letters(large) {
            fill(); SkewerLook.prefs(activity).edit().putBoolean("game_page_first", false).commit(); HomeState.at = "Copper Tides"
            shot("menu-game-$form", mode, w, h, before = { HomeState.options = Model.games.first { it.id == "Copper Tides" } }, keep = !large, look = { v ->
                val rows = listOf("Play", "Game page", "Favorite", "Mods and cheats", "Saves", "Picture and speed", "Build again", "Remove from list\u2026")
                val said = Room.texts(v); assertEquals(form, rows, said.drop(said.lastIndexOf("Game page") - 1).filter { it in rows })
                whole(form, v, rows)
                val bar = v.height - 56 * 1.5f * app.hearth.skewer.SkewerScale.of(activity)
                assertTrue("$form: the focus on the first row: ${Focused.bounds}", Focused.bounds!!.let { b -> Room.box(v, "Play")?.let { r -> r.centerY() in b.top..b.bottom && b.bottom <= bar } == true })
            }) { HomeScreen(home) {} }
            HomeState.options = null
        }
        SkewerLook.prefs(activity).edit().clear().commit()
    }
    @Test fun gameWide() { game("wide", 1245, 700); game("light", 1245, 700, FireMode.Light); game("amoled", 1245, 700, FireMode.Amoled) }
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun gameClassic() = game("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun gameSquare() = game("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun gameSideways() = game("low", 1170, 540)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun gameUpright() = game("up", 616, 1245)

    private val tiles = listOf("graphics" to "Picture and speed", "mods" to "Mods and cheats", "companion" to "Companion", "saves" to "Saves", "options" to "Game options", "controls" to "Controls", "build" to "Build", "files" to "Storage", "help" to "Help", "advanced" to "Advanced").map { GameTile(it.first, it.second, "") }
    /** X on the game's page: sideways only what has no tile and no button there, worked out from the tiles that show; held upright everything. */
    private fun page(form: String, w: Int, h: Int, mode: FireMode = FireMode.Dark) {
        fun open(name: String, t: List<GameTile>, want: List<String>, keep: Boolean) {
            fill(); shot(name, mode, w, h, keep = keep, before = { keys.x!!.invoke() }, look = { v ->
                val said = Room.texts(v); assertEquals(form, want, said.drop(said.lastIndexOf(want[0])).filter { it in want }); whole(form, v, want)
                if (h < w) assertEquals("$form: nothing else", want.size, said.drop(said.lastIndexOf(want[0])).count { x -> x in tiles.map { it.label } || x in want })
            }) { GameScreen(GameShotsTest.facts("Lanternfall", tiles = t)) { keys = it } }
        }
        if (h > w) open("menu-page-$form", tiles, listOf("Play", "Favorite", "Mods and cheats", "Saves", "Picture and speed", "Game options", "Controls", "Companion", "Build again", "Advanced", "Help", "Remove from list\u2026"), true)
        else { open("menu-page-$form", tiles, listOf("Remove from list\u2026"), true); open("page", tiles.filter { it.key != "controls" && it.key != "help" }, listOf("Controls", "Help", "Remove from list\u2026"), false) }
    }
    @Test fun pageWide() { page("wide", 1245, 700); page("light", 1245, 700, FireMode.Light); page("amoled", 1245, 700, FireMode.Amoled)
        // nothing is left: no X, no hint, no button
        fill(); shot("page", keep = false, look = { v -> assertEquals(null, keys.x); assertFalse("${Room.labels(v)}", Room.labels(v).any { it == "Options" || it.endsWith(", Options") }) }) { GameScreen(GameShotsTest.facts("Echo Harbor", "Build", tiles = tiles)) { keys = it } }
    }
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun pageClassic() = page("43", 960, 720)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun pageUpright() = page("up", 616, 1245)

    /** Favorites and Recent without a game, in the words of every app. */
    private fun none(form: String, w: Int, h: Int, touch: Boolean) {
        for ((tab, title, text) in listOf(Triple("favorites", "No favorites yet", if (touch) "Hold a game, then tap Favorite." else "Press Y on a game to add it."), Triple("recent", "Nothing played yet", "Games you play show up here."))) {
            fill(); Model.favorites.clear(); Model.home(games().map { HomeGame(it.id, it.name, it.state, it.kind, -1, false, 0, 0, null, it.listed, a) }, false, true, listOf("/storage/games"), false, null); HomeState.tab = tab
            shot("none-$tab-$form", w = w, h = h, look = { v -> assertTrue("${Room.texts(v)}", title in Room.texts(v) && text in Room.texts(v)) }) { HomeScreen(home) {} }
        }
        HomeState.tab = "all"
    }
    @Test fun noneWide() = none("wide", 1245, 700, false)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun noneUpright() = none("up", 616, 1245, true)

    /** On a square screen the results stand below the keys; R1 leads there. With Android's keyboard the box says where the results come. */
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun searchSquare() {
        fill(); FireUsed.set(true); HomeState.words = "g"; HomeState.search = true
        shot("search-square", w = 720, h = 720, look = { v ->
            val key = Room.box(v, "M") ?: Room.box(v, "m")!!; val hit = Room.box(v, "Glasswing")!!; assertTrue("below the keys: $key $hit", hit.top > key.bottom)
            keys.r1!!.invoke(); repeat(3) { settle(200); v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(720, 720, android.graphics.Bitmap.Config.ARGB_8888))) }
            assertTrue("on a result: ${Focused.bounds} $hit", Focused.bounds!!.top > key.bottom)
        }) { HomeScreen(home) { keys = it } }
        fill(); HomeState.search = true
        shot("search-square-empty", w = 720, h = 720, look = { v -> assertTrue("${Room.texts(v)}", "Pick letters above. Results show up here." in Room.texts(v)) }) { HomeScreen(home) {} }
        HomeState.search = false; HomeState.words = ""; FireUsed.set(false)
    }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun searchFinger() {
        fill(); Hand.touched(); HomeState.search = true
        shot("search", w = 616, h = 1245, keep = false, look = { v -> assertTrue("${Room.texts(v)}", "Type above. Results show up here." in Room.texts(v)) }) { HomeScreen(home) {} }
        HomeState.search = false
    }

    /** A window opened by a finger: a tap on its hint "A" presses only what has the focus in it, never the page behind. And a hint with two keys: each does its own. */
    @Test fun hintsByTouch() {
        fill(); var shut = 0; var started = 0
        val g = object : GameActions { override fun page(area: String?) { started++ }; override fun start() { started++ }; override fun builds() {}; override fun focused() {} }
        Model.home(games().map { HomeGame(it.id, it.name, it.state, 0, -1, false, it.used, 0, null, true, g) }, false, true, listOf("/storage/games"), false, null)
        shot("hints", keep = false, look = { v ->
            fun frame() { repeat(3) { settle(200); v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(1245, 700, android.graphics.Bitmap.Config.ARGB_8888))) } }
            assertTrue("the page has the focus", Focused.click != null)
            Popups.open(Popup(activity, { PopupFacts("A question", listOf(PageItem(PageItem.TEXT, "Really?", "", v)), listOf(PopupButton("Cancel", false, true, false) { shut++ }, PopupButton("Yes", true, true, false) { shut++ }), -1) }) {})
            frame(); assertTrue("${Room.labels(v)}", Room.tap(v, "Select") { settle(80) }); frame()
            assertEquals("nothing behind the window", 0, started)
            Popups.open.clear(); frame()
        }) { androidx.compose.foundation.layout.Box { Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) {} } }
        Popups.open.clear()
    }
}

/** The tour of the library on every shape of screen: what each card has, that Start only ends it, and that it never covers what it points at, but for "One game" on a square screen: Paul chose the usual card there, over the cover's upper part. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class TourFormsTest : Shots() {
    @org.junit.Before fun first() = keysOnly()   // before the window is made
    private fun tour(w: Int, h: Int, form: String) {
        var keys = Keys()
        for (pad in listOf(true, false)) for (games in listOf(true, false)) for (large in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setFontScale(large)
            try { for (i in 0 until SkewerTour.steps(games, !pad, !pad) {}.size) {
                fill(); SkewerLook.controller(activity, (if (pad) app.hearth.skewer.firelight.FireControllerMode.On else app.hearth.skewer.firelight.FireControllerMode.Off).ordinal); FireUsed.set(pad)
                if (!games) Model.home(emptyList(), false, true, listOf("/storage/games"), false, null)
                tourSpots.clear(); tourParts.clear()
                val what = "$form, ${if (pad) "controller" else "touch"}, games $games, letters $large, card ${i + 1}"
                shot((if (large > 1f) "dev-letters-" else "") + "tour-$form-${i + 1}" + if (pad) "" else "-touch", w = w, h = h, keep = (i == 4 || i == 2 && form == "square") && games && (large == 1f || i == 2) && form != "wide", before = { SkewerTour.at = i; SkewerTour.on = true }, look = { v ->
                    val steps = SkewerTour.steps(games, false, false) {}; val last = i == steps.lastIndex; val ends = last && games
                    val said = Room.labels(v); val one = 1.5f * app.hearth.skewer.SkewerScale.of(activity); val bar = v.height - 56 * one
                    val hint = "Start, Skip tour" in said; val button = Room.box(v, "Skip tour", bar)
                    assertEquals("$what: $said", !ends, hint || button != null); assertFalse("$what: never both", hint && button != null)
                    if (pad) assertEquals("$what: the hint", !ends, hint)
                    if (hint && !last) assertTrue("$what: $said", "A, Next" in said)
                    val count = Room.box(v, "${i + 1} OF ${steps.size}")!!; val next = Room.box(v, steps[i].next, bar)!!
                    val card = android.graphics.RectF(count.left - 22 * one, count.top - 22 * one, next.right + 22 * one, next.bottom + 22 * one)
                    assertTrue("$what: on the screen, $card of $w x $h", card.left >= 0 && card.top >= 0 && card.right <= w + 1 && card.bottom <= h)
                    tourSpots[steps[i].target]?.let { t ->
                        // no card covers what it marks, and what it marks shows whole. A game on a square screen: the card keeps its full width with the usual letters
                        if (form == "square" && steps[i].target == "game") {
                            if (large == 1f) assertEquals("$what: as wide as every card", minOf(400f * one, w - 32 * one), card.width(), 2f)
                            assertTrue("$what: the whole game, $t", t.top >= 0 && t.bottom <= v.height - (if (pad) 56 else 82) * one + 1)
                            assertTrue("$what: short words: ${Room.texts(v)}", Room.texts(v).any { it == if (v.isInTouchMode) "Tap it for its page, hold it for its options." else "A opens its page, X its options, Y makes it a favorite." })
                        }
                        assertFalse("$what: the card $card covers $t", card.left < t.right - 1 && card.right > t.left + 1 && card.top < t.bottom - 1 && card.bottom > t.top + 1) }
                    assertEquals("$what: nothing is cut", emptyList<String>(), listOf(steps[i].title, steps[i].next, "Back", "Skip tour").filter { it in Room.cut(v) })
                    if (i > 0) { keys.b!!.invoke(); settle(300); assertEquals(what, i - 1, SkewerTour.at) }
                    keys.start!!.invoke(); settle(300); assertFalse("$what: Start ends it, also after going back a card", SkewerTour.on); assertFalse("$what: and opens nothing", HomeState.start)
                }) { HomeScreen(home) { keys = it } }
                SkewerTour.on = false; HomeState.start = false
            } } finally { RuntimeEnvironment.setFontScale(1f) }
        }
        FireUsed.set(false); SkewerLook.prefs(activity).edit().clear().commit()
    }
    @Test fun wide() = tour(1245, 700, "wide")
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classic() = tour(960, 720, "43")
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() = tour(720, 720, "square")
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sideways() = tour(1170, 540, "low")
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun upright() = tour(540, 1170, "up")
}

/** The quick menu's tour over a game: Start ends it once it comes up again, so the game never sees that press, also after going back a card. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class MenuTourStartTest : Shots() {
    @Test fun start() {
        keysOnly(); SkewerLook.controller(activity, app.hearth.skewer.firelight.FireControllerMode.On.ordinal)
        dev.peanuts.ui.Themes.apply(activity); app.hearth.skewer.SkewerMenuLook.load(activity)
        dev.peanuts.ingame.Pop.keys = java.util.function.IntFunction { intArrayOf(android.view.KeyEvent.KEYCODE_BUTTON_A, android.view.KeyEvent.KEYCODE_BUTTON_B) }
        for (back in listOf(false, true)) {
            var opened = 0; var closed = 0
            MenuTour.start(activity, object : MenuTour.Host { override fun open() { opened++ }; override fun close() { closed++ }; override fun spot(name: String): android.graphics.Rect? = null })
            settle(600)
            val d = org.robolectric.shadows.ShadowDialog.getLatestDialog()
            fun key(code: Int, up: Boolean = true) { d.dispatchKeyEvent(android.view.KeyEvent(0, code)); if (up) d.dispatchKeyEvent(android.view.KeyEvent(1, code)); settle(400) }
            if (back) { key(android.view.KeyEvent.KEYCODE_BUTTON_A); key(android.view.KeyEvent.KEYCODE_BUTTON_B) }
            key(android.view.KeyEvent.KEYCODE_BUTTON_START, up = false); assertTrue("while it is down the tour keeps it", d.isShowing)
            d.dispatchKeyEvent(android.view.KeyEvent(1, android.view.KeyEvent.KEYCODE_BUTTON_START)); settle(400)
            assertFalse("then it ends, back $back, opened $opened", d.isShowing); assertTrue(MenuTour.seen(activity)); MenuTour.seen(activity, false)
        }
    }
}
