package dev.peanuts.ui

import android.widget.LinearLayout
import app.hearth.skewer.ui.GameFacts
import app.hearth.skewer.ui.GameScreen
import app.hearth.skewer.ui.GameTile
import app.hearth.skewer.ui.Model
import app.hearth.skewer.ui.RowsFacts
import app.hearth.skewer.ui.RowsPage
import app.hearth.skewer.ui.Shots
import app.hearth.skewer.SkewerLook
import dev.peanuts.PeanutsPrefs
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What goes into a build, read from Peanuts' own Build area of a game with invented files; the setup that goes on; and a dialog in its own window. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class BuildPartsTest : Shots() {
    private val id = "0100ABCD00010000"
    private fun title(ready: Boolean) = LibraryScanner.Title(id).apply {
        name = "Echo Harbor"
        val dir = File(activity.filesDir, "games").apply { mkdirs() }
        fun file(n: String, v: Long, of: String) = LibraryScanner.Source(File(dir, n).apply { writeBytes(ByteArray(2000)) }, 0, of, id, v, "Echo Harbor", "Cinder Lane")
        base = file("Echo Harbor.nsp", 0, id)
        updates += file("Echo Harbor 1.2.1.nsp", 2L shl 16, "0100ABCD00010800"); updates += file("Echo Harbor 1.1.0.nsp", 1L shl 16, "0100ABCD00010800")
        dlcs += file("Echo Harbor DLC 1.nsp", 0, "0100ABCD00011001")
        profileBuilds = mapOf(0L to "1.0.0", (1L shl 16) to "1.1.0", (2L shl 16) to "1.2.1"); supportedBuilds = profileBuilds; recommendedVersion = 2L shl 16
        status = if (ready) LibraryScanner.Status.READY else LibraryScanner.Status.BUILD
        versionState = LibraryScanner.VersionState.values().first { it.name == "SUPPORTED" || it.name == "OK" || it.name == "RECOMMENDED" || it == LibraryScanner.VersionState.values().last() }
        home = dir
    }
    private fun known(t: LibraryScanner.Title) = Library::class.java.getDeclaredField("lastTitles").apply { isAccessible = true }.set(null, listOf(t))

    private fun parts(ready: Boolean): RowsFacts {
        activity.setTheme(dev.peanuts.app.R.style.Theme_Skewer_Game)
        known(title(ready))
        val body = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        GameSheet.forPage(activity, id, "Echo Harbor").area(body) { }
        settle()
        SkewerBridge.build(body, 0).forEach { println("STATE part ${it.kind} '${it.title}' '${it.line}' on=${it.on} opens=${it.opens}") }
        return RowsFacts("area", "build", "Build", "", if (ready) listOf("graphics" to "Picture and speed", "build" to "Build", "files" to "Storage") else emptyList(), { }, { }, { SkewerBridge.build(body, 0).map { x -> if (x.title == "Space") x.named(x.title, x.line.replace(Regex("[0-9.,]+ [KMGT]B (?=(are |is )?free)"), "80 GB ")) else x } })   // the machine's own free space changes
    }

    @Test fun unbuilt() {
        app.hearth.skewer.ui.setStill()
        fill()
        val p = parts(false)
        val names = SkewerBridge.build(LinearLayout(activity), 0); assertTrue(names.isEmpty())
        val g = GameFacts("Echo Harbor", "Echo Harbor", false, "Build", { }, null, "Not built", false, null, null, null, null, listOf(GameTile("saves", "Saves", "No saves yet"), GameTile("files", "Storage", "Import a build, shortcut")), { }, { })
        g.parts = p
        shot("game-unbuilt") { GameScreen(g) {} }
        app.hearth.skewer.ui.GameShotsTest.walked(activity, g, "game-unbuilt-row", listOf(22, 22, 22, 19, 19))
        app.hearth.skewer.ui.GameShotsTest.walked(activity, g, "game-unbuilt-choice", listOf(22, 22, 22, 19, 19, 96))
        app.hearth.skewer.ui.GameShotsTest.walked(activity, g, "game-unbuilt-end", listOf(22, 22, 22) + List(9) { 20 })
    }
    @Test fun built() { fill(); Model.game = app.hearth.skewer.ui.GameShotsTest.facts("Echo Harbor"); val p = parts(true); shot("rows-build") { RowsPage(p) {} } }

    /** A build folder with finished games lists them: the setup still goes on until its last step. */
    @Test fun setup() {
        val games = activity.getSharedPreferences("games", android.content.Context.MODE_PRIVATE)
        games.edit().putString("list", "[{\"a\":1},{\"a\":2}]").commit()
        PeanutsPrefs.setupDone(activity, false)
        SkewerLook.prefs(activity).edit().putBoolean("setup_runs", true).commit()
        assertTrue(SetupPage.needed(activity)); assertFalse(PeanutsPrefs.setupDone(activity))
        PeanutsPrefs.setupDone(activity, true)
        assertFalse(SetupPage.needed(activity))
        // an install from before, with games, that never saw the setup: none
        PeanutsPrefs.setupDone(activity, false); SkewerLook.prefs(activity).edit().clear().commit()
        assertFalse(SetupPage.needed(activity)); assertTrue(PeanutsPrefs.setupDone(activity))
    }

    @Test fun card() {
        keysOnly(); activity.setTheme(dev.peanuts.app.R.style.Theme_Skewer_Game); Themes.apply(activity)
        val d = Sheet(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Cannot start the game").setMessage("/storage/emulated/0/Games/Lanternfall.nsp is not there (the frontend sent /sdcard/Games/Lanternfall.nsp).").setPositiveButton("OK", null).show()
        settle(); org.junit.Assert.assertEquals("Close", d.getButton(android.app.AlertDialog.BUTTON_POSITIVE).text.toString())
        print("card-start", d.window!!.decorView, 840, 330); d.dismiss()
        val two = Sheet(activity, dev.peanuts.app.R.style.Theme_Peanuts_Dialog_Game).setTitle("Load this moment?").setMessage("The game goes back to 14:02. What you did since is kept as its own moment.").setPositiveButton("Load", null).setNegativeButton("Cancel", null).show()
        settle(); print("card-game", two.window!!.decorView, 840, 330); two.dismiss()
        // several can be chosen in a window over a game: embers and coals, and Start is its main button
        var done = 0
        val many = Sheet(activity, dev.peanuts.app.R.style.Theme_Peanuts_Dialog_Game).setTitle("Presses").setMultiChoiceItems(arrayOf("A", "B", "X"), booleanArrayOf(true, false, true)) { _, _, _ -> }.setPositiveButton("OK") { _, _ -> done++ }.setNegativeButton("Cancel", null).show()
        settle(); print("card-several", many.window!!.decorView, 840, 480)
        for (act in 0..1) many.dispatchKeyEvent(android.view.KeyEvent(act, android.view.KeyEvent.KEYCODE_BUTTON_START)); settle()
        org.junit.Assert.assertEquals("Start is OK", 1, done)
    }
}
