package app.hearth.skewer.ui

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerScale
import app.hearth.skewer.firelight.FireControllerMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The screens that kit 43 changed, in every shape a device can have, with the usual letters and with Android's largest usual ones: no word is cut that has to be
 * read in full, no window reaches into the bar, every button keeps its height. The pictures with large letters are only for looking (dev-).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
abstract class Forms(private val form: String, private val w: Int, private val h: Int, private val pad: Boolean) : Shots() {
    @Before fun mode() { keysOnly(); SkewerLook.controller(activity, (if (pad) FireControllerMode.On else FireControllerMode.Off).ordinal); if (!pad) Hand.touched() }
    @After fun clean() { Popups.open.clear(); HomeState.options = null; HomeState.start = false; HomeState.search = false; HomeState.words = ""; HomeState.tab = "all"; Model.accessNeeded = false; SkewerLook.prefs(activity).edit().clear().commit(); used.value = false }
    @Suppress("UNCHECKED_CAST")
    private val used get() = app.hearth.skewer.firelight.FireController::class.java.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(app.hearth.skewer.firelight.FireController) as androidx.compose.runtime.MutableState<Boolean>

    private fun see(name: String, whole: List<String> = emptyList(), before: () -> Unit = {}, look: (View) -> Unit = {}, content: @Composable () -> Unit) {
        for (letters in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setFontScale(letters)
            try { shot((if (letters > 1f) "dev-letters-" else if (form == "low") "dev-" else "") + "form-$form-$name", w = w, h = h, before = before, look = { v ->
                val what = "$form, $name, letters $letters"
                val said = Room.texts(v); val cut = Room.cut(v)
                for (t in whole) assertTrue("$what: \"$t\" shows: $said", said.any { it == t })
                assertEquals("$what: cut", emptyList<String>(), whole.filter { it in cut })
                assertEquals("$what: squashed", emptyList<String>(), Room.squashed(v))
                // the names of games may end in dots, no other word with the usual letters
                if (letters == 1f && form in listOf("43", "square")) assertEquals("$what: words cut", emptyList<String>(), cut.filter { c -> Model.games.none { it.name == c } && c !in listOf("Lanternfall", "Saltmarsh") })
                val bar = v.height - 56 * 1.5f * SkewerScale.of(activity) + 1
                assertTrue("$what: a window ends in the bar", Room.ends(v).all { it <= bar })
                for (t in whole) Room.box(v, t)?.let { b -> assertTrue("$what: \"$t\" at $b of $w x $h", b.left >= -1 && b.right <= w + 1 && b.top >= -1 && b.bottom <= h + 1) }
                look(v)
            }, content = content) } finally { RuntimeEnvironment.setFontScale(1f) }
        }
    }
    private fun x(k: Int, t: String, l: String = "", f: PageItem.() -> Unit = {}) = PageItem(k, t, l, View(activity)).apply(f)
    private fun row(t: String, l: String = "", f: PageItem.() -> Unit = {}) = x(PageItem.ROW, t, l) { opens = true; f() }
    private fun empty(tab: String) { fill(); Model.home(Shots.games().filter { if (tab == "ready") it.kind == 1 else it.kind == 0 }, false, true, listOf("/storage/games"), false, null); HomeState.tab = tab }

    // ---- The library

    @Test fun access() { fill(); Model.home(emptyList(), false, true, emptyList(), true, null); see("access", listOf("Skewer can\u2019t see your games yet", "Android asks for it on its own page.", "Allow access")) { HomeScreen(home) {} } }
    @Test fun ready() { empty("ready"); see("none-ready", listOf("Nothing is ready yet", "Build a game first, then it shows up here.")) { HomeScreen(home) {} } }
    @Test fun build() { empty("build"); see("none-build", listOf("Everything is built", "New games show up here.", "Look for new games")) { HomeScreen(home) {} } }
    @Test fun options() { fill(); see("options", listOf("Lanternfall"), before = { HomeState.options = Model.games.first { it.id == "Lanternfall" } }) { HomeScreen(home) {} } }
    @Test fun start() { fill(); see("start", listOf("Settings"), before = { HomeState.start = true }) { HomeScreen(home) {} } }
    @Test fun grid() { fill(); see("grid") { HomeScreen(home) {} } }
    @Test fun showcase() { fill(); SkewerLook.view(activity, 2); see("showcase") { HomeScreen(home) {} } }
    /** Three results stand below the keys in full on a square screen with the usual letters. */
    @Test fun search() {
        fill(); HomeState.search = true; HomeState.words = "a"
        see("search", look = { v -> if (form == "square" && RuntimeEnvironment.getFontScale() == 1f) {
            val names = Room.texts(v).filter { t -> Model.games.any { it.name == t } }.take(3); assertEquals("$names", 3, names.size)
            val end = v.height - 56 * 1.5f * SkewerScale.of(activity)
            for (n in names) Room.box(v, n)!!.let { b -> assertTrue("$n at $b, the bar at $end", b.bottom <= end) }
        } }) { HomeScreen(home) {} }
    }
    @Test fun message() { fill(); see("message", before = { SkewerMessage.show("Restored, but 2 pictures are not there any more", ok = false); settle(200) }, look = { SkewerMessage.gone() }) { Box { HomeScreen(home) {}; SkewerMessage.Host(this) } } }

