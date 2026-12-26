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
    @Test fun light() { fill(); shot("game-light", FireMode.Light) { GameScreen(facts("Echo Harbor", "Build", "The base file, update 1.2.1 and 1 DLC were found. About 18 min.")) {} } }

    companion object {
        fun facts(name: String, action: String = "Play", note: String? = null) = GameFacts(
            name, name, action == "Play", action, {}, note, if (action == "Play") "Ready" else "Not built", action == "Play", if (action == "Play") "31 h" else null, if (action == "Play") "2 h ago" else null, null, if (action == "Play") "12 Dec" else null,
            listOf(GameTile("graphics", "Picture and speed", "Docked, 1x, 60 fps"), GameTile("mods", "Mods and cheats", "2 on, 1 off", true), GameTile("companion", "Companion", "Map, on the bottom screen", true), GameTile("saves", "Saves", "10 in the timeline", true), GameTile("build", "Build kit", "1.3, tested on your chip", true), GameTile("files", "Storage", "Build again, move, remove")),
            {}, {},
        ).apply { version = "1.2.1" }
        fun build(run: Boolean = true) = BuildFacts(
            if (run) "Saltmarsh" else null, if (run) "Saltmarsh" else "", 62, if (run) "About 7 min left" else "", if (run) 1f else 0f, if (run) 1f else 0f, if (run) 0.4f else 0f, "5,880 of 14,700", "Then it finishes up and adds the companion", null,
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
    @Test fun nothing() { fill(); shot("build-none") { BuildScreen(GameShotsTest.build(false)) {} } }
    @Test fun settings() {
        val cards = listOf(SettingsCard("library", "Library", "Game folders, pictures, play time"), SettingsCard("building", "Building", "Queue, charging, build folder"), SettingsCard("graphics", "Playing", "Console mode, resolution, driver"), SettingsCard("screens", "Second screen", "Companions, stats, swap screens"), SettingsCard("mods", "Mods and cheats", "Mods tab, updates"), SettingsCard("users", "Saves", "Players, saves folder, amiibo"), SettingsCard("hearth", "Hearth", "Look, volume and game list"), SettingsCard("look", "Look and sound", "Theme, accent, sounds, animations"), SettingsCard("controls", "Controls", "Buttons, controllers, touch layout"), SettingsCard("app", "System", "Updates, keys, licences, about"))
        val none = object : SettingsActions { override fun open(key: String) {}; override fun search(words: String) = emptyList<PageItem>(); override fun back() {} }
        shot("settings") { SettingsScreen(cards, none) {} }
        shot("up-settings", w = 616, h = 1245) { SettingsScreen(cards, none) {} }
    }
}
