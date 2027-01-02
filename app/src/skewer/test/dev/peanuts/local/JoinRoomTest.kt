package dev.peanuts.local

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireControllerMode
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.ui.Focused
import app.hearth.skewer.ui.Hand
import app.hearth.skewer.ui.Keys
import app.hearth.skewer.ui.Model
import app.hearth.skewer.ui.Popup
import app.hearth.skewer.ui.PopupFacts
import app.hearth.skewer.ui.PopupHost
import app.hearth.skewer.ui.Popups
import app.hearth.skewer.ui.Room
import app.hearth.skewer.ui.Shots
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The pages of "Play together" with invented rooms, in every shape and with large letters: the frame of Skewer's other pages, no check and no spinner, "Checking" at the end of the row that is asked, no
 * text that is missing in one shape or cut, a focus that is always on something, and every row in reach of the controller.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
open class JoinRoomTest : Shots() {
    protected open val form = "wide"; protected open val w = 1245; protected open val h = 700; protected open val beside = true
    private val ours = "01FF000000010000"; private val other = "01FF000000020000"
    private val long = "Jonathan from upstairs and his sister"
    private val to = RoomCode.decode(RoomCode.encode(0xC0A80114.toInt(), RoomCode.PORT))!!
    private val game get() = SkewerRooms.Game(activity, ours, "Lanternfall", File("/x"), File("/x"), {}, {})
    private val here = RoomCompat.Local(ours, "00112233aabbccdd", "1.2.1", RoomTxt.NO_MODS, 0, true)
    private fun txt(title: String, name: String, count: Int, max: Int, display: String): RoomTxt = RoomTxt::class.java.declaredConstructors.first { it.parameterCount == 9 }.apply { isAccessible = true }
        .newInstance(RoomTxt.VERSION, title, "00112233aabbccdd", RoomTxt.NO_MODS, name, count, max, 47600, display) as RoomTxt
    private fun found(n: Int, t: RoomTxt) = RoomBrowser.Found("$n", "192.0.2.$n", t, 0, 0)
    private fun joins(rooms: List<RoomBrowser.Found> = listOf(found(10, txt(ours, "Mara", 2, 4, "1.2.1")), found(11, txt(ours, long, 1, 4, "1.2.1")), found(12, txt(other, "Ida", 1, 2, "1.0")))) =
        SkewerRooms.Join(game).also { it.here = here; it.names = mapOf(ours to "Lanternfall", other to "Copper Tides"); it.built = setOf(ours); it.found = rooms; it.looked = true }
    private fun page(title: String, draw: @Composable (Popup, (Keys?) -> Unit) -> Unit): Popup = Popup(activity, { PopupFacts(title, emptyList(), emptyList(), -1) }) {}.also { it.page = draw; Popups.open(it) }
    private var keys: Keys? = null
    private val paper by lazy { Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)) }
    private fun frames(v: View) = repeat(6) { settle(80); v.draw(paper) }
    /** The panel beside the list is made as it is laid out, and that happens here only with a picture: one after every few frames, as on a screen. */
    private fun soon(v: View) { repeat(20) { settle(8); v.draw(paper) }; frames(v) }
    private fun press(v: View, code: Int) { v.dispatchKeyEvent(KeyEvent(0, code)); v.dispatchKeyEvent(KeyEvent(1, code)); frames(v); }
    /** Down from the top to where it goes no further: the names of all that had the focus. */
    private fun down(v: View, p: Popup): List<String> {
        repeat(20) { press(v, KeyEvent.KEYCODE_DPAD_UP) }
        val out = ArrayList<String>(); var last: Any? = null
        while (Focused.last !== last && out.size < 40) { last = Focused.last; out += p.at.orEmpty(); assertTrue("the focus is on something", v.hasFocus()); press(v, KeyEvent.KEYCODE_DPAD_DOWN) }
        return out
    }
    /** The view of the page; it takes no focus of its own, as on the app's real screens, only what is in it does. */
    private fun page(): View = activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
    private fun hints(v: View) = Room.labels(v).filter { ", " in it }.map { it.substringAfter(", ") }
    private fun letters(run: (String) -> Unit) { for (big in listOf(false, true)) { RuntimeEnvironment.setFontScale(if (big) 1.3f else 1f); try { run(if (big) "letters-" else "") } finally { RuntimeEnvironment.setFontScale(1f) } } }
    private fun pad(on: Boolean) { keysOnly(); SkewerLook.controller(activity, (if (on) FireControllerMode.On else FireControllerMode.Off).ordinal) }
    private fun has(v: View, what: String, vararg words: String) { val all = Room.texts(v); for (x in words) assertTrue("$what: \"$x\" in $all", x in all) }
    private fun whole(v: View, what: String) { val c = Room.cut(v); assertEquals("$what: cut", emptyList<String>(), c) }
    private fun see(name: String, what: String, mode: FireMode = FireMode.Dark, keep: Boolean = true, before: () -> Unit = {}, look: (View) -> Unit) { shot("$what$name-$form", mode, w, h, keep = keep, before = { page().isFocusable = false; before() }, look = { v -> val edge = Room.goesOn(v); println("STATE edge $what$name-$form: ${if (Room.goesOn) edge ?: "goes on and shows it" else "all of it is there"}"); assertEquals("$what$name-$form goes on below", null, edge); if (form == "square" && (name == "host" || name == "room")) assertTrue("there it goes on", Room.goesOn); look(v) }) { Box { PopupHost(activity) { keys = it } } }; Popups.open.clear() }
    @After fun clean() { Popups.open.clear(); Model.icons.clear(); SkewerLook.prefs(activity).edit().clear().commit() }

    @Test fun join() = letters { big ->
        pad(true)
        for (light in listOf(false, true)) {
            if (light && big.isNotEmpty()) continue
            val j = joins(); val p = page(LocalText.JOIN) { p, k -> JoinPage(j, p, k) }; j.p = p
            see(if (light) "join-light" else "join", big, if (light) FireMode.Light else FireMode.Dark) { v ->
                val what = "$big$form"; has(v, what, LocalText.JOIN, "LANTERNFALL", "Mara's room", "$long's room", "2 of 4 players", "Ida's room", "Copper Tides, 1 of 2 players", "Build first", LocalText.LOOKING, "16:48"); whole(v, what)
                assertEquals("$what: the first room has the focus", "192.0.2.10:47600", p.at)
                assertEquals("$what: ${hints(v)}", if (beside) listOf("Start and join", "Code", "Back") else listOf("Select", "Code", "Back"), hints(v))
                if (beside) has(v, what, LocalText.SAME_VERSION, "1.2.1", LocalText.SAME_MODS, "None on", LocalText.joinNow(null, "Mara"), if (big.isEmpty()) LocalText.START_AND_JOIN else "Start and join")
                val all = down(v, p); println("STATE join $what: $all"); assertTrue("$what: $all", listOf("192.0.2.10:47600", "192.0.2.11:47600", "192.0.2.12:47600").all { it in all })
            }
        }
        // a room that can't be joined: what stands in the way is said, and A has no word where it does nothing
        val n = joins(); val q = page(LocalText.JOIN) { p, k -> JoinPage(n, p, k) }; n.p = q; n.at = "192.0.2.12:47600"
        see("join-build", big, keep = beside) { v -> if (beside) { has(v, "$big$form", "Build Copper Tides first"); assertEquals(listOf("Code", "Back"), hints(v)) } else assertEquals(listOf("Select", "Code", "Back"), hints(v)); whole(v, "build $big$form") }
    }

    @Test fun checking() = letters { big ->
        pad(true)
        val j = joins(); val p = page(LocalText.JOIN) { p, k -> JoinPage(j, p, k) }; j.p = p; j.checking = "192.0.2.10:47600"
        see("join-checking", big) { v ->
            assertEquals("one row says so", 1, Room.texts(v).count { it == LocalText.CHECKING }); whole(v, "$big$form")
            j.found = j.found.reversed(); frames(v); assertEquals("also when the list is another one", 1, Room.texts(v).count { it == LocalText.CHECKING })
            j.checking = null; frames(v); assertEquals("and gone after it", 0, Room.texts(v).count { it == LocalText.CHECKING })
        }
    }

    /** Y: the code, its keyboard, what is said about a wrong one, and everything about the hotspot in reach. */
    @Test fun code() = letters { big ->
        pad(true)
        val j = joins(); val p = page(LocalText.JOIN) { p, k -> JoinPage(j, p, k) }; j.p = p; j.code = "C7K2M"
        see("join-code", big, before = { Focused.keys++; keys!!.y!!(); soon(page()) }) { v ->
            val what = "$big$form"; has(v, what, LocalText.CODE_FIELD.uppercase(), "C7K2M", LocalText.CODE_HINT, LocalText.JOIN_BUTTON, LocalText.HOTSPOT); whole(v, what)
            assertEquals("$what: the focus", "field", p.at); assertEquals(if (beside) listOf("Type", "Room", "Back") else listOf("Type", "Back"), hints(v))
            val from = ArrayList<String>(); repeat(3) { from += p.at.orEmpty(); press(v, KeyEvent.KEYCODE_DPAD_DOWN) }; println("STATE field $what: $from"); assertEquals("$what: from the field down", listOf("field", "join"), from.take(2)); if (!beside) assertEquals("$what: and the hotspot", LocalText.HOTSPOT, from[2])
            val all = down(v, p); println("STATE code $what: $all")
            assertTrue("$what: every room and the hotspot: $all", listOf("192.0.2.10:47600", "192.0.2.11:47600", "192.0.2.12:47600", LocalText.HOTSPOT).all { it in all })
            if (beside) { assertTrue("a room with the focus stands beside the list: ${p.at}", ':' in p.at!!); keys!!.y!!(); soon(v); assertEquals("$what: the code again", "field", p.at) }
            press(v, KeyEvent.KEYCODE_DPAD_RIGHT); repeat(4) { press(v, KeyEvent.KEYCODE_DPAD_UP) }
            j.code = "?"; assertFalse("no code", j.byCode()); frames(v); has(v, what, RoomCode.joinError("?")!!); whole(v, "$what, wrong")
            if (beside) { keys!!.y!!(); soon(v); has(v, what, if (big.isEmpty()) LocalText.START_AND_JOIN else "Start and join"); assertTrue("$what: back to the rooms, ${p.at}", ':' in p.at!!) }
        }
    }

    @Test fun none() = letters { big ->
        pad(true)
        val j = joins(emptyList()); val p = page(LocalText.JOIN) { p, k -> JoinPage(j, p, k) }; j.p = p
        see("join-empty", big) { v -> has(v, "$big$form", LocalText.CODE_HINT, LocalText.HOTSPOT); whole(v, "$big$form"); assertEquals("$big$form: the code is all there is", "field", p.at); assertFalse("no Y", "Code" in hints(v) || "Room" in hints(v)); repeat(3) { press(v, KeyEvent.KEYCODE_DPAD_UP) }; has(v, "$big$form", LocalText.empty("Lanternfall")) }
    }

    @Test fun host() = letters { big ->
        for (touch in listOf(false, true)) {
            if (touch && (beside || big.isNotEmpty())) continue
            pad(!touch)
            val x = SkewerRooms.Host(game, to); x.me = dev.peanuts.users.UsersPort.list(activity)[0]; x.version = "1.2.1"; x.mods = "None on"
            val p = page(LocalText.HOST) { p, k -> HostPage(x, p, k) }; x.p = p
            see(if (touch) "host-touch" else "host", big) { v ->
                val what = "$big$form"; has(v, what, LocalText.HOST, RoomCode.encode(to.ip, to.port), LocalText.address(to.host()), LocalText.YOUR_NAME, LocalText.GAME_VERSION, "1.2.1", LocalText.MODS, LocalText.PLAYERS, LocalText.UP_TO, LocalText.SAME_NEEDED, hostNow(null), LocalText.KEEP_ON, LocalText.START)
                assertTrue("$what: the end of the room is said", Room.texts(v).any { "The room ends for everyone when this game stops." in it }); whole(v, what)
                if (touch) return@see
                assertEquals("start", p.at); assertEquals(listOf("Start game", "Rename", "Back"), hints(v))
                press(v, if (beside) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_UP); assertTrue("$what: into the list, ${p.at}", p.at != "start")
                val all = down(v, p); println("STATE host $what: $all"); assertTrue("$what: $all", listOf(LocalText.ROOM_CODE, LocalText.YOUR_NAME, LocalText.GAME_VERSION, LocalText.MODS, LocalText.PLAYERS, LocalText.SAME_NEEDED).all { it in all })
            }
        }
        pad(true)
        val x = SkewerRooms.Host(game, null); val p = page(LocalText.HOST) { p, k -> HostPage(x, p, k) }; x.p = p
        see("host-nowifi", big, keep = form == "wide") { v -> has(v, "$big$form", LocalStart.NO_WIFI); whole(v, "$big$form"); assertEquals(LocalStart.NO_WIFI, p.at); assertEquals("nothing to start", listOf("Rename", "Back"), hints(v)) }
    }

    @Test fun room() = letters { big ->
        pad(true)
        val j = joins(); val mara = j.rooms().first[0]
        for ((name, x) in listOf("room" to SkewerRooms.Picked(j, mara, true, to), "room-code" to SkewerRooms.Picked(j, null, true, to))) {
            val p = page(x.title) { p, k -> RoomPage(x, p, k) }; x.p = p
            see(name, big) { v ->
                val what = "$name $big$form"; has(v, what, x.title, LocalText.REACHED, LocalText.JUST_NOW, LocalText.HERE, LocalText.START); if (x.r != null) has(v, what, LocalText.SAME_GAME, LocalText.SAME_VERSION, LocalText.SAME_MODS) else has(v, what, LocalText.CHECKED_AT_JOIN)
                assertEquals("start", p.at); assertEquals(listOf("Start game", "Back"), hints(v)); whole(v, what)
                press(v, if (beside) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_UP); assertEquals("$what: A has no word on what is only read", listOf("Back"), hints(v))
                val rows = down(v, p); println("STATE room $what: $rows")
                for (t in if (x.r != null) listOf(LocalText.SAME_GAME, LocalText.SAME_VERSION, LocalText.SAME_MODS, LocalText.REACHED) else listOf(LocalText.REACHED)) assertTrue("$what: \"$t\" stands whole beside the list or is a row of it: $rows", t in rows || Room.whole(v, t))
            }
        }
    }

    @Test fun hotspot() = letters { big ->
        pad(true)
        val p = page(LocalText.NO_WIFI_TITLE) { p, k -> HotspotPage(p, k) }
        see("hotspot", big) { v ->
            has(v, "$big$form", LocalText.NO_WIFI_INTRO, LocalText.NO_WIFI_NOTE, *LocalText.NO_WIFI_STEPS.map { it[0] }.toTypedArray()); whole(v, "$big$form"); assertEquals(listOf("Back"), hints(v))
            assertEquals("every part is a stop", 5, down(v, p).filter { it != "Back" }.distinct().size)
        }
    }
}
@Config(qualifiers = "w640dp-h480dp-land-hdpi") class JoinRoomClassicTest : JoinRoomTest() { override val form = "43"; override val w = 960; override val h = 720 }
@Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") class JoinRoomSquareTest : JoinRoomTest() { override val form = "square"; override val w = 720; override val h = 720; override val beside = false }
@Config(qualifiers = "w780dp-h360dp-land-hdpi") class JoinRoomSidewaysTest : JoinRoomTest() { override val form = "low"; override val w = 1170; override val h = 540 }
@Config(qualifiers = "w360dp-h780dp-port-hdpi") class JoinRoomUprightTest : JoinRoomTest() { override val form = "up"; override val w = 540; override val h = 1170; override val beside = false }
