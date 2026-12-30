package dev.peanuts.app

import app.hearth.skewer.ui.Bring
import app.hearth.skewer.ui.BringPage
import app.hearth.skewer.ui.Covered
import app.hearth.skewer.ui.Popup
import app.hearth.skewer.ui.PopupFacts
import app.hearth.skewer.ui.PopupHost
import app.hearth.skewer.ui.Popups
import app.hearth.skewer.ui.Shots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Saves brought over from Peanuts' backups and from its saves folder, with invented games; and what the page shows. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
open class BringSavesTest : Shots() {
    private val a = "0100000000010000"; private val b = "0100000000020000"; private val c = "0100000000030000"; private val d = "0100000000040000"
    protected val names = mapOf(a to "Lanternfall", b to "Night Ferry", c to "Copper Tides")
    private val anna = "0123456789abcdef0123456789abcdef"
    private fun File.put(text: String): File { parentFile!!.mkdirs(); writeText(text); return this }
    private val root by lazy { File(activity.cacheDir, "bring").also { it.deleteRecursively() } }
    private val builds get() = File(root, "Builds")
    /** Peanuts' own storage, by the path a manifest would name. */
    private fun peanuts(id: String) = File(root, "data/dev.nxnative.android.peanuts/files/saves/$id")
    private fun backup(from: File, id: String, name: String) = SaveStore.backup(from, File(builds, "save-backups/$id"), name)

    private fun fill() {
        File(builds, "x").mkdirs()
        dev.peanuts.PeanutsPrefs.buildDirs(activity, listOf(builds.path))
        File(peanuts(a), "slot1.bin").put("old"); backup(peanuts(a), a, "20261224-193000")
        File(peanuts(a), "slot1.bin").put("newest"); backup(peanuts(a), a, "20261227-211400")
        File(peanuts(b), "deep/save.dat").put("ferry"); File(peanuts(b).path + "_device", "dev.dat").put("device"); backup(peanuts(b), b, "20261224-180200")
        val shared = File(root, "Switch saves/$c"); File(shared, "s").put("tides"); backup(shared, c, "20261220-094000")
        val mine = File(activity.filesDir, "app.hearth.skewer/$d"); File(mine, "s").put("own"); backup(mine, d, "20261226-120000")
        File(peanuts(a).path + "_user_$anna", "slot1.bin").put("annas"); backup(File(peanuts(a).path + "_user_$anna"), a, "20261225-100000")
    }

    @Test fun backups() {
        fill()
        val f = BringSaves.look(activity, null, names)
        assertFalse(f.live)
        assertEquals("one row for each game and player", 5, f.rows.size)
        val first = f.rows.first { it.id == a && it.uid == Users.FIRST }
        assertEquals(2, first.all.size); assertTrue(first.ticked); assertEquals("27 Dec 2026, 21:14", BringSaves.`when`(activity, first.chosen()!!.time))
        val clock = android.provider.Settings.System.TIME_12_24
        android.provider.Settings.System.putString(activity.contentResolver, clock, "12")
        assertTrue(BringSaves.`when`(activity, first.chosen()!!.time).let { "9:14" in it && "PM" in it.uppercase() })
        android.provider.Settings.System.putString(activity.contentResolver, clock, "24")
        assertEquals(BringSaves.PEANUTS, first.chosen()!!.made)
        assertEquals(BringSaves.UNKNOWN, f.rows.first { it.id == c }.chosen()!!.made)
        val own = f.rows.first { it.id == d }
        assertFalse("Skewer's own are never chosen by themselves", own.ticked); assertNull(own.chosen()); assertFalse(own.inLibrary)
        assertFalse("Anna is no player here", BringSaves.player(activity, f.rows.first { it.uid == anna }.uid))
        val was = builds.walk().filter { it.isFile }.associate { it.path to it.readText() }
        assertNull(BringSaves.bring(activity, first, Users.FIRST))
        val ferry = f.rows.first { it.id == b }; assertNull(BringSaves.bring(activity, ferry, Users.FIRST))
        val save = Folders.save(activity, a, "/none")
        assertEquals("newest", File(save, "slot1.bin").readText())
        assertEquals("device", File(SaveStore.device(Folders.save(activity, b, "/none")), "dev.dat").readText())
        assertEquals("the backups are as they were", was, builds.walk().filter { it.isFile }.associate { it.path to it.readText() })
        // a second time: the same save is there; another one is a different save, and the one it replaces is kept
        val again = BringSaves.look(activity, null, names).rows.first { it.id == a && it.uid == Users.FIRST }
        assertTrue(again.same); assertFalse(again.ticked)
        File(save, "slot1.bin").writeText("played here"); BringSaves.compare(activity, again)
        assertFalse(again.same); assertTrue(BringSaves.differs(activity, again, Users.FIRST))
        assertNull(BringSaves.bring(activity, again, Users.FIRST))
        val kept = SaveStore.list(SaveZip.appBackups(AppStorage.root(activity), a)).single()
        assertEquals("played here", File(kept.dir, "main/slot1.bin").readText())
    }

