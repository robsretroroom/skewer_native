package dev.peanuts.app

import android.app.Dialog
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import app.hearth.skewer.FireFocus
import app.hearth.skewer.GameBrightness
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import dev.peanuts.ingame.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The slider "Brightness" on the quick menu's tab Display: the first row, locked like every slider, and only ever the brightness of the game's own window. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class BrightnessTest : Shots() {
    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())
    private fun words(v: View) = all(v).filterIsInstance<TextView>().filter { it.visibility == View.VISIBLE }.map { it.text.toString() }

    @Test fun slider() {
        keysOnly()
        val a = activity; val none = -1f
        Settings.System.putInt(a.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 102); Settings.System.putInt(a.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
        a.intent.putExtra("title_id", "0100000000010000").putExtra("name", "Lanternfall")
        dev.peanuts.ui.Themes.apply(a); SkewerMenuLook.load(a)
        val root = FrameLayout(a); a.setContentView(root, FrameLayout.LayoutParams(1245, 700))
        val p = SidePanel(a) { TouchControls.withoutHost(a) }
        root.addView(p, FrameLayout.LayoutParams(-1, -1)); InGamePanel.attach(a, root, p)
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 12, 24, 12); setBackgroundColor(SkewerMenuLook.solid) }
        SidePanel::class.java.getDeclaredField("box").apply { isAccessible = true }.set(p, box)
        SidePanel::class.java.getDeclaredMethod("display").apply { isAccessible = true }.invoke(p)
        a.setContentView(box, FrameLayout.LayoutParams(610, 900)); settle(500)
        assertEquals("under its own heading, first", listOf("This device", "Brightness"), words(box).take(2))
        val row = all(box).filterIsInstance<Row>().first()
        val fire = FireFocus()
        fun lay() { box.measure(MeasureSpec.makeMeasureSpec(610, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(900, MeasureSpec.EXACTLY)); box.layout(0, 0, 610, 900) }
        fun Row.key(c: Int) = onKeyDown(c, KeyEvent(KeyEvent.ACTION_DOWN, c))
        val window = { a.window.attributes.screenBrightness }
        val saved = { java.io.File(a.applicationInfo.dataDir, "shared_prefs").listFiles().orEmpty().associate { it.name to it.readText() } }
        // a second screen that matches this one, and one that doesn't
        dev.peanuts.PeanutsPrefs.companionBrightness(a, true)
        val page = Class.forName("dev.peanuts.companion.CompanionPage")
        fun second(): Pair<Any, Dialog> { val d = Dialog(a); return page.getDeclaredConstructor(android.content.Context::class.java, android.view.Window::class.java, String::class.java).apply { isAccessible = true }.newInstance(a, d.window, "Lanternfall") to d }
        val (matches, one) = second(); page.getDeclaredMethod("create").apply { isAccessible = true }.invoke(matches)
        dev.peanuts.PeanutsPrefs.companionBrightness(a, false)
        val (free, two) = second(); page.getDeclaredMethod("create").apply { isAccessible = true }.invoke(free)
        settle(300); val before = saved()
        assertEquals("Android's value", 0.4f, one.window!!.attributes.screenBrightness, 0.01f)

        row.requestFocus(); lay(); fire.menu(row, dev.peanuts.ingame.Look.dp(a, 16f).toFloat()); assertTrue(row.isFocused)
        assertEquals("it stands at Android's value", "40%", GameBrightness.words(row.at()))
        assertFalse("locked at first", row.key(KeyEvent.KEYCODE_DPAD_RIGHT)); assertEquals("looking at it changes nothing", none, window(), 0f)
        settle(300); lay(); print("menu-brightness", box, 610, 900)
        row.performClick(); repeat(2) { row.key(KeyEvent.KEYCODE_DPAD_RIGHT) }
        assertEquals(0.5f, window(), 0.001f); assertEquals("the second screen follows", 0.5f, one.window!!.attributes.screenBrightness, 0.001f)
        row.cancel(); assertEquals("B: Android's counts again", none, window(), 0f); assertEquals(0.4f, one.window!!.attributes.screenBrightness, 0.01f)
        row.performClick(); repeat(30) { row.key(KeyEvent.KEYCODE_DPAD_LEFT) }; row.performClick()
        assertEquals("never dark", 0.05f, window(), 0.001f); assertEquals(none, two.window!!.attributes.screenBrightness, 0f)

        assertEquals("Android's own stays", 102, Settings.System.getInt(a.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 0)); assertEquals(0, Settings.System.getInt(a.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 1))
        assertEquals("nothing is saved", before, saved())
        val asks = a.packageManager.getPackageInfo(a.packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertFalse("no permission for it: $asks", "android.permission.WRITE_SETTINGS" in asks)
        assertEquals("the next game starts with Android's", none, Robolectric.buildActivity(android.app.Activity::class.java).setup().get().window.attributes.screenBrightness, 0f)
        fire.off(); a.finish(); assertTrue("with the game it is gone", GameBrightness.own() < 0)
    }
}
