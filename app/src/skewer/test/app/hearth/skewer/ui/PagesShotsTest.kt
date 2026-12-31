package app.hearth.skewer.ui

import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The deeper pages with what Peanuts says there when there is something to show. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class PagesShotsTest : Shots() {
    @org.junit.Before fun mode() = keysOnly()
    private fun x(kind: Int, title: String, line: String = "", more: PageItem.() -> Unit = {}) = PageItem(kind, title, line, View(activity)).apply(more)
    private fun row(title: String, line: String = "", more: PageItem.() -> Unit = {}) = x(PageItem.ROW, title, line, more)
    private fun text(t: String) = x(PageItem.TEXT, t)
    private fun head(t: String) = x(PageItem.HEAD, t)
    private fun button(t: String, line: String = "", more: PageItem.() -> Unit = {}) = x(PageItem.BUTTON, t, line, more)
    private fun page(kind: String, key: String, l: List<PageItem>) = RowsFacts(kind, key, key, "", emptyList(), {}, {}, { l })
    private fun deep(name: String, kind: String, key: String, w: Int = 1245, h: Int = 700, vararg l: PageItem) { val p = page(kind, key, l.toList()); shot(name, w = w, h = h) { DeepPage(p, {}) } }

    @Test fun storage() = deep("deep-storage", "popup", "Storage", l = arrayOf(text("Found 18.4 GB that can go; 6.1 GB ticked. Saves are never listed or removed."), head("Old builds \u00B7 12.0 GB"), text("Builds a newer one has replaced."), row("Copper Tides 1.2.0 \u00B7 6.1 GB") { on = true }, row("Night Ferry 1.0 \u00B7 5.9 GB") { on = false }, head("Half finished copies \u00B7 6.4 GB"), row("Glasswing.nsp.part \u00B7 6.4 GB") { on = false }, button("Remove ticked")))
    private fun tick(t: String, l: String, v: String, o: Boolean) = row(t, l) { on = o; value = v }
    @Test fun space() = deep("deep-space", "popup", SPACE, l = arrayOf(text("all:31.1 GB can go"), text("now:12.9 GB"), tick("Lanternfall", "Your copy, already built", "8.1 GB", true), tick("Night Ferry", "Your copy, already built", "4.8 GB", true), tick("Glasswing", "Your copy, already built", "6.2 GB", false), tick("Old builds", "2 of games not in your library", "12.0 GB", false), button("Delete\u2026")))
    @Test fun versions() = deep("deep-versions", "popup", VERSIONS, l = arrayOf(text("game:Lanternfall"), text("part:kit"), text("version:1.2.1"),
        row("1.3", "Playable on your GPU") { value = "In use"; mark = true; idle = true; help = "Kit 1.3 was tried 12 times, 4 times with your chip."; acts = listOf(button("What's new", "1.3")); beside = button("See the tests", "1.3") },
        row("1.4", "New, starts on Adreno 7xx") { value = "Update"; opens = true; acts = listOf(button("What's new", "1.4")) }, row("1.2", "On this device") { value = "Go back"; opens = true; acts = listOf(button("What's new", "1.2")) },
        head("Companion"), row("Companion 1.2", "For the second screen") { value = "In use"; mark = true; opens = true }, button("From a file")))
    private fun one(v: String, s: String, d: String, vararg n: Pair<String, String>) = dev.peanuts.ui.SkewerChanges.One(v, s, d, n.map { arrayOf(it.first, it.second) })
    private fun changes(name: String, w: Int = 1245, h: Int = 700) { val host = Popup(activity, { PopupFacts(CHANGES, emptyList(), emptyList(), -1) }) {}
        shot(name, w = w, h = h) { ChangesPage(host, {}, listOf(one("0.2.3.11", "now", "25 December", "text" to "A test build of Skewer, based on Peanuts Native 0.2.3. Expect rough edges.", "head" to "New", "point" to "Every screen follows the new boards: the library from A to Z, a game's page with six tiles, building with one Pause button.", "point" to "Starting a game shows the skewer in the fire, also while shaders are prepared.", "point" to "A short tour after the first setup, and one for the quick menu in the first game.", "head" to "Known", "point" to "Not tried with a running game yet."), one("0.2.3.10", "", "24 December", "text" to "Smaller fixes."), one("0.2.3.9", "", "23 December", "text" to "Smaller fixes."))) } }
    @Test fun changed() = changes("deep-changes")
    @Test fun addFolder() { val host = Popup(activity, { PopupFacts("Add a folder", listOf(text("What is in the folder?"), row("Games", "NSP") { opens = true }, row("Updates and DLC", "x") { opens = true }, row("Builds", "x") { opens = true }, row("Saves", "x") { opens = true }, row("Frontend pictures", "x") { opens = true }, row("Frontend", "x") { opens = true }), emptyList(), -1) }) {}
        fill(); shot("deep-add-folder", before = { Popups.open(host) }) { PopupHost(activity) {} }; Popups.closed(host) }
    @Test fun reportFirst() = deep("deep-report-first", "popup", REPORT, l = arrayOf(text("game:Lanternfall"), head("How does it run?"), row("Can be played to the end") { picked = false }, row("Runs, with faults") { picked = false }, row("Starts, but can't be played") { picked = false }, row("Doesn't start") { picked = false }, button(SEND) { enabled = false }, button("Share the log")))
    @Test fun played() { fill(); val sum = x(PageItem.TEXT, "84 h", "in 5 games\nCounted on this device, for you only."); deep("deep-played", "popup", PLAYED, l = arrayOf(sum) + listOf("Lanternfall" to 31, "Ashen Crown" to 24, "Night Ferry" to 14, "Glasswing" to 9, "Bramble & Bone" to 6).map { (n, h) -> row(n, "$h h") { at = h / 31f; picture = Shots.picture(n) } }) }
    @Test fun folders() = deep("deep-folders", "popup", FOLDERS, l = arrayOf(head("Games"), row("/storage/emulated/0/Games", "14 games") { lit = true; opens = true; help = "The app shows every game inside on Home." }, row("/storage/1234-5678/Switch", "Not there now") { opens = true }, head("Updates and DLC"), row("/storage/emulated/0/Updates", "4 updates and 2 DLC") { lit = true; opens = true }, head("Builds"), row("/storage/1234-5678/Builds", "Builds of 9 games") { lit = true; opens = true }, button("Add a folder")))
    @Test fun kits() = deep("deep-kits", "page", "KitsPage", l = arrayOf(button("Back"), head("Build kits"), button("Remove"), button("Search"), row("Check now", "Just now"), row("Download", "My games"), row("Import a file", ".pnk or older .zip"), row("Update all", "1 waiting"), button("My games") { lit = true }, button("Updates 1"), button("All 62"),
        row("Copper Tides", "1.3.0 is there, adds in 4 min") { opens = true; picture = Shots.picture("Copper Tides"); acts = listOf(button("Update", "Copper Tides")) }, row("Lanternfall", "1.3 \u00B7 Up to date") { opens = true; picture = Shots.picture("Lanternfall") }, row("Night Ferry", "1.1 \u00B7 Up to date") { opens = true; picture = Shots.picture("Night Ferry") }))
    /** The self-test while it draws, passed and failed; the picture itself is Peanuts' surface and stays black here. */
    @Test fun selftest() {
        fun one(name: String, say: String, start: Float = 0f, w: Int = 1245, h: Int = 700) = shot(name, w = w, h = h) { Selftest.Page(say, {}, {}, {}, {}, {}, start) }
        one("selftest-runs", "Graphics self-test running (600 frames, about 10 s)", 0.6f); one("selftest-done", "PASS (return code 0)\nBack to return; Share log sends this run's log.")
        one("selftest-failed", "FAIL (return code -3)\nBack to return; Share log sends this run's log.")
    }
    @Test fun drivers() = deep("deep-drivers", "page", "DriverActivity", l = arrayOf(button("Back"), head("GPU driver"), head("On this phone"), row("System", "The phone's own") { on = false; opens = false }, row("Turnip 25.3", "For Adreno 6xx and 7xx") { on = true; acts = listOf(button("Remove", "Turnip 25.3")) }, head("Add a driver"), row("Mr. Purple Turnip", "Turnip, the open Mesa driver. github.com/MrPurple666/purple-turnip") { opens = true }, row("KIMCHI Turnip", "Turnip builds. github.com/K11MCH1/AdrenoToolsDrivers") { opens = true }, head("From a file"), row("Pick a zip file") { opens = true }))
    /** The same, opened from a game: the page names it, once. */
    @Test fun driversOfGame() { val l = listOf(button("Back"), head("GPU driver"), text("Lanternfall"), head("On this phone"), row("System", "The phone's own") { on = true; opens = false }, row("Turnip 25.3", "For Adreno 6xx and 7xx") { on = false; acts = listOf(button("Remove", "Turnip 25.3")) }, head("Add a driver"), row("Mr. Purple Turnip", "Turnip, the open Mesa driver. github.com/MrPurple666/purple-turnip") { opens = true }, head("From a file"), row("Pick a zip file") { opens = true })
        val p = RowsFacts("page", "DriverActivity", "DriverActivity", "Lanternfall", emptyList(), {}, {}, { l }); shot("deep-drivers-game") { DeepPage(p, {}) } }
    @Test fun colors() = deep("deep-colors", "page", "TouchColors", l = arrayOf(button("Back"), head("Colors"), row("Slate", "Quiet and dark"), row("Ember", "In use"), row("Mine", "") { opens = true }, row("Save these colors", "As a design of your own"), row("Base color", "Each preset's own") { opens = true }))
    /** Add a folder, once one was added: the kinds that are left have the names of the first question. */
    @Test fun addAnother() { val host = Popup(activity, { PopupFacts("Add a folder", listOf(head("Added"), row("/storage/emulated/0/Games", "Games"), head("Add another"), button("Games"), button("Updates and DLC"), button("Builds"), button("Frontend pictures"), button("Frontend")), listOf(PopupButton("Done", true, false, false) {}), -1) }) {}
        fill(); shot("deep-add-another", before = { Popups.open(host) }) { PopupHost(activity) {} }; Popups.closed(host) }
    @Test fun hearthSettings() { val p = RowsFacts("settings", "hearth", "Hearth", "", listOf("library" to "Library", "hearth" to "Hearth", "" to "", "look" to "Look and sound"), {}, {}, { listOf(row("Match Hearth", "Theme, accent colour and sound volume come from Hearth") { on = true }, row("Hearth's game folder", "Use the same games \u00B7 On, 3 games") { opens = true }, row("Frontend folder", "Not set") { opens = true }, row("Open Hearth") { opens = true }) }); shot("deep-hearth") { RowsPage(p) {} } }
    @Test fun check() = deep("deep-check", "page", "ReadinessActivity", l = arrayOf(button("Back"), head("Readiness check"), text("!"), text("Ready to build"), text("One thing could be better. Nothing here stops you from playing."), button("Run again"), button("Share"), button("Copy report"), head("Graphics"), row("GPU driver", "A newer one may help with 2 games") { lit = false; acts = listOf(button("Look", "GPU driver")) }, row("Vulkan", "1.3") { lit = true }, head("Storage"), row("File access", "Allowed") { lit = true }, row("Free space", "214 GB free") { lit = true }))
    @Test fun miis() = deep("deep-miis", "page", "MiiActivity", l = arrayOf(button("Back"), head("Miis"), text("3 of 100"), row("New Mii") { opens = true }, row("Import Miis", "From Eden, yuzu or Ryujinx") { opens = true }, row("Ada") { opens = true; picture = Shots.picture("Lanternfall"); acts = listOf(button("Copy"), button("Delete")) }, row("Tolk") { opens = true; picture = Shots.picture("Glasswing") }, row("Mira") { opens = true }))
    @Test fun touch() = deep("deep-touch", "page", "TouchPage", l = arrayOf(button("Back"), head("Touch controls"), row("Show", "Auto: hides when you use a controller") { opens = true }, row("Edit layout") { opens = true }, row("Size", "100 %") { does = false }, PageItem(PageItem.SLIDER, "Size", "", android.view.View(org.robolectric.RuntimeEnvironment.getApplication())).also { it.at = 0.6f }, row("Opacity", "45 %") { does = false }, PageItem(PageItem.SLIDER, "Opacity", "", android.view.View(org.robolectric.RuntimeEnvironment.getApplication())).also { it.at = 0.4f }, row("Vibrate on press") { on = true }))
    @Test fun picture() = deep("deep-picture", "page", "PictureActivity", l = arrayOf(button("Back"), head("Picture"), button("Miis") { lit = true }, button("Firmware"), row("New Mii") { opens = true }, row("Ada") { opens = true; lit = true; picture = Shots.picture("Lanternfall") }, row("Tolk") { opens = true; picture = Shots.picture("Glasswing") }, head("Background: Blue"), button("Blue") { tint = 0xFF2F5273.toInt(); lit = true }, button("Green") { tint = 0xFF2E5140.toInt() }, button("Rose") { tint = 0xFF7A3440.toInt() }, button("Amber") { tint = 0xFF7A5A2A.toInt() }, button("Use this picture")))
    @Test fun players() { val p = RowsFacts("settings", "users", "Players and saves", "", listOf("library" to "Library", "users" to "Players and saves", "" to "", "look" to "Look and sound"), {}, {}, { listOf(row("Player", "Plays now") { opens = true; lit = true }, row("Guest", "2 saves") { opens = true }, row("Add a user") { opens = true }, button("Change picture"), button("Rename"), button("Show saves"), row("Who's playing?", "Asks when there are two or more users") { opens = true }, row("Miis", "3 Miis, shared by every user") { opens = true }) }); shot("deep-players") { RowsPage(p) {} } }

    @Test fun graphics() = shot("build-graphics") { GraphicsScreen("Saltmarsh") {} }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun graphicsUp() = shot("up-row-graphics", w = 616, h = 1245) { GraphicsScreen("Saltmarsh") {} }

    private val groups = listOf("Face buttons" to 2, "Layout" to 2, "L, R, ZL, ZR" to 1, "Left stick" to 0, "Right stick" to 0, "Stick presses" to 0, "D-pad" to 0, "+ and \u2212" to 0)
    @Test fun step() = shot("deep-step") { StepsScreen(StepFacts("Retroid Pocket Controller", groups, 6, 19, "Press L, the left shoulder button", "", listOf("Back", "Skip", "Cancel").map { button(it) }, emptyList()), false, null) { m -> HandheldPicture(m, pulse = "l", lean = PAD_SHOULDERS) } }
    @Test fun stepDone() = shot("deep-step-done") { StepsScreen(StepFacts("Retroid Pocket Controller", groups.map { it.first to 2 }, 19, 19, "All set. Try it.", "", listOf("Set up again", "Done").map { button(it) }, listOf("Layout" to "Nintendo: A on the right", "Buttons" to "14 found, 0 skipped", "Sticks" to "Both found", "D-pad" to "Found", "Rumble and motion" to "Rumble yes, motion yes")), true, null) { m -> HandheldPicture(m, setOf("south", "dup")) } }

    private class Fake : MiiDo {
        val v = HashMap<String, Int>(); var n = 0
        override fun get(field: String) = v[field] ?: if (field == "hair_type") 13 else if (field.endsWith("color")) 2 else if (field in setOf("glass_type", "beard_type", "mustache_type", "mole_type", "faceline_make", "faceline_wrinkle", "gender", "hair_flip")) 0 else 3
        override fun least(field: String) = 0
        override fun most(field: String) = if (field == "height" || field == "build") 127 else 7
        override fun set(field: String, value: Int) { v[field] = value; n++ }
        override fun name() = "Ada"
        override fun isNew() = false
        override fun canUndo() = true
        override fun undo() {}
        override fun random() {}
        override fun save() {}
        override fun leave() {}
        override fun rename() {}
        override fun back(fields: Array<String>) {}
        override fun parts() = true
        override fun stamp() = n
        override fun first(field: String) = intArrayOf(8, 1, 2, 3, 4, 5, 6, 7)
        override fun rgb(palette: Int, k: Int) = dev.peanuts.mii.MiiLook.common(k) or 0xFF000000.toInt()
        override fun look(): View? = null
        override fun show(v: View) {}
        override fun picture(field: String, k: Int, zoom: Float, px: Int, done: java.util.function.Consumer<android.graphics.Bitmap>) { if (k % 7 != 6) Shots.picture(listOf("Lanternfall", "Glasswing", "Copper Tides")[k % 3])?.let(done::accept) }
    }
    @Test fun miiEdit() = shot("deep-mii-edit", w = 1245, h = 700) { MiiEditPage(Fake()) {} }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun miiEditUp() = shot("up-row-mii", w = 616, h = 1245) { MiiEditPage(Fake()) {} }
    @Test fun report() { val a = androidx.compose.runtime.mutableStateOf(0); deep("deep-report", "popup", REPORT, l = arrayOf(text("game:Lanternfall"), head("How does it run?"), row("Can be played to the end") { picked = true }, row("Runs, with faults") { picked = false }, row("Starts, but can't be played") { picked = false }, row("Doesn't start") { picked = false }, button(SEND), button("Share the log"))) }
    private fun figures() {
        val files = activity.filesDir
        val game = "0100F1CE00010000"
        // figures and games of our own making, in the form of Peanuts' table: no picture shows a real one
        val ids = listOf("ff0001000001f102", "ff0002000002f102", "ff0003000003f102")
        val table = listOf("S\tf1\tThe Lantern Coast", "G\tff0\tThe Lantern Coast", "T\t00\tFigure", "N\t$game\tLanternfall", "N\t0100F1CE00020000\tNight Ferry", "N\t0100F1CE00030000\tGlasswing",
            "W\t0\tLights a second lamp in the harbor", "W\t1\tBrings a small gift") + ids.zip(listOf("Lamplighter", "Ferryman", "Moth Queen")).map { "A\t${it.first}\t${it.second}" } +
            listOf("U\t$game\t0\t0\t${ids.joinToString(",")}", "U\t0100F1CE00020000\t1\t0\t${ids[0]},${ids[1]}", "U\t0100F1CE00030000\t1\t0\t${ids[0]}")
        dev.peanuts.amiibo.AmiiboStand::class.java.getDeclaredField("shared").apply { isAccessible = true }.set(null, dev.peanuts.amiibo.AmiiboDb.parse(java.io.StringReader(table.joinToString("\n"))))
        ids.reversed().forEach { dev.peanuts.amiibo.AmiiboStore.fromList(files, it); Thread.sleep(15) }   // the newest stands first
        dev.peanuts.amiibo.AmiiboPage.area(activity, android.widget.LinearLayout(activity), game, "Lanternfall", true)
        dev.peanuts.amiibo.SkewerAmiibo.open(activity)
    }
    @Test fun amiibo() { fill(); figures(); val p = RowsFacts("area", "amiibo", "amiibo", "", listOf("graphics" to "Picture and speed", "mods" to "Mods and cheats", "companion" to "Companion", "saves" to "Saves", "options" to "Game options", "controls" to "Controls", "amiibo" to "amiibo", "help" to "Help"), {}, {}, { emptyList() }); shot("deep-amiibo") { RowsPage(p) {} } }
    @Test fun amiiboOne() { figures(); val f = FiguresFacts.now!!.yours().first(); deep("deep-amiibo-one", "popup", FIGURE, l = FiguresFacts.now!!.details(f)!!.toTypedArray()) }
}

