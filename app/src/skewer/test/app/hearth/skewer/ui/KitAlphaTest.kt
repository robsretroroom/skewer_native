package app.hearth.skewer.ui

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.toArgb
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.firelight.FireSettingWords
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireTheme
import dev.peanuts.update.Offer
import dev.peanuts.update.Problem
import dev.peanuts.update.Updates
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The rows of "Look and sound", "Controls" and "System" as Peanuts' hidden pages have them. */
internal class Rows(private val a: android.app.Activity) {
    private fun x(k: Int, t: String, l: String = "", f: PageItem.() -> Unit = {}) = PageItem(k, t, l, View(a)).apply(f)
    fun row(t: String, l: String = "", f: PageItem.() -> Unit = {}) = x(PageItem.ROW, t, l) { opens = true; f() }
    private fun switch(t: String, l: String = "", on: Boolean = true) = x(PageItem.ROW, t, l) { this.on = on }
    private val sounds get() = arrayOf(x(PageItem.HEAD, "Sound"),
        switch("Interface sounds", FireSettingWords.SOUNDS_SUB), row("Sound volume", "60%"), switch("Haptics", "On"), switch("Animations", FireSettingWords.ANIMATIONS_SUB))
    val look get() = listOf(x(PageItem.HEAD, "Look"), *FireTheme.entries.map { t -> x(PageItem.ROW, t.word) { picked = t.word == "Dark" } }.toTypedArray(), switch(GLASS_ROW, FireSettingWords.SEE_THROUGH_SUB, false), row("Accent", "Amber"), row(BLUR_ROW, "12"), *sounds)
    /** While Hearth sets the theme there is one row for it. */
    val matched get() = listOf(x(PageItem.HEAD, "Look"), row("Look", "As in Hearth. Dark"), switch(GLASS_ROW, FireSettingWords.SEE_THROUGH_SUB, false), row("Accent", "As in Hearth. Blue"), row(BLUR_ROW, "As in Hearth. 12"), *sounds)
    val controls get() = listOf(x(PageItem.HEAD, "Controllers"), row("Controller", "Auto"), row("Button layout", "A confirms"), row(LEARN_ROW), row(LETTER_ROW, "A"), row(PLACE_ROW, "Right"), row("Button mapping", "Default"), x(PageItem.HEAD, "Touch"), row("Touch controls"))
    val system get() = listOf(x(PageItem.HEAD, "Updates"), row("Check for updates"), switch("Check automatically"), row("Changelog", "What is new in 0.3.0"), x(PageItem.HEAD, "Help"), row("Tour of Skewer"), row("Setup again", FireSettingWords.SETUP_SUB))
    private val tabs = listOf("library" to "Library", "look" to "Look and sound", "controls" to "Controls", "app" to "System")
    fun page(key: String, l: List<PageItem>) = RowsFacts("settings", key, tabs.first { it.first == key }.second, "", tabs, {}, {}, { l })
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class KitAlphaTest : Shots() {
    @Before fun pad() { keysOnly(); SkewerLook.controller(activity, app.hearth.skewer.firelight.FireControllerMode.On.ordinal) }
    @After fun clean() { HomeState.start = false; HomeState.options = null; SkewerMessage.gone(); Popups.open.clear(); SettingsState.search = false; SkewerLook.prefs(activity).edit().clear().commit() }

    // ---- The accent on Light ----

    private val light = mapOf("Amber" to 0xB7803A, "Mint" to 0x57A08B, "Blue" to 0x4A78B7, "Violet" to 0x7562B7, "Pink" to 0xB75982, "Red" to 0xB74B4B, "Orange" to 0xB77335, "Yellow" to 0xAE9533, "Lime" to 0x76A03E, "Cyan" to 0x3599A6, "Grey" to 0x8F9299, "Flare" to 0xB4510A)
    private fun near(what: String, want: Int, is1: Int) { for (s in listOf(16, 8, 0)) assertTrue("$what: ${Integer.toHexString(want)} is ${Integer.toHexString(is1)}", kotlin.math.abs((want shr s and 255) - (is1 shr s and 255)) <= 1) }

    /** The same twelve in every Firelight app, chosen here or taken from Hearth by their name: darkened once. Peanuts' own pages have them too, and words there can be read. */
    @Test fun accents() {
        val p = SkewerLook.prefs(activity)
        assertEquals(light.keys.toList(), SkewerLook.ACCENTS.map { it.first })
        for ((name, want) in light) for (hearths in listOf(false, true)) {
            p.edit().clear().apply { if (hearths) putBoolean("follow_hearth", true).putString("hearth_mode", "light").putString("hearth_accent", name) else putBoolean("follow_hearth", false).putString("mode", "light").putString("accent", name) }.commit()
            val pal = SkewerLook.palOf(activity)
            near("$name, from Hearth $hearths", want, pal.accent.toArgb())
            val a = activity.obtainStyledAttributes(activity.resources.getIdentifier(SkewerLook.styleName(activity), "style", activity.packageName), intArrayOf(dev.peanuts.app.R.attr.pnLeaf, dev.peanuts.app.R.attr.pnAccent, dev.peanuts.app.R.attr.pnOnLeaf, dev.peanuts.app.R.attr.pnBg))
            near("$name on Peanuts' pages", want, a.getColor(0, 0))
            if (name != "Flare") near("$name on Peanuts' pages, beside the accent", pal.onAccent.toArgb(), a.getColor(2, 0))
            fun lum(c: Int) = androidx.compose.ui.graphics.Color(c).run { 0.2126f * lin(red) + 0.7152f * lin(green) + 0.0722f * lin(blue) }
            assertTrue("$name: small words", (lum(a.getColor(3, 0)) + 0.05f) / (lum(a.getColor(1, 0)) + 0.05f) >= 4.49f); a.recycle()
            p.edit().putString(if (hearths) "hearth_mode" else "mode", "dark").commit()
            assertEquals("$name on Dark is the list's own", SkewerLook.accentColor(activity).toArgb(), SkewerLook.palOf(activity).accent.toArgb())
        }
    }
    private fun lin(x: Float) = if (x <= 0.04045f) x / 12.92f else Math.pow((x + 0.055) / 1.055, 2.4).toFloat()

    /** A colour that Hearth sends along with a start, its own or Roost's, is darkened already: it is used as it is. */
    @Test fun sent() {
        for (c in listOf("#FFB7803A", "#FF4A78B7", "#FF123456")) for (roost in listOf(false, true)) {
            val i = android.content.Intent().putExtra("title", "x").putExtra("hearthMode", "light").putExtra("hearthAccentBase", c).apply { if (roost) putExtra("hearthStart", "roost") }
            assertEquals("$c, Roost $roost", android.graphics.Color.parseColor(c), Handover.look(i)!!.pal.accent.toArgb())
        }
    }

    // ---- The preview of a theme ----

    private fun order(r: Rows) = r.look.mapNotNull { x -> FireTheme.entries.firstOrNull { it.word == x.title } }
    /** A button, and then frame after frame with its layout, as on a device: a list that follows the focus without one scrolls on and on. */
    private fun press(code: Int) {
        val v = activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0); v.dispatchKeyEvent(android.view.KeyEvent(0, code)); v.dispatchKeyEvent(android.view.KeyEvent(1, code))
        val b = android.graphics.Bitmap.createBitmap(1245, 700, android.graphics.Bitmap.Config.ARGB_8888); 
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))   // one frame, one layout
        repeat(25) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(16)); androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications(); v.draw(android.graphics.Canvas(b)) }
    }

    @Test fun themes() {
        val r = Rows(activity)
        for (m in listOf(FireMode.Dark, FireMode.Light, FireMode.Amoled)) for ((i, t) in order(r).withIndex()) {
            jumpTo = "Light"
            shot("theme-${m.name.lowercase()}-${t.name.lowercase()}", m, before = { repeat(i) { press(20) } }, look = { v ->
                val said = Room.texts(v); println("STATE theme $m ${t.word}: ${RowsState.where()}")
                assertEquals("$m, ${t.word}", t.word, RowsState.focused)
                assertTrue("$m, ${t.word}: $said", "PREVIEW \u00B7 ${t.word.uppercase()}" in said && t.about in said && "ABOUT THIS SETTING" !in said)
                // Robolectric scrolls on to the end at the first row that is below the edge; the emulator's walk shows that on Android the row with the focus stays in sight (emu-look-*)
                if (i < 3) assertTrue("$m: ${t.sub} in $said", t.sub in said)
                assertEquals("$m, ${t.word}: cut", emptyList<String>(), Room.cut(v))
            }) { RowsPage(r.page("look", r.look)) {} }
        }
        // with large letters its heading takes a second line, and nothing is cut
        org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        try { for ((i, t) in order(r).withIndex()) { jumpTo = "Light"; shot("letters-theme-${t.name.lowercase()}", before = { repeat(i) { press(20) } }, look = { v -> assertTrue("PREVIEW \u00B7 ${t.word.uppercase()}" in Room.texts(v)); assertEquals("${t.word}, large letters: cut", emptyList<String>(), Room.cut(v).filter { it.startsWith("PREVIEW") || it == t.about }) }) { RowsPage(r.page("look", r.look)) {} } } }
        finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
        // the focus goes on to another row: the usual panel again
        jumpTo = "Animations"
        shot("theme-gone", keep = false, look = { v -> val said = Room.texts(v); assertTrue("$said", "ABOUT THIS SETTING" in said && said.none { it.startsWith("PREVIEW") }) }) { RowsPage(r.page("look", r.look)) {} }
        // Hearth sets it: one locked row, and the panel says so
        SkewerLook.prefs(activity).edit().putBoolean("follow_hearth", true).putString("hearth_mode", "dark").putString("hearth_accent", "Blue").commit(); jumpTo = "Look"
        shot("theme-hearth", keep = false, look = { v -> val said = Room.texts(v); assertTrue("$said", "ABOUT THIS SETTING" in said && "Set in Hearth" in said && said.none { it.startsWith("PREVIEW") }) }) { RowsPage(r.page("look", r.matched)) {} }
    }

    /** The way a player gets there: down from the first row, and back up. The panel follows. */
    @Test fun down() {
        val r = Rows(activity); jumpTo = "Light"
        shot("theme-down", keep = false, look = { v ->
            fun here(t: FireTheme) { println("STATE down ${t.word}: ${RowsState.where()}"); val said = Room.texts(v); assertEquals(t.word, RowsState.focused); assertTrue("${t.word}: $said", "PREVIEW \u00B7 ${t.word.uppercase()}" in said && t.about in said) }
            val all = order(r)
            here(all[0]); for (t in all.drop(1)) { press(20); here(t) }
            press(20); assertTrue("the next row: ${Room.texts(v)}", "ABOUT THIS SETTING" in Room.texts(v) && Room.texts(v).none { it.startsWith("PREVIEW") })
            press(19); here(all.last())
        }) { RowsPage(r.page("look", r.look)) {} }
    }

    // ---- The lines of the settings that several apps have ----

    private val lines = mapOf(
        "Interface sounds" to "When you move, select or go back", "Sound volume" to "Next to games and videos", "Haptics" to "In the menus, not in games", "Animations" to "The splash and everything that moves",
        "Button layout" to "Which button confirms", LETTER_ROW to "The letter printed on the button", LEARN_ROW to "Press here, then the button you use", GLASS_ROW to "The page shows through, blurred", "Changelog" to "In the version you have", "Setup again" to "Your settings stay as they are",
    )
    @Test fun lines() {
        val r = Rows(activity); val all = listOf("look" to r.look, "controls" to r.controls, "app" to r.system)
        for ((key, l) in all) for (x in lay(r.page(key, l), l, false).lines) lines[x.item.title]?.let { assertEquals("${x.item.title} on its page", it, x.sub) }
        keysOnly(); SettingsState.search = true; var keys: Keys? = null
        val act = object : SettingsActions { override fun open(key: String) {}; override fun back() {}; override fun search(words: String) = all.flatMap { it.second }.filter { it.title in lines } }
        fun frames(v: View) = repeat(3) { settle(200); v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(616, 1245, android.graphics.Bitmap.Config.ARGB_8888))) }
        shot("search-lines", look = { v ->
            Focused.click!!.invoke(); frames(v)
            val seen = HashSet<String>(); keys!!.r1!!.invoke(); frames(v)
            repeat(lines.size) { seen += Room.texts(v); v.dispatchKeyEvent(android.view.KeyEvent(0, 20)); v.dispatchKeyEvent(android.view.KeyEvent(1, 20)); frames(v) }
            for (want in lines.values) assertTrue("in the search: $want, $seen", want in seen)
            assertTrue("its value stands beside it", "60%" in seen)
        }) { SettingsScreen(emptyList(), act) { keys = it } }
    }

    // ---- The blurred glass of the menus ----

    @Test fun glasses() {
        SkewerLook.prefs(activity).edit().putBoolean("see_through", true).commit()
        for (m in listOf(FireMode.Dark, FireMode.Light)) {
            fill(); shot("glass-start-${m.name.lowercase()}", m, before = { glass(); HomeState.start = true }) { HomeScreen(home) {} }; HomeState.start = false; solid()
            fill(); HomeState.at = "Copper Tides"; shot("glass-game-${m.name.lowercase()}", m, before = { glass(); HomeState.options = Model.games.first { it.id == "Copper Tides" } }) { HomeScreen(home) {} }; HomeState.options = null; solid()
        }
    }

    // ---- The chime ----

    @Suppress("UNCHECKED_CAST") private fun kept(name: String) = FireSounds::class.java.getDeclaredField(name).apply { isAccessible = true }.get(FireSounds) as java.util.concurrent.ConcurrentHashMap<FireSound, Any>
    /** What is heard of [run], right after a press that made its sound or a while later. */
    private fun heard(press: Boolean, run: () -> Unit): Set<FireSound> {
        settle(2000); kept("last").clear(); kept("streams").clear()
        if (press) { Hand.used(); Focused.pressed = android.os.SystemClock.uptimeMillis(); FireSounds.play(FireSound.Select); kept("streams")[FireSound.Select] = 7 }
        run()
        // a sound that was stopped is not heard
        return kept("last").keys.toSet() - (if (press && !kept("streams").containsKey(FireSound.Select)) setOf(FireSound.Select) else emptySet())
    }
    private val chime = setOf(FireSound.Notify); private val press = setOf(FireSound.Select); private val none = emptySet<FireSound>()

    @Test fun messages() {
        for (ok in listOf(true, false)) { assertEquals("news in place of the press, $ok", chime, heard(true) { SkewerMessage.show("Keys loaded", ok = ok) }); assertEquals("news, $ok", chime, heard(false) { SkewerMessage.show("Keys loaded", ok = ok) }) }
        assertEquals("it only explains the press", press, heard(true) { SkewerMessage.show("Pick a file", ok = null) })
        assertEquals("the same by itself, or after a search", chime, heard(false) { SkewerMessage.show("1 game waits", ok = null) })
        for (later in listOf(true, false)) assertEquals("why a press does nothing", if (later) press else none, heard(later) { SkewerMessage.tell(HEARTH_SETS) })
        assertEquals("never in the game's own process", none, heard(false) { org.robolectric.shadows.ShadowApplication.setProcessName("app.hearth.skewer:game"); try { SkewerMessage.show("x") } finally { org.robolectric.shadows.ShadowApplication.setProcessName("app.hearth.skewer") } })
        FireSounds.enabled = false; try { assertEquals("with the sounds off", none, heard(false) { SkewerMessage.show("x") }) } finally { FireSounds.enabled = true }
    }
    /** Skewer is not on the screen: nothing is heard. */
    @Test fun away() {
        val am = org.robolectric.Shadows.shadowOf(activity.getSystemService(android.app.ActivityManager::class.java))
        am.setProcesses(listOf(android.app.ActivityManager.RunningAppProcessInfo(activity.packageName, android.os.Process.myPid(), arrayOf(activity.packageName)).apply { importance = android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED }))
        val now = android.app.ActivityManager.RunningAppProcessInfo().also { android.app.ActivityManager.getMyMemoryState(it) }
        org.junit.Assume.assumeTrue("Robolectric says what was set", now.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED)
        assertEquals(none, heard(false) { SkewerMessage.show("Keys loaded") })
    }

    @Test fun updates() {
        fun put(name: String, v: Any?) = Updates::class.java.getDeclaredField(name).apply { isAccessible = true }.set(null, v)
        val set = Updates::class.java.getDeclaredMethod("set", Updates.Phase::class.java, Problem::class.java).apply { isAccessible = true }
        fun to(p: Updates.Phase, why: Problem? = null) { set.invoke(null, p, why) }
        val before = Updates.before
        try {
            SkewerUpdate.start(activity); put("offer", null); put("total", 62_000_000L); to(Updates.Phase.NONE)
            val offer = Offer("v0.3.1", "0.3.1", "New things", "Skewer.apk", "https://github.com/x", 62_000_000, "", "GitHub", null, false) { true }
            fun asked(answer: () -> Unit) = heard(false) { SkewerUpdate.press(activity); to(Updates.Phase.CHECKING); settle(1000); answer() }
            assertEquals("up to date", chime, asked { to(Updates.Phase.NONE) })
            assertEquals("no connection", chime, asked { put("failedIn", Updates.Phase.CHECKING); to(Updates.Phase.FAILED, Problem(Problem.Why.CHECK_OFFLINE, "")) })
            to(Updates.Phase.NONE); assertEquals("found", chime, asked { put("offer", offer); to(Updates.Phase.FOUND) })
            assertEquals("a download starts", none, heard(false) { to(Updates.Phase.RUNNING) })
            assertEquals("Still downloading", press, heard(true) { put("done", 32_240_000L); SkewerUpdate.press(activity) }); assertEquals("Still downloading, 52%", SkewerMessage.says)
            assertEquals("it goes on", none, heard(false) { to(Updates.Phase.RUNNING) })
            assertEquals("done", chime, heard(false) { to(Updates.Phase.READY) })
            assertEquals("once", none, heard(false) { to(Updates.Phase.INSTALLING) })
            assertEquals("paused by the player", none, heard(false) { to(Updates.Phase.RUNNING); to(Updates.Phase.PAUSED) })
            assertEquals("one that didn't work", chime, heard(false) { to(Updates.Phase.RUNNING); put("failedIn", Updates.Phase.RUNNING); to(Updates.Phase.FAILED, Problem(Problem.Why.OFFLINE, "")) })
            to(Updates.Phase.NONE); put("offer", null)
            assertEquals("a look that nobody asked for, and nothing is there", none, heard(false) { to(Updates.Phase.CHECKING); to(Updates.Phase.NONE) })
        } finally { Updates.before = before; put("offer", null); put("failedIn", Updates.Phase.NONE); put("phase", Updates.Phase.NONE); put("problem", null); put("done", 0L) }
        assertEquals("Update without a backup? opens by itself", chime, heard(false) { BackupAsk.anyway(activity, "There is no Hearth folder.") {} })
        assertTrue(Popups.top(activity) != null)
    }
}

