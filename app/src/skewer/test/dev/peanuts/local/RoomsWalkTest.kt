package dev.peanuts.local

import android.view.KeyEvent
import app.hearth.skewer.ui.Layers
import app.hearth.skewer.ui.Popup
import app.hearth.skewer.ui.PopupFacts
import app.hearth.skewer.ui.Popups
import app.hearth.skewer.ui.Room
import app.hearth.skewer.ui.Walk
import dev.peanuts.ui.WalkBase
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric

/** The rooms' pages on the app's real screen, with real presses: the focus goes from the list to what stands beside it and back, and B leads back one page at a time. */
class RoomsWalkTest : WalkBase() {
    @Test fun walk() {
        ready()
        val a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get(); Walk.idle(900)
        val l = Layers.of(a)!!; Walk.view = l.view
        fun key(c: Int) { l.key(KeyEvent(0, c)); Walk.idle(20); l.key(KeyEvent(1, c)); Walk.idle(500) }
        fun page(title: String, back: (Popup) -> Unit, draw: @androidx.compose.runtime.Composable (Popup, (app.hearth.skewer.ui.Keys?) -> Unit) -> Unit) = PopupFacts(title, emptyList(), emptyList(), -1).let { f -> var p: Popup? = null; Popup(a, { f }) { back(p!!) }.also { p = it; it.page = draw } }
        val id = "01FF000000010000"; val game = SkewerRooms.Game(a, id, "Lanternfall", File("/x"), File("/x"), {}, {})
        fun txt(name: String) = RoomTxt::class.java.declaredConstructors.first { it.parameterCount == 9 }.apply { isAccessible = true }.newInstance(RoomTxt.VERSION, id, "00112233aabbccdd", RoomTxt.NO_MODS, name, 1, 4, 47600, "1.2.1") as RoomTxt
        val j = SkewerRooms.Join(game); j.here = RoomCompat.Local(id, "00112233aabbccdd", "1.2.1", RoomTxt.NO_MODS, 0, true); j.names = mapOf(id to "Lanternfall"); j.built = setOf(id); j.looked = true
        j.found = listOf(RoomBrowser.Found("a", "192.0.2.10", txt("Mara"), 0, 0), RoomBrowser.Found("b", "192.0.2.11", txt("Ida"), 0, 0))
        j.p = page(LocalText.JOIN, { j.close() }) { p, k -> JoinPage(j, p, k) }; Popups.open(j.p); Walk.idle(1200)
        fun at(what: String, want: String) = assertEquals("$what; ${Room.texts(l.view)}", want, Popups.top(a)?.at)
        at("the first room", "192.0.2.10:47600"); key(KeyEvent.KEYCODE_BUTTON_Y); at("the code, before anything else", "field"); key(KeyEvent.KEYCODE_BUTTON_Y); at("the first room again", "192.0.2.10:47600"); key(KeyEvent.KEYCODE_DPAD_DOWN); at("the next one", "192.0.2.11:47600"); assertTrue("Ida's room" in Room.texts(l.view))
        key(KeyEvent.KEYCODE_DPAD_RIGHT); at("the button beside the list", "start"); key(KeyEvent.KEYCODE_DPAD_LEFT); assertTrue("back in the list: ${j.p.at}", ':' in j.p.at!!)
        key(KeyEvent.KEYCODE_BUTTON_Y); at("the code", "field"); key(KeyEvent.KEYCODE_DPAD_DOWN); at("its button", "join"); key(KeyEvent.KEYCODE_BUTTON_Y); assertTrue("the rooms again: ${j.p.at}", ':' in j.p.at!!)
        // the field: A opens it for Android's keyboard, B leaves it, and the page stays
        key(KeyEvent.KEYCODE_BUTTON_Y); key(KeyEvent.KEYCODE_BUTTON_A)
        fun edit(v: android.view.View): android.widget.EditText? = v as? android.widget.EditText ?: (v as? android.view.ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { edit(g.getChildAt(it)) } }
        val e = edit(l.view); assertTrue("one writes in a field of Android's", e != null); e!!.setText("C7K2M"); assertEquals("C7K2M", j.code); assertEquals("its own key joins", android.view.inputmethod.EditorInfo.IME_ACTION_GO, e.imeOptions and android.view.inputmethod.EditorInfo.IME_MASK_ACTION)
        key(KeyEvent.KEYCODE_BUTTON_B); assertTrue("the field is closed", edit(l.view) == null); assertTrue("the page stays", Popups.top(a) === j.p); at("on the field again", "field")
        // the page of a room over it, and back to where it was
        SkewerRooms.room(j, j.rooms().first[1], true, RoomCode.decode(RoomCode.encode(0xC0A80114.toInt(), RoomCode.PORT))!!); Walk.idle(1200); at("the room's page", "start"); key(KeyEvent.KEYCODE_DPAD_LEFT); assertTrue(Popups.top(a)!!.at != "start")
        key(KeyEvent.KEYCODE_BUTTON_B); Walk.idle(600); assertTrue("back to the rooms", Popups.top(a) === j.p); assertTrue("the focus is there: ${j.p.at}", l.view.hasFocus())
        key(KeyEvent.KEYCODE_BUTTON_B); assertTrue("and out", Popups.top(a) == null)
        val h = SkewerRooms.Host(game, RoomCode.decode(RoomCode.encode(0xC0A80114.toInt(), RoomCode.PORT))!!); h.p = page(LocalText.HOST, { h.close() }) { p, k -> HostPage(h, p, k) }; Popups.open(h.p); Walk.idle(1200)
        at("Start game", "start"); key(KeyEvent.KEYCODE_DPAD_LEFT); val seen = HashSet<String?>(); repeat(8) { seen += h.p.at; key(KeyEvent.KEYCODE_DPAD_UP) }; repeat(10) { seen += h.p.at; key(KeyEvent.KEYCODE_DPAD_DOWN) }
        assertTrue("every row: $seen", seen.containsAll(listOf(LocalText.ROOM_CODE, LocalText.YOUR_NAME, LocalText.PLAYERS, LocalText.SAME_NEEDED))); key(KeyEvent.KEYCODE_BUTTON_B); assertTrue(Popups.top(a) == null)
    }
}

