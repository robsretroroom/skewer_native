package app.hearth.skewer.ui

import android.view.View
import android.widget.LinearLayout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class StartShotsTest : Shots() {
    @Test fun starting() = shot("start-game") { StartingScreen(Starting("Lanternfall").apply { skip = Runnable {}; count(1240, 2000) }) }
    @Test fun first() = shot("start-first") { StartingScreen(Starting("Lanternfall")) }
    @Test fun stopped() = shot("start-stopped") { StartingScreen(Starting("Lanternfall").apply { buttons = listOf("Start again", "Share the log", "To the library").map { it to Runnable {} }; stopped = "It closed on its own. Skewer sends nothing by itself." }) }
    @Test fun paused() = shot("paused") { PausedScreen("Lanternfall", false, {}, {}) }
    @Test fun marks() {
        val v = object : View(activity) { override fun onDraw(c: android.graphics.Canvas) { c.drawColor(0xFF2A1710.toInt()); c.scale(4f, 4f); app.hearth.skewer.SkewerLook.mark(c, 255) } }
        print("mark", v, 432, 432)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class TourShotsTest : Shots() {
    private fun card(i: Int) { fill(); shot("tour-${i + 1}", before = { SkewerTour.at = i; SkewerTour.on = true }) { HomeScreen(home) {} }; SkewerTour.on = false }
    @Test fun one() = card(0)
    @Test fun tabs() = card(1)
    @Test fun game() = card(2)
    @Test fun queue() = card(3)
    @Test fun buttons() = card(4)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class RowsShotsTest : Shots() {
    private fun rows(): List<PageItem> {
        val v = View(activity)
        fun row(t: String, l: String, f: PageItem.() -> Unit = {}) = PageItem(PageItem.ROW, t, l, v).apply { opens = true; help = "What $t does, in a sentence or two, so a player can choose without trying."; f() }
        return listOf(
            PageItem(PageItem.HEAD, "Picture", "", v), row("Console mode", "Docked"), row("Resolution scale", "1x"), row("Upscaler", "SGSR 1"), row("CRT filter", "Off"),
            PageItem(PageItem.HEAD, "Speed", "", v), row("Frame rate cap", "60 fps"), row("Full speed below 60 fps", "Games keep their speed when the rate is lower") { on = true; opens = false },
            PageItem(PageItem.SLIDER, "Sound volume", "", v).apply { at = 0.6f }, PageItem(PageItem.TEXT, "What is not set here follows each game.", "", v), PageItem(PageItem.BUTTON, "Reset to defaults", "", v),
        )
    }
    private val tabs = listOf("library" to "Library", "building" to "Building", "graphics" to "Graphics", "screens" to "Screens", "mods" to "Mods", "users" to "Players", "hearth" to "Hearth", "" to "", "look" to "Look and sound", "controls" to "Controls", "app" to "System")
    private fun page(kind: String, key: String, title: String, t: List<Pair<String, String>>) = RowsFacts(kind, key, title, "What games look like and how fast they run.", t, {}, {}, { rows() })
    @Test fun settings() = shot("rows-settings") { RowsPage(page("settings", "graphics", "Graphics", tabs)) {} }
    @Test fun light() = shot("rows-light", app.hearth.skewer.firelight.FireMode.Light) { RowsPage(page("settings", "look", "Look and sound", tabs)) {} }
    @Test fun area() { fill(); Model.game = GameShotsTest.facts("Lanternfall"); shot("rows-area") { RowsPage(page("area", "options", "Game options", listOf("graphics" to "Picture and speed", "mods" to "Mods and cheats", "options" to "Game options", "controls" to "Controls", "help" to "Help"))) {} } }
    @Test fun text() = shot("text-entry") { TextEntry("Name of the backup", "Before the lighthouse", {}, {}, {}) }
}
