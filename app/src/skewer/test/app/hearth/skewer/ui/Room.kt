package app.hearth.skewer.ui

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult

/** Reads from a drawn screen whether everything on it has the room it needs: the buttons of a window, and the text beside a page's rows. */
object Room {
    /** The kit's button is 44 high; half a unit is rounding. */
    private const val BUTTON = 43.5f

    private fun roots(v: View): List<RootForTest> = if (v is RootForTest) listOf(v) else (v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { roots(g.getChildAt(it)) } }.orEmpty()
    private fun nodes(v: View): List<SemanticsNode> = roots(v).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }.filter { it.layoutInfo.isPlaced }   // the kit's bar measures some hints a second time and shows them once
    private fun SemanticsNode.ups() = generateSequence(parent) { it.parent }
    private fun SemanticsNode.high() = size.height / layoutInfo.density.density
    private fun SemanticsNode.bottom() = positionInRoot.y + size.height
    private fun SemanticsNode.words(all: List<SemanticsNode>): String = all.filter { it === this || it.ups().any { u -> u.id == id } }.flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.joinToString(" ").take(40)

    /** Every text that shows, from [below] on, in the order of the screen. */
    fun texts(v: View, below: Float = 0f): List<String> = nodes(v).filter { it.positionInRoot.y >= below }.flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
    fun labels(v: View): List<String> = nodes(v).flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
    /** Presses what says [text]; false when there is nothing to press. */
    fun press(v: View, text: String, below: Float = 0f): Boolean {
        val n = nodes(v).lastOrNull { it.positionInRoot.y >= below && it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == text } == true } ?: return false
        val run = (sequenceOf(n) + n.ups()).firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.OnClick)?.action } ?: return false
        return run()
    }

    /** The words and the names of everything that can be pressed now, wherever its list stands. */
    fun pressable(v: View): Set<String> = nodes(v).filter { n -> (sequenceOf(n) + n.ups()).any { SemanticsActions.OnClick in it.config } }
        .flatMap { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().map { it.substringAfterLast(", ").let { w -> if (w == "on" || w == "off" || w.endsWith("%")) it.substringBeforeLast(", ") else w } } }.toSet()

    /** A finger on what says [text] or is called so ("Start, Menu"), as Android sends it; [wait]: the moment it stays down. */
    fun tap(v: View, text: String, below: Float = 0f, wait: () -> Unit): Boolean {
        val n = nodes(v).lastOrNull { it.positionInRoot.y >= below && (it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == text } == true || it.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d == text || d.endsWith(", $text") } == true) } ?: return false
        val key = n.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.endsWith(", $text") } == true   // a hint: its key is the button
        val x = n.positionInRoot.x + if (key) minOf(n.size.width, n.size.height) * 0.6f else n.size.width / 2f
        val y = n.positionInRoot.y + n.size.height / 2f; val at = android.os.SystemClock.uptimeMillis()
        fun send(what: Int) { val now = android.os.SystemClock.uptimeMillis(); android.view.MotionEvent.obtain(at, now, what, x, y, 0).let { e -> e.source = android.view.InputDevice.SOURCE_TOUCHSCREEN; v.dispatchTouchEvent(e); e.recycle() } }
        send(android.view.MotionEvent.ACTION_DOWN); wait(); send(android.view.MotionEvent.ACTION_UP)
        return true
    }

    /** Where the item is that is called so for TalkBack ("Builds, 62%"). */
    fun called(v: View, name: String): android.graphics.RectF? = nodes(v).lastOrNull { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == name || it.startsWith("$name, ") } == true }
        ?.let { android.graphics.RectF(it.positionInRoot.x, it.positionInRoot.y, it.positionInRoot.x + it.size.width, it.positionInRoot.y + it.size.height) }

    /** A finger at this place. */
    fun finger(v: View, x: Float, y: Float, wait: () -> Unit) {
        val at = android.os.SystemClock.uptimeMillis()
        fun send(what: Int) { android.view.MotionEvent.obtain(at, android.os.SystemClock.uptimeMillis(), what, x, y, 0).let { e -> e.source = android.view.InputDevice.SOURCE_TOUCHSCREEN; v.dispatchTouchEvent(e); e.recycle() } }
        send(android.view.MotionEvent.ACTION_DOWN); wait(); send(android.view.MotionEvent.ACTION_UP)
    }

    /** The windows that show, by their title. */
    fun windows(v: View): List<String> = nodes(v).mapNotNull { it.config.getOrNull(SemanticsProperties.PaneTitle) }

    /** Where the windows that show end. */
    fun ends(v: View): List<Float> = nodes(v).filter { it.config.getOrNull(SemanticsProperties.PaneTitle) != null }.map { it.bottom() }

    /** What is squashed in the windows that show: a button lower than the kit's or beyond the window's edge, and a list without room for a row. */
    fun squashed(v: View): List<String> {
        val all = nodes(v)
        val out = ArrayList<String>()
        for (card in all) {
            val title = card.config.getOrNull(SemanticsProperties.PaneTitle) ?: continue
            for (n in all) {
                val up = n.ups().takeWhile { it.id != card.id }.toList()
                if (n.ups().none { it.id == card.id }) continue
                val list = n.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)
                if (list != null && list.maxValue() > 0f && n.high() < 48f) out += "$title: its list has only ${n.high()} of height"
                if (SemanticsActions.OnClick !in n.config || up.any { SemanticsProperties.VerticalScrollAxisRange in it.config }) continue
                if (n.high() < BUTTON) out += "$title: \"${n.words(all)}\" is only ${n.high()} high"
                if (n.bottom() > card.bottom() + 1f || n.bottom() > v.height + 1f) out += "$title: \"${n.words(all)}\" ends at ${n.bottom()}, the window at ${card.bottom()}, the screen at ${v.height}"
            }
        }
        return out
    }

    /** Where these words stand, by the button round them; null when they do not show. */
    fun box(v: View, text: String, above: Float = Float.MAX_VALUE): android.graphics.RectF? {
        val n = nodes(v).lastOrNull { it.positionInRoot.y < above && it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == text } == true } ?: return null
        val b = (sequenceOf(n) + n.ups()).firstOrNull { SemanticsActions.OnClick in it.config } ?: n
        return b.positionInRoot.let { android.graphics.RectF(it.x, it.y, it.x + b.size.width, it.y + b.size.height) }
    }
    /** Whether [text] stands on the screen from its first line to its last. */
    fun whole(v: View, text: String): Boolean = nodes(v).any { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true && n.layoutInfo.isPlaced && n.boundsInRoot.height >= n.size.height - 1 }

    /** Whether the list looked at last goes on below the edge. */
    var goesOn = false; private set
    /** What is wrong with a list that goes on below the edge and doesn't show it: null when a part of a line stands right at the edge, or when nothing lies below. */
    fun goesOn(v: View): String? {
        val all = nodes(v)
        goesOn = false
        val list = all.filter { n -> n.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)?.let { it.value() == 0f && it.maxValue() > 0f } == true }.minByOrNull { it.positionInRoot.x } ?: return null
        goesOn = true
        val k = list.layoutInfo.density.run { density }; val end = list.boundsInRoot.bottom
        val lines = all.filter { n -> n.ups().any { it.id == list.id } && SemanticsProperties.Text in n.config }.flatMap { n ->
            val r = ArrayList<TextLayoutResult>(); n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(r)
            r.flatMap { t -> (0 until t.lineCount).map { i -> Triple(n.positionInRoot.y + t.getLineTop(i), n.positionInRoot.y + t.getLineBottom(i), t.layoutInput.text.text) } }
        }
        // the line at the edge: at least half of it above, and its foot no further above the edge than the fade shows
        if (lines.any { (top, foot, _) -> top + (foot - top) * 0.5f <= end && foot >= end - 15 * k }) return null
        return "the list ends at $end after " + lines.filter { it.second <= end }.maxByOrNull { it.second }
    }

    /** Words that end in the middle or are cut. */
    fun cut(v: View): List<String> = nodes(v).mapNotNull { n ->
        val r = ArrayList<TextLayoutResult>(); n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(r)
        if (r.any { t -> (0 until t.lineCount).any { t.isLineEllipsized(it) || t.getLineRight(it) - t.getLineLeft(it) > t.size.width + 1.5f } }) n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } else null
    }

    /** What does not fit in "About this setting": that panel does not scroll. Null without the panel or when all fits. */
    fun about(v: View): String? {
        val all = nodes(v)
        val head = all.firstOrNull { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "ABOUT THIS SETTING" } == true } ?: return null
        val x = head.positionInRoot
        for (n in all) {
            val at = n.positionInRoot
            if (at.y <= x.y || at.x < x.x - 1f || n.size.width > 300 * n.layoutInfo.density.density) continue
            val text = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action
            val said = n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
            if (text != null && n.ups().none { SemanticsActions.OnClick in it.config }) { val r = ArrayList<TextLayoutResult>(); text(r); if (r.any { it.didOverflowHeight }) return "\"${said.take(60)}\", ${said.length} letters, is cut off" }
            if (SemanticsActions.OnClick in n.config && at.y < v.height * 0.86f && n.high() < BUTTON) return "the button \"${n.words(all)}\" is only ${n.high()} high"
        }
        return null
    }
}