    @Test fun savesFolder() {
        val folder = File(root, "Switch saves")
        File(folder, "$a/slot1.bin").put("now"); File(folder, "${b}_device/x").put("only a device part"); File(folder, "$c/pack.tsv").put("a build, no save")
        val f = BringSaves.look(activity, folder, names)
        assertTrue(f.live); assertEquals(listOf("Lanternfall"), f.rows.map { it.name })
        val before = folder.walk().map { it.path }.toList()
        assertNull(BringSaves.bring(activity, f.rows[0], Users.FIRST))
        assertEquals("now", File(Folders.save(activity, a, "/none"), "slot1.bin").readText())
        assertEquals("nothing is made in the other folder", before, folder.walk().map { it.path }.toList())
        assertTrue(BringSaves.look(activity, File(root, "empty").also { it.mkdirs() }, names).rows.isEmpty())
    }

    protected fun library() {
        keysOnly()   // before the first screen, which would stay in touch mode
        fill()
        app.hearth.skewer.ui.Model.home(names.map { (id, n) -> app.hearth.skewer.ui.Shots.games().first { it.name == n }.let { g -> app.hearth.skewer.ui.HomeGame(id, n, "Ready", 0, -1, false, 0, 0, null, true, g.actions) } }, false, true, emptyList(), false, null)
    }
    @Test open fun page() {
        library()
        val p = Popup(activity, { PopupFacts(app.hearth.skewer.ui.BRING, emptyList(), emptyList(), -1) }) {}
        File(Folders.save(activity, a, "/none"), "slot1.bin").put("played here").setLastModified(1798413120000L)   // the picture stays the same
        Bring.found = BringSaves.look(activity, null, names)
        shot("bring") { BringPage(p) {} }
        // the questions, one after the other, and what came of it
        fun wait() = repeat(30) { Thread.sleep(20); settle(16) }
        val both: @androidx.compose.runtime.Composable () -> Unit = { androidx.compose.foundation.layout.Box { Covered(activity) { BringPage(p) {} }; PopupHost(activity) {} } }
        Bring.start(activity); wait()
        shot("bring-who", content = both)
        Popups.open.last().read.get().items.first { it.title == "Leave it out" }.act!!.run(); wait()
        shot("bring-two", content = both)
        assertEquals("nothing is copied before the last answer", "played here", File(Folders.save(activity, a, "/none"), "slot1.bin").readText())
        Popups.open.last().read.get().buttons.first { it.label.startsWith("Take") }.run.run(); wait()
        shot("bring-done", content = both)
        assertEquals("newest", File(Folders.save(activity, a, "/none"), "slot1.bin").readText())
        Popups.open.clear()
        Bring.found = BringSaves.look(activity, File(root, "Switch saves"), names).also { it.folder = File("/storage/emulated/0/Switch saves") }
        shot("bring-folder") { BringPage(p) {} }
        Bring.found = BringSaves.look(activity, File(root, "empty").also { it.mkdirs() }, names).also { it.folder = File("/storage/emulated/0/Games") }
        shot("bring-none") { BringPage(p) {} }
    }
}

/** Held upright: what they are stands under the list, and the buttons in the bar. */
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w411dp-h830dp-port-hdpi")
class BringUprightTest : BringSavesTest() {
    @Test override fun page() {
        library()
        val p = Popup(activity, { PopupFacts(app.hearth.skewer.ui.BRING, emptyList(), emptyList(), -1) }) {}
        Bring.found = BringSaves.look(activity, null, names)
        shot("up-bring", w = 616, h = 1245) { BringPage(p) {} }
    }
}
