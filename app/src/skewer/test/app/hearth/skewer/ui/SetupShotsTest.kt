package app.hearth.skewer.ui

import app.hearth.skewer.SkewerScale
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SetupShotsTest : Shots() {
    companion object { fun facts(ready: Boolean) = SetupFacts(true, ready, false, ready, null, if (ready) listOf("/storage/emulated/0/Games") else emptyList(), if (ready) 14 else 0, null, false, {}, {}, {}, {}, {}, null, {}, {}, "about 4 hours", {}) }
    private val roms = "/storage/emulated/0/Hearth/Roms/switch"
    private fun some(access: Boolean = true, keys: Boolean = true, firmware: Boolean = true, games: List<String> = listOf("/storage/emulated/0/Games"), n: Int = 14, hearth: String? = null) =
        SetupFacts(access, keys, false, firmware, null, games, n, null, false, {}, {}, {}, {}, {}, hearth, {}, {}, "about 4 hours", {})
    private fun prefs(set: android.content.SharedPreferences.Editor.() -> Unit) = app.hearth.skewer.SkewerLook.prefs(activity).edit().apply(set).commit()
    @Test fun welcome() = shot("setup-1") { SetupScreen(some(access = false, games = emptyList(), n = 0), {}, 0) }
    /** The message for closing stands 12 above the large buttons, 84 above the lower edge. */
    @Test fun closing() = shot("setup-close", before = { Closing.pressed(android.view.KeyEvent.KEYCODE_BACK); Closing.back(activity) }, look = { v ->
        val b = Room.box(v, "Go back again to close Skewer")!!; val one = 1.5f * SkewerScale.of(activity); val next = Room.box(v, "Next") ?: Room.box(v, "Skip")!!
        assertTrue("above the button: $b $next", b.bottom < next.top && b.bottom > next.top - 40 * one); Closing.asked = 0L
    }) { SetupScreen(some(), {}, 0) }
    @Test fun console() = shot("setup-2") { SetupScreen(some(firmware = false), {}, 1) }
    @Test fun folders() { shot("setup-folders") { SetupScreen(some(), {}, 2) }; shot("setup-folders-peanuts") { SetupScreen(some().also { it.bringSaves = Runnable {} }, {}, 2) } }
    @Test fun look() = shot("setup-look") { SetupScreen(some(), {}, 3) }
    /** With Hearth on the device everything of it is on the first step, and Look goes while Skewer matches it. */
    @Test fun withHearth() {
        prefs { putString("hearth_mode", "dark"); putString("hearth_confirm", "bottom"); putBoolean("follow_hearth", true) }
        shot("setup-hearth") { SetupScreen(some(hearth = roms, games = listOf("/storage/emulated/0/Games", roms)).also { it.hearthFound = 3; it.dropHearth = Runnable {} }, {}, 0) }
        prefs { putBoolean("hearth_buttons", true) }
        shot("setup-hearth-buttons") { SetupScreen(some(hearth = roms).also { it.hearthFound = 3 }, {}, 0) }
        shot("setup-hearth-done") { SetupScreen(some(), {}, 3) }
        prefs { remove("hearth_mode"); remove("hearth_confirm"); remove("follow_hearth"); remove("hearth_buttons") }
    }
    /** A backup was found: before anything it would replace. Then its question, and the step after the restart, with Look left out as the backup had Match Hearth on. */
    @Suppress("UNCHECKED_CAST")
    @Test fun backup() {
        val used = app.hearth.skewer.firelight.FireController::class.java.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(app.hearth.skewer.firelight.FireController) as androidx.compose.runtime.MutableState<Boolean>
        used.value = true
        prefs { putString("hearth_mode", "dark"); putString("hearth_confirm", "bottom"); putBoolean("follow_hearth", false) }
        val page: @androidx.compose.runtime.Composable () -> Unit = { androidx.compose.foundation.layout.Box { Covered(activity) { SetupScreen(some(hearth = roms, games = emptyList(), n = 0).also { it.backup = SetupBackup("26 Dec 2026, 18:04", false) {} }, {}, 0) }; PopupHost(activity) {} } }
        shot("setup-backup", content = page)
        BackupAsk.inSetup(activity, java.io.File("skewer-backup-20261226-180400.json"), 0); shot("setup-backup-question", look = noHints, content = page)
        Popups.open.clear()
        prefs { putBoolean("follow_hearth", true); putBoolean("print_swapped", false) }
        shot("setup-backup-restored") { SetupScreen(some(hearth = roms, games = emptyList(), n = 0).also { it.backup = SetupBackup("26 Dec 2026, 18:04", true) {} }, {}, 0) }
        prefs { clear() }
        used.value = false
    }
    /** A window over the setup has no hints, one over a page that the setup opened has them. */
    private val noHints: (android.view.View) -> Unit = { v -> assertTrue("a window", Room.windows(v).isNotEmpty()); assertEquals("no hints", emptyList<String>(), Room.labels(v).filter { ", " in it }); assertTrue("the setup's buttons stay", "Next" in Room.texts(v)) }
    /** Set by hand in the setup: only that stays when a backup is restored (SkewerBackupTest.restoredInTheSetup). */
    @Test fun byHand() {
        val m = app.hearth.skewer.SetupMarks
        ConfirmAsk.learn(activity); Popups.open.last().let { p -> org.junit.Assert.assertTrue(p.rawKey!!.test(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_BUTTON_B))) }
        org.junit.Assert.assertEquals("in Settings nothing is noted", emptySet<String>(), m.chosen(activity)); Popups.open.clear()
        ConfirmAsk.learn(activity, setup = true); Popups.open.last().let { p -> p.rawKey!!.test(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_BUTTON_B)) }
        org.junit.Assert.assertEquals("the learned button, and that it is not Hearth's", setOf(m.CONFIRM, m.LAYOUT), m.chosen(activity)); Popups.open.clear()
        prefs { clear() }
    }
    @Test fun saves() {
        val l = listOf("Today, 14:02", "Yesterday, 22:10", "Yesterday, 21:26", "Tuesday, 19:48").mapIndexed { i, t -> SaveFacts("$i", t, if (i == 3) "Your own backup" else "Kept when the game saved", java.io.File("none"), i == 2, i != 3) }
        shot("saves") { SavesScreen(l, {}, { null }, {}, {}) }
        shot("saves-light", app.hearth.skewer.firelight.FireMode.Light) { SavesScreen(l, {}, { null }, {}, {}) }
    }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun savesUp() {
        val l = listOf("Today, 14:02", "Yesterday, 22:10").mapIndexed { i, t -> SaveFacts("$i", t, "Kept when the game saved", java.io.File("none"), false, true) }
        shot("up-row-saves", w = 616, h = 1245) { SavesScreen(l, {}, { null }, {}, {}) }
    }
    /** Phones held upright, 360 and 411 wide: Back, Skip and Next stand in the last line in every step, whole, clear of Android's own bar and above a keyboard; the focus stays. */
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun phoneNarrow() = phone(360, 780)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun phoneWide() = phone(411, 830)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun phoneLetters() { org.robolectric.RuntimeEnvironment.setFontScale(1.3f); try { phone(360, 780, "-letters") } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) } }
    private fun phone(wide: Int, high: Int, more: String = "") {
        val w = wide * 3 / 2; val h = high * 3 / 2; val tops = ArrayList<Float>()
        for (step in 0..4) {
            val f = some().also { if (step == 4) it.open = 3 }
            val names = if (step == 0) listOf("Next") else if (step == 4) listOf("Back", "Build later", "Build all now") else listOf("Back", "Next")
            shot("up-setup-$wide$more-${step + 1}", w = w, h = h, keep = step == 4 || step == 1 && more.isEmpty(), look = { v ->
                fun line(what: String, end: Int): Float {
                    v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888))); settle(120)
                    val all = names.map { n -> Room.box(v, n) ?: throw AssertionError("$wide, step ${step + 1}, $what: no \"$n\" in ${Room.texts(v)}") }
                    all.forEachIndexed { i, b -> assertTrue("$wide, step ${step + 1}, $what: \"${names[i]}\" at $b of $w x $end", b.left >= 0 && b.right <= w && b.bottom <= end && b.top > end - 136 * 1.5f * SkewerScale.of(activity) - 1.5f) }
                    // beside each other; where not every word fits, the main button has a line of its own below the others
                    for ((x, y) in all.zipWithNext()) assertTrue("beside each other: $x $y", x.right < y.left && kotlin.math.abs(x.top - y.top) < 1.5f || y == all.last() && all.size == 3 && y.top > x.bottom)
                    all.forEach { b -> assertEquals("as high as the kit's", 56 * 1.5f * SkewerScale.of(activity), b.height(), 1.5f) }
                    assertEquals("$wide, step ${step + 1}, $what: nothing is cut", emptyList<String>(), names.filter { it in Room.cut(v) })
                    return all.last().top
                }
                tops += line("as it is", h)
                val was = Focused.who
                fun insets(bar: Int, keys: Int) { v.dispatchApplyWindowInsets(android.view.WindowInsets.Builder().setInsets(android.view.WindowInsets.Type.navigationBars(), android.graphics.Insets.of(0, 0, 0, bar)).setInsets(android.view.WindowInsets.Type.ime(), android.graphics.Insets.of(0, 0, 0, keys)).setVisible(android.view.WindowInsets.Type.ime(), keys > 0).build()); settle(200) }
                insets(72, 0); line("over Android's bar", h - 72)
                insets(72, 460); line("over the keyboard", h - 460)
                assertTrue("the focus stays", was === Focused.who)
            }) { SetupScreen(f, {}, step) }
        }
        assertEquals("the same place in every step: $tops", 1, tops.distinct().size)
    }

    @Test fun done() {
        shot("setup-5") { SetupScreen(some(), {}, 4) }
        shot("setup-done-keys") { SetupScreen(some(keys = false, firmware = false), {}, 4) }
        shot("setup-done-none") { SetupScreen(some(n = 0), {}, 4) }
        shot("setup-done-nothing") { SetupScreen(some(access = false, keys = false, firmware = false, games = emptyList(), n = 0), {}, 4) }
        shot("setup-done-built") { SetupScreen(some().also { it.open = 0 }, {}, 4) }
    }
    /** With a controller: the card on the first step (a row below Hearth's), the question for the button and the one for its letter; and the whole first step with Hearth. */
    @Suppress("UNCHECKED_CAST")
    @Test fun confirm() {
        val used = app.hearth.skewer.firelight.FireController::class.java.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(app.hearth.skewer.firelight.FireController) as androidx.compose.runtime.MutableState<Boolean>
        used.value = true
        val page: @androidx.compose.runtime.Composable () -> Unit = { androidx.compose.foundation.layout.Box { Covered(activity) { SetupScreen(some(access = true), {}, 0) }; PopupHost(activity) {} } }
        shot("setup-confirm-row", look = { v -> assertTrue("${Room.texts(v)}", "Press here, then press the button you use to confirm" in Room.texts(v)) }, content = page)
        for (l in listOf("B", "A")) { app.hearth.skewer.SkewerLook.setPrinted(activity, l); shot("setup-confirm-learned", keep = l == "A", look = { v -> assertTrue("${Room.texts(v)}", "$l confirms. Press to change" in Room.texts(v)) }, content = page) }; prefs { clear() }
        // Start cancels once it comes up again, in the setup and in the settings, and changes nothing
        for (setup in listOf(true, false)) { ConfirmAsk.learn(activity, setup = setup); val p = Popups.open.last(); val was = app.hearth.skewer.SkewerLook.prefs(activity).all.toString()
            p.rawKey!!.test(android.view.KeyEvent(1, 108)); assertTrue("a Start from before does nothing", Popups.open.last() === p)
            p.rawKey!!.test(android.view.KeyEvent(0, 108)); assertTrue("while it is down the window stays", Popups.open.last() === p)
            p.rawKey!!.test(android.view.KeyEvent(1, 108)); assertTrue("then it is gone", Popups.open.none { it === p }); org.junit.Assert.assertEquals(was, app.hearth.skewer.SkewerLook.prefs(activity).all.toString()) }
        ConfirmAsk.learn(activity); shot("setup-confirm-press", look = { v -> noHints(v); for (w in listOf("Press the button you use to confirm", "Then choose the letter on it.", "Cancel")) assertTrue("$w in ${Room.texts(v)}", w in Room.texts(v)) }, content = page)
        Popups.open.clear()
        ConfirmAsk.letter(activity); shot("setup-confirm-letter", look = noHints, content = page)
        Popups.open.clear()
        ConfirmAsk.place(activity); shot("setup-confirm-place", look = noHints, content = page)
        Popups.open.clear()
        prefs { putString("hearth_mode", "dark"); putString("hearth_confirm", "bottom") }
        shot("setup-hearth-all") { SetupScreen(some(hearth = roms).also { it.hearthFound = 3 }, {}, 0) }
        prefs { putString("hearth_mode", "dark"); putString("hearth_confirm", "bottom") }; app.hearth.skewer.SkewerLook.setPrinted(activity, "A")
        shot("setup-hearth-learned", look = { v -> assertTrue("a row without a value: ${Room.texts(v)}", "A confirms. Press to change" in Room.texts(v) && "A" !in Room.texts(v)) }) { SetupScreen(some(hearth = roms).also { it.hearthFound = 3 }, {}, 0) }
        prefs { clear() }
        used.value = false
    }
    /** The hints with other letters than Android reports, and Hearth's own. */
    @Test fun letters() {
        val c = activity; val l = app.hearth.skewer.SkewerLook
        org.junit.Assert.assertEquals("A confirms", l.letters(c).value)
        org.junit.Assert.assertFalse(l.letterKnown(c))
        l.setPrinted(c, "B")   // Android reports A, the button says B
        org.junit.Assert.assertEquals(listOf("B", "A", "Y", "X", "L1"), listOf("A", "B", "X", "Y", "L1").map { l.printed(c, it) })
        prefs { putBoolean("confirm_b", true) }   // the other button of the same controller
        org.junit.Assert.assertEquals("A confirms", l.letters(c).value)
        prefs { putString("hearth_mode", "dark"); putString("hearth_confirm", "bottom"); putBoolean("hearth_buttons", true) }
        org.junit.Assert.assertFalse("an older Hearth: the own answer stays open", l.hearthLetter(c))
        org.junit.Assert.assertEquals("B", l.letter(c, true))
        prefs { putString("hearth_letter", "A") }
        org.junit.Assert.assertTrue(l.hearthLetter(c))
        org.junit.Assert.assertEquals(listOf("A", "B", "X", "Y"), listOf("A", "B", "X", "Y").map { l.printed(c, it) })
        prefs { clear() }
    }
}

