package app.hearth.skewer.ui

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import dev.peanuts.ui.SkewerBridge

/** Pages Peanuts has only as a row that switches or tells: shown in the popup host as whole pages, from the same settings. */
internal object OwnPages {
    /** A press on a row of Settings: true when a page of Skewer's opens for it. */
    fun open(x: PageItem): Boolean {
        val a = SkewerPages.activity() ?: return false
        when (x.title) {
            "TV and monitors" -> show(a, TVS) { SkewerBridge.tv(a) }
            "Folders" -> show(a, FOLDERS) { SkewerBridge.folders(a) }
            "Played" -> show(a, PLAYED) { played(a) }
            "Free up space" -> { val s = dev.peanuts.ui.SkewerSpace(a); show(a, SPACE) { s.items() } }
            "Games without a companion" -> return SkewerBridge.secondPage(a)
            "Changelog" -> show(a, CHANGES) { emptyList() }
            else -> return false
        }
        return true
    }

    internal fun show(a: Activity, title: String, rows: () -> List<PageItem>) {
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        p = Popup(a, { PopupFacts(title, rows(), emptyList(), -1) }) { close() }
        closeNow = close
        Popups.open(p)
    }
    internal var closeNow: () -> Unit = {}

    /** Every game that was played, the longest first, as long bars against the first. */
    private fun played(a: Activity): List<PageItem> {
        val v = a.window.decorView
        val all = Model.games.filter { it.playedMs > 0 }.sortedByDescending { it.playedMs }
        val sum = PageItem(PageItem.TEXT, hours(all.sumOf { it.playedMs }), "in ${all.size} ${if (all.size == 1) "game" else "games"}\nCounted on this device, for you only.", v)
        return listOf(sum) + all.map { g -> PageItem(PageItem.ROW, g.name, hours(g.playedMs), v).also { it.at = (g.playedMs / all[0].playedMs.toFloat()).coerceAtLeast(0.02f); it.picture = Model.icons[g.id]; it.act = Runnable { closeNow(); g.actions.page(null) } } }
    }
    private fun hours(ms: Long): String = if (ms < 3_600_000) "${(ms / 60_000).coerceAtLeast(1)} min" else "${Math.round(ms / 3_600_000f)} h"
}

/** How a game runs, for the public page of the build kits: the answer is chosen here, everything is read again there before it is sent. */
fun report(a: Activity, game: String, send: java.util.function.IntConsumer, log: Runnable) {
    var chosen by androidx.compose.runtime.mutableStateOf(-1)
    val v = a.window.decorView
    OwnPages.show(a, REPORT) {
        listOf(PageItem(PageItem.TEXT, "game:$game", "", v), PageItem(PageItem.HEAD, "How does it run?", "", v)) +
            listOf("Can be played to the end", "Runs, with faults", "Starts, but can't be played", "Doesn't start").mapIndexed { i, t -> PageItem(PageItem.ROW, t, "", v).also { it.picked = i == chosen; it.act = Runnable { chosen = i } } } +
            PageItem(PageItem.BUTTON, SEND, "", v).also { it.enabled = chosen >= 0; it.act = Runnable { if (chosen >= 0) send.accept(chosen) } } +
            PageItem(PageItem.BUTTON, "Share the log", "", v).also { it.act = log }
    }
}
