package app.hearth.skewer.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** The heading over the colours, in the setup and in Settings. */
class AccentHeadingTest {
    @Test fun names() {
        assertEquals("the chosen one, while none has the focus", "Accent colour \u00B7 Blue", accentHeading("Accent colour", null, "Blue"))
        assertEquals("the one with the focus", "Accent colour \u00B7 Teal", accentHeading("Accent colour", "Teal", "Blue"))
        assertEquals("only Flare says more", "Accent colour \u00B7 Flare, with grey surfaces", accentHeading("Accent colour", "Flare", "Blue"))
        assertEquals("Accent colour \u00B7 Flare, with grey surfaces", accentHeading("Accent colour", null, "Flare"))
        for (at in listOf(null, "Teal")) assertEquals("Hearth sets it, whichever has the focus", "Accent colour \u00B7 Set in Hearth", accentHeading("Accent colour", at, "Flare", hearth = true))
    }
}