/** The same pages on a phone held upright: the whole configuration is upright, not only the picture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w411dp-h830dp-port-hdpi")
class UprightPagesTest : Shots() {
    @org.junit.Before fun mode() = keysOnly()
    private fun x(kind: Int, title: String, line: String = "", more: PageItem.() -> Unit = {}) = PageItem(kind, title, line, View(activity)).apply(more)
    private fun row(title: String, line: String = "", more: PageItem.() -> Unit = {}) = x(PageItem.ROW, title, line, more)
    private fun text(t: String) = x(PageItem.TEXT, t)
    private fun head(t: String) = x(PageItem.HEAD, t)
    private fun button(t: String, line: String = "", more: PageItem.() -> Unit = {}) = x(PageItem.BUTTON, t, line, more)
    private fun deep(name: String, kind: String, key: String, w: Int = 616, h: Int = 1245, vararg l: PageItem) { val p = RowsFacts(kind, key, key, "", emptyList(), {}, {}, { l.toList() }); shot(name, w = w, h = h) { DeepPage(p, {}) } }
    private val groups = listOf("Face buttons" to 2, "Layout" to 2, "L, R, ZL, ZR" to 1, "Left stick" to 0, "Right stick" to 0, "Stick presses" to 0, "D-pad" to 0, "+ and \u2212" to 0)
    @Test fun stepUp() = shot("up-step", w = 616, h = 1245) { StepsScreen(StepFacts("Retroid Pocket Controller", groups, 10, 19, "Push the left stick to the right", "All the way, then let go.", listOf("Back", "Skip", "Cancel").map { button(it) }, emptyList()), false, null) { m -> HandheldPicture(m, pulse = "ls-right") } }
    @Test fun storageUp() = deep("up-storage", "popup", "Storage", 616, 1245, text("Found 18.4 GB that can go; 6.1 GB ticked. Saves are never listed or removed."), head("Old builds \u00B7 12.0 GB"), row("Copper Tides 1.2.0 \u00B7 6.1 GB") { on = true }, row("Night Ferry 1.0 \u00B7 5.9 GB") { on = false }, button("Remove ticked"))
    /** A phone held upright with the setting Controller on: the hints stay. */
    @Test fun withHints() {
        app.hearth.skewer.SkewerLook.controller(activity, 1)
        deep("up-storage-hints", "popup", "Storage", 616, 1245, head("Old builds \u00B7 12.0 GB"), row("Copper Tides 1.2.0 \u00B7 6.1 GB") { on = true }, button("Close"), button("Delete the ticked"))
        app.hearth.skewer.SkewerLook.prefs(activity).edit().clear().commit()
    }
    /** The twelve accents, with the pages' own upright layout. */
    @Test fun accents() {
        val v = View(activity); val p = app.hearth.skewer.SkewerLook.prefs(activity)
        fun row(t: String, l: String) = PageItem(PageItem.ROW, t, l, v).apply { opens = true }
        val l = listOf(PageItem(PageItem.HEAD, "Look", "", v), row("Look", "Dark"), row("Accent", "Blue"), PageItem(PageItem.ROW, "Animations", "", v).apply { on = true })
        p.edit().clear().putBoolean("follow_hearth", false).putString("accent", "Blue").commit(); jumpTo = "Accent"
        shot("up-rows-accent", w = 616, h = 1245) { RowsPage(RowsFacts("settings", "look", "Look and sound", "", listOf("library" to "Library", "hearth" to "Hearth", "" to "", "look" to "Look and sound", "controls" to "Controls"), {}, {}, { l })) {} }
        p.edit().clear().commit()
    }
}

