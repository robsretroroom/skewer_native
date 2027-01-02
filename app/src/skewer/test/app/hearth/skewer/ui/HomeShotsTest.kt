package app.hearth.skewer.ui

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import app.hearth.skewer.firelight.FireMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class HomeShotsTest : Shots() {
    @Test fun home() { fill(); shot("home") { HomeScreen(home) {} } }
    @Test fun light() { fill(); shot("home-light", FireMode.Light) { HomeScreen(home) {} } }
    @Test fun amoled() { fill(); HomeState.tab = "build"; shot("home-build-amoled", FireMode.Amoled) { HomeScreen(home) {} } }
    @Test fun list() { fill(); view(1); shot("home-list") { HomeScreen(home) {} } }
    @Test fun build() { fill(); HomeState.tab = "build"; shot("home-build") { HomeScreen(home) {} }; fill(); HomeState.tab = "build"; view(2); shot("home-showcase-build") { HomeScreen(home) {} }; fill(); HomeState.tab = "build"; view(1); shot("home-list-build") { HomeScreen(home) {} } }
    /** B on the library asks for a second press; the second one closes, a late one asks again. */
    @Test fun close() {
        Closing.forget(); fill(); shot("home-close", before = { Closing.pressed(android.view.KeyEvent.KEYCODE_BUTTON_B); Closing.back(activity) }) { HomeScreen(home) {} }
        org.junit.Assert.assertFalse(activity.isFinishing)
        fill(); shot("home-close-touch", before = { Closing.pressed(android.view.KeyEvent.KEYCODE_BACK); Closing.back(activity) }) { HomeScreen(home) {} }
        Closing.asked = 0L
        Closing.back(activity); org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(3500)); Closing.back(activity)
        org.junit.Assert.assertFalse(activity.isFinishing)
        // the second B closes only once it is let go, and not when Android takes it away or another app is in front by then
        for (gone in listOf({ Closing.released(true) }, { Closing.forget(); Closing.released(false) })) {
            Closing.pressed(android.view.KeyEvent.KEYCODE_BUTTON_B); if (Closing.asked == 0L) { Closing.back(activity); Closing.released(false); Closing.pressed(android.view.KeyEvent.KEYCODE_BUTTON_B) }
            Closing.back(activity); org.junit.Assert.assertFalse("while it is down", activity.isFinishing); gone(); org.junit.Assert.assertFalse(activity.isFinishing); Closing.asked = 0L
        }
        Closing.released(false); org.junit.Assert.assertFalse("a B that went down elsewhere", activity.isFinishing)
        for (i in 0..1) { Closing.pressed(android.view.KeyEvent.KEYCODE_BUTTON_B); Closing.back(activity); org.junit.Assert.assertFalse(activity.isFinishing); Closing.released(false) }
        org.junit.Assert.assertTrue(activity.isFinishing)
    }
    @Test fun showcase() { fill(); view(2); shot("home-showcase") { HomeScreen(home) {} } }
    @Test fun next() { fill(); view(2); HomeState.at = "Dustline Rally: Championship Edition"; shot("home-showcase-next") { HomeScreen(home) {} } }
    @Test fun showLight() { fill(); view(2); shot("home-showcase-light", FireMode.Light) { HomeScreen(home) {} } }
    @Test fun choice() { fill(); shot("home-view-choice", before = { chooseView(activity, null) }) { Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) {} } }
    @Test fun empty() { fill(); Model.home(emptyList(), false, true, listOf("/storage/games"), true, null); shot("home-empty") { HomeScreen(home) {} } }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class MenuShotsTest : Shots() {
    @Test fun options() { fill(); HomeState.at = "Bramble & Bone"; shot("home-options", before = { HomeState.options = Model.games.first { it.id == "Bramble & Bone" } }) { HomeScreen(home) {} } }
    /** The Start menu's first rows, in every view; "View" opens its window there, also in Showcase. Without a controller "Menu" is in the bar on every shape of screen, and no "View". */
    private fun walk(w: Int, h: Int) {
        for (v in 0..2) {
            fill(); view(v); HomeState.start = true
            shot("view-$v", w = w, h = h, keep = false, look = { x ->
                val words = Room.texts(x); val at = words.indexOf("Settings")
                org.junit.Assert.assertTrue("the rows: $words", at >= 0 && "View" in words.drop(at + 1).take(2)); org.junit.Assert.assertTrue(words.indexOf("Sort by") > words.indexOf("View")); org.junit.Assert.assertTrue(words.indexOf("Look for new games") > words.indexOf("Sort by"))
                org.junit.Assert.assertEquals("it says the view of now", listOf("Grid", "List", "Showcase")[v], words[words.indexOf("View") + 1])
                org.junit.Assert.assertTrue(Room.press(x, "View")); settle(800); x.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(x.width, x.height, android.graphics.Bitmap.Config.ARGB_8888)))
                val open = Room.texts(x)
                org.junit.Assert.assertTrue("the window: $open", listOf("Covers with their names", "One line for each game", "One row of covers over the game's picture").let { l -> l.all { it in open } && l.map { open.indexOf(it) } == l.map { open.indexOf(it) }.sorted() })
                org.junit.Assert.assertFalse("without buttons", "Close" in open); org.junit.Assert.assertEquals("the focus starts on the view of now", listOf("Grid", "List", "Showcase")[v], Popups.top(activity)!!.at)
                org.junit.Assert.assertTrue(Room.press(x, listOf("List", "Showcase", "Grid")[v])); settle(600)
                org.junit.Assert.assertNull("choosing closes it", Popups.top(activity)); org.junit.Assert.assertEquals((v + 1) % 3, app.hearth.skewer.SkewerLook.view(activity))
                Popups.open.clear()
            }) { Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) {} }
            HomeState.start = false
            fill(); view(v); Hand.touched()
            shot("view-touch-$v", w = w, h = h, keep = false, look = { x ->
                org.junit.Assert.assertFalse("no View in the bar", Room.texts(x, x.height * 0.85f).contains("View") || Room.labels(x).contains("View"))
                org.junit.Assert.assertTrue("Menu in the bar: ${Room.labels(x)} ${Room.texts(x, x.height * 0.85f)}", Room.tap(x, "Menu", x.height * 0.7f) { settle(80) }); settle(600)
                org.junit.Assert.assertTrue("it opens the Start menu", HomeState.start); org.junit.Assert.assertTrue("with its title", "Menu" in Room.texts(x))
            }) { HomeScreen(home) {} }
            HomeState.start = false
        }
    }
    @Test fun viewWide() = walk(1245, 700)
    @Test @Config(qualifiers = "w740dp-h360dp-land-hdpi") fun viewSmall() = walk(1110, 540)
    @Test @Config(qualifiers = "w600dp-h340dp-land-hdpi") fun viewNarrow() = walk(900, 510)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun viewUpright() = walk(616, 1245)
    @Test fun start() { fill(); shot("home-start", before = { HomeState.start = true }) { HomeScreen(home) {} } }
    @Test fun search() { fill(); HomeState.search = true; shot("home-search") { HomeScreen(home) {} } }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w411dp-h830dp-port-hdpi")