/** The steps that hold the most, on a low screen with large letters: what they hold scrolls, the title and the buttons stay. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w740dp-h360dp-land-hdpi")
class SetupLowShotsTest : Shots() {
    @org.junit.Before fun letters() = org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
    @org.junit.After fun usual() = org.robolectric.RuntimeEnvironment.setFontScale(1f)
    @Suppress("UNCHECKED_CAST")
    @Test fun most() {
        keysOnly()
        app.hearth.skewer.SkewerLook.prefs(activity).edit().putString("hearth_mode", "dark").putString("hearth_confirm", "bottom").commit()
        val used = app.hearth.skewer.firelight.FireController::class.java.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(app.hearth.skewer.firelight.FireController) as androidx.compose.runtime.MutableState<Boolean>
        used.value = true
        val one = { access: Boolean -> SetupFacts(access, false, false, false, null, emptyList(), 0, null, false, {}, {}, {}, {}, {}, "/storage/emulated/0/Hearth/Roms/switch", {}, {}, null, {}).also { it.hearthFound = 3; it.bringSaves = Runnable {} } }
        shot("setup-low-1", w = 1110, h = 540) { SetupScreen(one(true), {}, 0) }
        shot("setup-low-2", w = 1110, h = 540) { SetupScreen(one(true), {}, 1) }
        shot("setup-low-3", w = 1110, h = 540) { SetupScreen(one(true), {}, 2) }
        shot("setup-low-4", w = 1110, h = 540) { SetupScreen(one(true), {}, 3) }
        shot("setup-low-5", w = 1110, h = 540) { SetupScreen(one(false), {}, 4) }
        used.value = false
        app.hearth.skewer.SkewerLook.prefs(activity).edit().clear().commit()
    }
}
