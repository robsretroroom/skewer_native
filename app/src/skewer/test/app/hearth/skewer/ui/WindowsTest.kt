package app.hearth.skewer.ui

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The windows no walk opens, and the fullest ones there can be, on the smallest screen: every button has its full height. The walks look at all the others ([Room.squashed]). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w740dp-h360dp-land-hdpi")
open class WindowsTest : Shots() {
    protected open val w = 1110
    protected open val h = 540
    protected open val pic = ""
    private val wrong = ArrayList<String>()

    private fun see(name: String, keep: Boolean = false, content: @Composable () -> Unit) =
        shot("windows-$pic$name", w = w, h = h, keep = keep, look = { v -> assertTrue("$name shows a window", Room.windows(v).isNotEmpty()); wrong += Room.squashed(v).map { "$name: $it" }; wrong += Room.ends(v).filter { it > v.height - 56 * v.resources.displayMetrics.density * app.hearth.skewer.SkewerScale.of(v.context) + 1 }.map { "$name: ends at $it of ${v.height}, in the hint bar" } }, content = content)
    private fun popup(name: String, keep: Boolean = false) { see(name, keep) { Box { PopupHost(activity) {} } }; Popups.open.clear() }
    private fun open(name: String, items: List<PageItem>, vararg buttons: String, several: Boolean = false, keep: Boolean = false, title: String = "A window with much in it") {
        val facts = PopupFacts(title, items, buttons.mapIndexed { i, b -> PopupButton(b, i == buttons.lastIndex, true, false) {} }, -1).also { it.several = several }
        Popups.open(Popup(activity, { facts }) {}); popup(name, keep)
    }
    private fun text(n: Int) = PageItem(PageItem.TEXT, "What this window says goes on for a while. ".repeat(n / 43 + 1).take(n), "", View(activity))
    private fun row(i: Int, on: Boolean? = null) = PageItem(PageItem.ROW, "Choice $i", "What it does", View(activity)).also { it.picked = on }

    @Test fun windows() {
        see("clear") { Ask("Clear the list?", "The builds themselves stay. Only this list of what ended is emptied.", "Clear all", {}) {} }
        see("ask-long") { Ask("Delete 3 copies?", text(900).title, "Delete", {}) {} }
        ConfirmAsk.learn(activity); popup("learn"); ConfirmAsk.letter(activity); popup("letter")
        ConfirmAsk.place(activity); popup("place")
        BackupAsk.inSetup(activity, java.io.File("skewer-backup-20261226-180400.json"), 0); popup("backup")
        choose(activity, "Backups of Lanternfall", List(14) { "Backup $it" to "Made by Peanuts, 12 files" }, 3) {}; assertTrue("choosing closes it: no buttons", Popups.top(activity)!!.read.get().buttons.isEmpty()); popup("choose")
        choose(activity, "Sort by", listOf("Last played" to "Most recent first", "A to Z" to null, "Recently added" to "Newest in the library first", "Play time" to "Most hours first"), 1) {}; popup("sort", keep = true)
        chooseView(activity, null); popup("view", keep = true)
        open("many", listOf(text(180)) + List(14) { row(it) }, "Cancel", "Add a file\u2026", "Done", keep = true)
        open("text", listOf(text(1200)), "Cancel", "Bring its saves over", "Choose another")
        open("several", List(14) { row(it, it % 3 == 0) }, "Cancel", "Add a file\u2026", "Done", several = true, keep = true, title = "DLC that goes in")
        val u = app.hearth.skewer.firelight.FireUpdate("Skewer", "0.3.0-rc7", "", null, "0.3.0-rc8")
        val p = Popup(activity, { PopupFacts("Version 0.3.0-rc8 is available", emptyList(), emptyList(), -1) }) {}
        see("update") { UpdateCard(p, u, "## New\n" + "- One thing that is new, in a line that is rather long and goes on.\n".repeat(14), {}, {}, {}) }
        assertEquals(wrong.joinToString("\n"), 0, wrong.size)
    }

    /** Nothing but Close: that is what A does, also from its text, and the only hint. With rows A still selects. */
    @Test fun close() {
        keysOnly(); app.hearth.skewer.SkewerLook.controller(activity, app.hearth.skewer.firelight.FireControllerMode.On.ordinal)
        fun hints(v: View) = Room.labels(v).filter { ", " in it }
        for ((rows, said) in listOf(listOf(text(120)) to listOf("Close"), listOf(text(1200)) to listOf("Close"), listOf(row(0)) to listOf("Select", "Back"))) {
            var shut = 0
            Popups.open(Popup(activity, { PopupFacts("What\u2019s new", rows, listOf(PopupButton("Close", true, true, false) { shut++ }), -1) }) {})
            shot("windows-${pic}close", w = w, h = h, keep = false, look = { v ->
                assertEquals(said, hints(v).map { it.substringAfter(", ") })
                if (said.size == 1) { Focused.click!!.invoke(); assertEquals("A closes it", 1, shut) }
            }) { Box { PopupHost(activity) {} } }
            Popups.open.clear()
        }
        app.hearth.skewer.SkewerLook.prefs(activity).edit().clear().commit()
    }

    /** Several can be chosen: A changes a row and the window stays, Start is Done, and the number stands beside the buttons. */
    @Test fun several() {
        keysOnly()   // before the screen is there: a controller is in use
        val on = booleanArrayOf(true, false, false); var done = 0
        val rows = { List(3) { i -> row(i, on[i]).also { it.act = Runnable { on[i] = !on[i] } } } }
        val p = Popup(activity, { PopupFacts("DLC that goes in", rows(), listOf(PopupButton("Cancel", false, true, false) {}, PopupButton("Done", true, true, false) { done++ }), -1).also { it.several = true } }) {}
        Popups.open(p)
        var keys: Keys? = null
        shot("windows-${pic}several-pressed", w = w, h = h, keep = false, look = { v ->
            assertEquals("the focus starts on the first row", "Choice 0", p.at)
            Focused.click!!.invoke(); settle(800)
            assertTrue("A changes the row", !on[0]); assertTrue("and the window stays", Popups.top(activity) === p)
            assertEquals(1, Room.windows(v).size)
            assertTrue("the number: ${Room.texts(v)}", "0 selected" in Room.texts(v))
            keys!!.start!!.invoke(); assertEquals("Start is Done", 1, done)
        }) { Box { PopupHost(activity) { keys = it } } }
        Popups.open.clear()
    }
}

/** The same on a phone held upright. */
@Config(sdk = [34], qualifiers = "w360dp-h640dp-port-hdpi")
class WindowsUprightTest : WindowsTest() { override val w = 540; override val h = 960; override val pic = "up-" }

/** The same with Android's largest usual letters. */
class WindowsLettersTest : WindowsTest() {
    override val pic = "letters-"
    @org.junit.Before fun letters() = org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
    @org.junit.After fun usual() = org.robolectric.RuntimeEnvironment.setFontScale(1f)
}
