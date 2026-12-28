package app.hearth.skewer

import android.content.Context
import java.io.File
import java.io.IOException
import java.util.Date
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The backup of the settings: what is in it, what never is, and that a new setting has to be in one of the two lists. Invented games only. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SkewerBackupTest {
    private val c: Context get() = RuntimeEnvironment.getApplication()
    private val hearth by lazy { File(c.cacheDir, "card/Hearth") }
    private val a = "0100000000010000"; private val b = "0100000000020000"
    private fun prefs(n: String) = c.getSharedPreferences(n, 0)
    private fun File.put(t: String): File { parentFile!!.mkdirs(); writeText(t); return this }
    private fun inApp(p: String) = File(c.filesDir, p)

    @Before fun clean() {
        (SkewerBackup.STORES.keys + SkewerBackup.DEVICE.keys).forEach { prefs(it).edit().clear().commit() }
        c.filesDir.listFiles()?.forEach { it.deleteRecursively() }
        hearth.parentFile!!.deleteRecursively(); hearth.mkdirs()
    }

    private fun fill() {
        prefs("skewer").edit().putString("accent", "Flare").putBoolean("sounds", false).putLong("sounds_at", 1798470120123L).putInt("sound_volume", 40).putString("hearth_roms", "/here").commit()
        prefs("launcher").edit().putInt("fps_cap@$a", 30).putFloat("ndsr_sharp@$a", 0.25f).putString("game_env@$a", "A=1\nB=2 \u00e4").putString("gpu_driver@$a", "turnip-here").putString("folder_save_$a", "/here/saves").putString("users", "u1\tAnna\nu2\tBen\n").commit()
        prefs("peanuts").edit().putString("game_dir", "/here/games").putBoolean("beta_updates", true).putStringSet("a_set", setOf("x", "y")).commit()
        inApp("peanuts-playtime.tsv").put("$a\t100"); inApp("mii/database.bin").put("\u0000mii"); inApp("cheats/$a/values.tsv").put("k\t5")
        inApp("touch-skins/Night/skin.json").put("{}"); inApp("touch-skins/Night/a.png").put("PNG a"); inApp("touch-frames/own.jpg").put("JPG own"); inApp("touch-frames/$a.jpg").put("a frame of a game")
        // Lanternfall: a cover of the player's; Night Ferry: one from a folder of pictures, and a banner of the player's
        inApp("icons/$a.png").put("PNG mine"); inApp("peanuts-pictures/$a/game-cover.png").put("PNG the game's"); inApp("peanuts-pictures/$a/cover.from").put("own")
        inApp("icons/$b.png").put("PNG found"); inApp("peanuts-pictures/$b/game-cover.png").put("PNG the game's"); inApp("peanuts-pictures/$b/cover.from").put("frontend\tES-DE\tx")
        inApp("peanuts-pictures/$b/banner.jpg").put("JPG mine"); inApp("peanuts-pictures/$b/banner.from").put("own")
        inApp("keys/prod.keys").put("SECRET"); inApp("firmware/x.nca").put("SECRET"); inApp("users/images/u1.jpg").put("SECRET, the console's picture"); inApp("site/link").put("SECRET"); inApp("nextendo/a").put("SECRET")
    }

    @Test fun thereAndBack() {
        fill()
        val w = SkewerBackup.write(c, hearth)
        assertEquals(0, w.missing)
        assertTrue(w.file.path, w.file.path.replace('\\', '/').contains("/Hearth/Backups/skewer-backup-"))
        val text = w.file.readText()
        for (never in listOf("SECRET", "/here", "turnip-here", "the game's", "PNG found", "a frame of a game")) assertFalse(never, never in text)
        for (f in File(hearth, "Backups/Artwork/skewer").listFiles()!!) assertTrue(f.name, f.readText() in setOf("PNG a", "JPG own", "PNG mine", "JPG mine"))
        assertEquals(4, File(hearth, "Backups/Artwork/skewer").listFiles()!!.size)

        // another day, or another device: other settings, another place for the games, another player
        prefs("skewer").edit().putString("accent", "Blue").putBoolean("sounds", true).putString("hearth_roms", "/there").putBoolean("game_page_first", false).commit()
        prefs("launcher").edit().clear().putString("gpu_driver@$a", "other").putInt("fps_cap@$b", 60).putString("users", "u1\tOld name\nu3\tCleo\n").commit()
        prefs("peanuts").edit().clear().putString("game_dir", "/there/games").commit()
        inApp("peanuts-playtime.tsv").put("other"); inApp("touch-skins").deleteRecursively(); inApp("peanuts-pictures").deleteRecursively(); inApp("icons/$a.png").put("PNG the game's")

        assertEquals(0, SkewerBackup.restore(c, w.file))
        val s = prefs("skewer")
        assertEquals("Flare", s.getString("accent", "")); assertFalse(s.getBoolean("sounds", true)); assertEquals(1798470120123L, s.getLong("sounds_at", 0)); assertEquals(40, s.getInt("sound_volume", 0))
        assertEquals("what belongs to this device stays", "/there", s.getString("hearth_roms", "")); assertFalse("a setting the backup does not have is as at first", s.contains("game_page_first"))
        val l = prefs("launcher")
        assertEquals(30, l.getInt("fps_cap@$a", 0)); assertFalse(l.contains("fps_cap@$b")); assertEquals(0.25f, l.getFloat("ndsr_sharp@$a", 0f), 0f); assertEquals("A=1\nB=2 \u00e4", l.getString("game_env@$a", ""))
        assertEquals("other", l.getString("gpu_driver@$a", "")); assertFalse(l.contains("folder_save_$a"))
        assertEquals("a player who is only here stays", "u1\tAnna\nu2\tBen\nu3\tCleo\n", l.getString("users", ""))
        assertEquals("/there/games", prefs("peanuts").getString("game_dir", "")); assertTrue(prefs("peanuts").getBoolean("beta_updates", false)); assertEquals(setOf("x", "y"), prefs("peanuts").getStringSet("a_set", null))
        assertEquals("$a\t100", inApp("peanuts-playtime.tsv").readText()); assertEquals("\u0000mii", inApp("mii/database.bin").readText()); assertEquals("PNG a", inApp("touch-skins/Night/a.png").readText())
        assertEquals("PNG mine", inApp("icons/$a.png").readText()); assertEquals("PNG the game's", inApp("peanuts-pictures/$a/game-cover.png").readText()); assertEquals("own", inApp("peanuts-pictures/$a/cover.from").readText())
        assertEquals("JPG mine", inApp("peanuts-pictures/$b/banner.jpg").readText())
    }

    /** The library has not looked through the games yet: the cover waits, so the game's own is never lost. */
    @Test fun coverWaits() {
        fill(); val w = SkewerBackup.write(c, hearth)
        inApp("icons").deleteRecursively(); inApp("peanuts-pictures").deleteRecursively()
        SkewerBackup.restore(c, w.file)
        assertFalse(inApp("icons/$a.png").exists())
        assertEquals("a backup made meanwhile still has it", 0, SkewerBackup.write(c, hearth, Date(w.file.lastModified() + 60_000)).missing)
        assertTrue("games/$a/cover.png" in SkewerBackup.list(hearth).first().readText().replace("\\/", "/"))
        inApp("icons/$a.png").put("PNG the game's"); SkewerBackup.settle(c)
        assertEquals("PNG mine", inApp("icons/$a.png").readText()); assertEquals("PNG the game's", inApp("peanuts-pictures/$a/game-cover.png").readText())
    }

    @Test fun theNewestTen() {
        val art = File(hearth, "Backups/Artwork/skewer")
        val other = File(hearth, "Backups/hearth-backup-20260101-000000.json").put("Hearth's"); val others = File(hearth, "Backups/Artwork/hearth/x.png").put("Hearth's")
        inApp("touch-frames/own.jpg").put("JPG first")
        val day = 24 * 3600 * 1000L; val t0 = 1798470120000L
        SkewerBackup.write(c, hearth, Date(t0))
        inApp("touch-frames/own.jpg").put("JPG second")
        for (i in 1..9) SkewerBackup.write(c, hearth, Date(t0 + i * day))
        assertEquals(10, SkewerBackup.list(hearth).size); assertEquals("the same picture lies there once", 2, art.listFiles()!!.size)
        SkewerBackup.write(c, hearth, Date(t0 + 10 * day))
        assertEquals(10, SkewerBackup.list(hearth).size); assertEquals("no backup names the first one any more", listOf("JPG second"), art.listFiles()!!.map { it.readText() })
        assertTrue("other apps' files stay", other.exists() && others.exists())
        assertEquals(Date(t0 + 10 * day), SkewerBackup.made(SkewerBackup.list(hearth).first()))
        assertFalse(File(hearth, "Backups").listFiles()!!.any { it.name.endsWith(".tmp") })
    }

    @Test fun missingAndBroken() {
        fill(); val w = SkewerBackup.write(c, hearth)
        File(hearth, "Backups/Artwork/skewer").listFiles()!!.first { it.readText() == "JPG own" }.delete()
        inApp("touch-frames/own.jpg").put("JPG here")
        assertEquals(1, SkewerBackup.restore(c, w.file)); assertEquals("a missing one changes nothing", "JPG here", inApp("touch-frames/own.jpg").readText())
        prefs("skewer").edit().putString("accent", "Teal").commit()
        fun refused(t: String) { val f = File(hearth, "Backups/skewer-backup-20270101-000000.json").put(t); val e = runCatching { SkewerBackup.restore(c, f) }.exceptionOrNull(); assertTrue("$e", e is IOException); assertEquals("Teal", prefs("skewer").getString("accent", "")); f.delete() }
        refused(w.file.readText().dropLast(40)); refused("{\"app\":\"hearth\",\"format\":1}"); refused(JSONObject(w.file.readText()).put("format", 2).toString())
        // a file made by somebody else writes only where a backup may
        val o = JSONObject(w.file.readText()); val f = o.getJSONObject("files"); for (n in listOf("../out.txt", "keys/prod.keys", "touch-skins/../../out.txt", "/out.txt")) f.put(n, "eA==")
        o.getJSONObject("settings").getJSONObject("peanuts").put("game_dir", org.json.JSONArray().put("s").put("/bad"))
        SkewerBackup.restore(c, File(hearth, "Backups/skewer-backup-20270101-000000.json").put(o.toString()))
        assertEquals("SECRET", inApp("keys/prod.keys").readText()); assertFalse(File(c.filesDir.parentFile, "out.txt").exists()); assertEquals("/here/games", prefs("peanuts").getString("game_dir", ""))
    }

    @Test fun weekly() {
        val now = 1798470120000L; val day = 24 * 3600 * 1000L
        assertTrue("on by default, and never made yet", SkewerBackup.due(c, now))
        prefs("skewer").edit().putLong("last_backup", now - 6 * day).commit(); assertFalse(SkewerBackup.due(c, now))
        prefs("skewer").edit().putLong("last_backup", now - 7 * day).commit(); assertTrue(SkewerBackup.due(c, now))
        prefs("skewer").edit().putLong("last_backup", now + day).commit(); assertTrue("the clock was wrong", SkewerBackup.due(c, now))
        SkewerBackup.weekly(c, false); assertFalse(SkewerBackup.due(c, now))
    }

    @Test fun newFolder() {
        val root = File(c.cacheDir, "card2").also { it.deleteRecursively(); it.mkdirs() }
        val f = SkewerBackup.make(root)
        assertEquals("only the folder and its marker", listOf("suite.json"), f.list()!!.toList())
        File(f, "suite.json").put("{\"format\":1,\"x\":2}"); SkewerBackup.make(root); assertEquals("what is there stays", "{\"format\":1,\"x\":2}", File(f, "suite.json").readText())
    }

    /**
     * Every place in the code that keeps a setting is in backup-keys.txt, with where it goes. A new one fails here: decide whether it belongs only to this device
     * (then into SkewerBackup.STORES or DEVICE) or into the backup (nothing to do: whatever is not named there is in it), and write its line.
     */
    @Test fun everySettingIsSorted() {
        val found = SettingsInCode.keys()
        val listed = SettingsInCode.root("src/skewer/backup-keys.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split('\t') }
        val lines = listed.associateBy { it[0] + "\t" + it[1] }
        assertEquals("new settings, not in backup-keys.txt", emptyList<String>(), found.filter { it !in lines })
        assertEquals("in backup-keys.txt, but not in the code any more", emptyList<String>(), lines.keys.filter { it !in found })
        for (l in listed) {
            val (_, key, store, where) = l
            assertTrue(l.toString(), where in setOf("backup", "device", "no setting"))
            if (where == "no setting") continue
            assertTrue("$store is in neither list", store in SkewerBackup.STORES || store in SkewerBackup.DEVICE)
            Regex("^\"([^\"]*)\"( \\+ .*)?$").find(key)?.let { m -> assertEquals("$store: $key", where == "device", SkewerBackup.device(store, m.groupValues[1] + if (m.groupValues[2].isEmpty()) "" else "x")) }
        }
        assertEquals("settings files in neither list", emptyList<String>(), SettingsInCode.files().filter { it !in SkewerBackup.STORES && it !in SkewerBackup.DEVICE })
        assertNull("in both lists", SkewerBackup.STORES.keys.firstOrNull { it in SkewerBackup.DEVICE })
    }
}

/** Reads the app's own code for what it keeps in Android's settings files. */
internal object SettingsInCode {
    fun root(p: String) = File(p).takeIf { it.exists() } ?: File("app/$p")
    private val sources by lazy {
        listOf("src/main/java", "src/skewer/java", "src/skewer/kotlin").flatMap { d -> root(d).walkTopDown().filter { it.extension == "java" || it.extension == "kt" } }.sortedBy { it.path }
            .map { it.name to it.readText().replace(Regex("(?m)^\\s*(//|\\*|/\\*).*$"), "") }.filter { (_, t) -> "SharedPreferences" in t || "Prefs" in t || "SkewerLook" in t || ".edit()" in t }
    }
    private val PUT = Regex("\\bput(?:String|Boolean|Int|Long|Float|StringSet)\\(\\s*((?:[^(),]|\\((?:[^()]|\\([^()]*\\))*\\))+),")
    /** "file<TAB>key as it is written in the code", each once. */
    fun keys(): List<String> = sources.flatMap { (n, t) -> PUT.findAll(t).map { n + "\t" + it.groupValues[1].trim().replace(Regex("\\s+"), " ") } }.distinct().sorted()

    /** The names of the settings files, also where the name is a constant of the same class. */
    fun files(): List<String> = sources.flatMap { (_, t) ->
        (Regex("getSharedPreferences\\(([^,()]+),").findAll(t).map { it.groupValues[1] } + Regex("Prefs\\.open\\([^,]+,\\s*([^,()]+)\\)").findAll(t).map { it.groupValues[1] } + Regex("\\bprefs\\(\\w+,\\s*(\"[^\"]+\")\\)").findAll(t).map { it.groupValues[1] }).map { it.trim() }.mapNotNull { x ->
            if (x.startsWith("\"")) x.trim('"') else Regex("\\b" + Regex.escape(x.substringAfterLast('.')) + "\\s*=\\s*\"([^\"]+)\"").find(t)?.groupValues?.get(1)
        }
    }.distinct().sorted()
}
