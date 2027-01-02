package app.hearth.skewer.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.hearth.skewer.firelight.FirePages
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.LocalFirePageWay

// How Skewer's pages use the kit's movement (FireMotion.kt): which page shows, and how deep it lies.

/** A page for [FirePages]: what tells it from the others, and how deep it lies. [still]: it is there at once (the setup, and the app's first page). */
internal class Spot(val page: Any, val depth: Int, val still: Boolean = false)

/**
 * The pages opened one over the other, for what is forward and what is back: the library is the lowest, each page lies above the one it was opened from, and one that is there already is gone back to.
 * [HIGH] apart, so a page that Back leads to without having been there ([back]) still finds its place between two.
 */
internal class Trail {
    private val pages = ArrayList<Pair<String, Int>>()
    private var now: Spot? = null
    private var leaving = 0L
    /** B, Back or the button at the top left: what comes next lies below, also if it wasn't there before (the cards, after a page of Settings that was opened from somewhere else). */
    fun back() { leaving = android.os.SystemClock.uptimeMillis() }

    fun to(page: String): Spot {
        now?.let { if (it.page == page) return it }
        val first = pages.isEmpty()
        val was = now?.page
        val at = pages.indexOfLast { it.first == page }
        when {
            page.isEmpty() && first -> return Spot(page, 0, true)   // nothing of Skewer's shows yet
            page == HOME -> { pages.clear(); pages += page to 0 }
            at >= 0 -> while (pages.size > at + 1) pages.removeAt(pages.lastIndex)
            !first && leaving != 0L && android.os.SystemClock.uptimeMillis() - leaving < 1000 -> { val top = pages.removeAt(pages.lastIndex).second; pages += page to (pages.lastOrNull()?.second ?: (top - HIGH)).let { it + (top - it) / 2 } }
            else -> pages += page to (pages.lastOrNull()?.second ?: 0) + HIGH
        }
        leaving = 0
        return Spot(page, pages.last().second, first || page == SETUP || was == SETUP).also { now = it }
    }
    companion object { const val HOME = "home"; const val SETUP = "setup"; const val HIGH = 4096 }
}

/** A text that is typed on a page of its own over a page ([TextEntry]): set in the same moment as what opens it, so the movement begins with its first picture. */
internal object Typed {
    var open by mutableStateOf(false)
    /** The same for the page behind a row ([RowsState.inside]). */
    var inside by mutableStateOf(false)
    /** How far this leads down from the page itself. */
    val deep get() = (if (inside) 1 else 0) + (if (open) 2 else 0)
}

/** Around the page that shows, once in every view that covers a screen. [arrives]: 1 for one in an activity of its own, or in the host of the windows. */
@Composable
internal fun Pages(spot: Spot, arrives: Int = 0, page: @Composable BoxScope.() -> Unit) {
    val d = LocalDensity.current
    val bottom = (if (wideHigh > 0.dp) wideHigh else FireSpec.BAR) + with(d) { WindowInsets.navigationBars.getBottom(d).toDp() }
    FirePages(spot.page, spot.depth, LocalAnim.current && !spot.still, bottom = bottom, top = stripHigh(), arrives = arrives, ground = LocalFire.current, content = page)
}

/** For a picture that belongs to the background of a page and isn't drawn by the kit's FireBackdrop: it stands still while the page comes, as that does. */
@Composable
internal fun Modifier.stands(): Modifier { val way = LocalFirePageWay.current ?: return this; return this.drawWithContent { translate(left = -way()) { this@drawWithContent.drawContent() } } }
