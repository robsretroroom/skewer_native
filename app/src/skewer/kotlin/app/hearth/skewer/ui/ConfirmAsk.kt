package app.hearth.skewer.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import app.hearth.skewer.SetupMarks
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds

/** Settings, Controls. */
const val LEARN_ROW = "Learn the confirm button"
const val LETTER_ROW = "Letter on the button"

/** The button that confirms is learned by pressing it, and the letter printed on it is asked once (the setup and Settings, Controls). */
object ConfirmAsk {
    private fun activity(c: Context): Activity? { var x: Context? = c; while (x is ContextWrapper && x !is Activity) x = x.baseContext; return x as? Activity }

    /** [setup]: chosen by hand there, so a backup restored in it leaves the button, and whose layout counts, as they are. */
    @JvmStatic @JvmOverloads fun learn(c: Context, setup: Boolean = false) {
        val a = activity(c) ?: return
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        val cancel = Runnable { FireSounds.play(FireSound.Back); close() }
        var start = false
        val facts = PopupFacts("Press the button you use to confirm", listOf(PageItem(PageItem.TEXT, "Then choose the letter on it.", "", a.window.decorView)), listOf(PopupButton("Cancel", false, true, false, cancel)), -1)
        p = Popup(a, { facts }, cancel).also {
            it.setWaits { true }
            it.plain = true
            it.setRaw { e ->
                // Start cancels once it comes up again: the page behind sees nothing of that press
                if (e.keyCode == KeyEvent.KEYCODE_BUTTON_START) { if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) start = true else if (e.action == KeyEvent.ACTION_UP && start) cancel.run() }
                else if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) when (e.keyCode) {
                    KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B -> { FireSounds.play(FireSound.Select); close(); if (setup) SetupMarks.choose(a, SetupMarks.CONFIRM, SetupMarks.LAYOUT); SkewerLook.put(a, "confirm_b", e.keyCode == KeyEvent.KEYCODE_BUTTON_B); letter(a) }
                    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> cancel.run()
                    else -> FireSounds.play(FireSound.Edge)
                }
                true
            }
        }
        Popups.open(p)
    }

    /** The letter on the button that confirms now, whoever set that button. */
    @JvmStatic fun letter(c: Context) {
        val a = activity(c) ?: return
        choose(a, "Which letter is on that button?", listOf("A" to null, "B" to null), if (SkewerLook.letter(a, true) == "A") 0 else 1) { i ->
            SkewerLook.setPrinted(a, if (i == 0) "A" else "B")
            SkewerMessage.show("Confirm button set")
        }
    }
}
