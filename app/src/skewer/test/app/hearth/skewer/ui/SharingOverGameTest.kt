package app.hearth.skewer.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.asImageBitmap
import app.hearth.skewer.SkewerBackup
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireControllerMode
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.firelight.FireShareApp
import app.hearth.skewer.firelight.FireShareWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "Share" over a running game, in a window of its own. One test a class: Compose keeps the first test's main thread in a window it makes itself. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SharingOverGameTest : Shots() {
    @Before fun pad() { keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal) }
    private val log get() = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, Uri.parse("content://app.hearth.skewer.logs/run.log"))
    private fun some(n: Int) = SkewerShare.Sharing(activity, log, "run.log", "Log", "Share run.log", (0 until n).map { SkewerShare.App("App $it", ComponentName("com.example.x$it", "com.example.x$it.Take")) })

    /** Over a running game: our own window, and every button is its own; B, Back and a tap beside it close only it; where it can't open, Android's popup does. */
    @Test fun overAGame() {
        fun open(s: SkewerShare.Sharing = some(7)): android.app.Dialog? { org.robolectric.shadows.ShadowDialog.reset(); SkewerShare.above(s, true); settle(600); return org.robolectric.shadows.ShadowDialog.getLatestDialog() }
        fun frames(v: View) = repeat(3) { v.measure(View.MeasureSpec.makeMeasureSpec(1245, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY)); v.layout(0, 0, 1245, 700); v.draw(Canvas(Bitmap.createBitmap(1245, 700, Bitmap.Config.ARGB_8888))); settle(200) }
        fun press(d: android.app.Dialog, code: Int): Boolean { val a = d.dispatchKeyEvent(android.view.KeyEvent(0, code)); d.dispatchKeyEvent(android.view.KeyEvent(1, code)); return a }
        val cb = dev.peanuts.ingame.Pop.keys.apply(-1)
        for (how in listOf("B", "Back")) {
            val d = open()!!; frames(d.window!!.decorView); assertTrue("$how: it shows", d.isShowing)
            for (k in listOf(android.view.KeyEvent.KEYCODE_BUTTON_X, android.view.KeyEvent.KEYCODE_BUTTON_Y, android.view.KeyEvent.KEYCODE_BUTTON_START, android.view.KeyEvent.KEYCODE_BUTTON_L1, android.view.KeyEvent.KEYCODE_BUTTON_R2)) assertTrue("the window keeps $k", press(d, k))
            assertTrue("and stays", d.isShowing); press(d, if (how == "B") cb[1] else android.view.KeyEvent.KEYCODE_BACK); settle(200); assertFalse("$how closes it", d.isShowing); assertNull("nothing was opened", shadowOf(activity).nextStartedActivity)
        }
        // the focus is on the first app, as in the window everywhere, and A opens it: the window has gone by then
        val d = open()!!; frames(d.window!!.decorView); press(d, cb[0]); settle(200); assertFalse(d.isShowing)
        // a screen that can't be used any more
        val dead = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).get()
        val s = SkewerShare.Sharing(dead, log, "run.log", "Log", "Share run.log", some(3).apps); org.robolectric.shadows.ShadowDialog.reset(); SkewerShare.above(s, true); settle(200)
        val popup = shadowOf(dead).nextStartedActivity; assertTrue("${popup?.action}, ${org.robolectric.shadows.ShadowDialog.getLatestDialog()?.isShowing}", popup?.action == Intent.ACTION_CHOOSER || org.robolectric.shadows.ShadowDialog.getLatestDialog()?.isShowing == true)
    }
}

/** The same on a second screen: the window there never has the buttons, the game's window hands them over. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SharingSecondScreenTest : Shots() {
    @Test fun onTheSecondScreen() {
        keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal)
        val down = { c: Int -> android.view.KeyEvent(0, c) }; assertFalse("nothing is taken without it", SkewerShare.key(down(android.view.KeyEvent.KEYCODE_BUTTON_A)))
        val id = org.robolectric.shadows.ShadowDisplayManager.addDisplay("w620dp-h540dp-land-hdpi"); val on = (activity.getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(id)
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
        fun open() { SkewerShare.above(SkewerShare.Sharing(activity, send, "run.log", "Log", "Share run.log", (0 until 3).map { SkewerShare.App("App $it", ComponentName("com.example.x$it", "com.example.x$it.Take")) }, on), true); settle(600)
            val v = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView; repeat(3) { v.measure(View.MeasureSpec.makeMeasureSpec(930, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(810, View.MeasureSpec.EXACTLY)); v.layout(0, 0, 930, 810); v.draw(Canvas(Bitmap.createBitmap(930, 810, Bitmap.Config.ARGB_8888))); settle(200) }
            bitmap("share-second", Bitmap.createBitmap(930, 810, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }) }
        fun press(c: Int): Boolean = SkewerShare.key(down(c)).also { SkewerShare.key(android.view.KeyEvent(1, c)); settle(100) }
        open(); val d = org.robolectric.shadows.ShadowDialog.getLatestDialog(); assertTrue(d.isShowing); assertEquals("there", id, d.window!!.decorView.display?.displayId ?: id)
        assertTrue("it never takes the game's buttons away", d.window!!.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
        val first = Focused.who; assertTrue(press(android.view.KeyEvent.KEYCODE_BUTTON_START) && press(android.view.KeyEvent.KEYCODE_BUTTON_X) && press(android.view.KeyEvent.KEYCODE_BUTTON_L1)); assertTrue(d.isShowing)
        assertFalse("the volume stays Android's", SkewerShare.key(down(android.view.KeyEvent.KEYCODE_VOLUME_UP)))
        assertTrue(press(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)); assertTrue("the focus moves: $first ${Focused.who}", first !== Focused.who)
        assertTrue(press(dev.peanuts.ingame.Pop.keys.apply(-1)[1])); assertFalse("B closes it", d.isShowing); assertFalse("the buttons are the menu's again", SkewerShare.key(down(android.view.KeyEvent.KEYCODE_BUTTON_A)))
        open(); val e = org.robolectric.shadows.ShadowDialog.getLatestDialog(); assertTrue(e.isShowing); SkewerShare.gone(); assertFalse("it goes with the menu", e.isShowing)
    }
}
