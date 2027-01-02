package app.hearth.skewer.ui

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerSplash
import app.hearth.skewer.firelight.FireMessage
import app.hearth.skewer.firelight.FireSpec
import kotlinx.coroutines.delay

/** Every message at the bottom, Skewer's own and Peanuts' (Toasts): the kit's pill, 12 above whatever bar is there; it never takes the focus, and a new one takes the old one's place. [Note.ok]: a lit ember for done, a coal for failed, null where it only explains. */
object SkewerMessage {
    private class One(val text: String, val ok: Boolean?, val ms: Long)
    private var now by mutableStateOf<One?>(null)
    private val main = Handler(Looper.getMainLooper())

    /** With an ember or a coal it is news and chimes. One without is silent right after a press, whose sound was there already, and chimes when it comes later. */
    fun show(text: String, ms: Long = 3000, ok: Boolean? = true) { if (ok != null || !Hand.just()) SkewerLook.chime(); now = One(text, ok, ms) }
    /** One that only says why a press does nothing more: always silent. */
    @JvmStatic fun tell(text: String) { now = One(text, null, 3000) }

    /** For the pictures of the pages: the line of an earlier press is not part of the next one. */
    internal fun gone() { now = null }
    /** What it says now, for the tests. */
    internal val says get() = now?.text

    /** In every screen of Skewer's ([Layer]). */
    @Composable
    internal fun Host(scope: BoxScope) = with(scope) {
        val m = now
        LaunchedEffect(m) { if (m != null) { delay(m.ms); if (now === m) now = null } }
        Pill(m, maxOf(FireSpec.BAR, wideHigh) + 12.dp)
    }

    @Composable
    private fun BoxScope.Pill(m: One?, above: Dp) = app.hearth.skewer.firelight.FireMessages(m, LocalAnim.current, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 12.dp, end = 12.dp, bottom = above)) { FireMessage(it.text, LocalFire.current, ok = it.ok) }

    /** Over a running game, for five seconds; without a sound, which would lie over the game's. */
    @JvmStatic fun overGame(a: Activity, text: String) = over(a, text, true, 5000, 24.dp)

    /** Over a screen that Skewer does not draw. */
    private fun over(a: Activity, text: String, ok: Boolean?, ms: Long, above: Dp) {
        val frame = a.findViewById<FrameLayout>(android.R.id.content) ?: return
        var said by mutableStateOf<One?>(One(text, ok, ms))
        val v = skewerView(a) { Box(Modifier.fillMaxSize()) { Pill(said, above) } }
        v.isFocusable = false; v.isClickable = false
        frame.addView(v, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        v.postDelayed({ said = null }, ms)
        v.postDelayed({ frame.removeView(v) }, ms + app.hearth.skewer.firelight.FireMotionSpec.MESSAGE + 60)   // it fades first
    }

    // ---- Peanuts' notes (Toasts.show) ----

    /** Peanuts says something: on Skewer's pill, in Skewer's words, never Android's grey one. False only in the game's own process, where it stays as it was. */
    @JvmStatic fun peanuts(c: Context, text: CharSequence, long: Boolean): Boolean {
        if (android.app.Application.getProcessName().orEmpty().endsWith(":game")) return false
        if (Looper.myLooper() != Looper.getMainLooper()) { main.post { peanuts(c, text, long) }; return true }
        val n = Notes.of(text.toString())
        if (n.cut) android.util.Log.i("skewer", "note: $text")
        val a = Layers.front
        val ms = if (long || n.ok == null) 5000L else 3000L
        when {
            a == null || a.isFinishing || a.isDestroyed -> if (n.ok != null) later(c, n.text, n.ok)   // nothing of Skewer's is in front: when it is again
            Layers.of(a)?.shows == true -> show(n.text, ms, n.ok)
            else -> { if (n.ok != null || !Hand.just()) SkewerLook.chime(); over(a, n.text, n.ok, ms, 24.dp) }
        }
        return true
    }

    // ---- One that waits for the next time Skewer is in front, also after a restart ----

    @JvmStatic fun later(c: Context, text: String, ok: Boolean) { SkewerLook.prefs(c).edit().putString("message_later", "${System.currentTimeMillis()}\t$ok\t$text").commit() }

    internal fun resumed(a: Activity) {
        val s = SkewerLook.prefs(a).getString("message_later", null)?.split("\t", limit = 3)?.takeIf { it.size == 3 } ?: return
        val age = System.currentTimeMillis() - (s[0].toLongOrNull() ?: 0)
        if (age !in 0..HOLDS) { SkewerLook.prefs(a).edit().remove("message_later").apply(); return }
        // not under the splash, and only once the page is there
        if (SkewerSplash.shows || !a.hasWindowFocus() || Layers.of(a)?.shows != true) { main.postDelayed({ if (Layers.front === a) resumed(a) }, 300); return }
        SkewerLook.prefs(a).edit().remove("message_later").apply()
        show(s[2], 5000, s[1] == "true")
    }
    private const val HOLDS = 600_000L
}

