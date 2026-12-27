package app.hearth.skewer.ui

import android.graphics.Bitmap
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import app.hearth.skewer.firelight.FireMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class GameShotsTest : Shots() {
    private fun banner(id: String) {
        val f = File(File(File(activity.filesDir, "peanuts-pictures"), id.uppercase()), "banner.jpg")
        f.parentFile!!.mkdirs()
        f.outputStream().use { picture("Lanternfall", 1600, 760).compress(Bitmap.CompressFormat.JPEG, 90, it) }
    }
    @Test fun game() { fill(); banner("Lanternfall"); shot("game", before = { Thread.sleep(400) }) { GameScreen(facts("Lanternfall")) {} } }
    @Test fun plain() { fill(); shot("game-plain") { GameScreen(facts("Ashen Crown")) {} } }
    /** It cannot be built: its kit is missing on the device, or there is none. */
    @Test fun kits() { fill(); for ((n, why) in listOf("game-needs-kit" to "Ashen Crown needs a build kit first.", "game-no-kit" to "There is no build kit for this game yet.")) shot(n) { GameScreen(GameFacts("Ashen Crown", "Ashen Crown", false, null, null, why, if (n == "game-needs-kit") "Kit available" else "Not supported yet", false, null, null, null, null, listOf(GameTile("files", "Storage", "Folders, shortcut, remove from list")), {}, {})) {} } }
    /** All its areas as tiles, and a newer kit over them. */
    @Test fun all() { fill(); banner("Lanternfall"); val g = facts("Lanternfall", tiles = listOf(GameTile("graphics", "Picture and speed", "Docked, 1x, 60 fps"), GameTile("mods", "Mods and cheats", "2 on, 1 off", true), GameTile("companion", "Companion", "Map, on the bottom screen", true), GameTile("saves", "Saves", "10 in the timeline", true),
        GameTile("build", "Build", "Update 1.2.1, 1 DLC, kit 1.3", true), GameTile("files", "Storage", "Folders, shortcut, remove from list"), GameTile("options", "Game options", "Nothing set for this game"), GameTile("controls", "Controls", "As for all games"), GameTile("amiibo", "amiibo", "3 in your shelf"), GameTile("@local", "Play together", "With others on this Wi-Fi"),
        GameTile("@news", "What's new", "Kit 1.3: the harbor no longer flickers"), GameTile("help", "Help", "Log, report, play time"), GameTile("advanced", "Advanced", "For testers")))
        g.marks = "Switch 2 Edition"; g.notice = java.util.function.Supplier { GameTile("@kit", "Update kit", "1.4 is ready for this game", true) }
        shot("game-all", before = { Thread.sleep(400) }) { GameScreen(g) {} }
        // with the buttons, in a layer as in the app: over to the tiles and down to the last one
        walked(activity, g, "game-all-down", listOf(22, 22, 22) + List(14) { 20 })
    }
    @Test fun light() { fill(); shot("game-light", FireMode.Light) { GameScreen(facts("Echo Harbor", "Build", "The base file, update 1.2.1 and 1 DLC were found. About 18 min.")) {} } }

    companion object {
        /** The page in a layer of its own, [keys] pressed (19 up, 20 down, 21 left, 22 right, 96 A), and a picture of where that led. */
        fun walked(a: android.app.Activity, g: GameFacts, name: String, keys: List<Int>) { setStill();
            Walk.keys(); a.setContentView(android.widget.FrameLayout(a))
            val l = Layer(a, { "game" }) { set -> GameScreen(g, set) }
            l.attach(1); Walk.view = l.view; Walk.idle(600); l.view.requestFocusFromTouch(); Walk.idle(200)
            for (k in keys) { l.key(android.view.KeyEvent(0, k)); Walk.idle(20); l.key(android.view.KeyEvent(1, k)); Walk.idle(120) }
            Walk.idle(500); check(l.view.hasFocus()) { "$name: nothing has the focus" }; Shots.put(name, l.view); Walk.view = null
            a.setContentView(android.view.View(a))
        }
        fun facts(name: String, action: String = "Play", note: String? = null, tiles: List<GameTile>? = null) = GameFacts(
            name, name, action == "Play", action, {}, note, if (action == "Play") "Ready" else "Not built", action == "Play", if (action == "Play") "31 h" else null, if (action == "Play") "2 h ago" else null, null, if (action == "Play") "12 Dec" else null,
            tiles ?: listOf(GameTile("graphics", "Picture and speed", "Docked, 1x, 60 fps"), GameTile("mods", "Mods and cheats", "2 on, 1 off", true), GameTile("companion", "Companion", "Map, on the bottom screen", true), GameTile("saves", "Saves", "10 in the timeline", true), GameTile("build", "Build kit", "1.3, tested on your chip", true), GameTile("files", "Storage", "Build again, move, remove")),
            {}, {},
        ).apply { version = "1.2.1" }
        fun build(run: Boolean = true, copy: Float = 1f, code: Float = 1f, shaders: Float = 0.4f) = BuildFacts(
            if (run) "Saltmarsh" else null, if (run) "Saltmarsh" else "", 62, if (run) "About 7 min left" else "", if (run) copy else 0f, if (run) code else 0f, if (run) shaders else 0f, "5,880 of 14,700", "Then it finishes up and adds the companion", null,
            if (run) listOf(Waiting("Echo Harbor", "Echo Harbor", "18 min") {}, Waiting("Moth Parade", "Moth Parade", "26 min") {}, Waiting("Tin Pilgrims", "Tin Pilgrims", "11 min") {}) else emptyList(),
            if (run) Runnable {} else null, null, if (run) Runnable {} else null, null, {}, {}, {}, true, false, {}, {},
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class BuildShotsTest : Shots() {
    @Test fun build() { fill(); shot("build") { BuildScreen(GameShotsTest.build()) {} } }
    /** The cover in the ball: grey, coloured from below, done. */
    @Test fun ball() { fill(); shot("build-ball-1") { BuildScreen(GameShotsTest.build(copy = 0.5f, code = 0f, shaders = 0f)) {} }; shot("build-ball-2") { BuildScreen(GameShotsTest.build(code = 0.4f, shaders = 0f)) {} } }
    @Test fun nothing() { fill(); shot("build-none") { BuildScreen(GameShotsTest.build(false)) {} } }
    @Test fun settings() {
        val cards = listOf(SettingsCard("library", "Library", "Game folders, pictures, play time"), SettingsCard("building", "Building", "Queue, charging, build folder"), SettingsCard("graphics", "Playing", "Console mode, resolution, driver"), SettingsCard("screens", "Second screen", "Companions, stats, swap screens"), SettingsCard("mods", "Mods and cheats", "Mods tab, updates"), SettingsCard("users", "Saves", "Players, saves folder, amiibo"), SettingsCard("hearth", "Hearth", "Look, volume and game list"), SettingsCard("look", "Look and sound", "Theme, accent, sounds, animations"), SettingsCard("controls", "Controls", "Buttons, controllers, touch layout"), SettingsCard("app", "System", "Updates, keys, licences, about"))
        val none = object : SettingsActions { override fun open(key: String) {}; override fun search(words: String) = emptyList<PageItem>(); override fun back() {} }
        shot("settings") { SettingsScreen(cards, none) {} }
        shot("up-settings", w = 616, h = 1245) { SettingsScreen(cards, none) {} }
    }
}