    // ---- Windows and menus

    private fun window(name: String, open: () -> Unit, whole: List<String>) { fill(); open(); see(name, whole) { Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) {} } }
    @Test fun value() = window("value", { SliderWindow.open(activity, "Background blur", 0, 30, 1, 12, "", {}, {}) }, listOf("Background blur", "Cancel", "Done", "12"))
    @Test fun restore() = window("restore", { BackupAsk.inSetup(activity, java.io.File("skewer-backup-20261226-180400.json"), 0) }, listOf("Restore this backup?", "Cancel", "Restore"))
    @Test fun update() = window("no-backup", { BackupAsk.anyway(activity, "There is no Hearth folder, so your settings were not backed up.") {} }, listOf("Update without a backup?", "Not now", "Update anyway"))
    @Test fun permission() = window("permission", { Access.press(activity, Access.Kind.Alarms) }, listOf("Allow alarms?", "Not now", "Continue"))
    @Test fun clear() { fill(); see("clear", listOf("Clear the list?", "Cancel", "Clear all")) { Box { Ground {}; Ask("Clear the list?", "The builds themselves stay. Only this list of what ended is emptied.", "Clear all", {}) {} } } }
    /** The menu behind a row's round button: as wide as the one of a game, and it scrolls where it does not fit. */
    @Test fun rowMenu() = see("row-menu", listOf("Ada"), look = { v -> assertEquals("as wide as the menu of a game", (300f - 16f) * 1.5f * SkewerScale.of(activity), Room.box(v, "Entry 1")!!.width(), 2f) }) {
        Box { Ground {}; TouchMenuHost(TouchMenu("Ada", List(8) { "Entry ${it + 1}" to {} }, androidx.compose.ui.geometry.Rect(w * 0.7f, h * 0.4f, w * 0.7f + 60f, h * 0.4f + 60f))) {} }
    }

    // ---- The pages

    @Test fun game() { fill(); see("game") { GameScreen(GameShotsTest.facts("Lanternfall")) {} } }
    @Test fun builds() { fill(); see("builds") { BuildScreen(GameShotsTest.build()) {} } }
    @Test fun nothing() { fill(); see("builds-none") { BuildScreen(GameShotsTest.build(false)) {} } }
    @Test fun history() = see("none-history", listOf("No finished builds yet", "Builds that end on this device show up here.")) { HistoryScreen(HistoryFacts(emptyList()) {}) {} }
    @Test fun finished() { fill(); see("history", listOf("Finished builds")) { HistoryScreen(HistoryFacts(listOf("Lanternfall", "Glasswing").map { Finished(it, "Today", it, "Ready to play", "18 min", true, {}, {}) }) {}) {} } }
    @Test fun saves() = see("none-saves", listOf("No saves yet")) { SavesScreen(emptyList(), {}, { null }, {}, {}) }
    @Test fun some() = see("saves", listOf("Go back to a save")) { SavesScreen(List(3) { SaveFacts("s$it", "Today, 16:${10 + it}", "The game saved", java.io.File("none"), it == 1, true) }, {}, { null }, {}, {}) }
    @Test fun kits() { val l = listOf(x(PageItem.BUTTON, "Back"), x(PageItem.HEAD, "Companions"), x(PageItem.BUTTON, "Remove"), x(PageItem.BUTTON, "Search"), row("Check now", "Just now"), row("Download", "For my games"), row("Import a file", ".dsmod.zip"), row("Update all", "Nothing to do"), x(PageItem.BUTTON, "My games") { lit = true }, x(PageItem.BUTTON, "All"), x(PageItem.TEXT, "No games yet"), x(PageItem.TEXT, "Your games show here once they are in the library"))
        see("none-kits", listOf("No games yet", "Your games show up here once they are in the library.")) { DeepPage(RowsFacts("page", "KitsPage", "KitsPage", "", emptyList(), {}, {}, { l }), {}) } }
    @Test fun leftovers() { val l = listOf(x(PageItem.TEXT, "Nothing to clean up.")); see("none-leftovers", listOf("Nothing to clean up")) { DeepPage(RowsFacts("popup", "Storage", "Storage", "", emptyList(), {}, {}, { l }), {}) } }
    /** Many colours: the button that takes the picture is in sight. */
    @Test fun picture() { val l = listOf(x(PageItem.BUTTON, "Back"), x(PageItem.HEAD, "Picture"), x(PageItem.BUTTON, "Miis") { lit = true }, x(PageItem.BUTTON, "Firmware"), row("New Mii"), row("Ada") { lit = true; picture = Shots.picture("Lanternfall") }, row("Tolk") { picture = Shots.picture("Glasswing") }, x(PageItem.HEAD, "Background: Blue")) +
            List(18) { i -> x(PageItem.BUTTON, "Color $i") { tint = android.graphics.Color.HSVToColor(floatArrayOf(i * 20f, 0.6f, 0.7f)); lit = i == 3 } } + x(PageItem.BUTTON, "Use this picture")
        see("picture", listOf("Use this")) { DeepPage(RowsFacts("page", "PictureActivity", "PictureActivity", "", emptyList(), {}, {}, { l }), {}) } }
    @Test fun system() { val l = listOf(x(PageItem.HEAD, "Backup"), row("Back up now", "Into Backups in the Hearth folder"), x(PageItem.ROW, "Weekly backup", "Keeps the newest ten") { on = true }, row("Restore", "Newest: 28 Dec 2026, 16:10"), x(PageItem.HEAD, "Access"), row("Access to files", "To read your game folders \u00B7 Allowed"), row("Access to alarms", "Starts builds on time overnight \u00B7 Not allowed"), row("Access to notifications", "Allow in Android settings \u00B7 Not allowed"), x(PageItem.HEAD, "Help"), row("Tour of Skewer"))
        jumpTo = "Access to alarms"
        see("access-rows", listOf("Alarms")) { RowsPage(RowsFacts("settings", "app", "System", "", listOf("look" to "Look and sound", "controls" to "Controls", "app" to "System"), {}, {}, { l })) {} } }

    // ---- The setup

    /** The first step with everything Hearth brings: the title and the large buttons stay in sight, and the box ends above them. */
    @Test fun setup() {
        used.value = pad; SkewerLook.prefs(activity).edit().putString("hearth_mode", "dark").putString("hearth_confirm", "bottom").commit()
        val roms = "/storage/emulated/0/Hearth/Roms/switch"
        see("setup-hearth", listOf("Welcome to Skewer", "Skip", "File access"), look = { v ->
            val next = Room.box(v, "Skip")!!; val last = listOf("Match Hearth", "Use Hearth's button layout", "Confirm button").mapNotNull { Room.box(v, it) }
            assertTrue("$form: the first row shows", last.isNotEmpty())
            assertTrue("$form: the card stands above the button", Room.box(v, "File access")!!.bottom < next.top)
        }) { SetupScreen(SetupFacts(false, false, false, false, null, emptyList(), 0, null, false, {}, {}, {}, {}, {}, roms, {}, {}, null, {}).also { it.hearthFound = 3; it.backup = SetupBackup("26 Dec 2026, 18:04", false) {} }, {}, 0) } }
    @Test fun look() { see("setup-look", listOf("Make it yours", "Next"), look = { v ->
        val a = Room.texts(v).first { it.startsWith("ACCENT COLOUR") }; val head = Room.box(v, a)!!; val title = Room.box(v, "Light")!!
        assertTrue("$form: one left edge, $head and $title", kotlin.math.abs(head.left - (title.left - 3 * 1.5f * SkewerScale.of(activity))) < 2.5f)
    }) { SetupScreen(SetupShotsTest.facts(true), {}, 3) } }
    @Test fun last() { see("setup-open", listOf("Almost ready")) { SetupScreen(SetupShotsTest.facts(false), {}, 4) } }
}

@Config(qualifiers = "w830dp-h467dp-land-hdpi") class FormsWideTest : Forms("wide", 1245, 700, true)
@Config(qualifiers = "w640dp-h480dp-land-hdpi") class FormsClassicTest : Forms("43", 960, 720, true)
@Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") class FormsSquareTest : Forms("square", 720, 720, true)
@Config(qualifiers = "w360dp-h780dp-port-hdpi") class FormsUprightTest : Forms("up", 540, 1170, false)
@Config(qualifiers = "w780dp-h360dp-land-hdpi") class FormsSidewaysTest : Forms("low", 1170, 540, true)
