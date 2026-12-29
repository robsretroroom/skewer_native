package dev.peanuts.ui

import android.app.AlertDialog
import android.graphics.drawable.GradientDrawable
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every kind of window over a game that keeps its own window (SkewerWindow): a message, one choice, several choices, in Skewer's three looks. The focus is the kit's on a row and on a button. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class GameWindowTest : Shots() {
    @org.junit.Before fun watch() { val m = Thread.currentThread(); Thread { Thread.sleep(60_000); java.io.File("build/test-results/testReleaseUnitTest/hang.txt").writeText((0 until 6).joinToString("\n") { Thread.sleep(300); "STATE HANG " + m.stackTrace.take(70).joinToString(" / ") { x -> x.className.substringAfterLast('.') + "." + x.methodName + ":" + x.lineNumber } }); Runtime.getRuntime().halt(1) }.also { it.isDaemon = true }.start() }
    private fun sheet(title: String) = Sheet(activity, dev.peanuts.app.R.style.Theme_Peanuts_Dialog_Game).setTitle(title)
    private fun filled(v: View?) = ((v?.background as? GradientDrawable)?.color?.defaultColor ?: 0) == SkewerMenuLook.fill
    private fun see(d: AlertDialog, name: String, h: Int) { settle(); print(name, d.window!!.decorView, 840, h) }
    private fun key(d: AlertDialog, code: Int) { for (act in 0..1) d.dispatchKeyEvent(KeyEvent(act, code)); settle() }

    @Test fun windows() {
        keysOnly(); activity.setTheme(dev.peanuts.app.R.style.Theme_Skewer_Game)
        for (look in listOf("dark", "light", "amoled")) {
            SkewerLook.choose(activity, "mode", look); Themes.apply(activity)
            val say = sheet("Load this moment?").setMessage("The game goes back to 14:02. What you did since is kept as its own moment.").setPositiveButton("Load", null).setNegativeButton("Cancel", null).show()
            see(say, "gamewin-$look-message", 330)
            for (b in listOf(AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE)) { say.getButton(b).requestFocus(); settle(); assertTrue("$look: the button with the focus is filled", filled(say.getButton(b))); assertEquals("$look: its words", SkewerMenuLook.onFill, say.getButton(b).currentTextColor.also { say.window!!.decorView.viewTreeObserver.dispatchOnPreDraw() }) }
            say.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus(); see(say, "gamewin-$look-message-cancel", 330); say.dismiss()

            var one = 1
            val pick = sheet("Frame rate limit").setSingleChoiceItems(arrayOf("The game's own", "60 fps", "30 fps"), one) { _, i -> one = i }.setNegativeButton("Cancel", null).show()
            assertEquals("$look: the focus starts on the chosen row", 1, pick.listView.selectedItemPosition)
            see(pick, "gamewin-$look-one", 480); tall(pick, look); row(pick, look); pick.dismiss()

            val items = Array(16) { "Button ${it + 1}" }; val on = BooleanArray(16) { it % 5 == 0 }; var done = 0
            val many = sheet("Presses").setMultiChoiceItems(items, on) { _, i, v -> on[i] = v }.setPositiveButton("OK") { _, _ -> done++ }.setNegativeButton("Cancel", null).show()
            see(many, "gamewin-$look-several", 560); tall(many, look); row(many, look)
            assertEquals("Done", many.getButton(AlertDialog.BUTTON_POSITIVE).text.toString())
            val number = { (many.getButton(AlertDialog.BUTTON_POSITIVE).parent as android.view.ViewGroup).getChildAt(0) as TextView }
            assertEquals("also the ones further down count", "4 selected", number().text.toString())
            many.listView.let { l -> l.performItemClick(l.getChildAt(1), 1, 1) }; settle(); many.window!!.decorView.viewTreeObserver.dispatchOnPreDraw()
            assertTrue(on[1]); assertEquals("5 selected", number().text.toString())
            many.getButton(AlertDialog.BUTTON_POSITIVE).requestFocus(); see(many, "gamewin-$look-several-done", 560)
            assertTrue("$look: the row gave its fill back", (0 until many.listView.childCount).none { filled(many.listView.getChildAt(it)) })
            key(many, KeyEvent.KEYCODE_BUTTON_START); assertEquals("Start is Done", 1, done); assertTrue(!many.isShowing)
        }
    }

    /** A long list with one choice opens at the chosen row, the one before it in sight; Up and Down go on from there. */
    @Test fun chosen() {
        keysOnly(); activity.setTheme(dev.peanuts.app.R.style.Theme_Skewer_Game); Themes.apply(activity)
        val d = sheet("Layout to edit").setSingleChoiceItems(Array(20) { "Layout ${it + 1}" }, 12) { _, _ -> }.setNegativeButton("Cancel", null).show()
        settle(); val l = d.listView; see(d, "gamewin-chosen", 480)
        assertEquals(12, l.selectedItemPosition)
        val v = l.selectedView; assertTrue("in sight: ${v?.top} of ${l.height}", v != null && v.top >= 0 && v.bottom <= l.height); assertTrue("the one before too", l.firstVisiblePosition <= 11)
        key(d, KeyEvent.KEYCODE_DPAD_DOWN); assertEquals(13, l.selectedItemPosition); key(d, KeyEvent.KEYCODE_DPAD_UP); key(d, KeyEvent.KEYCODE_DPAD_UP); assertEquals(11, l.selectedItemPosition)
        d.dismiss()
    }

    /** Every button in its full height, also under a list too long for the window. */
    private fun tall(d: AlertDialog, look: String) {
        for (w in listOf(AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE)) {
            val b = d.getButton(w) ?: continue
            if (b.visibility != View.VISIBLE) continue
            val r = android.graphics.Rect(); assertTrue(b.getGlobalVisibleRect(r))
            assertTrue("$look: ${b.text} shows ${r.height()} of ${b.height}", r.height() == b.height && b.height >= PUi.dp(activity, 44f))
        }
    }

    /** The row with the focus: filled, in the words' dark colour, clear of the window's edges; and no other one is. */
    private fun row(d: AlertDialog, look: String) {
        val l = d.listView
        l.requestFocus(); l.setSelection(l.selectedItemPosition.coerceAtLeast(0)); settle(); d.window!!.decorView.let { it.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(840, 560, android.graphics.Bitmap.Config.ARGB_8888))); it.viewTreeObserver.dispatchOnPreDraw() }
        val v = l.selectedView as TextView
        assertTrue("$look: the row is filled", filled(v)); assertEquals("$look: its words", SkewerMenuLook.onFill, v.currentTextColor)
        assertTrue("$look: clear of the edges", v.left >= PUi.dp(activity, 20f) && l.width - v.right >= PUi.dp(activity, 20f))
        assertEquals("$look: only one", 1, (0 until l.childCount).count { filled(l.getChildAt(it)) })
    }
}
