package app.hearth.skewer

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.fireSeg
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Skewer's logo on a 48 x 48 grid: three pieces on a skewer over the flame of the Hearth family. In the splash the flame
// catches, the skewer slides in from the left and turns over the fire, and rests as the logo.

private val FLAME: Path = PathParser().parsePathString(
    "M24,37c-4.4,0 -7,-2.8 -7,-6.4c0,-3 2,-5 3.7,-7c0.6,1.6 1.5,2.4 2.5,3c0,-3.2 1.6,-6.4 4,-8.6c0.4,4 4.8,6.2 4.8,12.2c0,3.8 -3,6.8 -8,6.8z",
).toPath()
private val FLAME_CUT: Path = PathParser().parsePathString(
    "M24,37c-2.2,0 -3.6,-1.4 -3.6,-3.2c0,-1.9 1.4,-3 2.2,-4.2c0.5,0.9 1.2,1.3 1.7,1.7c0.4,-1.4 1.3,-2.4 2,-3.3c0.9,2 1.3,3.2 1.3,4.8c0,2.4 -1.8,4.2 -3.6,4.2z",
).toPath()

private const val ROD_Y = 12.5f
private const val BALL = 5.9f

// the upper part of the round piece, with a lower edge that follows its shape
private val BALL_SHADOW: Path = Path().apply {
    arcTo(Rect(26f - BALL, ROD_Y - BALL, 26f + BALL, ROD_Y + BALL), 180f, 180f, true)
    arcTo(Rect(26f - BALL, ROD_Y - 2.4f, 26f + BALL, ROD_Y + 2.4f), 0f, -180f, false)
    close()
}

private fun easeInOut(x: Float) = if (x < 0.5f) 2f * x * x else 1f - (2f - 2f * x) * (2f - 2f * x) / 2f
private fun easeOut(x: Float) = 1f - (1f - x) * (1f - x) * (1f - x)

/** The logo at time [t] (0 to 100) of a splash in which the skewer makes [turns] full turns. From 76 on it is the resting logo. */
internal fun DrawScope.skewerLogo(pal: FirePal, t: Float, turns: Int) {
    val turn = turns * 2f * PI.toFloat() * easeInOut(fireSeg(t, 28f, 76f))
    val grow = easeOut(fireSeg(t, 1f, 16f))
    val beat = sin(turn * 2f) * 0.05f   // the fire answers each side that comes round
    scale(size.minDimension / 48f, Offset.Zero) {
        if (grow > 0f) withTransform({
            translate(-3.6f, 4.45f)
            scale(1.15f, 1.15f, Offset.Zero)
            scale(grow * (1f - beat * 0.6f), grow * (1f + beat), Offset(24f, 37f))
        }) {
            drawPath(FLAME, pal.mark)
            drawPath(FLAME_CUT, pal.markCut)
        }
        val shown = fireSeg(t, 10f, 17f)
        if (shown > 0f) withTransform({
            rotate(-14f, Offset(24f, ROD_Y))
            translate(-58f * (1f - easeOut(fireSeg(t, 10f, 30f))), 0f)
        }) { rod(pal, t, turn, shown) }
    }
}

private fun DrawScope.rod(pal: FirePal, t: Float, turn: Float, shown: Float) {
    val mark = lerp(pal.bg, pal.mark, shown)
    val dim = lerp(pal.bg, pal.markDim, shown)
    drawLine(dim, Offset(6.5f, ROD_Y), Offset(46.5f, ROD_Y), 2.8f, StrokeCap.Round)
    // the ring at the end is seen from the side while the skewer turns
    val ry = max(0.25f, 2.7f * abs(cos(turn)))
    drawOval(dim, Offset(3.6f - 2.7f, ROD_Y - ry), Size(5.4f, 2f * ry), style = Stroke(2.2f))
    val q = turn % (PI.toFloat() / 2f)
    piece(9.6f, q, mark, dim)
    ball(t, turn, mark, dim)
    piece(32.4f, q, mark, dim)
}

/** The round piece: a still shadow on top, level because the fire is below, and a slight jitter on the skewer. Both only while it turns. */
private fun DrawScope.ball(t: Float, turn: Float, mark: Color, dim: Color) {
    val loose = easeInOut(fireSeg(t, 29f, 38f)) * (1f - easeInOut(fireSeg(t, 64f, 75f)))
    val dark = easeInOut(fireSeg(t, 30f, 36f)) * (1f - easeInOut(fireSeg(t, 66f, 74f)))
    val middle = Offset(26f, ROD_Y)
    withTransform({
        translate(loose * 0.14f * sin(turn * 4.1f + 2f), loose * (0.3f * sin(turn * 3f) + 0.16f * sin(turn * 5.3f + 1f)))
        rotate(loose * 2.2f * sin(turn * 2.7f), middle)
    }) {
        drawCircle(mark, BALL, middle)
        if (dark > 0f) withTransform({ rotate(14f, middle) }) { drawPath(BALL_SHADOW, lerp(mark, dim, dark)) }
    }
}

/** A square piece [q] (0 to a quarter turn) on its way to the next side: that one comes up from below, lit by the fire, and the old one leaves over the top into shadow. */
private fun DrawScope.piece(x: Float, q: Float, mark: Color, dim: Color) {
    val c = cos(q)
    val s = sin(q)
    val h = 6.8f * (1f + 0.2f * sin(2f * q))
    val edge = h * (c - s) / (c + s)
    drawRoundRect(mark, Offset(x, ROD_Y - h), Size(10f, 2f * h), CornerRadius(3f))
    val high = h + edge
    if (high < 0.05f) return
    val u = min(3f, high)
    val b = (3f - (h - edge)).coerceIn(0f, 3f)
    val top = ROD_Y - h
    val bottom = ROD_Y + edge
    val right = x + 10f
    val side = Path().apply {
        moveTo(x + u, top)
        lineTo(right - u, top)
        quadraticTo(right, top, right, top + u)
        lineTo(right, bottom - b)
        quadraticTo(right, bottom, right - b, bottom)
        lineTo(x + b, bottom)
        quadraticTo(x, bottom, x, bottom - b)
        lineTo(x, top + u)
        quadraticTo(x, top, x + u, top)
        close()
    }
    drawPath(side, lerp(mark, dim, easeInOut(fireSeg(q, 0.05f, 0.6f))))
}
