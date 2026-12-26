package app.hearth.skewer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.hearth.skewer.firelight.FireDownloading
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireType
import app.hearth.skewer.firelight.fireText

/**
 * Downloads as in every Firelight app (the guide, "A download looks the same in every app"): Peanuts says a name, a text and a bar one after the other, here they are one. A bar that is no
 * download (kits that are counted, a build, a check) stays the kit's plain line.
 */
internal fun downloads(all: List<PageItem>): List<PageItem> {
    val out = ArrayList<PageItem>()
    var i = 0
    while (i < all.size) {
        val x = all[i]
        if (x.kind != PageItem.PROGRESS) { out += x; i++; continue }
        fun bar(title: String, line: String) { out += PageItem(PageItem.PROGRESS, title, line, x.view).also { it.at = x.at; it.does = false } }
        val before = out.lastOrNull(); val after = all.getOrNull(i + 1)
        val name = out.indexOfLast { it.kind == PageItem.HEAD }
        val own = if (name >= 0) out[name].title else ""
        val next = dev.peanuts.ui.SkewerBridge.update()
        if (next != null && (own.startsWith("Downloading ") || own == "Paused")) {
            // Skewer's own update: the percentage stands at the right, no longer among the words
            for (k in out.lastIndex downTo name) if (k == name || Regex("[0-9]+%").matches(out[k].title)) out.removeAt(k)
            val rest = out.subList(name.coerceAtMost(out.size), out.size).toList(); while (out.size > name) out.removeAt(out.lastIndex)
            bar(next, if (own == "Paused") "Paused" else "Downloading from GitHub")
            out += rest
            if (after?.kind == PageItem.TEXT) { out += PageItem(PageItem.TEXT, after.title.replaceFirst(Regex("^[0-9]+%, "), ""), "", after.view); i++ }
        } else if (before?.kind == PageItem.TEXT && before.title.startsWith("Downloading")) {
            out.removeAt(out.lastIndex)
            val what = out.lastOrNull()?.takeIf { it.kind == PageItem.TEXT }
            if (what != null) out.removeAt(out.lastIndex)
            bar(what?.title ?: "Downloading", if (what == null) before.title.removePrefix("Downloading").trimStart(',', ' ') else before.title)
        } else if (before?.kind == PageItem.BUTTON && after?.kind == PageItem.TEXT && Regex(".+ of .+ [KMG]B").matches(after.title)) {
            // a driver: its name, its button, the bar and "3.1 MB of 12 MB"
            val at = out.indexOfLast { it.kind != PageItem.BUTTON }
            val row = out.getOrNull(at)
            if (row != null && (row.kind == PageItem.TEXT || row.kind == PageItem.ROW)) { bar("Downloading", after.title); i++ } else out += x
        } else out += x
        i++
    }
    return out
}

/** A bar of a page: a download with its name, its line and its percentage, else only the kit's line. */
@Composable
internal fun Progress(x: PageItem) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val at = x.at.takeIf { it >= 0 }
    if (x.title.isEmpty()) { FireLoadingLine(pal, Modifier.padding(horizontal = 18.dp, vertical = 12.dp), progress = at, animate = anim); return }
    FireDownloading(at, pal, false, Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 9.dp), anim) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(x.title, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (x.line.isNotEmpty()) BasicText(x.line, style = fireText(FireType.SMALL, pal.sub), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