/** Skewer on Light and on AMOLED in the shapes that had no picture there: the library, the cards of the settings and two of their pages, with the usual letters and with large ones. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w640dp-h480dp-land-hdpi")
open class LooksTest : Shots() {
    protected open val form = "43"; protected open val w = 960; protected open val h = 720; protected open val pad = true
    @After fun clean() { SkewerLook.prefs(activity).edit().clear().commit() }
    private fun all(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        keysOnly(); SkewerLook.controller(activity, (if (pad) app.hearth.skewer.firelight.FireControllerMode.On else app.hearth.skewer.firelight.FireControllerMode.Off).ordinal); if (!pad) Hand.touched()
        for (letters in listOf(1f, 1.3f)) for (m in listOf(FireMode.Light, FireMode.Amoled)) {
            org.robolectric.RuntimeEnvironment.setFontScale(letters)
            try { fill(); shot((if (letters > 1f) "letters-" else "") + "look-$form-$name-${m.name.lowercase()}", m, w, h, look = { v -> if (letters == 1f) assertEquals("$form, $name, $m: cut", emptyList<String>(), Room.cut(v).filter { c -> Model.games.none { it.name == c } }) }) { content() } }
            finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
        }
    }
    @Test fun library() = all("library") { HomeScreen(home) {} }
    @Test fun cards() = all("settings") { SettingsScreen(dev.peanuts.ui.CardsTest.cards(), object : SettingsActions { override fun open(key: String) {}; override fun search(words: String) = emptyList<PageItem>(); override fun back() {} }) {} }
    @Test fun look() { val r = Rows(activity); val l = r.look; all("sound") { RowsPage(r.page("look", l)) {} } }
    @Test fun system() { val r = Rows(activity); val l = r.system; all("system") { RowsPage(r.page("app", l)) {} } }
}
@Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") class LooksSquareTest : LooksTest() { override val form = "square"; override val w = 720; override val h = 720 }
@Config(qualifiers = "w360dp-h780dp-port-hdpi") class LooksUprightTest : LooksTest() { override val form = "up"; override val w = 540; override val h = 1170; override val pad = false }
