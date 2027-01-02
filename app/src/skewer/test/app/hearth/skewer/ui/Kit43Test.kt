package app.hearth.skewer.ui

import android.view.View
import android.widget.SeekBar
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireControllerMode
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What came with kit 43: quiet buttons, the window for a value, the tour that lets nothing through, the first row of a page, messages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class Kit43Test : Shots() {
    @Before fun pad() { keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal) }
    @After fun clean() { Popups.open.clear(); SkewerTour.on = false; HomeState.start = false; HomeState.search = false; Model.accessNeeded = false; SkewerMessage.gone(); SkewerLook.prefs(activity).edit().clear().commit() }
    private fun row(t: String, l: String = "", f: PageItem.() -> Unit = {}) = PageItem(PageItem.ROW, t, l, View(activity)).apply { opens = true; f() }
    private fun hints(v: View) = Room.labels(v).filter { ", " in it }

    // ---- Buttons ----

    /** No button of a window, a tour's card or a tip has the glass look: every one that stands in such a card names its own style, and it is never that one. */
    @Test fun neverGlass() {
        val code = listOf("src/skewer/kotlin/app/hearth/skewer", "app/src/skewer/kotlin/app/hearth/skewer").map(::File).first { it.isDirectory }.walkTopDown().filter { it.extension == "kt" }.toList()
        val cards = Regex("\\bFire(DialogCard|AboutDialog|TourCard|Tip|TipCard)\\(")
        var seen = 0
        for (f in code) {
            val s = f.readText()
            for (m in cards.findAll(s)) {
                // the call with its own brackets and the block behind it
                var i = m.range.last; var deep = 0
                while (i < s.length) { if (s[i] == '(' || s[i] == '{') deep++ else if (s[i] == ')' || s[i] == '}') { deep--; if (deep == 0 && s.substring(i + 1).trimStart().firstOrNull() != '{') break }; i++ }
                for (b in Regex("FireButton\\(").findAll(s.substring(m.range.first, i))) {
                    seen++
                    val line = s.substring(m.range.first + b.range.first).substringBefore('\n')
                    val style = Regex("style = (.*?), animate").find(line)?.groupValues?.get(1).orEmpty()
                    assertTrue("${f.name}: a button of a window without a style of its own: $line", style.isNotEmpty() && "Glass" !in style)
                }
            }
        }
        assertTrue("buttons were found: $seen", seen >= 8)
    }

    @Test fun styles() {
        fun look(vararg l: Pair<String, Boolean>): List<FireButtonStyle> { val all = l.map { (n, main) -> PopupButton(n, main, true, false) {} }; return all.map { WindowButtons.style(it, all) } }
        val a = FireButtonStyle.Accent; val q = FireButtonStyle.Quiet
        for (lone in listOf("OK", "Close", "Cancel", "Hide", "Done")) assertEquals("$lone alone", listOf(q), look(lone to true))
        for (yes in listOf("Delete", "Clear all", "Restore", "Remove", "Update anyway", "Stop and play", "Done", "OK", "Continue")) for (no in listOf("Cancel", "Not now", "Later")) assertEquals("$no, $yes", listOf(q, a), look(no to false, yes to true))
        assertEquals("a folder's window: both quiet", listOf(q, q), look("Remove" to false, "Close" to true))
        assertEquals("alone, but it does something", listOf(a), look("Open settings" to true))
    }

    /** Every question that deletes or replaces starts on Cancel, and its yes has the accent. */
    @Test fun careful() {
        fill(); BackupAsk.inSetup(activity, File("skewer-backup-20261226-180400.json"), 0)
        shot("ask-restore", look = { v -> assertEquals("Cancel", Popups.top(activity)!!.at); assertTrue("Restore" in Room.texts(v)) }) { Box { PopupHost(activity) {} } }
        Popups.open.clear()
        var emptied = 0; var keys: Keys? = null
        val done = listOf("Lanternfall", "Glasswing").map { Finished(it, "Today", it, "Ready to play", "18 min", true, {}, { emptied++ }) }
        shot("ask-clear", keep = false, look = { v ->
            assertTrue(Room.press(v, "Clear all")); settle(600); v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(1245, 700, android.graphics.Bitmap.Config.ARGB_8888))); settle(600)
            print("ask-clear", v, 1245, 700)
            assertEquals("one row of hints", listOf("A, Select", "B, Back"), hints(v).filter { it.startsWith("A,") || it.startsWith("B,") || it.startsWith("X,") })
            val b = Focused.bounds!!; val no = Room.box(v, "Cancel")!!; assertTrue("the focus is on Cancel: $b, $no", no.centerX() in b.left..b.right && no.centerY() in b.top..b.bottom)
            keys!!.b!!.invoke(); settle(400); assertTrue("B only closes it", "Clear the list?" !in Room.texts(v)); assertEquals(0, emptied)
        }) { HistoryScreen(HistoryFacts(done) {}) { keys = it } }
    }

    /** One button: one hint, "A" and its word; a button that can't be pressed has none. */
    @Test fun oneButton() {
        for (word in listOf("OK", "Close", "Cancel")) for (text in listOf("No log yet.", "What this window says goes on for a while. ".repeat(20))) {
            var ran = 0
            Popups.open(Popup(activity, { PopupFacts("What happened", listOf(PageItem(PageItem.TEXT, text, "", View(activity))), listOf(PopupButton(word, true, true, false) { ran++ }), -1) }) {})
            shot("one-button", keep = false, look = { v -> assertEquals(listOf("A, $word"), hints(v)); Focused.click!!.invoke(); assertEquals(1, ran) }) { Box { PopupHost(activity) {} } }
            Popups.open.clear()
        }
        Popups.open(Popup(activity, { PopupFacts("Wait", listOf(PageItem(PageItem.TEXT, "Not yet.", "", View(activity))), listOf(PopupButton("Go on", true, false, false) {}), -1) }) {})
        shot("grey-button", keep = false, look = { v -> assertEquals(emptyList<String>(), hints(v)) }) { Box { PopupHost(activity) {} } }
    }

    /** Peanuts' windows without a title say what happened. */
    @Test fun titles() {
        fun of(s: String) = untitled(PopupFacts("", listOf(PageItem(PageItem.TEXT, s, "", View(activity))), emptyList(), -1))!!.let { it.title to it.items.joinToString { x -> x.title } }
        assertEquals("No log yet" to "Skewer writes one each time a game runs.", of("No log yet."))
        assertEquals("Removing" to "", of("Removing\u2026"))
        assertEquals("Not restored" to "The folder is full.", of("Not restored: the folder is full."))
        assertEquals("Removed", of("1.2 GB freed.").first); assertEquals("Not right now", of("Lanternfall is running: stop it first.").first)
        assertEquals("That didn\u2019t work", of("The copy of Lanternfall failed (disk), and nothing of it is kept in the folder").first)
    }

    // ---- The window for a value ----

    @Test fun value() {
        fun open(live: MutableList<Int>, done: MutableList<Int>) = SliderWindow.open(activity, "Sound volume", 0, 100, 5, 60, "%", { live += it }, { done += it })
        var keys: Keys? = null
        val host: @androidx.compose.runtime.Composable () -> Unit = { fill(); Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) { keys = it } }
        val live = ArrayList<Int>(); val done = ArrayList<Int>()
        open(live, done)
        shot("value", look = { v ->
            assertEquals("the focus starts on the bar", "Sound volume", Popups.top(activity)!!.at)
            assertEquals(listOf("\u25C0\u25B6, Change", "A, Done", "B, Cancel"), hints(v).takeLast(3))
            Focused.step!!.invoke(1); settle(200); Focused.step!!.invoke(1); settle(200)
            assertEquals("heard at once", listOf(65, 70), live); assertTrue("70%" in Room.texts(v))
            keys!!.b!!.invoke(); settle(300)
            assertEquals("B brings the old one back", 60, live.last()); assertNull(Popups.top(activity)); assertEquals(emptyList<Int>(), done)
        }) { host() }
        live.clear(); open(live, done)
        shot("value-done", keep = false, look = { _ -> Focused.step!!.invoke(-1); settle(200); Focused.click!!.invoke(); settle(300); assertEquals("A keeps it", listOf(55), done); assertNull(Popups.top(activity)) }) { host() }
        live.clear(); done.clear(); open(live, done)
        shot("value-beside", keep = false, look = { v -> Focused.step!!.invoke(-1); settle(200); Room.finger(v, 20f, 200f) { settle(60) }; settle(400); assertEquals("a tap beside it brings the old one back", listOf(55, 60), live); assertNull(Popups.top(activity)) }) { host() }
        live.clear(); open(live, done)
        shot("value-finger", keep = false, look = { v ->
            val b = Room.called(v, "Sound volume")!!; Room.finger(v, b.left + b.width() * 0.1f, b.centerY()) { settle(60) }; settle(300)
            assertTrue("a finger changes it: $live", live.isNotEmpty() && live.last() < 30); assertTrue("and the window stays", Popups.top(activity) != null)
            val ok = Room.box(v, "Done", v.height - 84f)!!; Room.finger(v, ok.centerX(), ok.centerY()) { settle(60) }; settle(300); assertEquals(live.last(), done.single())
        }) { host() }
    }

    /** A bar of Peanuts' in a row opens the window, its steps are the player's own, and Cancel brings the old value back. In the touch controls it stays in its row. */
    @Test fun bars() {
        val heard = ArrayList<Int>()
        val bar = SeekBar(activity).apply { max = 14; progress = 6; setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(b: SeekBar, p: Int, user: Boolean) { if (user) heard += p }
            override fun onStartTrackingTouch(b: SeekBar) {}; override fun onStopTrackingTouch(b: SeekBar) {}
        }) }
        val items = { listOf(PageItem(PageItem.SLIDER, "Second screen brightness", "${30 + bar.progress * 5}%", bar).apply { at = bar.progress / 14f }, row("Black background")) }
        var keys: Keys? = null
        shot("value-row", look = { v ->
            assertTrue("A, Change" in hints(v)); Focused.click!!.invoke(); settle(900)
            assertEquals("Brightness", Popups.top(activity)!!.title); Focused.step!!.invoke(1); settle(300)
            assertEquals(listOf(7), heard); keys!!.b!!.invoke(); settle(400); assertEquals(6, bar.progress); assertNull(Popups.top(activity))
        }) { Covered(activity) { RowsPage(RowsFacts("settings", "screens", "Second screen", "", listOf("screens" to "Second screen", "look" to "Look and sound"), {}, {}, { items() })) {} }; PopupHost(activity) { if (it != null) keys = it } }
        val touch = { listOf(PageItem(PageItem.SLIDER, "Size", "100%", bar).apply { at = 0.5f }) }
        shot("value-touch", keep = false, look = { v -> assertFalse("A, Change" in hints(v)); Focused.step!!.invoke(1); settle(200); assertEquals(7, bar.progress); assertNull(Popups.top(activity)) }) { DeepPage(RowsFacts("page", "TouchPage", "TouchPage", "", emptyList(), {}, {}, { touch() }), {}) }
    }

    // ---- The tour ----

    /** While the tour runs nothing behind it answers a finger, neither beside the card nor on the lit item; the card's buttons and the tour's own hints do. */
    private fun tour(w: Int, h: Int) {
        for (pad in listOf(true, false)) {
            SkewerLook.controller(activity, (if (pad) FireControllerMode.On else FireControllerMode.Off).ordinal)
            val done = ArrayList<String>()
            val act = object : HomeActions { override fun settings() { done += "settings" }; override fun builds() { done += "builds" }; override fun buildAll() { done += "all" }; override fun addGames() { done += "add" }; override fun access() { done += "access" }; override fun rescan() { done += "scan" } }
            val steps = SkewerTour.steps(true, false, !pad) {}
            for (i in steps.indices) {
                fill(); tourSpots.clear(); tourParts.clear()
                shot("tour-finger", w = w, h = h, keep = false, before = { SkewerTour.at = i; SkewerTour.on = true }, look = { v ->
                    val what = "${w}x$h, ${if (pad) "controller" else "touch"}, card ${i + 1}"
                    fun frame() = repeat(3) { v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888))); settle(60) }   // a new card is measured in one frame and placed in the next
                    fun tap(x: Float, y: Float, own: Boolean = false) { // the card and the tour's own hints answer, whatever lies under them
                        if (!own && (tourCard.contains(androidx.compose.ui.geometry.Offset(x, y)) || listOf("A, Next", "B, Back", "Start, Skip tour").any { h -> Room.called(v, h)?.let { x >= it.left - 24 && x <= it.right + 24 && y >= v.height - 84f } == true })) return
                        Room.finger(v, x, y) { settle(60) }; settle(250); frame() }
                    steps[i].target?.let { t -> val r = tourSpots[t]!!; tap(r.left + 4, r.center.y); tap(r.center.x, r.top + 4); tap(r.right - 4, r.center.y) }
                    for ((x, y) in listOf(0.03f to 0.05f, 0.5f to 0.04f, 0.97f to 0.05f, 0.02f to 0.6f, 0.98f to 0.6f)) tap(w * x, h * y)
                    assertEquals("$what: nothing behind it", emptyList<String>(), done); assertEquals("all", HomeState.tab); assertFalse(HomeState.search); assertFalse(HomeState.start); assertNull(HomeState.options)
                    assertEquals("$what: the card stays", i, SkewerTour.at); assertTrue(SkewerTour.on)
                    // the card's own button, then the hint for it
                    if (i < steps.lastIndex) {
                        val b = Room.box(v, "Next", v.height - 84f)!!; tap(b.centerX(), b.centerY(), true); assertEquals("$what: Next", i + 1, SkewerTour.at)
                        assertTrue("$what: ${Room.texts(v)}", Room.tap(v, "Back") { settle(80) }); settle(300); frame()
                        assertTrue("$what: ${Room.texts(v)}", Room.tap(v, "Next") { settle(80) }); settle(300); assertEquals("$what: Next, by its hint", i + 1, SkewerTour.at); frame()
                        assertTrue(Room.tap(v, "Back") { settle(80) }); settle(300); frame(); assertEquals("$what: Back", i, SkewerTour.at)
                        assertTrue("$what: ${Room.labels(v)}", Room.tap(v, "Skip tour") { settle(80) }); settle(300); assertFalse("$what: Skip tour", SkewerTour.on)
                    } else { val b = Room.box(v, steps[i].next, v.height - 84f)!!; tap(b.centerX(), b.centerY(), true); assertFalse("$what: ${steps[i].next}", SkewerTour.on) }
                }) { HomeScreen(act) {} }
                SkewerTour.on = false
            }
        }
    }
    @Test fun tourWide() = tour(1245, 700)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun tourSquare() = tour(720, 720)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun tourUpright() = tour(540, 1170)

    // ---- The first row ----

    /** L1, R1, a tap on a tab and a card lead to a page's first row, also in a game's areas; a found setting, and coming back from a page inside, do not. */
    @Test fun firstRows() {
        fill(); Model.game = GameShotsTest.facts("Lanternfall")
        for (kind in listOf("settings", "area")) {
            val keys1 = if (kind == "settings") listOf("look", "controls", "app") else listOf("graphics", "mods", "saves")
            var at by mutableStateOf(keys1[0]); var turn by mutableStateOf(0); var shows by mutableStateOf(true)
            val tabs = keys1.map { it to "Tab $it" }
            fun facts(k: String) = RowsFacts(kind, k, "Tab $k", "", tabs, { at = it }, {}, { List(4) { row("$k $it") } })
            var keys: Keys? = null
            jumpTo = "${at} 2"
            shot("first-row", keep = false, look = { v ->
                fun on(want: String, why: String) { settle(900); assertEquals("$kind: $why", want, RowsState.focused) }
                on("${keys1[0]} 2", "a found setting opens on itself")
                keys!!.r1!!.invoke(); on("${keys1[1]} 0", "R1"); keys!!.l1!!.invoke(); on("${keys1[0]} 0", "L1, though the page was left on another row")
                jumpTo = "${keys1[0]} 3"; turn++; on("${keys1[0]} 3", "moved down")
                turn++; on("${keys1[0]} 3", "back from a page inside")
                keys!!.r1!!.invoke(); settle(600); assertTrue(Room.tap(v, "Tab ${keys1[0]}") { settle(60) }); settle(600); keysOnly(); on("${keys1[0]} 0", "a tap on the tab")
                if (kind == "settings") {
                    jumpTo = "${keys1[0]} 3"; turn++; on("${keys1[0]} 3", "moved down"); shows = false; settle(900); Focused.click!!.invoke(); shows = true; on("${keys1[0]} 0", "its card")
                }
            }) {
                if (shows) androidx.compose.runtime.key(turn) { RowsPage(androidx.compose.runtime.remember(at) { facts(at) }) { keys = it } }
                else SettingsScreen(keys1.map { SettingsCard(it, "Card $it", "") }, object : SettingsActions { override fun open(key: String) { at = key }; override fun search(words: String) = emptyList<PageItem>(); override fun back() {} }) {}
            }
        }
    }

    // ---- Rows that Hearth sets ----

    @Test fun hearths() {
        SkewerLook.prefs(activity).edit().putBoolean("follow_hearth", true).putString("hearth_mode", "dark").putString("hearth_accent", "Amber").putInt("hearth_volume", 45).putInt("hearth_blur", 20).putInt("background_blur", 3).commit()
        assertEquals("Hearth's while Match Hearth is on", 20, SkewerLook.blur(activity))
        val l = listOf(PageItem(PageItem.HEAD, "Look", "", View(activity)), row("Sound volume", "As in Hearth. 45%"), row(BLUR_ROW, "As in Hearth. 20"), row("Animations") { on = true })
        jumpTo = BLUR_ROW
        shot("look-hearth", look = { v ->
            assertTrue("no word for A: ${hints(v)}", hints(v).none { it.startsWith("A,") })
            Hand.pressed(android.view.KeyEvent(0, 20)); Focused.click!!.invoke(); settle(200); assertNull("A does nothing", SkewerMessage.says)
            Hand.touched(); assertTrue(Room.tap(v, "Set in Hearth") { settle(60) }); settle(200)
            assertEquals("Hearth sets this. See Settings, Hearth", SkewerMessage.says); assertNull(Popups.top(activity)); SkewerMessage.gone()
        }) { RowsPage(RowsFacts("settings", "look", "Look and sound", "", listOf("look" to "Look and sound", "app" to "System"), {}, {}, { l })) {} }
        SkewerLook.prefs(activity).edit().remove("hearth_blur").commit(); assertEquals("an older Hearth says none: Skewer's own", 3, SkewerLook.blur(activity))
        SkewerLook.prefs(activity).edit().clear().commit(); assertEquals(12, SkewerLook.blur(activity))
    }

    /** "See-through menus" while Skewer matches Hearth: locked, with Hearth's value; on AMOLED the line about it stays. With an older Hearth, or none, it is Skewer's own switch. */
    private fun glassRow(form: String, w: Int, h: Int) {
        for (large in listOf(false, true)) for ((sees, mode, want) in listOf(Triple(1, "dark", "On \u00B7 Set in Hearth"), Triple(0, "amoled", "Off \u00B7 Set in Hearth"), Triple(-1, "dark", null))) {
            org.robolectric.RuntimeEnvironment.setFontScale(if (large) 1.3f else 1f)
            SkewerLook.prefs(activity).edit().clear().putBoolean("follow_hearth", true).putString("hearth_mode", mode).putString("hearth_accent", "Amber").putBoolean("see_through", sees == 0).apply { if (sees >= 0) putBoolean("hearth_see_through", sees == 1) }.commit()
            var pressed = 0; val l = listOf(PageItem(PageItem.HEAD, "Look", "", View(activity)), row(GLASS_ROW, glassLine(activity)) { on = SkewerLook.seeThrough(activity); act = Runnable { pressed++ } }, row("Animations") { on = true })
            assertEquals("Hearth's counts", sees == 1, SkewerLook.seeThrough(activity)); jumpTo = GLASS_ROW
            shot("look-glass-$form-${if (sees == 1) "on" else if (sees == 0) "off" else "own"}${if (large) "-large" else ""}", if (mode == "amoled") app.hearth.skewer.firelight.FireMode.Amoled else app.hearth.skewer.firelight.FireMode.Dark, w, h, keep = sees >= 0, look = { v ->
                val t = Room.texts(v); if (want != null) assertTrue("$t", want in t) else assertTrue("$t", t.none { "Set in Hearth" in it })
                assertTrue("$t", (if (mode == "amoled") app.hearth.skewer.firelight.FireSettingWords.SEE_THROUGH_AMOLED else app.hearth.skewer.firelight.FireSettingWords.SEE_THROUGH_SUB) in t); assertTrue("$t", t.none { "as in Hearth" in it })
                assertEquals("nothing is cut", emptyList<String>(), Room.cut(v).filter { it == GLASS_ROW || it == want })
                Focused.click!!.invoke(); settle(100); assertEquals("A only where it is Skewer's own", if (want == null) 1 else 0, pressed)
            }) { RowsPage(RowsFacts("settings", "look", "Look and sound", "", listOf("look" to "Look and sound", "app" to "System"), {}, {}, { l })) {} }
        }
        org.robolectric.RuntimeEnvironment.setFontScale(1f)
    }
    @Test fun glassRowWide() = glassRow("wide", 1245, 700)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun glassRowClassic() = glassRow("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun glassRowSquare() = glassRow("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun glassRowSideways() = glassRow("low", 1170, 540)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun glassRowUpright() = glassRow("up", 616, 1245)

    // ---- Messages ----

    @Test fun notes() {
        fun n(s: String) = Notes.of(s).let { it.text to it.ok }
        assertEquals("Keys loaded" to true, n("Keys loaded")); assertEquals("All cheats are off" to true, n("All cheats are off."))
        assertEquals("1 game is in the build queue" to null, n("1 game is in the build queue.")); assertEquals("Pick the mod\u2019s zip file".replace('\u2019', '\'') to null, n("Pick the mod's zip file"))
        assertEquals("Could not save the order. Try again" to false, n("Could not save the order: /data/user/0/x: open failed: EACCES (Permission denied)"))
        assertEquals("GPU driver not installed. Try again" to false, n("GPU driver not installed: java.util.zip.ZipException: bad header"))
        assertEquals("That page on GitHub can\u2019t be read. Try again later" to false, n("someone/some-driver: HTTP 403"))
        assertEquals("No browser here. The report is copied" to false, n("No browser here. The report is copied."))
        assertEquals("It was not removed: the app's storage refused. Try again".length <= Notes.MOST, true)
        for (s in listOf("Your save could not be copied into the folder you picked. This start plays it where it is, in the app's own storage, as before.", "A very long thing happened to the game " + "word ".repeat(40))) assertTrue(Notes.of(s).text, Notes.of(s).text.length <= Notes.MOST + 1)
        assertEquals("Not enough room. Free some space, then try again", Notes.wrong(java.io.IOException("write failed: ENOSPC (No space left on device)")))
        assertEquals("This backup is broken", Notes.wrong(java.io.IOException("This backup is broken"))); assertEquals("That did not work. Try again", Notes.wrong(IllegalStateException("x.y.Z")))
        assertEquals("That did not work. Try again", Notes.wrong(java.io.IOException("skewer-backup.json can't be written")))
    }

    /** 12 above whatever bar is there: the hints, a phone's row, the large buttons of a page. */
    @Test fun above() {
        fill(); HomeState.tab = "all"
        shot("message", before = { SkewerMessage.show("Settings backed up"); settle(200) }, look = { v ->
            val one = 1.5f * app.hearth.skewer.SkewerScale.of(activity); val b = Room.box(v, "Settings backed up")!!
            assertTrue("$b in ${v.height}", b.bottom < v.height - (56 + 12) * one)
        }) { Box { HomeScreen(home) {}; SkewerMessage.Host(this) } }
    }
}
