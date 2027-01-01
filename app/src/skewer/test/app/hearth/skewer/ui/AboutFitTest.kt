package app.hearth.skewer.ui

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.Modifier
import app.hearth.skewer.firelight.FireAboutFit
import app.hearth.skewer.firelight.FireAboutPanel
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireSettingsPage
import app.hearth.skewer.firelight.FireTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every text of "About this setting" in Skewer's own tables fits its panel on the lowest screen that has one, also with large letters. The walks see to Peanuts' texts. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w740dp-h360dp-land-hdpi")
class AboutFitTest : Shots() {
    @Test fun all() {
        keysOnly()
        val texts = LinkedHashMap<String, String>()
        for ((key, groups) in SETTINGS + AREAS) for (g in groups) for (r in g.rows) {
            val x = PageItem(PageItem.ROW, r.from.trim('*'), "", View(activity)); val page = RowsFacts(if (SETTINGS[key]?.contains(g) == true) "settings" else "area", key, key, "", emptyList(), {}, {}, { listOf(x) })
            for (follows in listOf(false, true)) for (l in lay(page, listOf(x), follows).lines) if (l.stops) l.about?.let { texts[it] = l.name }
        }
        assertTrue("${texts.size}", texts.size > 50)
        for (letters in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setFontScale(letters); val cut = LinkedHashSet<String>()
            FireAboutFit.cut = { title, text -> cut += "$title, ${text.length}: $text" }
            try {
                shot("about-fits", w = 1110, h = 540, keep = false) {
                    val pal = LocalFire.current
                    FireSettingsPage(FireApp.Skewer, "Skewer", "Look and sound", listOf(FireTab("Look and sound")), 0, pal, side = side(), animate = false, about = { Box(Modifier.fillMaxHeight()) { for ((text, name) in texts) FireAboutPanel(name, text, pal) } }) {}
                }
                for (c in cut) println("STATE ABOUT $letters $c")
                assertEquals("letters $letters", emptySet<String>(), cut)
            } finally { FireAboutFit.cut = null; RuntimeEnvironment.setFontScale(1f) }
        }
    }
}

/** The card of a start that Hearth began: a long name stands in the middle and keeps its distance from both sides. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w640dp-h480dp-land-hdpi")
class LongNameTest : Shots() {
    private val long = "Dustline Rally: Championship Edition and the Long Road Home to the Sea"
    private fun see(form: String, w: Int, h: Int) { for (letters in listOf(1f, 1.3f)) { RuntimeEnvironment.setFontScale(letters); try {
        shot((if (letters > 1f) "letters-" else "") + "start-long-$form", w = w, h = h, look = { v ->
            val b = Room.box(v, long)!!; val d = v.resources.displayMetrics.density * app.hearth.skewer.SkewerScale.of(activity)
            assertTrue("$form, $letters: $b", b.left >= 0 && b.right <= w && b.height() > 0); println("STATE long $form $letters $b of $w, $d")
        }) { StartingScreen(Starting(long).apply { from(activity, Shots.picture("Lanternfall"), 0, null, false); hand = true }) }
    } finally { RuntimeEnvironment.setFontScale(1f) } } }
    @Test fun classic() = see("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() = see("square", 720, 720)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun upright() = see("up", 540, 1170)
}

/** The tour over Showcase on a square screen: the card is on the screen, and what it marks is not under it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w480dp-h480dp-notlong-port-hdpi")
class TourShowcaseTest : Shots() {
    @Test fun card() {
        keysOnly(); app.hearth.skewer.SkewerLook.controller(activity, app.hearth.skewer.firelight.FireControllerMode.On.ordinal); FireUsed.set(true)
        val over = ArrayList<String>()
        for (view in listOf(1, 2)) for (letters in listOf(1f, 1.3f)) { RuntimeEnvironment.setFontScale(letters); try {
            app.hearth.skewer.SkewerLook.view(activity, view); fill(); tourSpots.clear(); tourParts.clear()
            shot((if (letters > 1f) "letters-" else "") + "tour-square-view$view", w = 720, h = 720, before = { SkewerTour.at = 2; SkewerTour.on = true }, look = { v ->
                val one = 1.5f * app.hearth.skewer.SkewerScale.of(activity); val count = Room.texts(v).first { it.startsWith("3 OF ") }; val a = Room.box(v, count)!!; val b = Room.box(v, "Next", v.height - 56 * one)!!
                val card = android.graphics.RectF(a.left - 22 * one, a.top - 22 * one, b.right + 22 * one, b.bottom + 22 * one)
                assertTrue("view $view, letters $letters: $card", card.left >= 0 && card.top >= 0 && card.right <= 721 && card.bottom <= 720)
                val t = tourSpots["game"]; println("STATE tour view $view letters $letters card $card marks $t")
                if (t != null && card.left < t.right - 1 && card.right > t.left + 1 && card.top < t.bottom - 1 && card.bottom > t.top + 1) over += "view $view, letters $letters: $card over $t"
                assertEquals(emptyList<String>(), listOf("One game", "Next", "Back").filter { it in Room.cut(v) })
            }) { HomeScreen(home) {} }
        } finally { SkewerTour.on = false; RuntimeEnvironment.setFontScale(1f) } }
        FireUsed.set(false); app.hearth.skewer.SkewerLook.prefs(activity).edit().clear().commit()
        assertEquals(emptyList<String>(), over)
    }
}
