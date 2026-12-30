package app.hearth.skewer.ui

import app.hearth.skewer.SkewerLook
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The quick menu's tour ends in the game's process while the library's still holds the older settings and writes them back: it stays seen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class MenuTourTest {
    @Test fun staysSeen() {
        val a = Robolectric.buildActivity(android.app.Activity::class.java).get()
        val settings = java.io.File(a.dataDir, "shared_prefs/skewer.xml")
        SkewerTour.due(a); assertFalse("a first setup, or the tour again: it comes", MenuTour.seen(a))
        val older = settings.readBytes()   // as the library holds them
        MenuTour.seen(a, true); assertTrue(MenuTour.seen(a))
        settings.writeBytes(older); SkewerLook.prefs(a).edit().putInt("sort", 1).commit()
        assertTrue("the library saved a setting: still seen", MenuTour.seen(a))
        SkewerTour.due(a); assertFalse("asked for again: it comes", MenuTour.seen(a)); SkewerTour.due(a); assertFalse(MenuTour.seen(a))
        SkewerLook.prefs(a).edit().putBoolean("menu_tour_seen", true).commit(); assertTrue("seen before this version", MenuTour.seen(a))
        SkewerTour.due(a); assertFalse(MenuTour.seen(a))
        SkewerLook.prefs(a).edit().clear().commit()
    }
}
