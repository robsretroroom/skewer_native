package app.hearth.skewer.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * The game's cover in the ball of the skewer, over the kit's own drawing ([app.hearth.skewer.firelight.FireSkewerProgress], as large as this): grey while the code still waits, and in its
 * colours from below as far as the code is, like the ember in the other two pieces. The kit's logo is 48 wide, its rod lies at 12.5, turned by -14 degrees.
 */
@Composable
internal fun BallCover(cover: Bitmap, done: Float, modifier: Modifier) {
    val pal = LocalFire.current
    val b = remember(cover) { cover.asImageBitmap() }
    val grey = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    Canvas(modifier) {
        val u = size.minDimension / 48f
        val c = Offset(26f * u, 12.5f * u); val r = 5.9f * u
        rotate(-14f, Offset(24f * u, 12.5f * u)) {
            clipPath(Path().apply { addOval(Rect(c, r)) }) {
                drawCircle(pal.bg, r, c)
                picture(b, c, r, grey, 0.72f)
                if (done > 0f) clipRect(c.x - r, c.y + r - 2 * r * done.coerceAtMost(1f), c.x + r, c.y + r) { picture(b, c, r, null, 1f) }
            }
            if (done < 1f) drawCircle(if (done > 0f) pal.ember else pal.coal, r - 0.2f * u, c, style = Stroke(0.4f * u))
        }
    }
}

/** The cover fills the ball and stands upright in it. */
private fun DrawScope.picture(b: androidx.compose.ui.graphics.ImageBitmap, c: Offset, r: Float, tint: ColorFilter?, alpha: Float) = rotate(14f, c) {
    val side = minOf(b.width, b.height)
    drawImage(
        b, IntOffset((b.width - side) / 2, (b.height - side) / 2), IntSize(side, side), IntOffset((c.x - r).roundToInt(), (c.y - r).roundToInt()), IntSize((2 * r).roundToInt(), (2 * r).roundToInt()),
        alpha = alpha, colorFilter = tint, filterQuality = FilterQuality.High,
    )
}
