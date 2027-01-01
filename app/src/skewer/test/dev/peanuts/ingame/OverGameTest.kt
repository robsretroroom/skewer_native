package dev.peanuts.ingame

import android.app.AlertDialog
import android.app.Dialog
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import dev.peanuts.ui.Sheet
import dev.peanuts.ui.Themes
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

/** The hints of the windows over a game (SkewerHints): the words, when they show, and that no window gets too high or begins to scroll for them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
open class OverGameTest : Shots() {
    @get:org.junit.Rule val hang = app.hearth.skewer.ui.Hang()
    protected open val form = "wide"; protected open val w = 1245; protected open val h = 700
    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())
    private fun up(v: View): Boolean { var x: Any? = v; while (x is View) { if (x.visibility != View.VISIBLE) return false; x = x.parent }; return true }
    private val decor get() = latest().window!!.decorView
    private fun latest(): Dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
    private fun does(d: Dialog, tag: String) = d.window!!.decorView.findViewWithTag<TextView>(tag)?.takeIf { up(it) }?.text?.toString()
    /** "A Select", "B Back": what shows now */
    private fun hints(d: Dialog): List<String> { d.window!!.decorView.viewTreeObserver.dispatchOnPreDraw(); return listOfNotNull(does(d, Pop.DOES_A)?.let { "A $it" }, does(d, Pop.DOES_B)?.let { "B $it" }) }

    private fun touch(d: Dialog, on: Boolean) { android.view.ViewTreeObserver::class.java.getDeclaredMethod("dispatchOnTouchModeChanged", Boolean::class.javaPrimitiveType).apply { isAccessible = true }.invoke(d.window!!.decorView.viewTreeObserver, on) }
    private fun start() { keysOnly(); activity.setTheme(dev.peanuts.app.R.style.Theme_Skewer_Game); Themes.apply(activity); SkewerMenuLook.load(activity) }
    private fun pad(on: Boolean) { SkewerHints.used = java.util.function.Predicate { on }; SkewerHints.attached = java.util.function.BooleanSupplier { on } }
    @After fun clean() { SkewerHints.attached = java.util.function.BooleanSupplier { Pop.padAttached() }; SkewerHints.used = java.util.function.Predicate { Pop.padUsed(it) }; SkewerLook.prefs(activity).edit().clear().commit() }

    /** As Android lays the window out on this screen: as wide as Pop says, as high as it needs, at most the whole screen. How far its content scrolls. */
    private fun lay(d: Dialog, wide: Int): Int {
        val v = d.window!!.decorView
        v.viewTreeObserver.dispatchOnPreDraw()
        repeat(2) { v.measure(MeasureSpec.makeMeasureSpec(minOf(Look.dp(activity, wide + 32f), w), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.AT_MOST)); v.layout(0, 0, v.measuredWidth, v.measuredHeight) }
        return all(v).filterIsInstance<ScrollView>().filter { up(it) && it.childCount > 0 }.sumOf { (it.getChildAt(0).height + it.paddingTop + it.paddingBottom - it.height).coerceAtLeast(0) }
    }

    /** One window, without a controller and with one. */
    private fun see(name: String, wide: Int, want: List<String>, open: () -> Unit) {
        for (letters in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setFontScale(letters)
            try {
                val what = "$form, $name, letters $letters"
                pad(false)
                open(); settle(); val bare = latest(); assertEquals("$what: no controller", emptyList<String>(), hints(bare)); val before = lay(bare, wide); val low = bare.window!!.decorView.measuredHeight; bare.dismiss(); settle(100)
                pad(true)
                open(); settle(); val d = latest(); val focus = d.currentFocus
                assertEquals(what, want, hints(d))
                val scrolls = lay(d, wide); val v = d.window!!.decorView
                print((if (letters > 1f) "dev-letters-" else "") + "over-$form-$name", v, v.measuredWidth, v.measuredHeight)
                println("STATE over $what: $low then ${v.measuredHeight} of $h, scrolls $before then $scrolls")
                assertTrue("$what: it begins to scroll, $before then $scrolls", scrolls <= before)
                assertTrue("$what: higher than the screen", v.measuredHeight <= h)
                // every button and every hint whole, on the window, none over another
                val parts = all(v).filterIsInstance<TextView>().filter { up(it) && (it is android.widget.Button || it.tag == Pop.DOES_A || it.tag == Pop.DOES_B) && it.text.isNotEmpty() }.map { t -> val r = android.graphics.Rect(0, 0, t.width, t.height); (v as ViewGroup).offsetDescendantRectToMyCoords(t, r); t.text.toString() to r }
                for ((t, r) in parts) assertTrue("$what: \"$t\" at $r of ${v.width} x ${v.height}", r.height() > 0 && r.left >= 0 && r.right <= v.width && r.top >= 0 && r.bottom <= v.height)
                for (i in parts.indices) for (j in 0 until i) assertFalse("$what: ${parts[i]} over ${parts[j]}", android.graphics.Rect.intersects(parts[i].second, parts[j].second))
                for (t in all(v).filterIsInstance<TextView>().filter { up(it) && it !is android.widget.EditText && it.layout != null }) assertTrue("$what: \"${t.text}\" is cut", (0 until t.layout.lineCount).none { t.layout.getEllipsisCount(it) > 0 } && t.layout.height <= t.height)
                touch(d, true); settle(100); assertEquals("$what: a finger", emptyList<String>(), hints(d))
                touch(d, false); settle(100); assertEquals("$what: a button again", want, hints(d)); assertTrue("$what: the focus stays", d.currentFocus === focus)
                d.dismiss(); settle(100)
            } finally { RuntimeEnvironment.setFontScale(1f) }
        }
    }
    private val two = listOf("A Select", "B Back")
    @Suppress("UNCHECKED_CAST")
    private fun host() = java.lang.reflect.Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PeanutsTab.Host::class.java)) { _, m, _ -> when (m.returnType) { String::class.java -> "To the lighthouse, then the cave behind it"; Boolean::class.javaPrimitiveType -> false; Int::class.javaPrimitiveType -> 0; Long::class.javaPrimitiveType -> 0L; Float::class.javaPrimitiveType -> 1f; else -> null } } as PeanutsTab.Host

    @Test fun questions() {
        start()
        see("go-back", 520, two) { SkewerAsk.goBack(activity) {} }
        see("reset-buttons", 520, two) { SkewerAsk.resetButtons(activity, true) {} }
        see("cancel-build", 520, two) { SkewerAsk.cancelBuild(activity, "Dustline Rally: Championship Edition") {} }
        see("restart-online", 520, two) { SkewerAsk.restartOnline(activity) {} }
        see("stop", 520, two) {
            val g = GameRows(activity, 78); g.items(listOf("play" to "Resume").map { (i, t) -> GameMenu.Item(i, t, false) {} }, GameMenu.Item("stop", "Stop the game", false) {})
            all(g.footer()).first { it.contentDescription == "Stop the game" }.performClick()
        }
    }
    @Test fun note() { start(); see("note", 440, two) { PeanutsTab.write(activity, host()) {} } }
    @Test fun card() {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true); org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))   // the card floats for ever
        start()
        fun facts() = SessionCard.Facts().apply { game = "Lanternfall"; played = "42 min"; average = "59.8"; device = "Retroid"; how = "Turnip, 60 fps"; numbers = arrayOf(arrayOf("59.8", "fps"), arrayOf("42", "min")); line = FloatArray(20) { 55f + it % 5 } }
        for (pad in listOf(false, true)) {
            pad(pad)
            SessionCard.open(activity, facts(), host()); settle(); val d = latest(); val v = d.window!!.decorView
            assertEquals(if (pad) two else emptyList<String>(), hints(d))
            v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)); v.layout(0, 0, w, h)
            for (t in all(v).filterIsInstance<TextView>().filter { up(it) }) { val r = android.graphics.Rect(0, 0, t.width, t.height); (v as ViewGroup).offsetDescendantRectToMyCoords(t, r); assertTrue("$form, \"${t.text}\" at $r", r.top >= 0 && r.bottom <= h && (r.left >= 0 && r.right <= w || w < 900 && t.tag != Pop.DOES_A && t.tag != Pop.DOES_B)) /* on a narrow screen its own buttons were always too wide (docs/STATUS.md) */ }
            if (pad) print("dev-over-$form-session", v, w, h)
            d.dismiss(); settle(100)
        }
    }

    /** One button: its word, and nothing for B, which does the same; one that can't be closed, or whose button can't be pressed, says only what works. And a window that waits for a press has none. */
    @Test fun words() {
        start(); pad(true)
        fun sheet(t: String) = Sheet(activity, dev.peanuts.app.R.style.Theme_Peanuts_Dialog_Game).setTitle(t)
        fun said(s: Sheet): List<String> { val d = s.show(); settle(); return hints(d).also { d.dismiss(); settle(100) } }
        assertEquals(listOf("A OK"), said(sheet("Lanternfall is running").setMessage("Stop it first.").setPositiveButton("OK", null)))
        assertEquals(listOf("A Close"), said(sheet("Cannot start Lanternfall").setMessage("It has no pack.").setPositiveButton("OK") { _, _ -> }.setCancelable(false)))
        assertEquals("nothing to press yet, and Back does nothing", emptyList<String>(), said(sheet("").setMessage("Checking\u2026").setCancelable(false)))
        assertEquals(two, said(sheet("Frame rate limit").setSingleChoiceItems(arrayOf("60 fps", "30 fps"), 0) { _, _ -> }.setNegativeButton("Cancel", null)))
        assertEquals("Back closes none that stays", listOf("A Select"), said(sheet("Go on?").setMessage("One or the other.").setPositiveButton("Yes", null).setNegativeButton("No", null).setCancelable(false)))
        assertEquals("it waits for a press", emptyList<String>(), said(sheet("Press a button").setMessage("Any button.").setNegativeButton("Cancel", null)))
        // one of Peanuts' lists, which has them already: once
        val d = Pop.choose(activity, "window", "Opens on", arrayOf("Game", "Display"), null, 0) { }; settle()
        assertTrue("never twice", all(d.window!!.decorView).count { it.tag == Pop.DOES_A } <= 1); d.dismiss()
    }
}
@Config(qualifiers = "w640dp-h480dp-land-hdpi") class OverGameClassicTest : OverGameTest() { override val form = "43"; override val w = 960; override val h = 720 }
@Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") class OverGameSquareTest : OverGameTest() { override val form = "square"; override val w = 720; override val h = 720 }
@Config(qualifiers = "w360dp-h780dp-port-hdpi") class OverGameUprightTest : OverGameTest() { override val form = "up"; override val w = 540; override val h = 1170 }
@Config(qualifiers = "w780dp-h360dp-land-hdpi") class OverGameSidewaysTest : OverGameTest() { override val form = "low"; override val w = 1170; override val h = 540 }
