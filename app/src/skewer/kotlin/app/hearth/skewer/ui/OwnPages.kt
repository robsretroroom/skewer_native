package app.hearth.skewer.ui

import android.app.Activity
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
            else -> return false
        }
        return true
    }

    private fun show(a: Activity, title: String, rows: () -> List<PageItem>) {
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        p = Popup(a, { PopupFacts(title, rows(), emptyList(), -1) }) { close() }
        closeNow = close
        Popups.open(p)
    }
    private var closeNow: () -> Unit = {}

    /** Every game that was played, the longest first, as long bars against the first. */
    private fun played(a: Activity): List<PageItem> {
        val v = a.window.decorView
        val all = Model.games.filter { it.playedMs > 0 }.sortedByDescending { it.playedMs }
        val sum = PageItem(PageItem.TEXT, hours(all.sumOf { it.playedMs }), "in ${all.size} ${if (all.size == 1) "game" else "games"}\nCounted on this device, for you only.", v)
        return listOf(sum) + all.map { g -> PageItem(PageItem.ROW, g.name, hours(g.playedMs), v).also { it.at = (g.playedMs / all[0].playedMs.toFloat()).coerceAtLeast(0.02f); it.picture = Model.icons[g.id]; it.act = Runnable { closeNow(); g.actions.page(null) } } }
    }
    private fun hours(ms: Long): String = if (ms < 3_600_000) "${(ms / 60_000).coerceAtLeast(1)} min" else "${Math.round(ms / 3_600_000f)} h"
}
