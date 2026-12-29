package app.hearth.skewer.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Read from the source: every list that scrolls fades softly at its ends, and every window is the kit's, opened where WindowsTest and the walks see it. */
class ListsTest {
    /** Lists without a fade, each with its reason. */
    private val without = mapOf(
        "LibraryViews.kt LazyVerticalGrid" to "The library's covers fill the screen from the header to the hints and keep Hearth's own margin of 12, without a fade: Paul's decision of 29 December.",
        "LibraryViews.kt LazyRow" to "The showcase runs from one edge of the screen to the other: the screen ends it, not a panel.",
    )
    /** Where a window of the kit is drawn; a new place needs its own test in WindowsTest. */
    private val windows = setOf("Popups.kt", "BuildScreen.kt", "Updating.kt")

    private val files = File("src/skewer/kotlin").walkTopDown().filter { it.extension == "kt" }.toList()

    /** The words between the bracket at [open] and the one that closes it. */
    private fun inside(s: String, open: Int): String { var deep = 0; for (i in open until s.length) { if (s[i] == '(') deep++ else if (s[i] == ')' && --deep == 0) return s.substring(open, i) }; return s.substring(open) }

    @Test fun fades() {
        assertTrue("the source is here: ${File(".").absolutePath}", files.size > 40)
        val bare = ArrayList<String>(); var seen = 0; val used = HashSet<String>()
        fun check(f: File, s: String, at: Int, name: String, has: Boolean) {
            seen++
            if (has) return
            if ("${f.name} $name" in without) used += "${f.name} $name" else bare += "${f.name}:${s.substring(0, at).count { it == '\n' } + 1} $name"
        }
        val fade = Regex("fire(List|Edge|Side|Bar)Fade\\(")
        for (f in files) {
            val s = f.readText()
            for (m in Regex("\\.(verticalScroll|horizontalScroll)\\(").findAll(s)) check(f, s, m.range.first, m.groupValues[1], fade.containsMatchIn(s.substring(s.lastIndexOf('\n', m.range.first) + 1, m.range.first)))
            for (m in Regex("\\b(Lazy(?:Column|Row|VerticalGrid|HorizontalGrid|VerticalStaggeredGrid|HorizontalStaggeredGrid))\\(").findAll(s)) check(f, s, m.range.first, m.groupValues[1], fade.containsMatchIn(inside(s, m.range.last)))
        }
        assertTrue("lists were found: $seen", seen > 20)
        assertEquals("lists that scroll without a fade", emptyList<String>(), bare)
        assertEquals("exceptions that are still needed", without.keys, used)
    }

    @Test fun windowsAreTheKits() = assertEquals(windows, files.filter { Regex("\\bFire(Dialog|Update)(Card|Dialog)\\(").containsMatchIn(it.readText()) }.map { it.name }.toSet())
}
