package app.hearth.skewer.ui

import android.view.View
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.fireSkewerMark
import dev.peanuts.controllers.SkewerPads
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** How far the drawing leans: as the device lies in the hand, and tipped forward so the shoulder buttons show. */
internal const val PAD_LEAN = 30f
internal const val PAD_SHOULDERS = 62f

private class P3(val x: Float, val y: Float, val z: Float = 0f)

private class Shell(back: Pair<Long, Long>, body: Long, edge: Long, shoulderSide: Long, shoulderTop: Long, side: Long, cap: Long, socket: Long, stickRim: Long, stickTop: Long, stickDip: Long, own: (Color) -> Color) {
    val back = (0..8).map { own(lerp(Color(back.first), Color(back.second), it / 8f)) }
    val body = own(Color(body)); val edge = own(Color(edge)); val shoulderSide = own(Color(shoulderSide)); val shoulderTop = own(Color(shoulderTop))
    val side = own(Color(side)); val cap = own(Color(cap)); val socket = own(Color(socket)); val stickRim = own(Color(stickRim)); val stickTop = own(Color(stickTop)); val stickDip = own(Color(stickDip))
    companion object {
        fun dark(own: (Color) -> Color) = Shell(0xFF1C1611 to 0xFF3E352D, 0xFF352D26, 0xFF524A41, 0xFF0E0906, 0xFF554D44, 0xFF0E0906, 0xFF211A14, 0xFF0E0805, 0xFF1A130F, 0xFF463E36, 0xFF39312A, own)
        fun light(own: (Color) -> Color) = Shell(0xFF9E948A to 0xFFD0C7BC, 0xFFE4DBD0, 0xFFB9AFA4, 0xFF9E948A, 0xFFF3EDE5, 0xFF1C1611, 0xFF3A322B, 0xFFC5BBAF, 0xFF2D251F, 0xFF574D44, 0xFF494038, own)
    }
}

/**
 * The handheld of Ember's tour (ember_keyboard, Handheld.kt), the same shapes in Skewer's browns: a slim device of no particular make, 440 units wide, that
 * leans towards the player. Every button is a part of its own here, a stick moves as the player moves it, and Skewer's mark is on its screen.
 */
private class Handheld(pitch: Float, private val pal: FirePal) {
    private fun own(c: Color) = if (pal.neutral) pal.tint(c) else c   // grey with Flare
    private val sh = if (pal.mode == app.hearth.skewer.firelight.FireMode.Light) Shell.light(::own) else Shell.dark(::own)
    private val s = sin(pitch * PI / 180).toFloat()
    private val c = cos(pitch * PI / 180).toFloat()
    private fun size(y: Float, z: Float) = 950f / (950f - (-y * s + z * c))
    private fun at(x: Float, y: Float, z: Float = 0f): Offset = size(y, z).let { q -> Offset(235f + x * q, 115f + (y * c + z * s) * q) }

    private fun path(points: List<P3>) = Path().apply { points.forEachIndexed { i, p -> at(p.x, p.y, p.z).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }; close() }
    private fun round(x0: Float, y0: Float, x1: Float, y1: Float, r: Float, z: Float = 0f, n: Int = 5): List<P3> =
        listOf(Triple(x1 - r, y0 + r, -90), Triple(x1 - r, y1 - r, 0), Triple(x0 + r, y1 - r, 90), Triple(x0 + r, y0 + r, 180)).flatMap { (x, y, a) -> (0..n).map { i -> ((a + 90f * i / n) * PI / 180).let { P3(x + r * cos(it).toFloat(), y + r * sin(it).toFloat(), z) } } }
    private fun circle(x: Float, y: Float, r: Float, z: Float = 0f) = (0 until 24).map { i -> (i * PI / 12).let { P3(x + r * cos(it).toFloat(), y + r * sin(it).toFloat(), z) } }
    private fun DrawScope.fill(points: List<P3>, color: Color, edge: Color? = null) { val p = path(points); drawPath(p, color); if (edge != null) drawPath(p, edge, style = Stroke(1.2f)) }

