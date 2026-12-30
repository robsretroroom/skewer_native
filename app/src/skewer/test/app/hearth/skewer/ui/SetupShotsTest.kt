package app.hearth.skewer.ui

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
        BackupAsk.inSetup(activity, java.io.File("skewer-backup-20261226-180400.json"), 0); shot("setup-backup-question", content = page)
        Popups.open.clear()
        prefs { putBoolean("follow_hearth", true); putBoolean("print_swapped", false) }
        shot("setup-backup-restored") { SetupScreen(some(hearth = roms, games = emptyList(), n = 0).also { it.backup = SetupBackup("26 Dec 2026, 18:04", true) {} }, {}, 0) }
        prefs { clear() }
        used.value = false
    }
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
    @Test fun done() {
        shot("setup-5") { SetupScreen(some(), {}, 4) }
        shot("setup-done-keys") { SetupScreen(some(keys = false, firmware = false), {}, 4) }
        shot("setup-done-none") { SetupScreen(some(n = 0), {}, 4) }
        shot("setup-done-nothing") { SetupScreen(some(access = false, keys = false, firmware = false, games = emptyList(), n = 0), {}, 4) }
        shot("setup-done-built") { SetupScreen(some().also { it.open = 0 }, {}, 4) }
    }
    /** With a controller: the row on the first step, the question for the button and the one for its letter; and the whole first step with Hearth. */
    @Suppress("UNCHECKED_CAST")
    @Test fun confirm() {
        val used = app.hearth.skewer.firelight.FireController::class.java.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(app.hearth.skewer.firelight.FireController) as androidx.compose.runtime.MutableState<Boolean>
        used.value = true
        val page: @androidx.compose.runtime.Composable () -> Unit = { androidx.compose.foundation.layout.Box { Covered(activity) { SetupScreen(some(access = true), {}, 0) }; PopupHost(activity) {} } }
        shot("setup-confirm-row", content = page)
        app.hearth.skewer.SkewerLook.setPrinted(activity, "A"); shot("setup-confirm-learned", content = page); prefs { clear() }
        ConfirmAsk.learn(activity); shot("setup-confirm-press", content = page)
        Popups.open.clear()
        ConfirmAsk.letter(activity); shot("setup-confirm-letter", content = page)
        Popups.open.clear()
        prefs { putString("hearth_mode", "dark"); putString("hearth_confirm", "bottom") }
        shot("setup-hearth-all") { SetupScreen(some(hearth = roms).also { it.hearthFound = 3 }, {}, 0) }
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
