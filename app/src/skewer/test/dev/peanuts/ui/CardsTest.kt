package dev.peanuts.ui

import app.hearth.skewer.ui.PageItem
import app.hearth.skewer.ui.Room
import app.hearth.skewer.ui.SettingsActions
import app.hearth.skewer.ui.SettingsCard
import app.hearth.skewer.ui.SettingsScreen
import app.hearth.skewer.ui.Shots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The cards of the settings as the app has them: no line is cut, in any shape, also with Android's largest usual letters. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class CardsTest : Shots() {
    companion object { internal fun cards() = SkewerSections.CARDS.map { c -> SettingsCard(c[0], SkewerSections.ALL.first { it.key == c[0] }.label, c[1]) } }
    private fun see(name: String, w: Int, h: Int) {
        val cards = cards()
        assertTrue(cards.size == 10)
        for (letters in listOf(1f, 1.3f)) {
            org.robolectric.RuntimeEnvironment.setFontScale(letters)
            try { shot((if (letters > 1f) "dev-letters-" else "") + "cards-$name", w = w, h = h, look = { v ->
                val lines = cards.map { it.title } + cards.map { it.sub }
                assertEquals("$name, letters $letters: cut", emptyList<String>(), Room.cut(v).filter { c -> lines.any { it == c } && !(letters > 1f && cards.any { it.title == c }) })
                assertTrue("every line is there: ${Room.texts(v)}", cards.all { it.sub in Room.texts(v) })
            }) { SettingsScreen(cards, object : SettingsActions { override fun open(key: String) {}; override fun search(words: String) = emptyList<PageItem>(); override fun back() {} }) {} } }
            finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
        }
    }
    @Test fun wide() = see("wide", 1245, 700)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classic() = see("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() = see("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sideways() = see("low", 1170, 540)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun upright() = see("up", 540, 1170)
}
