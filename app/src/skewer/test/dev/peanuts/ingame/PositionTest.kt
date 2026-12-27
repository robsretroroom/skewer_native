package dev.peanuts.ingame

import android.view.InputDevice
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import dev.peanuts.overlay.HudSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The overlay's position with a controller: A unlocks the small screen, the D-pad moves the mark, A locks it, B puts it back; locked, the D-pad goes past it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class PositionTest : Shots() {
    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())
    @Test fun lock() {
        keysOnly()
        val a = activity
        dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        HudSettings.spot(a, 2)
        OverlayLook.open(a) {}
        val d = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        settle(600)
        val decor = d.window!!.decorView
        val spot = all(decor).first { it.contentDescription == "Position" }
        fun key(k: Int) { for (x in 0..1) d.dispatchKeyEvent(KeyEvent(0, 0, x, k, 0, 0, 0, 0, 0, InputDevice.SOURCE_GAMEPAD)); settle(400) }
        fun picture(n: String) = print(n, decor, decor.width.coerceAtLeast(600), decor.height.coerceAtLeast(300))
        spot.requestFocus(); settle()
        assertTrue("it has the focus", spot.isFocused)
        val pill = all(decor).filterIsInstance<TextView>().first { it.text.toString() == "Pill" }.parent as View
        assertEquals("only one thing looks focused", null, pill.foreground)
        picture("position-locked")
        key(KeyEvent.KEYCODE_DPAD_LEFT); assertEquals("locked: the D-pad does not move it", 2, HudSettings.spot(a))
        spot.requestFocus()
        key(KeyEvent.KEYCODE_BUTTON_A)
        key(KeyEvent.KEYCODE_DPAD_LEFT); assertEquals("unlocked: it moves", 1, HudSettings.spot(a)); assertTrue(spot.isFocused)
        picture("position-unlocked")
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("an edge keeps it, and the focus", 1, HudSettings.spot(a)); assertTrue(spot.isFocused)
        key(KeyEvent.KEYCODE_BUTTON_A)
        key(KeyEvent.KEYCODE_DPAD_LEFT); assertEquals("locked again", 1, HudSettings.spot(a))
        spot.requestFocus(); key(KeyEvent.KEYCODE_BUTTON_A); key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals(4, HudSettings.spot(a))
        key(KeyEvent.KEYCODE_BUTTON_B); assertEquals("B puts it back", 1, HudSettings.spot(a)); assertTrue("and the window stays", d.isShowing)
        key(KeyEvent.KEYCODE_BUTTON_B); assertTrue("locked, B closes it", !d.isShowing)
    }
    @Test fun words() {
        val h = Pop.hints(activity); fun said() = all(h).filterIsInstance<TextView>().map { it.text.toString() }
        assertTrue(said().toString(), said().containsAll(listOf("Select", "Back")))
        Pop.does(h, "Lock", "Cancel"); assertTrue(said().toString(), said().containsAll(listOf("Lock", "Cancel")) && "Select" !in said())
    }
}
