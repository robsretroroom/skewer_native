package app.hearth.skewer.ui

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * The cover that leaves the library when its game starts. Peanuts' LaunchLift lifts the cover of its own library; that one lies hidden under Skewer's, so
 * Skewer says where its picture is. The layer over Home and the game's own window follow the same clock and show one movement.
 */
object StartLift {
    private class Spot { var at: LayoutCoordinates? = null }
    private val spots = HashMap<String, MutableSet<Spot>>()
    /** The cover's place in the library is empty while it is on its way. */
    internal var away by mutableStateOf<String?>(null)
    private var id: String? = null
    private var from: Rect? = null

    /** A picture of [game] in the library, wherever it is. */
    internal fun Modifier.picture(game: String): Modifier = composed {
        val s = remember(game) { Spot() }
        androidx.compose.runtime.DisposableEffect(s) { spots.getOrPut(game) { HashSet() }.add(s); onDispose { spots[game]?.remove(s) } }
        onGloballyPositioned { s.at = it }
    }

    /** The picture that belongs to what was pressed: of all this game's, the one nearest to the focus. */
    private fun place(game: String): Rect? {
        val all = spots[game]?.mapNotNull { it.at?.takeIf { c -> c.isAttached }?.boundsInRoot()?.takeIf { r -> r.width > 8 && r.height > 8 } } ?: return null
        val f = Focused.bounds?.center ?: return all.firstOrNull()
        return all.minByOrNull { (it.center - f).getDistanceSquared() }
    }

    /** LaunchLift.arm: the view the start leaves from; Skewer's own while its library shows this game. */
    @JvmStatic fun tile(a: Activity, peanuts: View?, game: String): View? {
        id = null; from = null
        val v = SkewerPages.shown(a) ?: return peanuts
        val r = place(game) ?: return peanuts
        val at = IntArray(2); v.getLocationOnScreen(at)
        id = game; from = r.translate(at[0].toFloat(), at[1].toFloat())
        return v
    }

    /** LaunchLift.go: true when Skewer's cover leaves; [f] (left, top, side, scale, corners) then says where from. */
    @JvmStatic fun leaves(f: FloatArray, density: Float): Boolean {
        val r = from ?: return false
        val side = minOf(r.width, r.height)
        f[0] = r.center.x - side / 2; f[1] = r.center.y - side / 2; f[2] = side; f[3] = 1f; f[4] = 12 * density
        away = id
        from = null
        Handler(Looper.getMainLooper()).postDelayed({ away = null }, 1700)   // the start screen covers everything by then
        return true
    }

    /** One start has one clock: the shaders' screen and the start screen after it go on with the same picture. */
    private var began: Pair<java.lang.ref.WeakReference<Activity>, Long>? = null
    internal fun since(a: Activity): Long {
        began?.let { if (it.first.get() === a) return it.second }
        return (SystemClock.uptimeMillis() - 350).also { began = java.lang.ref.WeakReference(a) to it }   // no cover flies in: it is at its place, and the skewer comes
    }
}
