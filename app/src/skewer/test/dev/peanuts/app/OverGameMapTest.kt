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

/** What needs the app's own package: the button mapping, the longest window over a game, with its hints, and the quick menu's tour over the menu itself, in every shape. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
open class OverGameMapTest : Shots() {
    @get:org.junit.Rule val hang = app.hearth.skewer.ui.Hang()
    protected open val form = "wide"; protected open val w = 1245; protected open val h = 700
    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())
    private fun up(v: View): Boolean { var x: Any? = v; while (x is View) { if (x.visibility != View.VISIBLE) return false; x = x.parent }; return true }
    @After fun clean() { SkewerHints.attached = java.util.function.BooleanSupplier { Pop.padAttached() }; SkewerHints.used = java.util.function.Predicate { Pop.padAttached() && !Pop.finger.test(it) }; tourSpots.clear() }

    @Test fun mapping() {
        keysOnly(); val a = activity; a.setTheme(R.style.Theme_Skewer_Game); dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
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
                    }
                    d.dismiss(); settle(100)
                }
                if (letters == 1f && form == "wide") assertTrue("$form: the mapping begins to scroll: $scrolls", scrolls[1] <= scrolls[0])
            } finally { RuntimeEnvironment.setFontScale(1f) }
        }
    }

    /** The quick menu's tour: no card covers what it marks. */
    @Test fun tour() {
        val spots = HashMap<String, android.graphics.Rect>()
        keysOnly(); val a = activity; dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        for (letters in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setFontScale(letters)
            try {
                val root = FrameLayout(a); root.setBackgroundColor(0xFF24485A.toInt())
                val sheet = LinearLayout(a); val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }; val scroll = ScrollView(a); scroll.addView(box)
                val rows = GameRows(a, Look.dp(a, 52f)); rows.game("Lanternfall", "1.2.1", 0)
                rows.items(listOf("play" to "Resume", "pause" to "Pause", "save-up" to "Back up the save", "history" to "Go back to a save", "camera" to "Screenshot", "hearth" to "Back to Hearth").map { (i, t) -> GameMenu.Item(i, t, i == "history") {} }, GameMenu.Item("stop", "Stop the game", false) {})
                val rail = Rail(a, sheet, LinearLayout(a), scroll, {}, { false }, rows)
                root.addView(sheet, if (Rail.upright(a)) FrameLayout.LayoutParams(-1, Look.dp(a, 540f), android.view.Gravity.BOTTOM) else FrameLayout.LayoutParams(PanelLook.widthPx(Prefs.panelSize(a), a.resources.displayMetrics.density, w), -1, android.view.Gravity.END))
                rail.tabs(arrayOf("Performance", "Display", "Mods and cheats", "Controls", "General", "Peanuts"), 0) {}; rail.game()
                a.setContentView(root, FrameLayout.LayoutParams(w, h)); settle(1200)
                root.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)); root.layout(0, 0, w, h)
                for ((n, v) in listOf("menu-tabs" to rail.tabsView(), "menu-saves" to rail.gameRow("Go back to a save"))) { assertNotNull(n, v); val r = android.graphics.Rect(0, 0, v!!.width, v.height); root.offsetDescendantRectToMyCoords(v, r); assertTrue("$form, $n: $r", r.width() > 0 && r.bottom <= h); spots[n] = r }
                print("dev-tourmenu-$form-$letters", root, w, h)
                val steps = MenuTour.menuSteps()
                for (pad in listOf(true, false)) for (i in 1..2) {
                    SkewerLook.controller(a, (if (pad) app.hearth.skewer.firelight.FireControllerMode.On else app.hearth.skewer.firelight.FireControllerMode.Off).ordinal)
                    for ((n, r) in spots) tourSpots[n] = Rect(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat())
                    shot((if (letters > 1f) "dev-letters-" else "") + "menutour-$form-${i + 1}" + (if (pad) "" else "-touch"), w = w, h = h, look = {
                        val c = tourCard; val t = spots[steps[i].target]!!
                        assertTrue("$form, letters $letters, pad $pad, card ${i + 1}: $c on the screen", c.left >= 0 && c.top >= 0 && c.right <= w + 1 && c.bottom <= h)
                        assertFalse("$form, letters $letters, pad $pad, card ${i + 1}: $c covers $t", c.left < t.right - 1 && c.right > t.left + 1 && c.top < t.bottom - 1 && c.bottom > t.top + 1)
                    }) { Tour(steps, i, {}, {}, {}) }
                }
            } finally { RuntimeEnvironment.setFontScale(1f) }
        }
        SkewerLook.prefs(a).edit().clear().commit()
    }
}
@Config(qualifiers = "w640dp-h480dp-land-hdpi") class OverGameMapClassicTest : OverGameMapTest() { override val form = "43"; override val w = 960; override val h = 720 }
@Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") class OverGameMapSquareTest : OverGameMapTest() { override val form = "square"; override val w = 720; override val h = 720 }
@Config(qualifiers = "w360dp-h780dp-port-hdpi") class OverGameMapUprightTest : OverGameMapTest() { override val form = "up"; override val w = 540; override val h = 1170 }
@Config(qualifiers = "w780dp-h360dp-land-hdpi") class OverGameMapSidewaysTest : OverGameMapTest() { override val form = "low"; override val w = 1170; override val h = 540 }
