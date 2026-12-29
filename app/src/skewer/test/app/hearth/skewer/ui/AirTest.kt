package app.hearth.skewer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where a list scrolls to for the item with the focus: clear of the soft fade at its edges, which is 24 high. */
class AirTest {
    @Test fun clearOfTheFade() {
        val room = 270f; val m = 26f
        for (size in listOf(40f, 60f, 200f)) for (at in -300..600 step 7) {
            val after = at - airScroll(at.toFloat(), size, room, m)
            assertTrue("$size at $at: the upper edge", after >= 24f); assertTrue("$size at $at: the lower edge", after + size <= room - 24f)
        }
        assertEquals("already clear: it stays", 0f, airScroll(100f, 60f, room, m), 0f)
        assertEquals("no room for both: the middle", 10f, 90f - airScroll(90f, 250f, room, m), 0f)
        assertEquals("larger than the list: its start", 0f, 90f - airScroll(90f, 400f, room, m), 0f)
    }
}
