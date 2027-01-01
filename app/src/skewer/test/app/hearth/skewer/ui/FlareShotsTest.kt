package app.hearth.skewer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireFlare
import app.hearth.skewer.firelight.FireMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The accent Flare on Dark, Light and AMOLED: only the accent is colourful, everything else grey. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class FlareShotsTest : Shots() {
    private val modes = listOf(FireMode.Dark, FireMode.Light, FireMode.Amoled)
    private fun all(name: String, before: () -> Unit = {}, content: @androidx.compose.runtime.Composable () -> Unit) { shotAccent = FireFlare; for (m in modes) shot("flare-$name-${m.name.lowercase()}", m, before = before) { content() } }
    @Test fun game() { fill(); all("game") { GameScreen(GameShotsTest.facts("Ashen Crown")) {} } }
    @Test fun home() { fill(); all("home") { HomeScreen(home) {} } }
    @Test fun start() { fill(); all("start", { HomeState.start = true }) { HomeScreen(home) {} } }
    @Test fun build() { fill(); all("build") { BuildScreen(GameShotsTest.build()) {} } }
    @Test fun setup() = all("setup") { SetupScreen(SetupShotsTest.facts(true), {}, 1) }
    @Test fun saves() { val l = listOf("Today, 14:02", "Yesterday, 22:10").mapIndexed { i, t -> SaveFacts("$i", t, "Kept when the game saved", java.io.File("none"), false, true) }; all("saves") { SavesScreen(l, {}, { null }, {}, {}) } }
    @Test fun pad() = all("pad") { HandheldPicture(androidx.compose.ui.Modifier, pulse = "l", lean = PAD_LEAN) }
    @Test fun accents() {
        val v = android.view.View(activity); val p = SkewerLook.prefs(activity)
        fun row(t: String, l: String) = PageItem(PageItem.ROW, t, l, v).apply { opens = true }
        val l = listOf(PageItem(PageItem.HEAD, "Look", "", v), row("Look", "Dark"), row("Accent", "Flare"))
        p.edit().clear().putBoolean("follow_hearth", false).putString("accent", "Flare").commit()
        all("accents", { jumpTo = "Accent" }) { RowsPage(RowsFacts("settings", "look", "Look and sound", "", listOf("look" to "Look and sound"), {}, {}, { l })) {} }
        p.edit().clear().commit()
    }

    /** Every accent has its style for Peanuts' pages in every look; Flare is last, its ground is the kit's, and the kit knows it on Light too. */
    @Test fun styles() {
        val p = SkewerLook.prefs(activity)
        assertEquals("Flare", SkewerLook.ACCENTS.last().first); assertEquals(FireFlare, SkewerLook.ACCENTS.last().second); assertEquals("Amber", SkewerLook.ACCENTS.first().first)
        for (m in listOf("dark", "light", "amoled")) for ((n, _) in SkewerLook.ACCENTS) {
            p.edit().clear().putBoolean("follow_hearth", false).putString("mode", m).putString("accent", n).commit()
            val id = activity.resources.getIdentifier(SkewerLook.styleName(activity), "style", activity.packageName)
            assertNotEquals("${SkewerLook.styleName(activity)} is there", 0, id)
            val pal = SkewerLook.palOf(activity)
            assertEquals("$m $n", n == "Flare", pal.neutral)
            if (n != "Flare") { assertEquals(pal.tint(Color(0xFFE0702E)), pal.lightNear); assertEquals(pal.tint(Color(0xFF8A3A1A)), pal.lightFar); continue }
            val a = activity.obtainStyledAttributes(id, intArrayOf(dev.peanuts.app.R.attr.pnBg, dev.peanuts.app.R.attr.pnText, dev.peanuts.app.R.attr.pnAccent))
            assertEquals(listOf(pal.bg, pal.text, pal.accentText).map { it.toArgb() }, (0..2).map { a.getColor(it, 0) }); a.recycle()
        }
        p.edit().clear().commit(); assertTrue(SkewerLook.accentName(activity) == "Amber")
    }
}