class UprightShotsTest : Shots() {
    private fun item(k: Int, t: String, l: String = "", more: PageItem.() -> Unit = {}) = PageItem(k, t, l, android.view.View(activity)).apply(more)
    @Test fun changes() { val host = Popup(activity, { PopupFacts(CHANGES, emptyList(), emptyList(), -1) }) {}
        fun one(v: String, s: String, d: String, vararg n: String) = dev.peanuts.ui.SkewerChanges.One(v, s, d, n.map { arrayOf("point", it) })
        shot("up-changes", w = 616, h = 1245) { ChangesPage(host, {}, listOf(one("0.2.3.11", "now", "", "Every screen follows the new boards.", "Starting a game shows the skewer in the fire, also while shaders are prepared."), one("0.2.3.10", "", "24 December", "Smaller fixes."), one("0.2.3.9", "", "23 December", "Smaller fixes."))) }; println("STATE UPFOCUS ${RowsState.focused} held ${RowsState.held} who ${Focused.who} touch ${activity.window.decorView.isInTouchMode}") }
    @Test fun figure() { val l = listOf(item(PageItem.TEXT, "name:Lamplighter"), item(PageItem.TEXT, "kind:Lanternfall series"), item(PageItem.TEXT, "figure:0"), item(PageItem.HEAD, "In Lanternfall"), item(PageItem.TEXT, "Lights a second lamp in the harbor."), item(PageItem.HEAD, "Yours"), item(PageItem.TEXT, "Imported from lamplighter.bin. Placed 3 times in this game."), item(PageItem.BUTTON, "Reset game data"), item(PageItem.BUTTON, "Remove from yours"))
        shot("up-amiibo-one", w = 616, h = 1245) { DeepPage(RowsFacts("popup", FIGURE, FIGURE, "", emptyList(), {}, {}, { l }), {}) } }
    /** Held upright: a finger gets Android's keyboard, a button the app's own keys. */
    @Test fun search() {
        fill(); HomeState.search = true
        Hand.touched(); shot("up-search-finger", w = 616, h = 1245) { HomeScreen(home) {} }
        Hand.pressed(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_DOWN)); org.junit.Assert.assertFalse(Hand.touch)
        shot("up-search-pad", w = 616, h = 1245) { HomeScreen(home) {} }
        HomeState.search = false
    }
    @Test fun home() { fill(); shot("up-home", w = 616, h = 1245) { HomeScreen(home) {} } }
    @Test fun list() { fill(); view(1); shot("up-list", w = 616, h = 1245) { HomeScreen(home) {} } }
    @Test fun showcase() { fill(); view(2); shot("up-showcase", w = 616, h = 1245) { HomeScreen(home) {} } }
    @Test fun options() { fill(); view(2); shot("up-options", w = 616, h = 1245, before = { HomeState.options = Model.games.first { it.id == "Lanternfall" } }) { HomeScreen(home) {} } }
    @Test fun setupHearth() {
        val p = app.hearth.skewer.SkewerLook.prefs(activity)
        p.edit().putString("hearth_mode", "dark").putString("hearth_confirm", "bottom").commit()
        shot("up-setup-hearth-all", w = 616, h = 1245) { SetupScreen(SetupFacts(true, true, false, true, null, listOf("/storage/emulated/0/Games"), 14, null, false, {}, {}, {}, {}, {}, "/storage/emulated/0/Hearth/Roms/switch", {}, {}, "about 4 hours", {}).also { it.hearthFound = 3 }, {}, 0) }
        shot("up-setup-backup", w = 616, h = 1245) { SetupScreen(SetupShotsTest.facts(true).also { it.backup = SetupBackup("26 Dec 2026, 18:04", false) {} }, {}, 0) }
        shot("up-setup-look", w = 616, h = 1245) { SetupScreen(SetupShotsTest.facts(true), {}, 3) }
        p.edit().clear().commit()
    }
    @Test fun textLines() = shot("up-text-lines", w = 616, h = 1245) { TextEntry("Extra environment", "DM_ONE=1\nDM_TWO=/storage/emulated/0/Skewer/fonts/a-long-name-of-a-file.ttf\nDM_THREE=", {}, {}, {}, "DM_WATCH_STALL=25") }
    @Test fun setup() { shot("up-setup-1", w = 616, h = 1245) { SetupScreen(SetupShotsTest.facts(false), {}, 0) }; shot("up-setup-2", w = 616, h = 1245) { SetupScreen(SetupShotsTest.facts(true), {}, 1) } }
    @Test fun selftest() = shot("up-selftest", w = 616, h = 1245) { Selftest.Page("PASS (return code 0)\nBack", {}, {}, {}, {}, {}) }
    @Test fun game() { fill(); shot("up-game", w = 616, h = 1245) { GameScreen(GameShotsTest.facts("Lanternfall")) {} } }
    @Test fun build() { fill(); shot("up-build", w = 616, h = 1245) { BuildScreen(GameShotsTest.build()) {} } }
}