    /** A button: its side, then its top. A lit side is the accent with a shadow over it; [glow] is how lit. */
    private fun DrawScope.raised(height: Int, glow: Float, shape: (Float) -> List<P3>) {
        for (z in 0 until height step 2) fill(shape(z.toFloat()), lerp(sh.side, lerp(pal.accent, Color.Black, 0.4f), glow))
        fill(shape(height.toFloat()), lerp(sh.cap, pal.accent, glow))
    }

    fun draw(scope: DrawScope, glow: (String) -> Float, sticks: FloatArray, arrow: String?) = with(scope) {
        for (i in 0..8) fill(round(-220f, -88f, 220f, 88f, 42f, -32f + 4 * i), sh.back[i])
        shoulder(glow("zl"), -200f, -130f, -40f, -19f, -95f)
        shoulder(glow("zr"), 130f, 200f, -40f, -19f, -95f)
        shoulder(glow("l"), -208f, -112f, -16f, -3f, -92f)
        shoulder(glow("r"), 112f, 208f, -16f, -3f, -92f)
        fill(round(-220f, -88f, 220f, 88f, 42f), sh.body, sh.edge)
        fill(round(-128f, -78f, 128f, 78f, 9f), own(Color(0xFF040201)))
        fill(round(-122f, -72f, 122f, 72f, 4f), pal.bg)
        val m = at(0f, 0f)
        withTransform({ translate(m.x, m.y); scale(1f, 0.35f + 0.65f * c, Offset.Zero); translate(-32f, -32f); scale(64f / size.minDimension, 64f / size.minDimension, Offset.Zero) }) { fireSkewerMark(pal) }
        // the D-pad: one piece, of which each arm lights for itself
        val cross = listOf(-7 to -22, 7 to -22, 7 to -7, 22 to -7, 22 to 7, 7 to 7, 7 to 22, -7 to 22, -7 to 7, -22 to 7, -22 to -7, -7 to -7)
        raised(6, 0f) { z -> cross.map { (x, y) -> P3(-174f + x, -38f + y, z) } }
        for ((part, r) in listOf("dup" to floatArrayOf(-7f, -22f, 7f, -7f), "ddown" to floatArrayOf(-7f, 7f, 7f, 22f), "dleft" to floatArrayOf(-22f, -7f, -7f, 7f), "dright" to floatArrayOf(7f, -7f, 22f, 7f))) {
            val g = glow(part)
            if (g > 0f) fill(listOf(P3(r[0], r[1]), P3(r[2], r[1]), P3(r[2], r[3]), P3(r[0], r[3])).map { P3(-174f + it.x, -38f + it.y, 6f) }, pal.accent.copy(alpha = g))
        }
        stick(-174f, glow("ls"), sticks[0], sticks[1], arrow?.takeIf { it.startsWith("ls-") })
        stick(174f, glow("rs"), sticks[2], sticks[3], arrow?.takeIf { it.startsWith("rs-") })
        for ((part, dx, dy) in listOf(Triple("north", 0f, -21f), Triple("west", -21f, 0f), Triple("east", 21f, 0f), Triple("south", 0f, 21f))) raised(6, glow(part)) { z -> circle(174f + dx, -38f + dy, 11.5f, z) }
        for ((x, part) in listOf(-149f to "minus", 149f to "plus")) raised(4, glow(part)) { z -> round(x - 9, 70f, x + 9, 77f, 3.5f, z) }
    }

    private fun DrawScope.shoulder(glow: Float, x0: Float, x1: Float, z0: Float, z1: Float, top: Float) {
        for (i in 0..7) {
            val y = -58f + (top + 58f) * i / 7
            val shape = round(x0, z0, x1, z1, 6.5f).map { P3(it.x, y, it.y) }
            fill(shape, if (i == 7) lerp(sh.shoulderTop, pal.accent, glow) else lerp(sh.shoulderSide, lerp(pal.accent, Color.Black, 0.4f), glow))
        }
    }

