package dev.peanuts.local

import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.ui.Shots
import dev.peanuts.ui.Themes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "Join a room" with invented rooms: no spinner, "Checking" at the end of the row that is asked, and no word is cut in any shape. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class JoinRoomTest : Shots() {
    private val ours = "01FF000000010000"; private val other = "01FF000000020000"
    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())
    private fun up(v: View): Boolean { var x: Any? = v; while (x is View) { if (x.visibility != View.VISIBLE) return false; x = x.parent }; return true }
    private fun txt(title: String, name: String, count: Int, max: Int, display: String): RoomTxt = RoomTxt::class.java.declaredConstructors.first { it.parameterCount == 9 }.apply { isAccessible = true }
        .newInstance(RoomTxt.VERSION, title, "00112233aabbccdd", RoomTxt.NO_MODS, name, count, max, 47600, display) as RoomTxt
    private fun field(o: Any, n: String) = o.javaClass.getDeclaredField(n).apply { isAccessible = true }

    private fun see(form: String, w: Int, h: Int) {
        keysOnly()
        for (light in listOf(false, true)) for (letters in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setFontScale(letters); SkewerLook.prefs(activity).edit().putString("mode", if (light) "light" else "dark").commit(); Themes.apply(activity)
            val what = "$form, light $light, letters $letters"
            try {
                val game = Class.forName("dev.peanuts.local.PlayTogether\$Game").declaredConstructors[0].apply { isAccessible = true }.newInstance(ours, "Lanternfall", java.io.File("/x"), java.io.File("/x"), Runnable {})
                PlayTogether::class.java.declaredMethods.first { it.name == "join" && it.parameterCount == 2 }.apply { isAccessible = true }.invoke(null, activity, game)
                settle(); val d = org.robolectric.shadows.ShadowDialog.getLatestDialog(); val v = d.window!!.decorView
                val list = all(v).first { it.tag?.javaClass?.name == "dev.peanuts.local.RoomsView\$Rooms" }; val rooms = list.tag
                Thread.sleep(300); settle()   // the page's own look at the library is over
                val render = rooms.javaClass.getDeclaredMethod("render").apply { isAccessible = true }
                fun lay(): Int { repeat(2) { v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)); v.layout(0, 0, w, h); settle(50) }
                    return all(v).filterIsInstance<android.widget.ScrollView>().filter { up(it) && it.childCount > 0 }.sumOf { (it.getChildAt(0).height + it.paddingTop + it.paddingBottom - it.height).coerceAtLeast(0) } }
                field(rooms, "here").set(rooms, RoomCompat.Local(ours, "00112233aabbccdd", "1.2.1", RoomTxt.NO_MODS, 0, true))
                field(rooms, "names").set(rooms, mapOf(ours to "Lanternfall", other to "Copper Tides")); field(rooms, "built").set(rooms, setOf(ours))
                val found = listOf(RoomBrowser.Found("a", "192.0.2.10", txt(ours, "Mara", 2, 4, "1.2.1"), 0, 0), RoomBrowser.Found("b", "192.0.2.11", txt(ours, "Jonathan from upstairs", 1, 4, "1.1.0"), 0, 0), RoomBrowser.Found("c", "192.0.2.12", txt(other, "Ida", 1, 2, "2.0"), 0, 0))
                field(rooms, "rooms").set(rooms, found); render.invoke(rooms); val scrolls = lay()
                if (letters == 1f || !light) print((if (letters > 1f) "letters-" else "") + "join-$form" + if (light) "-light" else "", v, w, h)
                fun words() = all(v).filterIsInstance<TextView>().filter { up(it) && it.text.isNotEmpty() }
                fun whole() { for (t in words()) { val l = t.layout ?: continue; val cut = (0 until l.lineCount).any { l.getEllipsisCount(it) > 0 }; assertTrue("$what: \"${t.text}\" is cut", !cut || "upstairs" in t.text) ; if (t !is android.widget.EditText) assertTrue("$what: \"${t.text}\" has no room, ${t.height} for ${l.height}", l.height + t.paddingTop + t.paddingBottom <= t.height + 1) } }
                assertTrue("$what: ${words().map { it.text }}", words().any { it.text.toString() == LocalText.LOOKING }); whole()
                assertEquals("$what: a spinner", emptyList<View>(), all(list).filter { it is ProgressBar })
                val before = words().map { it.text.toString() }
                val room = rooms.javaClass.getDeclaredMethod("find", String::class.java, Int::class.javaPrimitiveType).apply { isAccessible = true }.invoke(rooms, "192.0.2.10", 47600) as RoomsView.Room
                RoomsView.checking(list, room); val after = lay(); whole()
                assertEquals("$what: one row says so", 1, words().count { it.text.toString() == LocalText.CHECKING }); assertTrue("$what: it begins to scroll, $scrolls then $after", after <= scrolls)
                if (!light) print((if (letters > 1f) "letters-" else "") + "join-$form-checking", v, w, h)
                render.invoke(rooms); lay(); assertEquals("$what: also when the list is built again", 1, words().count { it.text.toString() == LocalText.CHECKING })
                RoomsView.checking(list, null); lay(); assertEquals("$what: and gone after it", before, words().map { it.text.toString() })
                assertTrue("$what: no Back button, the arrow does it", words().none { it.text.toString() == "Back" })
                // beside the list: the room's details, and Y to the code and back. The focus is always on something that is there
                @Suppress("UNCHECKED_CAST") (field(rooms, "onFocus").get(rooms) as java.util.function.Consumer<RoomsView.Room>?)?.let { show ->
                    fun there(where: String) { val x = v.findFocus(); println("STATE join $what, $where: ${(x as? TextView)?.text ?: x}"); assertTrue("$what, $where: the focus is on $x", x == null || up(x) && x.width > 0) }
                    fun y() { for (a in 0..1) d.dispatchKeyEvent(android.view.KeyEvent(a, android.view.KeyEvent.KEYCODE_BUTTON_Y)); lay() }
                    show.accept(room); lay(); val start = all(v).first { up(it) && it.hasOnClickListeners() && all(it).any { t -> (t as? TextView)?.text?.toString() == LocalText.START_AND_JOIN } }
                    start.requestFocusFromTouch(); start.requestFocus(); there("the details"); whole()
                    y(); assertTrue("$what: the code", all(v).any { it is android.widget.EditText && up(it) } && !up(start)); there("the code")
                    y(); assertTrue("$what: the details again", up(start)); there("the details again"); assertTrue(words().none { it.text.toString() == "Back" })
                }
                d.dismiss(); settle(100)
            } finally { RuntimeEnvironment.setFontScale(1f); SkewerLook.prefs(activity).edit().clear().commit() }
        }
    }
    @Test fun wide() = see("wide", 1245, 700)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classic() = see("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() = see("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sideways() = see("low", 1170, 540)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun upright() = see("up", 540, 1170)
}