/** The same on a square screen; a class of its own, as Compose keeps the first test's main thread. */
class RoomsSquareWalkTest : WalkBase() {
    /** A square screen has the code below the rooms: with Y the whole field comes into sight, above the hints. */
    @Test @org.robolectric.annotation.Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() {
        ready()
        val a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get(); Walk.idle(900)
        val l = Layers.of(a)!!; Walk.view = l.view
        val id = "01FF000000010000"; val j = SkewerRooms.Join(SkewerRooms.Game(a, id, "Lanternfall", File("/x"), File("/x"), {}, {}))
        fun txt(name: String) = RoomTxt::class.java.declaredConstructors.first { it.parameterCount == 9 }.apply { isAccessible = true }.newInstance(RoomTxt.VERSION, id, "00112233aabbccdd", RoomTxt.NO_MODS, name, 1, 4, 47600, "1.2.1") as RoomTxt
        j.here = RoomCompat.Local(id, "00112233aabbccdd", "1.2.1", RoomTxt.NO_MODS, 0, true); j.names = mapOf(id to "Lanternfall"); j.built = setOf(id); j.looked = true
        j.found = listOf("Mara", "Ida", "Ole", "Pia").mapIndexed { i, n -> RoomBrowser.Found(n, "192.0.2.1$i", txt(n), 0, 0) }
        var p: Popup? = null; p = Popup(a, { PopupFacts(LocalText.JOIN, emptyList(), emptyList(), -1) }) { j.close() }; p.page = { x, k -> JoinPage(j, x, k) }; j.p = p; Popups.open(p); Walk.idle(1200)
        l.key(KeyEvent(0, KeyEvent.KEYCODE_BUTTON_Y)); l.key(KeyEvent(1, KeyEvent.KEYCODE_BUTTON_Y)); Walk.idle(1500)
        assertEquals("field", p.at); val c = app.hearth.skewer.ui.Focused.place!!; val b = app.hearth.skewer.ui.Focused.bounds!!
        println("STATE square field $b of ${l.view.height}, ${c.size}"); assertTrue("the whole field is in sight: $b, ${c.size}", b.height >= c.size.height - 1 && b.top > 0 && b.bottom < l.view.height * 0.85f)
        l.key(KeyEvent(0, KeyEvent.KEYCODE_BUTTON_B)); l.key(KeyEvent(1, KeyEvent.KEYCODE_BUTTON_B)); Walk.idle(600); assertTrue("and out", Popups.top(a) == null)
    }
}
