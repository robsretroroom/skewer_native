package app.hearth.skewer

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Looper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowApplication
import java.io.File

/**
 * The file "skewer" while a game runs: the app's process and the game's each keep a copy of their own in memory, and whoever writes puts its whole copy into the file. Here are two real copies of the
 * same file on the disk, as Android has them in two processes: each process has its own table of the files that are open.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ProcessesTest {
    private val c: Context get() = RuntimeEnvironment.getApplication()

    /** Hearth, as its provider answers. [sees]: null as an older Hearth, which has no such column. */
    class Hearth : ContentProvider() {
        override fun onCreate() = true
        override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?): Cursor {
            val row = linkedMapOf<String, Any?>("format" to 1, "mode" to mode, "accentName" to accent, "accentBase" to "#FFB454", "isDark" to 1, "soundVolume" to volume, "backgroundBlur" to 20)
            sees?.let { row["seeThrough"] = it }
            pack?.let { row["iconPack"] = it }
            return MatrixCursor(row.keys.toTypedArray()).apply { addRow(row.values.toTypedArray()) }
        }
        override fun getType(u: Uri): String? = null
        override fun insert(u: Uri, v: ContentValues?): Uri? = null
        override fun delete(u: Uri, s: String?, a: Array<String>?) = 0
        override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
        companion object { var mode = "dark"; var accent = "Amber"; var volume = 45; var sees: Int? = null; var pack: String? = null }
    }

    // ---- processes ----

    private val open = Class.forName("android.app.ContextImpl").getDeclaredField("sSharedPrefsCache").apply { isAccessible = true }
    private val tables = HashMap<String, Any?>()
    private var here = ""
    /** From here on the code runs in this process: "" is the app's own, ":game" a game's. */
    private fun enter(process: String) {
        tables[here] = open.get(null); here = process
        open.set(null, tables[process])
        ShadowApplication.setProcessName(c.packageName + process); SkewerLook.anew()
    }
    /** The process ended: what it had in memory is gone. */
    private fun ended(process: String) { if (here == process) open.set(null, null) else tables.remove(process) }

    /** What lies on the disk, read anew by nobody's copy. */
    private fun disk(): Map<String, *> { val was = open.get(null); open.set(null, null); return try { HashMap(raw().all) } finally { open.set(null, was) } }
    private fun raw(): SharedPreferences = c.getSharedPreferences("skewer", 0)

    private fun hearthSays() {
        SkewerLook.askHearth(c)
        repeat(100) { Thread.sleep(5); shadowOf(Looper.getMainLooper()).idle() }
    }

    @Before fun start() {
        Hearth.mode = "dark"; Hearth.accent = "Amber"; Hearth.volume = 45; Hearth.sees = 0; Hearth.pack = null
        raw().edit().clear().commit(); SkewerLook.anew()
        Robolectric.buildContentProvider(Hearth::class.java).create("app.hearth.home.theme")
        raw().edit().putBoolean("follow_hearth", true).putBoolean("sounds", true).commit()
        hearthSays()
    }
    @After fun end() { ShadowApplication.setProcessName(c.packageName); open.set(null, null); SkewerLook.anew(); raw().edit().clear().commit() }

    /** What happened before: shown with plain copies, so that the other tests prove something. */
    @Test fun twoCopiesLoseASetting() {
        enter(":game"); raw().getBoolean("sounds", true)
        enter(""); raw().edit().putBoolean("sounds", false).commit(); assertEquals(false, disk()["sounds"])
        enter(":game"); assertTrue("its copy is the old one", raw().getBoolean("sounds", true)); raw().edit().putString("hearth_accent", "Mint").commit()
        assertEquals("the whole old copy went over it", true, disk()["sounds"])
    }

    private fun aGameRuns(process: String) {
        enter(process); assertNotSame("a copy of its own", tables[""], open.get(null)); SkewerLook.changed(c); hearthSays()
        assertEquals("Amber", SkewerLook.accentName(c))
        // in the app something is changed
        enter(""); SkewerLook.prefs(c).edit().putBoolean("sounds", false).putString("pop_place", "top").commit()
        // then something in Hearth, and the game's process hears of it
        Hearth.accent = "Mint"; Hearth.volume = 70; Hearth.sees = 1; Hearth.pack = "com.example.pack"
        enter(process); val was = disk(); hearthSays()
        assertEquals("the game uses Hearth's answer", "Mint", SkewerLook.accentName(c)); assertEquals(70, SkewerLook.volume(c)); assertTrue(SkewerLook.seeThrough(c)); assertEquals("com.example.pack", SkewerLook.iconPack(c))
        assertEquals("and wrote nothing", was, disk())
        // what else such a process notes, and how it takes something away: none of it reaches the file
        SkewerLook.followsHearth(c); SkewerLook.settleButtons(c); SkewerLook.buttonsNote(c); app.hearth.skewer.ui.SkewerMessage.later(c, "A note", true); SkewerLook.prefs(c).edit().remove("sounds").clear().apply()
        assertEquals("nothing at all", was, disk())
        // the app hears of it too
        enter(""); hearthSays()
        assertFalse("still there", SkewerLook.prefs(c).getBoolean("sounds", true)); assertEquals("top", SkewerLook.prefs(c).getString("pop_place", null)); assertEquals("Mint", SkewerLook.accentName(c)); assertEquals(70, SkewerLook.volume(c))
        // both end and start again
        ended(process); ended("")
        assertFalse("after a new start", SkewerLook.prefs(c).getBoolean("sounds", true)); assertEquals("top", SkewerLook.prefs(c).getString("pop_place", null)); assertEquals("Mint", SkewerLook.accentName(c))
        enter(process); assertFalse("the next game has it", SkewerLook.prefs(c).getBoolean("sounds", true)); assertEquals("Mint", SkewerLook.accentName(c)); assertTrue(SkewerLook.seeThrough(c))
    }
    @Test fun theGame() = aGameRuns(":game")
    @Test fun theReadinessCheck() = aGameRuns(":readiness")

    /** Its own notes count in such a process while it lives. */
    @Test fun itsOwnMemory() {
        enter(":game"); val p = SkewerLook.prefs(c)
        p.edit().putString("a", "x").putInt("b", 3).putLong("l", 4L).putFloat("f", 1.5f).putStringSet("s", setOf("1")).remove("sounds").commit()
        assertEquals("x", p.getString("a", null)); assertEquals(3, p.getInt("b", 0)); assertEquals(4L, p.getLong("l", 0)); assertEquals(1.5f, p.getFloat("f", 0f)); assertEquals(setOf("1"), p.getStringSet("s", null))
        assertTrue("sounds" !in p && "a" in p && "sounds" !in p.all && p.all["b"] == 3); assertTrue("without it what it is without", p.getBoolean("sounds", true))
        assertTrue("the same one all along", SkewerLook.prefs(c) === p); assertNull(raw().getString("a", null))
        p.edit().clear().putInt("b", 5).apply(); assertEquals(5, p.getInt("b", 0)); assertTrue("follow_hearth" !in p); assertTrue("follow_hearth" in raw())
    }

    /** Where it is said over a game that the buttons changed: once, also over the next game, though the file is not written there. */
    @Test fun buttonsNoteOnce() {
        raw().edit().putBoolean("buttons_note", true).commit(); File(c.filesDir, "skewer-buttons-told").delete()
        enter(":game"); val first = SkewerLook.buttonsNote(c); assertTrue("$first", first != null); assertNull(SkewerLook.buttonsNote(c))
        ended(":game"); SkewerLook.anew(); assertNull("over the next game", SkewerLook.buttonsNote(c))
    }

    /** No code opens the file past [SkewerLook.prefs]: a new place would write from a game's process again. */
    @Test fun noOtherDoor() {
        val root = listOf("src", "app/src").map(::File).first { File(it, "skewer").isDirectory }
        val doors = listOf("main", "skewer/java", "skewer/kotlin", "ondevice").map { File(root, it) }.flatMap { d -> d.walkTopDown().filter { it.extension in listOf("kt", "java") }.toList() }
            .flatMap { f -> f.readLines().filter { Regex("(?i)get(Shared)?Preferences\\(\\s*\"skewer\"").containsMatchIn(it) }.map { f.name } }
        assertEquals(listOf("SkewerLook.kt"), doors)
    }

    // ---- "See-through menus" while Skewer matches Hearth ----

    @Test fun seeThrough() {
        fun own(on: Boolean) = SkewerLook.prefs(c).edit().putBoolean("see_through", on).commit()
        own(true); assertFalse("Hearth's is off", SkewerLook.seeThrough(c)); assertTrue(SkewerLook.hearthSees(c))
        Hearth.sees = 1; own(false); hearthSays(); assertTrue("on, changed while the app is open", SkewerLook.seeThrough(c)); assertFalse("the own choice stays", raw().getBoolean("see_through", true))
        // a backup made meanwhile holds the own choice and not Hearth's
        val card = File(c.cacheDir, "card/Hearth").apply { mkdirs() }; val text = SkewerBackup.write(c, card)!!.file.readText()
        assertTrue("\"see_through\"" in text); assertFalse("hearth_see_through" in text)
        SkewerLook.prefs(c).edit().putBoolean("follow_hearth", false).commit(); assertFalse("matching switched off", SkewerLook.seeThrough(c)); assertFalse(SkewerLook.hearthSees(c))
        SkewerLook.prefs(c).edit().putBoolean("follow_hearth", true).commit(); assertTrue(SkewerLook.seeThrough(c))
        Hearth.sees = null; hearthSays(); assertFalse("an older Hearth says none: Skewer's own", SkewerLook.hearthSees(c)); assertFalse(SkewerLook.seeThrough(c)); own(true); assertTrue(SkewerLook.seeThrough(c))
    }

    /** Hearth's icon pack: a column an older Hearth hasn't got, empty without a pack, and changed while the app is open. */
    @Test fun iconPack() {
        assertEquals("an older Hearth", "", SkewerLook.iconPack(c)); Hearth.pack = "com.example.pack"; hearthSays(); assertEquals("com.example.pack", SkewerLook.iconPack(c))
        Hearth.pack = "com.example.other"; hearthSays(); assertEquals("changed", "com.example.other", SkewerLook.iconPack(c)); Hearth.pack = ""; hearthSays(); assertEquals("none in use", "", SkewerLook.iconPack(c))
        Hearth.pack = "com.example.pack"; hearthSays(); SkewerLook.prefs(c).edit().putBoolean("follow_hearth", false).commit(); assertEquals("matching switched off", "", SkewerLook.iconPack(c))
    }
}
