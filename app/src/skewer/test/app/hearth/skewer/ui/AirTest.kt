package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireAirScroll
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where a list scrolls to for the item with the focus: clear of the soft fade at its edges. The sum is the kit's. */
class AirTest {
    @Test fun clearOfTheFade() {
        val room = 270f; val m = FireSpec.LIST_AIR.value; val fade = FireSpec.LIST_FADE.value
        for (size in listOf(40f, 60f, 200f)) for (at in -300..600 step 7) {
            val after = at - fireAirScroll(at.toFloat(), size, room, m)
            assertTrue("$size at $at: the upper edge", after >= fade); assertTrue("$size at $at: the lower edge", after + size <= room - fade)
        }
        assertEquals("already clear: it stays", 0f, fireAirScroll(100f, 60f, room, m), 0f)
        assertEquals("no room for both: the middle", 10f, 90f - fireAirScroll(90f, 250f, room, m), 0f)
        assertEquals("larger than the list: its start", 0f, 90f - fireAirScroll(90f, 400f, room, m), 0f)
    }
}
