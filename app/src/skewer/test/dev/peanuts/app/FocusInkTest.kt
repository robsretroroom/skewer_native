package dev.peanuts.app

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import app.hearth.skewer.FireFocus
import app.hearth.skewer.SkewerMenuLook
import app.hearth.skewer.ui.Shots
import dev.peanuts.ingame.Cards
import dev.peanuts.ingame.GameMenu
import dev.peanuts.ingame.GameRows
import dev.peanuts.ingame.Look
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implements

/** Peanuts' native library, which a test has not: every call answers with nothing. */
@Implements(Native::class) class NoNative {
    companion object {
        @JvmStatic @org.robolectric.annotation.Implementation fun fpsCapStatus(): String = "0 0 0 0"
        @JvmStatic @org.robolectric.annotation.Implementation fun frameGenStatus(): String = ""
        @JvmStatic @org.robolectric.annotation.Implementation fun frameGenBackend(): String = ""
        @JvmStatic @org.robolectric.annotation.Implementation fun skipStatus(): String = ""
        @JvmStatic @org.robolectric.annotation.Implementation fun cheatStatusUtf8(): ByteArray = ByteArray(0)
        @JvmStatic @org.robolectric.annotation.Implementation fun ctrlState(): ByteArray = ByteArray(0)
    }
}

