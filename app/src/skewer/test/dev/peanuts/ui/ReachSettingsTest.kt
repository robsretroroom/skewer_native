package dev.peanuts.ui

import app.hearth.skewer.ui.Room
import app.hearth.skewer.ui.Walk
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.Robolectric

/** What the Start menu had until 0.3.0-rc14 and stands in the settings: the rows are really there, on their real pages. */
class ReachSettingsTest : WalkBase() {
    @Test fun rows() {
        ready()
        val a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get()
        Walk.idle(600)
        val l = app.hearth.skewer.ui.Layers.of(a)!!
        Walk.view = l.view
        val gone = ArrayList<String>()
        for ((key, rows) in listOf("library" to listOf("View", "Sort by", "Game folder", "Look for new games"), "look" to listOf("Light", "Dark", "AMOLED", "Follow system", "Interface sounds"))) {
            dev.peanuts.app.SkewerPort.settings(a); Walk.idle(300); SettingsPage.openKey(key); Walk.idle(900)
            val here = Room.pressable(l.view)
            println("STATE REACH settings $key | $here")
            gone += rows.filter { it !in here }.map { "$key: $it" }
        }
        assertEquals(emptyList<String>(), gone)
    }
}
