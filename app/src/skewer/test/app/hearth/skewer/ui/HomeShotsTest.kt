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
        fill(); shot("home-close", before = { Hand.pressed(android.view.KeyEvent(0, android.view.KeyEvent.KEYCODE_BUTTON_B)); Closing.back(activity) }) { HomeScreen(home) {} }
        org.junit.Assert.assertFalse(activity.isFinishing)
        fill(); shot("home-close-touch", before = { Hand.touched(); Closing.back(activity) }) { HomeScreen(home) {} }
        Closing.asked = 0L
        Closing.back(activity); org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(3500)); Closing.back(activity)
        org.junit.Assert.assertFalse(activity.isFinishing)
        Closing.back(activity); org.junit.Assert.assertTrue(activity.isFinishing)
    }
    @Test fun showcase() { fill(); view(2); shot("home-showcase") { HomeScreen(home) {} } }
    @Test fun next() { fill(); view(2); HomeState.at = "Dustline Rally: Championship Edition"; shot("home-showcase-next") { HomeScreen(home) {} } }
    @Test fun showLight() { fill(); view(2); shot("home-showcase-light", FireMode.Light) { HomeScreen(home) {} } }
    @Test fun choice() { fill(); shot("home-view-choice", before = { choose(activity, "View", listOf("Grid" to "All covers with their names", "List" to "Names, state and play time", "Showcase" to "One row of covers"), 0) {} }) { HomeScreen(home) {}; PopupHost(activity) {} } }
    @Test fun empty() { fill(); Model.home(emptyList(), false, true, listOf("/storage/games"), true, null); shot("home-empty") { HomeScreen(home) {} } }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class MenuShotsTest : Shots() {
    @Test fun options() { fill(); HomeState.at = "Bramble & Bone"; shot("home-options", before = { HomeState.options = Model.games.first { it.id == "Bramble & Bone" } }) { HomeScreen(home) {} } }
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