/** Whether what has the focus in the quick menu can be read: words, hints and what a row writes while the focus stands on it, against the light fill. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi", shadows = [NoNative::class])
class FocusInkTest : Shots() {
    private fun lum(c: Int): Double { fun l(x: Int): Double { val v = x / 255.0; return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4) }; return 0.2126 * l(Color.red(c)) + 0.7152 * l(Color.green(c)) + 0.0722 * l(Color.blue(c)) }
    private fun contrast(a: Int, b: Int): Double { val x = lum(a); val y = lum(b); return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05) }
    private fun ground(v: View): Int? = (v.background as? GradientDrawable)?.color?.defaultColor?.takeIf { Color.alpha(it) > 200 }

    /** The words under [v] that cannot be read on [on] */
    private fun faint(v: View, on: Int, out: MutableList<String>, top: Boolean = true) {
        if (v.visibility != View.VISIBLE) return
        val under = if (top) on else ground(v) ?: on
        if (v is TextView && v !is android.widget.Switch) {
            val c = v.currentTextColor
            if (v.text.isNotEmpty() && Color.alpha(c) != 0 && contrast(c, under) < 3) out += "'${v.text}' ${"%.2f".format(contrast(c, under))}"
            if (v is EditText && v.hint != null && contrast(v.currentHintTextColor, under) < 3) out += "hint '${v.hint}' ${"%.2f".format(contrast(v.currentHintTextColor, under))}"
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) faint(v.getChildAt(i), under, out, false)
    }
    private fun texts(v: View): List<TextView> = if (v is TextView) listOf(v) else if (v is ViewGroup) (0 until v.childCount).flatMap { texts(v.getChildAt(it)) } else emptyList()
    private fun lay(v: View) { v.measure(MeasureSpec.makeMeasureSpec(1245, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(700, MeasureSpec.EXACTLY)); v.layout(0, 0, 1245, 700) }

    /** The focus on [v]: read at once, and again after its page wrote its own colours into it */
    private fun look(name: String, fire: FireFocus, v: View, out: MutableList<String>) {
        val before = texts(v).map { it.textColors }
        fire.menu(v, -1f)
        if ((v.background as? GradientDrawable)?.color?.defaultColor != SkewerMenuLook.fill) { fire.off(); return }   // a picture or a card: only a ring
        val bad = ArrayList<String>()
        faint(v, SkewerMenuLook.fill, bad)
        texts(v).filter { ground(it) == null || it === v }.forEach { it.setTextColor(Look.QUIET) }
        v.viewTreeObserver.dispatchOnPreDraw()
        faint(v, SkewerMenuLook.fill, bad)
        texts(v).filter { ground(it) == null || it === v }.forEachIndexed { i, t -> t.setTextColor(before[texts(v).indexOf(t)]) }
        v.viewTreeObserver.dispatchOnPreDraw()
        faint(v, SkewerMenuLook.fill, bad)
        fire.off()
        val after = texts(v).map { it.textColors }
        if (before.map { it.defaultColor } != after.map { it.defaultColor }) out += "$name: not its own colours again: " + texts(v).mapIndexed { i, t -> "'${t.text}' ${Integer.toHexString(before.getOrNull(i)?.defaultColor ?: 0)} to ${Integer.toHexString(after[i].defaultColor)}" }
        if (bad.isNotEmpty()) out += "$name: " + bad.distinct().joinToString()
    }

    private fun ready(): FrameLayout {
        keysOnly()
        dev.peanuts.ui.Themes.apply(activity)
        SkewerMenuLook.load(activity)
        return FrameLayout(activity).also { it.setBackgroundColor(0xFF24485A.toInt()); activity.setContentView(it, FrameLayout.LayoutParams(1245, 700)) }
    }

    @Test fun rows() {
        val root = ready()
        val a = activity
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 12, 24, 24) }
        root.addView(box, FrameLayout.LayoutParams(675, -1, android.view.Gravity.END))
        val g = GameRows(a, 78)
        g.game("Lanternfall", "1.2.1", 0)
        val save = GameMenu.Item("save-up", "Back up the save", false) {}; val shot = GameMenu.Item("camera", "Take a picture", false) {}
        g.items(listOf(save, shot), GameMenu.Item("stop", "Stop the game", false) {})
        box.addView(g)
        val search = EditText(a).apply { setSingleLine(true); hint = "Search all amiibo"; setTextColor(Look.TEXT); setHintTextColor(SkewerMenuLook.c(0xFF8E9196.toInt())); background = Look.round(Look.ROW, Look.dp(a, 12f).toFloat()); setPadding(18, 14, 18, 14)
            dev.peanuts.ui.Icons.get(a, "search", dev.peanuts.ui.Icons.Ink.QUIET)?.let { it.setBounds(0, 0, 27, 27); setCompoundDrawablesRelative(it, null, null, null); compoundDrawablePadding = 12 } }
        box.addView(search, LinearLayout.LayoutParams(-1, -2))
        val cards = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        box.addView(cards)
        val k = Cards(a, cards, 1f, 78, 560) { }
        k.section("Speed")
        k.toggle(2, "game", "Let the game decide", "From the next start", false) {}
        k.choice(4, "resolution", "Console mode", "", arrayOf("Docked", "Handheld"), 0) {}
        k.open(5, "sharpness", "Sharpening", "", "Medium") {}
        settle(600); lay(root)
        val out = ArrayList<String>()
        val fire = FireFocus()
        val all = box.getFocusables(View.FOCUS_FORWARD).filter { it.width > 0 }
        assertTrue("only ${all.size} to look at", all.size >= 6)
        for (v in all) look(texts(v).firstOrNull()?.text?.toString() ?: v.javaClass.simpleName, fire, v, out)
        // as on the device: the row says how it went while the focus stands on it
        val row = all.first { x -> texts(x).any { it.text == "Back up the save" } }
        fire.menu(row, 24f)
        save.value("Just now", false)
        row.viewTreeObserver.dispatchOnPreDraw()
        ArrayList<String>().also { faint(row, SkewerMenuLook.fill, it); if (it.isNotEmpty()) out += "Just now: $it" }
        print("focus-row", root, 1245, 700)
        fire.menu(search, 18f)
        print("focus-search", root, 1245, 700)
        fire.off()
        assertTrue(out.joinToString("\n"), out.isEmpty())
    }

    /** Peanuts' real menu, tab by tab, as far as it opens without a game */
    @Test fun tabs() {
        val root = ready()
        val a = activity
        a.intent.putExtra("title_id", "0100000000010000").putExtra("name", "Lanternfall")
        val out = ArrayList<String>()
        var seen = 0
        fun say(what: String, e: Throwable) = println("STATE ink $what: " + generateSequence(e) { it.cause }.joinToString(" / ") { "$it at " + it.stackTrace.filter { s -> "peanuts" in s.className || "skewer" in s.className }.take(4).joinToString(" ") { s -> "${s.fileName}:${s.lineNumber}" } })
        val panel = try {
            val touch = TouchControls.withoutHost(a)
            val p = SidePanel(a) { touch }
            root.addView(p, FrameLayout.LayoutParams(-1, -1))
            InGamePanel.attach(a, root, p)
            InGamePanel.openRight(a, true, true)
            settle(1200)
            (0 until root.childCount).map { root.getChildAt(it) }.filterIsInstance<SidePanel>().last()   // the menu has a panel of its own
        } catch (e: Throwable) { say("open", e); return }
        settle(1200)
        println("STATE ink open=${panel.isOpen} panels=${root.childCount} tabs=${SidePanel.TAB_NAMES.joinToString()}")
        val fire = FireFocus()
        for (t in SidePanel.TAB_NAMES) try {
            val rail = (InGamePanel::class.java.getDeclaredField("rails").apply { isAccessible = true }.get(null) as Map<*, *>)[panel] as dev.peanuts.ingame.Rail
            dev.peanuts.ingame.Rail::class.java.getDeclaredMethod("pick", Int::class.javaPrimitiveType).apply { isAccessible = true }.invoke(rail, SidePanel.TAB_NAMES.indexOf(t)); settle(700); lay(root)
            for (v in root.getFocusables(View.FOCUS_FORWARD)) if (v.isShown && v.width > 0) { panel.fire.off(); seen++; look("$t, " + (texts(v).firstOrNull()?.text ?: v.contentDescription ?: v.javaClass.simpleName), fire, v, out) }
            fire.menu(root.getFocusables(View.FOCUS_FORWARD).lastOrNull { it is dev.peanuts.ingame.Row && it.isShown }, 24f)
            print("ink-" + t.lowercase().replace(Regex("[^a-z]+"), "-"), root, 1245, 700)
            fire.off()
        } catch (e: AssertionError) { throw e } catch (e: Throwable) { say(t, e) }
        println("STATE ink looked at $seen")
        out.distinct().forEach { println("STATE ink $it") }
        assertTrue(out.distinct().joinToString("\n"), out.isEmpty() && seen > 30)
    }
}