/** Peanuts' notes in Skewer's words: short enough for two lines on a phone, never the raw error (that goes into the log), and with an ember, a coal or nothing. */
internal object Notes {
    class Note(val text: String, val ok: Boolean?, /** Something of it was left out. */ val cut: Boolean)
    internal const val MOST = 78

    private val fails = Regex("(?i)\\b(could not|couldn.t|can.?not|can.t|not (a value|saved|removed|installed|copied|restored|kept|reset|deleted|added|valid|allowed|in the library)|was not|were not|failed|refused|no longer|ignored|unsupported|did not|needs? a name|need a log|no base game|no browser|no app|no file picker|has no|no \\.zip|no (cover|banner) for)\\b")
    private val explains = Regex("(?i)^(pick|open|choose|checking|building now|turn on|set the|there are already|another game|the build stops|the new order|developer|the mod is still|.* is already in the list|imported already|.*\\b(is|are) (being built|in the build queue)|.* waits in the build queue|.* from the game.s next start)")
    /** What an error says after a colon is for the log. */
    private val raw = Regex("^([^:]*\\b(?:could not|failed|not installed|not saved|not copied|not restored|not removed)\\b[^:]*): .+$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val repo = Regex("^[\\w.-]+/[\\w.-]+: .+$", RegexOption.DOT_MATCHES_ALL)

    fun of(s: String): Note {
        val was = s.trim()
        if (repo.matches(was)) return if (".zip" in was) Note("There is no driver to get on that page", false, true) else Note("That page on GitHub can\u2019t be read. Try again later", false, true)
        val err = raw.find(was)
        val ok = if (err != null || fails.containsMatchIn(was)) false else if (explains.containsMatchIn(was)) null else true
        val words = say(if (err != null) err.groupValues[1].trim() + ". Try again" else was)
        val text = fit(words)
        return Note(text, ok, err != null || text != words.removeSuffix("."))
    }

    /** Whole sentences as long as they fit, then without what stands in brackets, then up to a comma; the last full stop goes, as in every message. */
    internal fun fit(s: String): String {
        val one = s.replace(Regex("\\s+"), " ").trim()
        fun done(x: String) = x.trim().removeSuffix(".").removeSuffix(",")
        if (one.length <= MOST) return done(one)
        val parts = Regex("(?<=[.!?]) (?=[A-Z\u201C])").split(one)
        for (n in parts.size - 1 downTo 1) parts.take(n).joinToString(" ").let { if (it.length <= MOST) return done(it) }
        val bare = parts[0].replace(Regex(" \\([^)]*\\)"), "")
        if (bare.length <= MOST) return done(bare)
        val comma = bare.take(MOST).lastIndexOfAny(charArrayOf(',', ':', ';'))
        return if (comma > 20) done(bare.take(comma)) else bare.take(MOST).substringBeforeLast(" ").trim() + "\u2026"
    }

    /** What to say for an error of Skewer's own work: its words where they were written for a person, else what to do instead. */
    fun wrong(e: Throwable): String {
        val m = e.message.orEmpty()
        return when {
            "ENOSPC" in m || "No space" in m -> "Not enough room. Free some space, then try again"
            m.startsWith("No room or no access") -> "No room or no access to the Hearth folder"
            e.javaClass == java.io.IOException::class.java && Regex("(The|This) [^:/]{1,55}").matches(m) -> m
            else -> "That did not work. Try again"
        }
    }
}
