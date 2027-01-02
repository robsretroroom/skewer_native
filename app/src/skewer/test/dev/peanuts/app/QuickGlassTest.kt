package dev.peanuts.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import app.hearth.skewer.QuickGlass
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import dev.peanuts.ingame.Cards
import dev.peanuts.ingame.Rail
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The quick menu's ground over a game: solid, or a still of the game behind it that stands still while the menu slides, and gone with the menu. A look for each class, as Peanuts' menus read their colours once in a process. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
abstract class QuickGlassShots(private val mode: String) : Shots() {
    @After fun clean() { QuickGlass.test = null; SkewerLook.prefs(activity).edit().clear().commit() }
    @Test fun ground() {
        keysOnly()
        val a = activity
        SkewerLook.prefs(a).edit().putBoolean("follow_hearth", false).putString("mode", mode).commit(); SkewerLook.changed(a)
        a.intent.putExtra("title_id", "01FF000000010000").putExtra("name", "Lanternfall")
        dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        val game = picture("Lanternfall", 1245, 700)
        val root = FrameLayout(a); root.background = android.graphics.drawable.BitmapDrawable(a.resources, game)
        a.setContentView(root, FrameLayout.LayoutParams(1245, 700))
        // the menu as SidePanel builds it: the dark, the sheet with its rail (the real one needs a running game)
        val p = FrameLayout(a); root.addView(p, FrameLayout.LayoutParams(-1, -1)); p.addView(View(a).apply { setBackgroundColor(SkewerMenuLook.scrim) }, FrameLayout.LayoutParams(-1, -1))
        val sheet = LinearLayout(a); val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 12, 24, 24) }; val scroll = ScrollView(a).apply { addView(box) }
        val rail = Rail(a, sheet, LinearLayout(a), scroll, {}, { false }, dev.peanuts.ingame.GameRows(a, 78)); p.addView(sheet, FrameLayout.LayoutParams(675, -1, android.view.Gravity.END))
        rail.tabs(arrayOf("Performance", "Display", "Mods and cheats", "Controls", "General", "Peanuts"), 0) {}
        val k = Cards(a, box, 1f, 78, 560) { }; k.section("Speed"); k.toggle(2, "game", "Let the game decide", "", false) {}; k.section("Picture"); k.choice(4, "resolution", "Console mode", "", arrayOf("Docked", "Handheld"), 0) {}
        fun now(): Bitmap { root.measure(MeasureSpec.makeMeasureSpec(1245, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(700, MeasureSpec.EXACTLY)); root.layout(0, 0, 1245, 700); settle(60); p.viewTreeObserver.dispatchOnPreDraw(); return Bitmap.createBitmap(1245, 700, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) } }
        now(); settle(800); now()
        fun open(on: Boolean): Bitmap { QuickGlass.test = game; SkewerLook.prefs(a).edit().putBoolean("see_through", on).commit(); QuickGlass.open(p, sheet, false, null, null); return now() }
        fun glasses() = (0 until p.childCount).count { p.getChildAt(it) is QuickGlass }
        val solid = open(false); assertEquals(0, glasses()); print("quick-$mode-off", root as View, 1245, 700)
        val x = 1242; assertEquals("one colour, in full", setOf(SkewerMenuLook.solid), (20 until 680 step 20).map { solid.getPixel(x, it) }.toSet())
        val want = mode != "amoled"; val glass = open(true); assertEquals(if (want) 1 else 0, glasses()); print("quick-$mode-on", root as View, 1245, 700); assertEquals("another ground", want, !glass.sameAs(solid))
        if (want) {
            assertTrue("the game behind it", (20 until 680 step 20).map { glass.getPixel(x, it) }.toSet().size > 1)
            sheet.translationX = sheet.width / 2f; val half = now(); print("quick-$mode-half", root as View, 1245, 700)
            val at = sheet.x.toInt() + 675 / 2 - 30   // the strip between the rail and the cards, and beside them, is ground in both
            println("STATE quick $mode: the sheet at ${sheet.x}"); assertTrue("the still stands still while the menu slides", (20 until 680 step 20).count { y -> glass.getPixel(at, y) == half.getPixel(at, y) } > 0)
            sheet.translationX = 0f
            // nothing can be had of the game: solid
            QuickGlass.test = null; QuickGlass.open(p, sheet, false, { _, to -> to.accept(null) }, android.graphics.Rect(0, 0, 1245, 700)); assertTrue("solid without a still", now().sameAs(solid))
        }
        QuickGlass.gone(p); assertEquals("gone with the menu", 0, glasses()); assertTrue("and solid again", now().sameAs(solid))
    }
}
class QuickGlassDarkTest : QuickGlassShots("dark")
class QuickGlassLightTest : QuickGlassShots("light")
class QuickGlassAmoledTest : QuickGlassShots("amoled")
