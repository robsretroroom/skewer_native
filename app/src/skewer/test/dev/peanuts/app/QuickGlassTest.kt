package dev.peanuts.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import app.hearth.skewer.QuickGlass
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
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
        val touch = TouchControls.withoutHost(a)
        val p = SidePanel(a) { touch }
        root.addView(p, FrameLayout.LayoutParams(-1, -1)); InGamePanel.attach(a, root, p)
        fun lay() { root.measure(MeasureSpec.makeMeasureSpec(1245, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(700, MeasureSpec.EXACTLY)); root.layout(0, 0, 1245, 700) }
        fun now(): Bitmap { lay(); settle(60); return Bitmap.createBitmap(1245, 700, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) } }
        lay()
        fun open(on: Boolean): SidePanel { QuickGlass.test = game; SkewerLook.prefs(a).edit().putBoolean("see_through", on).commit(); InGamePanel.openRight(a, true, true); settle(1200); return (0 until root.childCount).map { root.getChildAt(it) }.filterIsInstance<SidePanel>().last() }
        fun glasses(m: SidePanel) = (0 until m.childCount).count { m.getChildAt(it) is QuickGlass }
        /** The ground beside the rows: one colour, or the game. */
        fun ground(b: Bitmap) = (0 until 690 step 6).map { y -> b.getPixel(1242, (y + 4).coerceAtMost(690)) }.distinct().size
        val off = open(false); assertEquals(0, glasses(off)); val solid = now(); print("quick-$mode-off", root as View, 1245, 700); off.close(); settle(1200)
        val m = open(true); val want = mode != "amoled"; assertEquals(if (want) 1 else 0, glasses(m))
        val glass = now(); print("quick-$mode-on", root as View, 1245, 700); println("STATE quick $mode: ${ground(solid)} colours solid, ${ground(glass)} as glass"); assertEquals("another ground", want, !glass.sameAs(solid))
        if (want) {
            val sheet = (0 until m.childCount).map { m.getChildAt(it) }.first { it.background is app.hearth.skewer.MenuSheet }
            sheet.translationX = sheet.width / 2f; val half = now(); print("quick-$mode-half", root as View, 1245, 700)
            val x = 1242 - 30; assertTrue("the still stands still while the menu slides", (20 until 680 step 20).count { y -> half.getPixel(x, y) == glass.getPixel(x, y) } > 0)
            sheet.translationX = 0f
        }
        m.close(); settle(1200); assertEquals("gone with the menu", 0, glasses(m))
    }
}
class QuickGlassDarkTest : QuickGlassShots("dark")
class QuickGlassLightTest : QuickGlassShots("light")
class QuickGlassAmoledTest : QuickGlassShots("amoled")
