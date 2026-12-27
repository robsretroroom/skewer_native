package app.hearth.skewer.ui

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SetupShotsTest : Shots() {
    companion object { fun facts(ready: Boolean) = SetupFacts(true, ready, false, false, null, if (ready) listOf("/storage/emulated/0/Games") else emptyList(), if (ready) 14 else 0, null, false, {}, {}, {}, {}, {}, null, {}, {}, "about 4 hours", {}) }
    @Test fun welcome() = shot("setup-1") { SetupScreen(facts(false), {}, 0) }
    @Test fun console() = shot("setup-2") { SetupScreen(facts(true), {}, 1) }
    @Test fun feel() = shot("setup-3") { SetupScreen(facts(true), {}, 3) }
    @Test fun folders() = shot("setup-folders") { SetupScreen(facts(true), {}, 2) }
    @Test fun hearth() = shot("setup-4") { SetupScreen(facts(true), {}, 4) }
    /** With Hearth on the device: its game folder on, with games and without, and off. */
    @Test fun withHearth() {
        val roms = "/storage/emulated/0/Hearth/Roms/switch"
        app.hearth.skewer.SkewerLook.prefs(activity).edit().putString("hearth_mode", "dark").commit()
        fun one(name: String, games: List<String>, n: Int) = shot(name) { SetupScreen(SetupFacts(true, true, false, false, null, games, 14, null, false, {}, {}, {}, {}, {}, roms, {}, {}, "about 4 hours", {}).also { it.hearthFound = n; it.dropHearth = Runnable {} }, {}, 4) }
        one("setup-hearth-on", listOf("/storage/emulated/0/Games", roms), 3); one("setup-hearth-none", listOf("/storage/emulated/0/Games", roms), 0); one("setup-hearth-off", listOf("/storage/emulated/0/Games"), 0)
        app.hearth.skewer.SkewerLook.prefs(activity).edit().remove("hearth_mode").commit()
    }
    @Test fun saves() {
        val l = listOf("Today, 14:02", "Yesterday, 22:10", "Yesterday, 21:26", "Tuesday, 19:48").mapIndexed { i, t -> SaveFacts("$i", t, if (i == 3) "Your own backup" else "Kept when the game saved", java.io.File("none"), i == 2, i != 3) }
        shot("saves") { SavesScreen(l, {}, { null }, {}, {}) }
        shot("saves-light", app.hearth.skewer.firelight.FireMode.Light) { SavesScreen(l, {}, { null }, {}, {}) }
    }
    @Test fun done() = shot("setup-5") { SetupScreen(facts(true), {}, 5) }
}
