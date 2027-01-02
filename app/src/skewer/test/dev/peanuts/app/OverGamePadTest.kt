package dev.peanuts.app

import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.ui.geometry.Rect
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.MenuTour
import app.hearth.skewer.ui.Shots
import app.hearth.skewer.ui.Tour
import app.hearth.skewer.ui.tourCard
import app.hearth.skewer.ui.tourSpots
import dev.peanuts.ingame.GameMenu
import dev.peanuts.ingame.GameRows
import dev.peanuts.ingame.Look
import dev.peanuts.ingame.Pop
import dev.peanuts.ingame.Rail
import dev.peanuts.ingame.SkewerHints
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The button mapping over a game, the longest window there, with its hints: the handheld beside the rows on a wide screen, and on 4:3, square and upright the rows alone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
open class OverGamePadTest : Shots() {
    @get:org.junit.Rule val hang = app.hearth.skewer.ui.Hang()
    protected open val form = "wide"; protected open val w = 1245; protected open val h = 700
    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())
    private fun up(v: View): Boolean { var x: Any? = v; while (x is View) { if (x.visibility != View.VISIBLE) return false; x = x.parent }; return true }
    @After fun clean() { SkewerHints.attached = java.util.function.BooleanSupplier { Pop.padAttached() }; SkewerHints.used = java.util.function.Predicate { Pop.padAttached() && !Pop.finger.test(it) }; SkewerLook.prefs(activity).edit().clear().commit() }

    @Test fun mapping() {
        keysOnly(); val a = activity; a.setTheme(R.style.Theme_Skewer_Game); app.hearth.skewer.SkewerFeel.set(a, "animations", false); dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        for (letters in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setFontScale(letters)
            try {
                val scrolls = ArrayList<Int>()
                for (pad in listOf(false, true)) {
                    SkewerHints.used = java.util.function.Predicate { pad }; SkewerHints.attached = java.util.function.BooleanSupplier { pad }
                    PadMapUi.forGame(a, Game("0100000000010000", "Lanternfall", "/none", "/none")) { }; settle()
                    val d = org.robolectric.shadows.ShadowDialog.getLatestDialog(); val v = d.window!!.decorView
                    fun said(): List<String> { v.viewTreeObserver.dispatchOnPreDraw(); return all(v).filterIsInstance<TextView>().filter { up(it) && (it.tag == "does_a" || it.tag == "does_b") }.map { it.text.toString() } }
                    assertEquals(if (pad) listOf("Select", "Back") else emptyList<String>(), said())
                    repeat(2) { v.measure(MeasureSpec.makeMeasureSpec(minOf(Look.dp(a, 892f), w), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.AT_MOST)); v.layout(0, 0, v.measuredWidth, v.measuredHeight) }
                    settle(200)   // the handheld draws itself
                    // it asks every 33 ms what is pressed, and counts them with the world's clock (Compose's delay), not with the test's: so the test waits for it in real time
                    val pad3 = all(v).filterIsInstance<androidx.compose.ui.platform.ComposeView>().firstOrNull { up(it) && it.width > 0 }
                    fun lit(): Boolean { val b = android.graphics.Bitmap.createBitmap(pad3!!.width, pad3.height, android.graphics.Bitmap.Config.ARGB_8888); pad3.draw(android.graphics.Canvas(b)); val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height); val x = b.width * 2 / 3; return px.indices.count { it % b.width > x && px[it] == 0xFFFFB454.toInt() } > 30 }
                    if (pad && pad3 != null) { var n = 0; while (!lit() && n++ < 100) { Thread.sleep(40); settle(40) }; println("STATE lit $form $letters after $n"); assertTrue("$form, $letters: the button of the row with the focus is lit", lit()) }
                    val rows = all(v).filter { it.isFocusable && it.hasOnClickListeners() && it !is android.widget.Button && it is LinearLayout }
                    assertEquals("sixteen buttons", 16, rows.size)
                    assertEquals("$form: the handheld", form == "wide" || form == "low", all(v).any { it is androidx.compose.ui.platform.ComposeView && up(it) && it.width > 0 })
                    val line = all(v).filterIsInstance<TextView>().first { up(it) && it.text.toString() == "This game only, from the next start" }; val title = all(v).filterIsInstance<TextView>().first { up(it) && it.text.toString() == "Button mapping" }
                    fun top(x: View) = android.graphics.Rect(0, 0, x.width, x.height).also { (v as ViewGroup).offsetDescendantRectToMyCoords(x, it) }
                    if (form != "wide" && form != "low") assertTrue("$form: the line stands between the title and the rows", top(title).bottom <= top(line).top && top(line).bottom <= top(rows[0]).top)
                    scrolls += all(v).filterIsInstance<ScrollView>().filter { up(it) }.sumOf { (it.getChildAt(0).height + it.paddingTop + it.paddingBottom - it.height).coerceAtLeast(0) }
                    print((if (letters > 1f) "dev-letters-" else if (!pad) "dev-none-" else "") + "over-$form-mapping", v, v.measuredWidth, v.measuredHeight)
                    println("STATE over $form mapping letters $letters pad $pad: ${v.measuredHeight} of $h, scrolls ${scrolls.last()}")
                    assertTrue("$form: higher than the screen", v.measuredHeight <= h)
                    val parts = all(v).filterIsInstance<TextView>().filter { up(it) && (it is android.widget.Button || it.tag == "does_a" || it.tag == "does_b") }.map { t -> val r = android.graphics.Rect(0, 0, t.width, t.height); (v as ViewGroup).offsetDescendantRectToMyCoords(t, r); t.text.toString() to r }
                    for ((t, r) in parts) assertTrue("$form, $letters: \"$t\" at $r of ${v.width} x ${v.height}", r.height() > 0 && r.left >= 0 && r.right <= v.width && r.bottom <= v.height)
                    for (i in parts.indices) for (j in 0 until i) assertFalse("$form, $letters: ${parts[i]} over ${parts[j]}", android.graphics.Rect.intersects(parts[i].second, parts[j].second))
                    if (pad) {   // a press is awaited: nothing means anything else
                        val cell = all(v).first { it.isFocusable && it.hasOnClickListeners() && it !is android.widget.Button && it is LinearLayout }
                        cell.performClick(); assertEquals("it waits for a press", emptyList<String>(), said())
                        d.dispatchKeyEvent(android.view.KeyEvent(0, android.view.KeyEvent.KEYCODE_BACK)); d.dispatchKeyEvent(android.view.KeyEvent(1, android.view.KeyEvent.KEYCODE_BACK)); settle(100)
                        assertTrue("the window stays", d.isShowing); assertEquals(listOf("Select", "Back"), said())
                        // the button that is pressed is lit, whatever controller it is
                        val pads = all(v).filterIsInstance<dev.peanuts.controllers.PadView>()
                        if (form == "wide") { d.dispatchKeyEvent(android.view.KeyEvent(0, android.view.KeyEvent.KEYCODE_BUTTON_L1)); assertTrue("L is lit", "l" in dev.peanuts.controllers.SkewerPads.look(pads.single()).lit); d.dispatchKeyEvent(android.view.KeyEvent(1, android.view.KeyEvent.KEYCODE_BUTTON_L1)) }
                    }
                    d.dismiss(); settle(100)
                }
                // a square screen with a controller has a line for the hints too: there it scrolls by less than a row (rc16: by more than five)
                if (scrolls[0] == 0 && form == "square") assertTrue("$form, $letters: ${scrolls[1]}", scrolls[1] <= Look.dp(a, 35f))
                else if (scrolls[0] == 0) assertEquals("$form, $letters: the mapping begins to scroll", 0, scrolls[1])
            } finally { RuntimeEnvironment.setFontScale(1f) }
        }
    }
}
@Config(qualifiers = "w640dp-h480dp-land-hdpi") class OverGamePadClassicTest : OverGamePadTest() { override val form = "43"; override val w = 960; override val h = 720 }
@Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") class OverGamePadSquareTest : OverGamePadTest() { override val form = "square"; override val w = 720; override val h = 720 }
@Config(qualifiers = "w360dp-h780dp-port-hdpi") class OverGamePadUprightTest : OverGamePadTest() { override val form = "up"; override val w = 540; override val h = 1170 }
@Config(qualifiers = "w780dp-h360dp-land-hdpi") class OverGamePadSidewaysTest : OverGamePadTest() { override val form = "low"; override val w = 1170; override val h = 540 }