/** What is new with kit 31: the rows of Controls and Players and saves, the question where saves go, B as the button that confirms, and a phone with a controller. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class NamesShotsTest : Shots() {
    private fun row(t: String, line: String = "", more: PageItem.() -> Unit = {}) = PageItem(PageItem.ROW, t, line, View(activity)).apply { opens = true; more() }
    private fun head(t: String) = PageItem(PageItem.HEAD, t, "", View(activity))
    private fun page(name: String, key: String, title: String, l: List<PageItem>) = shot(name) { RowsPage(RowsFacts("settings", key, title, "", listOf("users" to "Players and saves", "look" to "Look and sound", "controls" to "Controls"), {}, {}, { l })) {} }
    private val controls get() = listOf(head("Controllers"), row("Controller", "Auto"), row("Button layout", app.hearth.skewer.SkewerLook.letter(activity, true) + " confirms"), row(LEARN_ROW, ""), row(LETTER_ROW, "Not set"), row("Controllers", "1 connected"), row("Button mapping", "Default"), head("Touch"), row("Touch controls", "Auto"))
    @Test fun controls() = page("rows-controls", "controls", "Controls", controls)
    /** B confirms: the hints show the other letters, and a press on B is the menus' A. */
    @Test fun other() {
        val c = activity; app.hearth.skewer.SkewerLook.put(c, "confirm_b", true)
        org.junit.Assert.assertEquals("B", app.hearth.skewer.SkewerLook.letter(c, true))
        org.junit.Assert.assertEquals(android.view.KeyEvent.KEYCODE_BUTTON_A, app.hearth.skewer.SkewerLook.own(c, android.view.KeyEvent(0, android.view.KeyEvent.KEYCODE_BUTTON_B)).keyCode)
        page("rows-controls-b", "controls", "Controls", controls)
        app.hearth.skewer.SkewerLook.prefs(c).edit().clear().commit()
    }
    @Test fun theme() = page("rows-theme", "look", "Look and sound", listOf(head("Look"), row("Look", "Dark"), row("Accent", "Amber"), row("Animations") { on = true; opens = false }, head("Sound"), row("Haptics", "System")))
    /** The backup of the settings, and the line while the SD card with the Hearth folder is out. What the texts leave out has to be readable in full. */
    @Test fun backup() {
        fun l(line: String, newest: String) = listOf(head("Backup"), row("Back up now", line), row("Weekly backup").apply { on = true; opens = false }, row("Restore", newest))
        val out = "Hearth folder not found"
        jumpTo = "Back up now"; page("rows-backup", "app", "System", l("Into Backups in the Hearth folder", "Newest: 28 Dec 2026, 16:10"))
        jumpTo = "Restore"; page("rows-backup-restore", "app", "System", l("Into Backups in the Hearth folder", "Newest: 28 Dec 2026, 16:10"))
        jumpTo = "Weekly backup"; page("rows-backup-card-out", "app", "System", l(out, out)); jumpTo = null
    }
    @Test fun saves() = page("rows-saves", "users", "Players and saves", listOf(head("Users"), row("Add a user"), row("Who's playing?", "Asks at the start"), head("Saves"), row("Saves folder"), row(SAVES_ROW), head("amiibo"), row("amiibo", "None yet"))).also { jumpTo = null }
    @Test fun question() {
        val f = PopupFacts(SavesPlace.ASK, listOf(PageItem(PageItem.TEXT, "Skewer plays from this folder. Your saves are copied there and checked, and nothing is deleted.", "", View(activity)), row("In the Hearth folder", "Internal storage, Hearth, Saves, Skewer"), row("Another folder", "Choose one yourself")),
            emptyList(), -1)
        val p = Popup(activity, { f }) {}
        shot("pop-saves-place", before = { Popups.open(p); settle(600) }) { Ground { PopupHost(activity) {} } }
        Popups.closed(p)
    }
    @Test fun hearthFolder() {
        val root = java.nio.file.Files.createTempDirectory("sd").toFile()
        org.junit.Assert.assertNull(SavesPlace.hearthIn(root))
        java.io.File(root, "Hearth").mkdirs(); org.junit.Assert.assertNull("an empty folder of that name is none", SavesPlace.hearthIn(root))
        java.io.File(root, "Hearth/Roms").mkdirs(); org.junit.Assert.assertEquals("Hearth", SavesPlace.hearthIn(root)?.name)
    }
}