    private fun DrawScope.stick(x: Float, glow: Float, dx: Float, dy: Float, arrow: String?) {
        fill(circle(x, 36f, 23f), sh.socket)
        val cx = x + dx * 6; val cy = 36f + dy * 6
        for (z in 0 until 10 step 2) fill(circle(x + dx * 6 * z / 10, 36f + dy * 6 * z / 10, 11f, z.toFloat()), sh.side)
        for (z in listOf(10f, 12f)) fill(circle(cx, cy, 16f, z), lerp(sh.stickRim, lerp(pal.accent, Color.Black, 0.4f), glow))
        fill(circle(cx, cy, 16f, 14f), lerp(sh.stickTop, pal.accent, glow))
        fill(circle(cx, cy, 11f, 14f), lerp(sh.stickDip, lerp(pal.accent, Color.Black, 0.14f), glow))
        if (arrow != null) {
            val right = arrow.endsWith("right"); val left = arrow.endsWith("left"); val up = arrow.endsWith("up")
            fun turn(a: Float, b: Float) = when { right -> P3(x + a, 36f + b, 14f); left -> P3(x - a, 36f + b, 14f); up -> P3(x + b, 36f - a, 14f); else -> P3(x + b, 36f + a, 14f) }
            fill(listOf(turn(40f, 0f), turn(27f, -9f), turn(27f, 9f)), pal.accent)
        }
    }
}

/** The handheld with what [lit] says pressed and [pulse] breathing: the one to press. */
@Composable
internal fun HandheldPicture(modifier: Modifier, lit: Set<String> = emptySet(), pulse: String? = null, lean: Float = PAD_LEAN, sticks: FloatArray = FloatArray(4)) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val wave = if (pulse != null && anim) rememberInfiniteTransition(label = "pad").animateFloat(0.55f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "wave").let { w -> remember(w) { androidx.compose.runtime.derivedStateOf { (w.value * 12).toInt() / 12f } } }.value else 1f   // in steps: the device is many shapes to draw
    val shown by androidx.compose.animation.core.animateFloatAsState(lean, tween(if (anim) 260 else 0), label = "lean")
    // some hundred shapes: each picture is drawn once and kept, so the breathing light costs nothing
    val drawn = remember(pal, lit, pulse, shown, sticks.toList()) { HashMap<Float, androidx.compose.ui.graphics.ImageBitmap>() }
    Canvas(modifier.aspectRatio(470f / 216f).semantics { contentDescription = "A handheld; what is lit is pressed" }) {
        if (size.width < 2f || size.height < 2f) return@Canvas
        val image = drawn.getOrPut(wave) {
            val b = androidx.compose.ui.graphics.ImageBitmap(size.width.toInt(), size.height.toInt())
            androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(b), size) {
                val k = size.width / 470f
                scale(k, k, Offset.Zero) { Handheld(shown, pal).draw(this, { p -> if (p in lit) 1f else if (p == pulse) wave else 0f }, sticks, pulse?.takeIf { '-' in it }) }
            }
            b
        }
        drawImage(image)
    }
}

/** Whether the handheld stands beside the sixteen buttons of "Button mapping": not on 4:3, on a square screen or on a phone held upright, where the rows have its room. */
fun padBeside(wide: Int, high: Int): Boolean = wide >= high * 1.4f
/** The handheld in "Button mapping" over a game, whatever controller is used: lit as Peanuts' own [v] would be, which nobody sees. */
fun padView(a: android.app.Activity, v: View): View = skewerView(a) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().padding(horizontal = 10.dp), contentAlignment = Alignment.Center) { PadPicture(v, Modifier.fillMaxWidth(), always = true) {} }
}.also { it.isFocusable = false; (it as? android.view.ViewGroup)?.descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS }

/** The controller of Peanuts' hidden [v] as it is now: the built-in or an unknown one as the handheld, the others as Peanuts draws them, but for a page that [always] shows the handheld. */
@Composable
internal fun PadPicture(v: View, modifier: Modifier, always: Boolean = false, fallback: @Composable () -> Unit) {
    var l by remember(v) { mutableStateOf(SkewerPads.look(v)) }
    LaunchedEffect(v) { while (true) { delay(33); val n = SkewerPads.look(v); if (n.lit != l.lit || n.pulse != l.pulse || n.own != l.own || n.shoulders != l.shoulders || n.lx != l.lx || n.ly != l.ly || n.rx != l.rx || n.ry != l.ry) l = n } }
    if (!l.own && !always) fallback()
    else HandheldPicture(modifier, l.lit, l.pulse, if (l.shoulders) PAD_SHOULDERS else PAD_LEAN, floatArrayOf(l.lx, l.ly, l.rx, l.ry))
}
