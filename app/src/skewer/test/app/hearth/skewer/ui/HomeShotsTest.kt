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
    @Test fun home() { fill(); shot("up-home", w = 616, h = 1245) { HomeScreen(home) {} } }
    @Test fun list() { fill(); view(1); shot("up-list", w = 616, h = 1245) { HomeScreen(home) {} } }
    @Test fun showcase() { fill(); view(2); shot("up-showcase", w = 616, h = 1245) { HomeScreen(home) {} } }
    @Test fun options() { fill(); view(2); shot("up-options", w = 616, h = 1245, before = { HomeState.options = Model.games.first { it.id == "Lanternfall" } }) { HomeScreen(home) {} } }
    @Test fun setup() { shot("up-setup-1", w = 616, h = 1245) { SetupScreen(SetupShotsTest.facts(false), {}, 0) }; shot("up-setup-2", w = 616, h = 1245) { SetupScreen(SetupShotsTest.facts(true), {}, 1) } }
    @Test fun game() { fill(); shot("up-game", w = 616, h = 1245) { GameScreen(GameShotsTest.facts("Lanternfall")) {} } }
    @Test fun build() { fill(); shot("up-build", w = 616, h = 1245) { BuildScreen(GameShotsTest.build()) {} } }
}
