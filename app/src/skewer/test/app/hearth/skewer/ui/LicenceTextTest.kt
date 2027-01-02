package app.hearth.skewer.ui

import app.hearth.skewer.firelight.fireLicenceParagraphs
import app.hearth.skewer.firelight.fireLicenceText
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The licence texts fill any width: the lines of a paragraph are joined, and never a word changes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LicenceTextTest {
    @get:org.junit.Rule(order = -1) val quick = app.hearth.skewer.ui.QuickClock()
    @get:org.junit.Rule(order = -1) val fresh = app.hearth.skewer.ui.FreshFrames()
    private fun file(n: String) = File("src/skewer/res/raw/licence_$n.txt").readText()
    /** A line made only of dashes or equals signs is a drawing, no word. */
    private val drawn = Regex("""\s*[-=]{5,}\s*""")
    private fun words(s: String) = s.split(Regex("""\s+""")).filter { it.isNotEmpty() }
    private fun lines(n: String) = fireLicenceParagraphs(file(n)).flatMap { it.split("\n") }.map { it.trim() }
    private fun begins(n: String, vararg s: String) { val l = lines(n); s.forEach { x -> assertTrue("$n: a line begins with $x", l.any { it.startsWith(x) }) } }
    private fun alone(n: String, vararg s: String) { val l = lines(n); s.forEach { x -> assertTrue("$n: $x has a line of its own", x in l) } }
    private fun joined(n: String, vararg s: String) { val l = lines(n); s.forEach { x -> assertTrue("$n: $x stands inside a line", l.any { x in it }) } }

    @Test fun everyLicenceKeepsItsWords() {
        val c = RuntimeEnvironment.getApplication()
        val files = licences(c); val shown = files.map { it.copy(text = fireLicenceText(it.text)) }   // the kit's page joins them so
        assertTrue("${shown.size}", shown.size > 20); assertEquals(files.map { it.name }, shown.map { it.name })
        for ((a, b) in files.zip(shown)) { assertTrue(a.name, words(a.text).size > 100); assertEquals(a.name, words(a.text.lines().filter { !drawn.matches(it) }.joinToString("\n")), words(b.text)); assertTrue("${a.name} is laid out", b.text.lines().size < a.text.lines().size) }
    }
    /** Lines made only of dashes or equals signs go in the kit's text; no word of a licence does. */
    @Test fun noLinesOfDashes() {
        val rule = Regex("""\s*[-=]{5,}\s*""")
        for (n in listOf("gpl3", "apache2", "ofl", "notice")) {
            fun words(l: List<String>) = l.flatMap { it.split(Regex("\\s+")) }.filter { it.isNotEmpty() }
            val now = fireLicenceText(file(n)).lines()
            assertEquals("$n: every word stays", words(file(n).lines().filter { !rule.matches(it) }), words(now))
            assertFalse(n, now.any { rule.matches(it) })
        }
        assertEquals(2, file("ofl").lines().count { rule.matches(it) })
        for (l in licences(RuntimeEnvironment.getApplication())) assertFalse(l.name, fireLicenceText(l.text).lines().any { rule.matches(it) })
        assertEquals("One\n\nTwo", fireLicenceText("One\n=====\nTwo"))
        for (kept in listOf("----", "- one", "|-----|-----|", "a ----- b", "* -----")) assertEquals(kept, fireLicenceText(kept).trim())
    }
    @Test fun aParagraphIsOneLine() {
        assertEquals(listOf("  One two three.", "Four five"), fireLicenceParagraphs("  One\ntwo  \n   three.\n\n \n\nFour\nfive\n")); assertEquals("One two\n\nThree", fireLicenceText("One\ntwo\n\n\nThree\n"))
        joined("gpl3", "designed to take away your freedom to share and change the works.  By contrast, the GNU General Public License is intended", "with two steps: (1) assert copyright")
        joined("notice", "(MIT, \"Copyright (c) 2026 EddizEge\" with the MIT permission notice in [LICENSE](../LICENSE)): `engine/gfx")
    }
    @Test fun theseStayAlone() {
        alone("gpl3", "GNU GENERAL PUBLIC LICENSE", "Version 3, 29 June 2007", "Preamble", "<https://www.gnu.org/licenses/>.", "Copyright (C) <year>  <name of author>")
        alone("apache2", "Apache License", "Version 2.0, January 2004", "http://www.apache.org/licenses/", "Copyright [yyyy] [name of copyright owner]")
        alone("ofl", "http://scripts.sil.org/OFL", "PREAMBLE", "PERMISSION & CONDITIONS", "DISCLAIMER")
        alone("notice", "| Licence | Crates |", "|---|---|", "| BSD-3-Clause | curve25519-dalek 4.1.3, ed25519-dalek 2.2.0, subtle 2.6.1 |", "```text", "Version: 1.3.0 (commit 1e4b887)", "Used under: Apache-2.0", "Local changes: none", "```", "> Copyright (c) 2023, Qualcomm Innovation Center, Inc. All rights reserved.")
    }
    @Test fun everyListEntryBeginsALine() {
        begins("gpl3", "a) The work must carry", "e) Convey the object code using"); begins("apache2", "1. Definitions.", "(a) You must give", "(d) If the Work"); begins("ofl", "1) Neither", "5) The Font"); begins("notice", "> 1. Redistributions", "> 3. Neither")
        // every "- " of the notice, right below each other
        assertEquals(file("notice").lines().count { it.startsWith("- ") }, lines("notice").count { it.startsWith("- ") })
        assertFalse(lines("notice").any { Regex("""[^>] > \S""").containsMatchIn(it) })
    }
}
