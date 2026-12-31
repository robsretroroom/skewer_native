package app.hearth.skewer.ui

import app.hearth.skewer.SkewerScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The setup on every form of screen, by touch and with a controller: one large row of buttons, no hints, and with a controller "Back" shows the key that goes back. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SetupFormsTest : Shots() {
    @Suppress("UNCHECKED_CAST")
    private val used by lazy { app.hearth.skewer.firelight.FireController::class.java.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(app.hearth.skewer.firelight.FireController) as androidx.compose.runtime.MutableState<Boolean> }
    @org.junit.After fun gone() { used.value = false }

    private fun step(name: String, step: Int, w: Int, h: Int, pad: Boolean) {
        used.value = pad
        if (pad) keysOnly()   // before the window is made: a controller shows the focus, a finger does not
        app.hearth.skewer.SkewerLook.prefs(activity).edit().clear().commit()
        val f = SetupShotsTest.facts(true).also { if (step == 4) it.open = 3 }
        val names = if (step == 0) listOf("Next") else if (step == 4) listOf("Back", "Build later", "Build all now") else listOf("Back", "Next")
        shot(name, w = w, h = h, look = { v ->
            val one = 1.5f * SkewerScale.of(activity)
            val all = names.map { n -> Room.box(v, n) ?: throw AssertionError("$name: no \"$n\" in ${Room.texts(v)}") }
            all.forEachIndexed { i, b ->
                assertEquals("$name: \"${names[i]}\" is as high as the kit's", 56 * one, b.height(), 1.5f)
                assertTrue("$name: \"${names[i]}\" at $b of $w x $h", b.left >= 0 && b.right <= w && b.bottom <= h)
            }
            assertTrue("$name: the main one ends the row: $all", all.all { it.right <= all.last().right + 1f } && all.last().right > w - 60 * one)
            assertEquals("$name: nothing is cut", emptyList<String>(), names.filter { it in Room.cut(v) })
            assertEquals("$name: no hints", emptyList<String>(), Room.labels(v).filter { ", " in it })
        }) { SetupScreen(f, {}, step) }
    }
    private fun cards(form: String, w: Int, h: Int, pad: Boolean) = step("setup-$form-cards" + if (pad) "-pad" else "", 2, w, h, pad)

    /** Two cards beside each other stand 24 apart, rows of cards 12, in every shape. */
    private fun apart(w: Int, h: Int, two: Boolean) {
        for (letters in listOf(1f, 1.3f)) { org.robolectric.RuntimeEnvironment.setFontScale(letters); try { shot("apart", w = w, h = h, keep = false, look = { v ->
            val one = 1.5f * SkewerScale.of(activity); val (a, b, c) = listOf("Keys", "Firmware", "Games").map { Room.box(v, it)!! }
            if (two) { assertEquals("beside: $a $b", 24 * one, b.left - a.right, 1.6f); assertEquals("below: $a $c", 12 * one, c.top - maxOf(a.bottom, b.bottom), 1.6f) }
            else for ((x, y) in listOf(a to b, b to c)) assertEquals("below: $x $y", 12 * one, y.top - x.bottom, 1.6f)
        }) { SetupScreen(SetupShotsTest.facts(true), {}, 1) } } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) } }
    }
    @Test fun apartWide() = apart(1245, 700, true)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun apartClassic() = apart(960, 720, true)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun apartSquare() = apart(720, 720, true)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun apartSideways() = apart(1170, 540, true)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun apartUpright() = apart(540, 1170, false)
    @Test fun wideWithAController() { for (i in 0..4) step("setup-pad-${i + 1}", i, 1245, 700, true) }
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classic() = cards("43", 960, 720, false)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classicPad() = cards("43", 960, 720, true)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() = cards("square", 720, 720, false)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun squarePad() = cards("square", 720, 720, true)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sideways() = cards("low", 1170, 540, false)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sidewaysPad() = cards("low", 1170, 540, true)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun upright() = cards("up", 540, 1170, false)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun uprightPad() = cards("up", 540, 1170, true)
}

/** A phone held upright whose camera sits in the top edge, as the system reports it: the strip with the time and the battery holds its room, everything follows right below, and neither stands anywhere else. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w411dp-h830dp-port-hdpi")
class CameraTest : Shots() {
    private val high = 66
    /** The camera in the middle of the top edge; Android's own bar is hidden, as in the app. */
    private val room = android.view.WindowInsets.Builder().setDisplayCutout(android.view.DisplayCutout(android.graphics.Insets.of(0, high, 0, 0), null, android.graphics.Rect(281, 0, 335, high), null, null))
        .setInsets(android.view.WindowInsets.Type.displayCutout(), android.graphics.Insets.of(0, high, 0, 0)).setInsets(android.view.WindowInsets.Type.statusBars(), android.graphics.Insets.NONE).setVisible(android.view.WindowInsets.Type.statusBars(), false).build()

    private fun see(name: String, first: String, top: Float, keep: Boolean = false, content: @androidx.compose.runtime.Composable () -> Unit) {
        var v: android.view.View? = null
        shot(name, w = 616, h = 1245, keep = keep, before = { v = activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0); v!!.dispatchApplyWindowInsets(room); settle(200) }, look = { x ->
            val time = Room.box(x, "16:48") ?: throw AssertionError("$name: no time in ${Room.texts(x)}")
            assertEquals("$name: the time stands once", 1, Room.texts(x).count { it == "16:48" }); assertEquals("$name: the battery too", 1, Room.texts(x).count { it.startsWith("82") })
            assertTrue("$name: beside the camera: $time", time.bottom <= high && time.right <= 281)
            val b = Room.box(x, first) ?: throw AssertionError("$name: no \"$first\" in ${Room.texts(x)}")
            assertTrue("$name: \"$first\" below the camera and not far from it: $b", b.top >= high && b.top <= high + top * 1.5f)
        }, content = content)
    }
    @Test fun home() { fill(); HomeState.start = false; see("up-camera", "All", 60f, keep = true) { HomeScreen(home) {} } }
    @Test fun settings() = see("up-camera-settings", "Library", 260f) { SettingsScreen(listOf("Library", "Building", "Playing", "Second screen", "Look and sound", "System").map { SettingsCard(it, it, "") }, object : SettingsActions { override fun open(key: String) {}; override fun back() {}; override fun search(words: String) = emptyList<PageItem>() }) {} }
    @Test fun setup() = see("up-camera-setup", "Back", 1300f) { SetupScreen(SetupShotsTest.facts(true), {}, 2) }
    @Test fun window() { fill(); see("up-camera-window", "Clear all", 1300f) { HomeScreen(home) {}; Ask("Clear the list?", "The builds themselves stay.", "Clear all", {}) {} } }
}
