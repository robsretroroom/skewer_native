package dev.peanuts.ui

import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.hearth.skewer.firelight.FireAboutPanel
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireSettingsPage
import app.hearth.skewer.firelight.FireTab
import app.hearth.skewer.firelight.FireTabs
import app.hearth.skewer.ui.AREAS
import app.hearth.skewer.ui.ListAndAside
import app.hearth.skewer.ui.LocalFire
import app.hearth.skewer.ui.PageFrame
import app.hearth.skewer.ui.PageItem
import app.hearth.skewer.ui.RowsFacts
import app.hearth.skewer.ui.RowsState
import app.hearth.skewer.ui.SETTINGS
import app.hearth.skewer.ui.Shots
import app.hearth.skewer.ui.say
import app.hearth.skewer.ui.side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * "About this setting" does not scroll, so every text it can show has to fit on the smallest screen that has the panel: Skewer's own and Peanuts' (SettingsHelp, GameHelp), also where no
 * page of the test shows the row. What a page really shows, with its buttons, the walks look at (Room.about).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w740dp-h360dp-land-hdpi")
class AboutTest : Shots() {
    private class Told(val where: String, val name: String, val text: String, val buttons: List<String>)

    private fun told(kind: String, key: String, titles: Collection<String>, follows: Boolean, help: (String) -> String?): List<Told> {
        val items = titles.map { t -> PageItem(PageItem.ROW, t, "", View(activity)).also { it.help = help(t) } }
        val s = RowsState(RowsFacts(kind, key, key, "", emptyList(), {}, {}, { items })) { follows }
        return s.laid.lines.filter { it.kind == PageItem.ROW }.map { l -> Told("$kind $key", l.name, l.about.orEmpty(), (s.laid.bar + l.acts).map { it.title }) }
    }

    @Test fun everyTextFits() {
        val tabs = listOf("Library", "Building", "Playing", "Screens").map { FireTab(it) }
        var room = Int.MAX_VALUE
        val spot: @androidx.compose.runtime.Composable () -> Unit = { Box(Modifier.width(244.dp).fillMaxHeight().onSizeChanged { room = minOf(room, it.height) }) }
        shot("about-room", w = 1110, h = 540, keep = false) { FireSettingsPage(FireApp.Hearth, "Skewer", "Library", tabs, 0, LocalFire.current, side = side(), animate = false, hints = listOf(FireHint("A", "Select")), about = spot) {} }
        shot("about-room", w = 1110, h = 540, keep = false) { PageFrame("Lanternfall", "Picture", false, Modifier, listOf(FireHint("A", "Select")), tabs = { FireTabs(tabs, 0, LocalFire.current, Modifier.padding(start = side(), end = side(), bottom = 6.dp), focused = false, animate = false) }) { ListAndAside(rememberScrollState(), spot) {} } }
        assertTrue("the panel has a height: $room", room in 200..540)

        fun titles(m: Map<String, List<app.hearth.skewer.ui.G>>) = m.mapValues { (_, l) -> l.flatMap { it.rows.toList() }.map { it.from.trim('*').trim() }.filter { it.isNotEmpty() } }
        val all = ArrayList<Told>()
        val settings = titles(SETTINGS); val placed = settings.values.flatten().toSet()
        for (follows in listOf(false, true)) for ((key, l) in settings) all += told("settings", key, l + if (key == "app") SettingsHelp.titles().filter { it !in placed } else emptyList(), follows) { SettingsHelp.of(it)?.text }
        val areas = titles(AREAS); val there = areas.values.flatten().toSet()
        for ((key, l) in areas) all += told("area", key, l + if (key == "advanced") GameHelp.titles().filter { it !in there } else emptyList(), false) { GameHelp.of(it) ?: SettingsHelp.of(it)?.text }
        for (a in GameAreas.ALL) all += Told("area ${a.key}", a.label, say(a.line), emptyList())
        for (s in SettingsSections.ALL) all += Told("settings ${s.key}", s.label, say(s.line), emptyList())
        assertTrue("there are many texts: ${all.size}", all.size > 200)

        val high = IntArray(all.size)
        for (part in all.indices.chunked(60)) shot("about-texts", w = 1110, h = 540, keep = false) {
            Box { for (i in part) Layout(content = {
                val pal = LocalFire.current; val x = all[i]
                FireAboutPanel(x.name, x.text, pal, Modifier.width(244.dp), extra = if (x.buttons.isEmpty()) null else ({ Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { x.buttons.forEach { b -> FireButton(b, pal, false) } } }))
            }) { m, _ -> high[i] = m[0].measure(Constraints(maxWidth = 244.dp.roundToPx())).height; layout(0, 0) {} } }
        }
        assertTrue("all were measured", high.all { it > 0 })
        val cut = all.indices.filter { high[it] > room }.map { i -> all[i].let { "${it.where}, ${it.name}: ${high[i]} of $room high, ${it.text.length} letters" } }.distinct()
        for (c in cut) println("STATE CUT $c")
        println("STATE ABOUT ${all.size} texts, the longest ${all.maxOf { it.text.length }} letters, the highest ${high.max()} of $room")
        assertEquals(cut.joinToString("\n"), 0, cut.size)
    }
}
