package app.hearth.skewer

import android.content.Context
import dev.peanuts.mii.MiiStore
import dev.peanuts.mods.CheatSources
import dev.peanuts.mods.ModStore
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
    private val figure = "0000000000000002-04112233445566"
    private fun mii(name: String) = MiiStore.fromDefault(0, name)
    private fun miis() = MiiStore.load(c.filesDir).map { it.name }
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
        inApp("peanuts-playtime.tsv").put("$a\t100"); inApp("cheats/$a/values.tsv").put("k\t5"); inApp("cheats/$a/sources/.app.tsv").put("enabled\t0\n")
        MiiStore.save(c.filesDir, listOf(mii("Nora"), mii("Otto")))
        inApp("amiibo/own/$figure/tag.txt").put("id=${figure.substring(0, 16)}\nuid=${figure.substring(17)}\nfrom=list\nfile=\nadded=5\n"); inApp("amiibo/own/$figure/common.txt").put("writes=3\nwritten=2026-12-01\n"); inApp("amiibo/own/$figure/area-12345678.bin").put("three")
        inApp("touch-skins/Night/skin.json").put("{}"); inApp("touch-skins/Night/a.png").put("PNG a"); inApp("touch-frames/own.jpg").put("JPG own"); inApp("touch-frames/$a.jpg").put("a frame of a game")
        // Lanternfall: a cover of the player's; Night Ferry: one from a folder of pictures, and a banner of the player's
        inApp("icons/$a.png").put("PNG mine"); inApp("peanuts-pictures/$a/game-cover.png").put("PNG the game's"); inApp("peanuts-pictures/$a/cover.from").put("own")
        inApp("icons/$b.png").put("PNG found"); inApp("peanuts-pictures/$b/game-cover.png").put("PNG the game's"); inApp("peanuts-pictures/$b/cover.from").put("frontend\tES-DE\tx")
        inApp("peanuts-pictures/$b/banner.jpg").put("JPG mine"); inApp("peanuts-pictures/$b/banner.from").put("own")
        inApp("keys/prod.keys").put("SECRET"); inApp("firmware/x.nca").put("SECRET"); inApp("users/images/u1.jpg").put("SECRET, the console's picture"); inApp("site/link").put("SECRET"); inApp("nextendo/a").put("SECRET")
    }

    @Test fun thereAndBack() {
        fill()
        val w = SkewerBackup.write(c, hearth)!!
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
        assertEquals("$a\t100", inApp("peanuts-playtime.tsv").readText()); assertEquals("PNG a", inApp("touch-skins/Night/a.png").readText())
        assertEquals("PNG mine", inApp("icons/$a.png").readText()); assertEquals("PNG the game's", inApp("peanuts-pictures/$a/game-cover.png").readText()); assertEquals("own", inApp("peanuts-pictures/$a/cover.from").readText())
        assertEquals("JPG mine", inApp("peanuts-pictures/$b/banner.jpg").readText())
    }

    /** Nobody can get them back: the player's own Miis, and the amiibo with what games wrote on them. */
    @Test fun miisAndAmiibo() {
        fill(); val w = SkewerBackup.write(c, hearth)!!
        assertFalse("database.bin is made from the Miis", "database.bin" in w.file.readText())
        val nora = MiiStore.load(c.filesDir).first()
        inApp("mii").deleteRecursively(); inApp("amiibo").deleteRecursively(); SkewerBackup.restore(c, w.file)
        assertEquals(listOf("Nora", "Otto"), miis()); assertEquals("the games' list of them too", 12L + 2 * MiiStore.CHARINFO, inApp("mii/database.bin").length()); assertFalse(inApp("mii/restore").exists())
        assertEquals("three", inApp("amiibo/own/$figure/area-12345678.bin").readText()); assertTrue(inApp("amiibo/own/$figure/tag.txt").isFile)
        // what is only here stays, and what a game wrote since too
        nora.name = "Changed"; MiiStore.save(c.filesDir, listOf(nora, mii("Pia")))
        inApp("amiibo/own/$figure/common.txt").put("writes=4\nwritten=2026-12-20\n"); inApp("amiibo/own/$figure/area-12345678.bin").put("four"); inApp("amiibo/own/0000000000000003-04112233445566/tag.txt").put("other")
        SkewerBackup.restore(c, w.file)
        assertEquals(listOf("Nora", "Otto", "Pia"), miis()); assertEquals("four", inApp("amiibo/own/$figure/area-12345678.bin").readText()); assertEquals("other", inApp("amiibo/own/0000000000000003-04112233445566/tag.txt").readText())
        inApp("amiibo/own/$figure/common.txt").put("writes=1\n"); SkewerBackup.restore(c, w.file); assertEquals("three", inApp("amiibo/own/$figure/area-12345678.bin").readText())
        // room for a hundred: nobody who is only here is lost
        MiiStore.save(c.filesDir, (1..99).map { mii("M$it") }); SkewerBackup.restore(c, w.file)
        assertEquals(100, miis().size); assertTrue((1..99).all { "M$it" in miis() })
    }

    /** Which mods and cheat files are on is a setting; the mods and the files themselves are not in the backup. */
    @Test fun switches() {
        fill()
        val builds = File(c.cacheDir, "builds").also { it.deleteRecursively() }; val mods = File(builds, "$a/mods"); val cheats = inApp("cheats/$a")
        fun mod(n: String, order: Int) = File(mods, "$n/mod.json").put("{\"name\": \"$n\", \"version\": \"1\", \"enabled\": true, \"order\": $order, \"kind\": \"files\"}")
        fun put() { mod("Lamp", 0); mod("Rope", 1); mod("Sail", 2) }
        fun now() = ModStore.list(mods, a).map { it.dir.name + if (it.enabled) "" else " off" }
        prefs("peanuts").edit().putString("build_dir", builds.path).commit(); put()
        val code = "[Moon jump]\n04000000 00000000 00000001\n"
        val on = CheatSources.add(cheats, "First", CheatSources.FROM_FILE, mapOf("00112233445566AA" to code), 1).id; val off = CheatSources.add(cheats, "Second", CheatSources.FROM_FILE, mapOf("00112233445566AA" to code), 2).id
        ModStore.setOrder(mods, a, listOf("Sail", "Lamp", "Rope")); ModStore.setEnabled(mods, a, "Lamp", false); ModStore.setAddOn(mods, a, "Rope", 2); CheatSources.enabled(cheats, off, false); CheatSources.ownOnly(cheats, on, "Moon jump", true)
        val w = SkewerBackup.write(c, hearth)!!
        assertFalse("not the cheat files", "Moon jump]" in w.file.readText() || java.util.Base64.getEncoder().encodeToString(code.toByteArray()) in w.file.readText())
        put(); mod("New", 3); ModStore.setAddOn(mods, a, "Rope", 0); CheatSources.enabled(cheats, off, true); CheatSources.enabled(cheats, on, false); CheatSources.ownOnly(cheats, on, "Moon jump", false); CheatSources.appEnabled(cheats, true)
        SkewerBackup.restore(c, w.file)
        assertEquals("a mod that is new here comes last", listOf("Sail", "Lamp off", "Rope", "New"), now()); assertEquals(2, ModStore.list(mods, a).first { it.dir.name == "Rope" }.filesAddOn())
        assertEquals(listOf(true, false), CheatSources.list(cheats).map { it.enabled }); assertEquals(setOf("Moon jump"), CheatSources.find(cheats, on).ownOnly()); assertEquals(false, CheatSources.appEnabled(cheats))
        File(mods, "Lamp").deleteRecursively(); SkewerBackup.restore(c, w.file); assertEquals("nothing is made for a mod that is not here", listOf("Sail", "Rope", "New"), now())
        // the card with the game is out: the next backup still knows its mods
        prefs("games").edit().putString("list", "[{\"title_id\":\"$a\",\"name\":\"Lanternfall\",\"game\":\"/gone/card/$a/game.nup\",\"pack\":\"\"}]").commit(); builds.deleteRecursively()
        assertTrue("\"Lamp\"" in SkewerBackup.write(c, hearth, Date(System.currentTimeMillis() + 5000))!!.file.readText())
    }

    /** A new device: restored first, the mods and cheat files installed afterwards. Each comes in as it was in the backup, once, and a backup made in between still knows them all. */
    @Test fun switchesWait() {
        fill(); SkewerSwitches.listen(c)
        val builds = File(c.cacheDir, "builds").also { it.deleteRecursively() }; val mods = File(builds, "$a/mods"); val cheats = inApp("cheats/$a")
        prefs("peanuts").edit().putString("build_dir", builds.path).commit()
        val code = mapOf("00112233445566AA" to "[Moon jump]\n04000000 00000000 00000001\n")
        fun mod(n: String) { val from = File(c.cacheDir, "pick/$n").also { it.deleteRecursively(); File(it, "romfs/x.bin").put(n) }; mods.mkdirs(); val r = dev.peanuts.mods.ModImporter.importFrom(from, mods, a, n, null); assertTrue(r.error ?: "", r.ok) }
        fun now() = ModStore.list(mods, a).map { it.dir.name + if (it.enabled) "" else " off" }
        fun gone() { mods.deleteRecursively(); mods.mkdirs(); File(cheats, "sources").deleteRecursively() }
        for (n in listOf("Sail", "Lamp", "Rope")) mod(n)
        ModStore.setEnabled(mods, a, "Lamp", false); ModStore.setEnabled(mods, a, "Rope", false); ModStore.setAddOn(mods, a, "Rope", 2)
        val on = CheatSources.add(cheats, "First", CheatSources.FROM_FILE, code, 1).id; val off = CheatSources.add(cheats, "Second", CheatSources.FROM_FILE, code, 2).id
        CheatSources.enabled(cheats, off, false); CheatSources.ownOnly(cheats, on, "Moon jump", true)
        val w = SkewerBackup.write(c, hearth)!!; val was = SkewerBackup.read(w.file).getJSONObject("switches").toString()
        fun knows(why: String, at: Int) = assertEquals(why, was, SkewerBackup.read(SkewerBackup.write(c, hearth, Date(w.file.lastModified() + at * 60_000L))!!.file).getJSONObject("switches").toString())

        gone(); SkewerBackup.restore(c, w.file)
        knows("a backup before anything is installed", 1)
        mod("Rope"); assertEquals(listOf("Rope off"), now()); assertEquals(2, ModStore.list(mods, a).single().filesAddOn()); knows("one is there", 2)
        mod("Sail"); mod("Other"); assertEquals("at its place, and what the backup doesn't know is on", listOf("Sail", "Rope off", "Other"), now())
        mod("Lamp"); assertEquals(listOf("Sail", "Lamp off", "Rope off", "Other"), now())
        assertFalse("off at once", CheatSources.add(cheats, "Second", CheatSources.FROM_FILE, code, 3).enabled); assertTrue(CheatSources.add(cheats, "First", CheatSources.FROM_FILE, code, 4).enabled)
        assertEquals(setOf("Moon jump"), CheatSources.find(cheats, on).ownOnly())
        assertFalse("nothing waits any more", inApp("skewer-switches.json").exists())
        // used once: what is taken away and installed again comes in on, as always
        ModStore.remove(mods, a, "Lamp"); mod("Lamp"); assertEquals(listOf("Sail", "Rope off", "Other", "Lamp"), now())
        // another backup's switches take the place of what still waits, and one without switches leaves it
        gone(); SkewerBackup.restore(c, w.file); assertTrue(inApp("skewer-switches.json").exists())
        val none = File(hearth, "Backups/skewer-backup-20200101-000000.json").put("{\"app\":\"skewer\",\"format\":1,\"settings\":{},\"switches\":{}}")
        SkewerBackup.restore(c, none); assertFalse(inApp("skewer-switches.json").exists()); prefs("peanuts").edit().putString("build_dir", builds.path).commit()
        mod("Lamp"); assertEquals(listOf("Lamp"), now())
    }

    /** Before an update: a backup when something changed, silent without a Hearth folder, and a word when it can't be made. */
    @Test fun beforeUpdate() {
        fill(); fun all() = SkewerBackup.list(hearth).size
        prefs("skewer").edit().putString("hearth_folder", hearth.path).putBoolean("weekly_backup", false).commit()
        assertNull(SkewerBackup.beforeUpdate(c)); assertEquals("also without the weekly one", 1, all())
        assertNull(SkewerBackup.beforeUpdate(c)); assertEquals("nothing changed", 1, all())
        File(hearth, "Backups").deleteRecursively(); File(hearth, "Backups").put("no folder")
        assertTrue(SkewerBackup.beforeUpdate(c)!!.contains("could not be backed up"))
        prefs("skewer").edit().putString("hearth_folder", "/storage/ABCD-1234/Hearth").commit()
        assertTrue("the card is out", SkewerBackup.beforeUpdate(c)!!.contains("can't be found"))
        prefs("skewer").edit().remove("hearth_folder").remove("backup_folder").commit()
        assertTrue("no Hearth folder: the player is asked", SkewerBackup.beforeUpdate(c, emptyList())!!.contains("no Hearth folder"))
    }

    /** Two Hearth folders: while none is chosen it is said and nothing is written; the chosen one gets the backup. */
    @Test fun beforeUpdateOfTwo() {
        fill()
        val two = listOf(File(c.cacheDir, "one/Hearth"), File(c.cacheDir, "two/Hearth")).onEach { it.deleteRecursively(); it.mkdirs() }
        fun all() = two.flatMap { f -> f.walkTopDown().map { it.path + it.length() + it.lastModified() } } + c.filesDir.walkTopDown().map { it.path + it.length() }
        val was = all(); val set = prefs("skewer").all.toString()
        val why = SkewerBackup.beforeUpdate(c, two)!!
        assertTrue(why, why.startsWith("Two Hearth folders were found") && "\u201CBack up now\u201D" in why)
        assertEquals("nothing is written", was, all()); assertEquals("and none is chosen", set, prefs("skewer").all.toString())
        SkewerBackup.chosen(c, two[1])
        assertNull("nothing is asked", SkewerBackup.beforeUpdate(c, two)); assertEquals(0, SkewerBackup.list(two[0]).size); assertEquals(1, SkewerBackup.list(two[1]).size)
    }

    /** The library has not looked through the games yet: the cover waits, so the game's own is never lost. */
    @Test fun coverWaits() {
        fill(); val w = SkewerBackup.write(c, hearth)!!
        inApp("icons").deleteRecursively(); inApp("peanuts-pictures").deleteRecursively()
        SkewerBackup.restore(c, w.file)
        assertFalse(inApp("icons/$a.png").exists())
        assertEquals("a backup made meanwhile still has it", 0, SkewerBackup.write(c, hearth, Date(w.file.lastModified() + 60_000))!!.missing)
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
        fill(); val w = SkewerBackup.write(c, hearth)!!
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

    @Test fun onlyWhenSomethingChanged() {
        fill(); val t0 = 1798470120000L; val week = 7 * 24 * 3600 * 1000L
        fun again(at: Long) = SkewerBackup.write(c, hearth, Date(at), changed = true)
        assertTrue("the first one", again(t0) != null)
        prefs("skewer").edit().putLong("last_backup", 5).putString("hearth_roms", "/moved").putBoolean("tour_due", true).commit(); prefs("peanuts").edit().putString("game_dir", "/moved").commit()
        assertNull("what belongs only to this device is no change", again(t0 + week)); assertEquals(1, SkewerBackup.list(hearth).size)
        prefs("launcher").edit().putInt("fps_cap@$a", 40).commit(); assertTrue(again(t0 + week) != null); assertNull(again(t0 + 2 * week))
        inApp("touch-frames/own.jpg").put("JPG another"); assertTrue("a picture", again(t0 + 2 * week) != null)
        inApp("amiibo/own/$figure/common.txt").put("writes=9\n"); assertTrue("an amiibo", again(t0 + 3 * week) != null)
        fun there() = File(hearth, "Backups/Artwork/skewer").listFiles()!!.first { it.readText() == "JPG another" }
        there().delete(); assertNull("a picture that is gone there comes back, and that is no change", again(t0 + 4 * week)); assertTrue(there().isFile)
        assertTrue("Back up now always makes one", SkewerBackup.write(c, hearth, Date(t0 + 5 * week)) != null)
    }

    /** A picture that can't be copied: it is tried again each time, and only when it worked there is something new. */
    @Test fun pictureThatCannotBeCopied() {
        fill(); val t0 = 1798470120000L; val week = 7 * 24 * 3600 * 1000L
        fun again(at: Long) = SkewerBackup.write(c, hearth, Date(at), changed = true)
        val art = File(hearth, "Backups/Artwork/skewer").put("a file where the folder should be")
        assertEquals(4, again(t0)!!.missing)
        assertNull("it failed again and nothing else changed", again(t0 + week)); assertNull(again(t0 + 2 * week)); assertEquals(1, SkewerBackup.list(hearth).size)
        prefs("launcher").edit().putInt("fps_cap@$a", 40).commit(); assertEquals("something else changed", 4, again(t0 + 3 * week)!!.missing)
        art.delete(); assertEquals("now it works", 0, again(t0 + 4 * week)!!.missing); assertEquals(4, art.listFiles()!!.size); assertNull(again(t0 + 5 * week))
    }

    /** The letters printed on the controller belong to this device; a backup from before that has them is not listened to. */
    @Test fun printedLetter() {
        prefs("skewer").edit().putBoolean("print_swapped", true).putBoolean("a_right", true).putBoolean("see_through", true).putString("accent", "Teal").commit()
        val w = SkewerBackup.write(c, hearth)!!; assertFalse("print_swapped" in w.file.readText()); assertFalse("where a button sits is this device's too", "a_right" in w.file.readText()); assertTrue("see_through" in w.file.readText())
        val o = JSONObject(w.file.readText()); o.getJSONObject("settings").getJSONObject("skewer").put("print_swapped", org.json.JSONArray().put("b").put(false))
        val older = File(hearth, "Backups/skewer-backup-20260101-000000.json").put(o.toString())
        SkewerBackup.restore(c, older); assertTrue(prefs("skewer").getBoolean("print_swapped", false))
        prefs("skewer").edit().clear().commit(); SkewerBackup.restore(c, older); assertFalse("it is still asked for", prefs("skewer").contains("print_swapped")); assertEquals("Teal", prefs("skewer").getString("accent", ""))
    }

    /** What was chosen by hand in the setup stays, each for itself; about what was never touched the backup decides. */
    @Test fun restoredInTheSetup() {
        val keys = listOf(SetupMarks.MATCH, SetupMarks.LAYOUT, SetupMarks.CONFIRM)
        for (saved in listOf(true, false)) {
            prefs("skewer").edit().clear().commit(); keys.forEach { prefs("skewer").edit().putBoolean(it, saved).commit() }
            val w = SkewerBackup.write(c, hearth)!!
            fun restored(vararg hand: String): Map<String, Boolean> {
                prefs("skewer").edit().clear().commit(); keys.forEach { prefs("skewer").edit().putBoolean(it, !saved).commit() }
                SetupMarks.choose(c, *hand); SkewerBackup.restore(c, w.file, SetupMarks.chosen(c)); SetupMarks.restored(c, w.file.name, 1)
                assertEquals("they still count when another backup is restored", hand.toSet(), SetupMarks.chosen(c)); assertEquals(w.file.name, SetupMarks.restored(c))
                return keys.associateWith { prefs("skewer").getBoolean(it, !saved) }
            }
            assertEquals("never touched", keys.associateWith { saved }, restored())
            for (k in keys) assertEquals("$k by hand", keys.associateWith { if (it == k) !saved else saved }, restored(k))
        }
        assertEquals(1, SetupMarks.again(c)); assertEquals("once", 0, SetupMarks.again(c))
        SetupMarks.end(c); assertTrue(SetupMarks.chosen(c).isEmpty()); assertNull(SetupMarks.restored(c))
        // chosen by hand on an install that never had the setting: the backup without it takes nothing away
        prefs("skewer").edit().clear().commit(); val none = SkewerBackup.write(c, hearth, Date(1798470120000L))!!
        prefs("skewer").edit().putBoolean(SetupMarks.LAYOUT, true).commit(); SkewerBackup.restore(c, none.file, setOf(SetupMarks.LAYOUT)); assertTrue(prefs("skewer").getBoolean(SetupMarks.LAYOUT, false))
    }

    /** The clock was wrong: ten backups from the future stand before the new one, which still stays. */
    @Test fun backupsFromTheFuture() {
        fill(); val now = 1798470120000L; val day = 24 * 3600 * 1000L
        for (i in 1..10) SkewerBackup.write(c, hearth, Date(now + (1000 + i) * day))
        assertTrue("a last backup in the future counts as due", SkewerBackup.due(c, now))
        prefs("launcher").edit().putInt("fps_cap@$a", 40).commit()
        val w = SkewerBackup.write(c, hearth, Date(now), changed = true)!!
        assertTrue("the one just written stays", w.file.isFile); assertEquals(10, SkewerBackup.list(hearth).size); assertFalse(SkewerBackup.due(c, now))
        assertNull("the next is compared with it, not with one from the future", SkewerBackup.write(c, hearth, Date(now + 8 * day), changed = true))
    }

    /** The view of the games keeps its place and its numbers, also from a backup made before the window had these words: 0 Grid, 1 List, 2 Showcase. */
    @Test fun viewStays() {
        for ((n, name) in listOf("Grid", "List", "Showcase").withIndex()) {
            prefs("skewer").edit().clear().putInt("view", n).commit()
            assertEquals(n, app.hearth.skewer.SkewerLook.view(c)); assertEquals(name, app.hearth.skewer.ui.viewName(c))
            val old = File(hearth, "Backups/skewer-backup-20261226-18040$n.json").put("{\"app\":\"skewer\",\"format\":1,\"settings\":{\"skewer\":{\"view\":[\"i\",$n],\"sort\":[\"i\",1],\"game_page_first\":[\"b\",false]}}}")
            prefs("skewer").edit().clear().putInt("view", (n + 1) % 3).commit(); SkewerBackup.restore(c, old)
            assertEquals("$name comes back from an older backup", n, prefs("skewer").getInt("view", -1)); assertEquals(1, app.hearth.skewer.SkewerLook.sort(c)); assertFalse(app.hearth.skewer.SkewerLook.gamePageFirst(c))
            app.hearth.skewer.SkewerLook.view(c, n); assertTrue("a choice is stored as before", prefs("skewer").all["view"] == n)
        }
        assertEquals("nothing chosen is Grid", 0, prefs("skewer").edit().clear().commit().let { app.hearth.skewer.SkewerLook.view(c) })
    }

    /** The card is out: nothing is written, no other Hearth folder is used and none is offered. */
    @Test fun cardOut() {
        val inner = File(c.cacheDir, "inner").also { it.deleteRecursively() }; val card = hearth.parentFile!!; val other = File(inner, "Hearth").also { it.mkdirs() }
        fun at(there: List<File>, mounted: List<File>) = SkewerBackup.place(c, there, mounted).let { (it.folder?.path ?: "none") + if (it.lost) ", lost" else "" }
        assertEquals("none", at(emptyList(), listOf(inner))); assertEquals("two: it has to be asked", "none", at(listOf(other, hearth), listOf(inner, card))); assertEquals(other.path, at(listOf(other), listOf(inner)))
        SkewerBackup.write(c, hearth)   // the folder is known from now on
        assertEquals(hearth.path, at(listOf(other, hearth), listOf(inner, card)))
        card.deleteRecursively(); assertEquals("none, lost", at(listOf(other), listOf(inner)))
        prefs("skewer").edit().putString("hearth_folder", other.path).commit(); assertEquals("Hearth moved it", other.path, at(listOf(other), listOf(inner)))
        prefs("skewer").edit().putString("hearth_folder", hearth.path).putString("backup_folder", other.path).commit(); assertEquals("none, lost", at(listOf(other), listOf(inner)))
        card.mkdirs(); assertEquals("its card is there, the folder is not any more", other.path, at(listOf(other), listOf(inner, card)))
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
