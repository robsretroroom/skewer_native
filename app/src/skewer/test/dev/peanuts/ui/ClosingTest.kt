package dev.peanuts.ui

import android.app.Activity
import android.view.KeyEvent
import app.hearth.skewer.ui.Closing
import app.hearth.skewer.ui.Focused
import app.hearth.skewer.ui.Model
import app.hearth.skewer.ui.Room
import app.hearth.skewer.ui.Walk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Closing Skewer on its real first screen, with B and with Android's back as a real press and release: the words, the 3 seconds, and what takes the message away. One test a class: Compose keeps to the first test's main thread. */
class ClosingTest : WalkBase() {
    private lateinit var a: Activity
    private fun key(code: Int) { a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code)); Walk.idle(20); a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code)); Walk.idle(80) }
    private fun touch(what: Int) { val t = android.os.SystemClock.uptimeMillis(); android.view.MotionEvent.obtain(t, t, what, 600f, 6f, 0).let { a.window.callback.dispatchTouchEvent(it); it.recycle() }; Walk.idle(40) }
    private fun texts() = Room.texts(app.hearth.skewer.ui.Layers.of(a)!!.view)
    @Test fun close() {
        ready()
        a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get(); Walk.idle(900)
        Walk.view = app.hearth.skewer.ui.Layers.of(a)!!.view
        assertEquals("home", Model.page)
        val back = KeyEvent.KEYCODE_BACK; val b = KeyEvent.KEYCODE_BUTTON_B
        key(back); assertTrue("asked", Closing.asked != 0L); assertTrue("${texts()}", "Go back again to close Skewer" in texts()); assertFalse(a.isFinishing)
        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals("another button takes it away", 0L, Closing.asked)
        key(b); assertTrue("${texts()}", "again to close Skewer" in texts()); assertFalse(a.isFinishing)
        touch(android.view.MotionEvent.ACTION_DOWN); touch(android.view.MotionEvent.ACTION_CANCEL); assertTrue("the start of a back gesture leaves it", Closing.asked != 0L)
        touch(android.view.MotionEvent.ACTION_DOWN); touch(android.view.MotionEvent.ACTION_UP); assertEquals("a tap takes it away", 0L, Closing.asked)
        key(back); Walk.idle(3200); assertEquals("after 3 seconds it is gone", 0L, Closing.asked); key(back); assertFalse("a late press asks again", a.isFinishing)
        fun send(what: Int, code: Int, flags: Int = 0) { val t = android.os.SystemClock.uptimeMillis(); a.dispatchKeyEvent(KeyEvent(t, t, what, code, 0, 0, 0, 0, flags)); Walk.idle(60) }
        send(KeyEvent.ACTION_DOWN, b); assertFalse("the second one, while it is down", a.isFinishing)
        send(KeyEvent.ACTION_UP, b, KeyEvent.FLAG_CANCELED); assertFalse("Android took it away", a.isFinishing)
        // down here, up in another app; and the other way round, for B and for A
        key(b); send(KeyEvent.ACTION_DOWN, b); val l = app.hearth.skewer.ui.Layers.of(a)!!
        Closing.forget(); l.forget(); send(KeyEvent.ACTION_UP, b); assertFalse("another app was in front by then", a.isFinishing)
        Closing.asked = 0L; send(KeyEvent.ACTION_UP, b); assertEquals("a B from elsewhere does nothing", 0L, Closing.asked); assertFalse(a.isFinishing)
        var pressed = 0; app.hearth.skewer.ui.Focused.click = { pressed++ }; send(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_A); assertEquals("nor does an A", 0, pressed)
        key(back); key(b); assertTrue("either of them is the second one", a.isFinishing)
        assertNull("no build and no copy was told to stop", shadowOf(RuntimeEnvironment.getApplication()).nextStoppedService)
    }
}

/** The settings open on the card of the page that was open last, however it was opened, not on the one that only had the focus. */
class SettingsLastTest : WalkBase() {
    @Test fun last() {
        ready()
        val a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get(); Walk.idle(600)
        val l = app.hearth.skewer.ui.Layers.of(a)!!; Walk.view = l.view
        fun key(c: Int) { l.key(KeyEvent(0, c)); Walk.idle(20); l.key(KeyEvent(1, c)); Walk.idle(900) }
        fun on(title: String, what: String) { val b = Focused.bounds!!; val t = Room.box(l.view, title)!!; assertTrue("$what: the focus $b is not on $title $t", t.centerX() in b.left..b.right && t.centerY() in b.top..b.bottom) }
        fun open() { dev.peanuts.app.SkewerPort.settings(a); Walk.idle(900); assertEquals("settings", Model.page) }
        open(); on("Library", "a new start")
        key(KeyEvent.KEYCODE_DPAD_RIGHT); on("Building", "moved"); key(KeyEvent.KEYCODE_BUTTON_B); open(); on("Library", "only the focus was elsewhere")
        key(KeyEvent.KEYCODE_BUTTON_A); assertEquals("library", Model.rows!!.key)
        key(KeyEvent.KEYCODE_BUTTON_R1); key(KeyEvent.KEYCODE_BUTTON_R1); assertEquals("graphics", Model.rows!!.key)
        key(KeyEvent.KEYCODE_BUTTON_B); assertEquals("settings", Model.page); on("Playing", "back from the page R1 led to")
        key(KeyEvent.KEYCODE_BUTTON_B); open(); on("Playing", "opened again")
        SettingsPage.openKey("users"); Walk.idle(900); assertEquals("the card and its page have one name", "Saves", Model.rows!!.title); key(KeyEvent.KEYCODE_BUTTON_B); on("Saves", "a page opened directly")
        key(KeyEvent.KEYCODE_BUTTON_L1); assertEquals("L1 on the cards opens it", "users", Model.rows!!.key)
    }
}
