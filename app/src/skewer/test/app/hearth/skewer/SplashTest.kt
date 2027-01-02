package app.hearth.skewer

import android.view.KeyEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The splash plays each time the setup is finished, not only the first time, and never without animations. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SplashTest {
    @get:org.junit.Rule(order = -1) val quick = app.hearth.skewer.ui.QuickClock()
    @get:org.junit.Rule(order = -1) val fresh = app.hearth.skewer.ui.FreshFrames()
    @Test fun afterEverySetup() {
        val a = Robolectric.buildActivity(android.app.Activity::class.java).setup().get(); a.setContentView(android.widget.FrameLayout(a))
        SkewerLook.prefs(a).edit().clear().putBoolean("animations", true).commit()
        for (time in 1..3) {
            SkewerSplash.afterSetup(a); assertTrue("time $time", SkewerSplash.shows)
            for (act in 0..1) assertTrue("a button only skips it", SkewerSplash.key(KeyEvent(act, KeyEvent.KEYCODE_BUTTON_A))); assertFalse(SkewerSplash.shows)
        }
        SkewerLook.prefs(a).edit().putBoolean("animations", false).commit()
        SkewerSplash.afterSetup(a); assertFalse("not without animations", SkewerSplash.shows)
    }
}
