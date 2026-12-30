package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireGameCardSpec
import app.hearth.skewer.firelight.FireType
import android.app.Activity
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireMark
import app.hearth.skewer.firelight.fireFlame
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireBackdrop
import app.hearth.skewer.firelight.FireBarTrack
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireStateScreen
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle

/** What shows over a game until it runs, and when it stopped: Skewer's logo in the fire instead of Peanuts' cover with the peanut. */
class Starting(val name: String) {
    /** The shaders prepared so far and all of them; null: nothing is counted. */
    var shaders by mutableStateOf<Pair<Int, Int>?>(null)
    var note by mutableStateOf<String?>(null)
    /** Set when the game stopped: the line, and the buttons with their names. */
    var stopped by mutableStateOf<String?>(null)
    var buttons by mutableStateOf<List<Pair<String, Runnable>>>(emptyList())
    var at by mutableStateOf(0)
    var skip: Runnable? = null
    var close: Runnable? = null
    private var pressed = 0

    internal var cover: Bitmap? = null
    /** Where the logo stands in Hearth's picture. */
    internal var mark by mutableStateOf(Rect.Zero)
    /** The start's clock (uptimeMillis, the same in Home's process and the game's) and where the cover comes from: left, top, side, corners, screen. */
    private var began = 0L
    internal var lift: FloatArray? = null
    /** Home's layer: the library is still under it, so the ground comes in. */
    internal var home = false

    /** Set when Hearth started the game: its name and colours there. */
    internal var look: FromHearth? = null
    /** Hearth's picture turns into this one, instead of a cover leaving the library or coming by itself ([Handover]). */
    internal var hand = false
    private var line: Handover.Line? = null
    /** Set when Roost started the game: its card stands here instead of Skewer's picture, exactly as Roost left it. */
    internal var roost: FromRoost? = null
    /** How long this screen takes to fade over the game that shows; [own]: Skewer's own time. */
    fun fade(own: Int): Int = if (roost != null) FireGameCardSpec.FADE_MS else own
    private var waits: (() -> Unit)? = null
    /** On the game's own screen, after a start from Roost: tells Roost that the card stands there. */
    private var tells: (() -> Unit)? = null
    internal val title: String get() = look?.title?.ifBlank { null } ?: name

    fun from(a: Activity, icon: Bitmap?, at: Long, lift: FloatArray?, home: Boolean) {
        cover = icon; this.lift = lift; this.home = home
        began = if (at > 0) at else StartLift.since(a)
        look = if (home) null else Handover.look(a.intent)
        roost = if (look == null) null else FromRoost.given(a.intent)
        tells = if (roost != null && a.javaClass.simpleName != "FrontendLaunch") ({ Handover.shows(a, a.intent) }) else null   // the launcher's screen only hands on
        val t = Handover.at(a.intent)
        if (look != null && t > 0) { hand = true; began = t; this.lift = null; line = Handover.Line(a.intent) }
        now = this
    }

    /** The handover's first screen: its clock starts with its first picture, and [first] with it. */
    internal fun waits(first: () -> Unit) { hand = true; began = 0; waits = first }
    internal fun began(at: Long) { began = at }
    /** Whether the start takes long enough for a line under Roost's card. */
    @Composable internal fun late(): Boolean {
        var late by remember { mutableStateOf(at0?.let { it * 1000 >= FireGameCardSpec.NOTE_MS } ?: false) }
        LaunchedEffect(Unit) { if (at0 == null) { kotlinx.coroutines.delay((FireGameCardSpec.NOTE_MS - (seconds() * 1000).toLong()).coerceAtLeast(0)); late = true } }
        return late
    }
    private fun seconds() = if (began == 0L) 0f else (SystemClock.uptimeMillis() - began) / 1000f
    /** Once a frame while the skewer has not landed yet: whether this screen still shows in full. */
    private fun watch(v: View, t: Float) {
        val l = line ?: return
        if (t > 1.6f) return
        if (stopped != null || generateSequence(v.parent as? View) { it.parent as? View }.any { it.alpha < 1f || it.visibility != View.VISIBLE }) l.over() else l.shown()
    }

    /** Seconds since the start; without animations the end of the movement. */
    @Composable internal fun time(anim: Boolean): State<Float> {
        val t = remember { mutableStateOf(at0 ?: if (anim) seconds() else END) }
        val v = androidx.compose.ui.platform.LocalView.current
        LaunchedEffect(Unit) {   // the first picture is drawn by the second frame
            if (waits == null && tells == null) return@LaunchedEffect
            repeat(2) { withFrameMillis { } }
            val first = waits; val tell = tells; waits = null; tells = null
            first?.invoke(); tell?.invoke()
        }
        if (anim && at0 == null) LaunchedEffect(Unit) { while (true) withFrameMillis { t.value = seconds(); watch(v, t.value) } }
        return t
    }
    /** A picture of one moment. */
    internal var at0: Float? = null
    companion object {
        const val END = 60f
        /** This process's newest: the second screen's bar shows its count. */
        internal var now by mutableStateOf<Starting?>(null)
    }

    fun view(a: Activity): View = skewerView(a) { StartingScreen(this) }
    fun count(done: Int, all: Int) { if (note == null) shaders = done to all }

    /** The controller while this covers the game: the game's window gives no view the focus. [cb]: this controller's A and B. */
    fun key(e: KeyEvent, cb: IntArray): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0
        val go = e.action == KeyEvent.ACTION_UP && pressed == e.keyCode   // not the release of a press the game had
        if (down) pressed = e.keyCode else if (e.action == KeyEvent.ACTION_UP) pressed = 0
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (down && at > 0) { at--; FireSounds.play(FireSound.Move) }
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (down && at < buttons.lastIndex) { at++; FireSounds.play(FireSound.Move) }
            cb[0], KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> if (go) buttons.getOrNull(at)?.second?.run()
            cb[1], KeyEvent.KEYCODE_BACK -> if (go) leave()
            KeyEvent.KEYCODE_BUTTON_X -> if (go) play()
        }
        return true
    }
    /** B: the start is given up. */
    fun leave() { line?.over(); close?.run() }
    fun play() { val s = skip ?: return; skip = null; note = "Finishing the shader in progress, then the game starts"; s.run() }
}

/** An ember that went out: a dark coal with a last warm core. */
@Composable
private fun ColdEmber() {
    val pal = LocalFire.current
    Canvas(Modifier.size(50.dp)) {
        fun shape(vararg p: Float) = androidx.compose.ui.graphics.Path().apply { for (i in p.indices step 2) if (i == 0) moveTo(p[0] * size.width, p[1] * size.height) else lineTo(p[i] * size.width, p[i + 1] * size.height); close() }
        drawCircle(pal.emberGlow.copy(alpha = 0.16f))
        drawPath(shape(.36f, .24f, .60f, .17f, .87f, .42f, .80f, .80f, .46f, .90f, .16f, .57f), pal.coal)
        drawPath(shape(.46f, .39f, .62f, .43f, .68f, .61f, .52f, .73f, .31f, .57f), pal.ember.copy(alpha = 0.8f))
    }
}

private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun smooth(t: Float, a: Float, b: Float): Float { val x = seg(t, a, b); return x * x * (3 - 2 * x) }
private fun out(t: Float, a: Float, b: Float): Float { val x = 1 - seg(t, a, b); return 1 - x * x * x }
/** A little too far, then back. */
private fun swing(t: Float, a: Float, b: Float): Float { val x = seg(t, a, b) - 1; return 1 + 2.4f * x * x * x + 1.4f * x * x }

private const val BALL = 125f
private const val FLAME_END = 225f

/** How large the picture is on a low screen, and where its top is; the words follow 19 below it. */
private fun stage(h: Float): Pair<Float, Float> { val k = ((h - 223) / 244).coerceIn(0.45f, 1f); return k to maxOf(8f, (h - 68 - 244 * k) / 2) }

/**
 * The game's own cover becomes the round piece of Skewer's logo: it leaves its place in the library, turns round on the way, the skewer comes through
 * from both sides and tilts, and the flame catches under it. About a second and a half; then it rocks a little over the fire until the game shows.
 */
@Composable
private fun SkewerCover(s: Starting, time: State<Float>) {
    val pal = LocalFire.current
    val image = remember(s.cover) { s.cover?.asImageBitmap() }
    val warm = if (pal.warmth > 0f) 1f else 0f
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        val still = t >= Starting.END
        val (k, top) = stage(size.height / 1.dp.toPx())
        val u = 1.dp.toPx() * k
        val rest = Offset(size.width / 2, top.dp.toPx() + BALL / 2 * u)
        val hand = s.hand
        // when the skewer comes, when it lands, when it has settled and when it rocks in full
        val comes = if (hand) 1.07f else 0.62f; val lands = if (hand) 1.45f else 1f; val settled = if (hand) 1.9f else 1.45f; val rocks = if (hand) 2.5f else 2.1f
        val side = BALL * u
        val f = s.lift?.takeIf { kotlin.math.abs(it[4] - size.width) <= 2 && kotlin.math.abs(it[5] - size.height) <= 2 }
        val go = if (f == null) 1f else smooth(t, 0f, 0.65f)
        val from = if (f == null) rest else Offset(f[0] + f[2] / 2, f[1] + f[2] / 2)
        val at = if (hand) Offset(rest.x, mix(-90 * u, rest.y, out(t, 0.6f, 1.1f))) else Offset(from.x + (rest.x - from.x) * go, from.y + (rest.y - from.y) * go - (if (f == null) 0f else 27 * u * sin(PI.toFloat() * go)))
        val d = if (f == null) side else f[2] + (side - f[2]) * go
        val hit = if (still || t < lands) 0f else exp(-(t - lands) * 9) * sin((t - lands) * 26)
        val tilt = -14 * swing(t, lands, settled) * (if (t < lands) 0f else 1f) + (if (still) 0f else 2.2f * sin((t - settled) * 2) * smooth(t, settled, rocks))
        val flame = if (hand) smooth(t, 0.3f, 0.85f) else if (t < 1.15f) 0f else swing(t, 1.15f, 1.6f)
        val lit = flame.coerceIn(0f, 1f)
        val breath = if (still) 1f else 1 + (0.05f * sin(t * 7.3f) + 0.03f * sin(t * 12.1f)) * (if (hand) seg(t, 0.3f, 0.9f) else 1f)
        val fire = Offset(rest.x, top.dp.toPx() + FLAME_END * u)
        if (lit > 0f) {
            if (warm > 0f) { val c = fire - Offset(0f, 30 * u); drawRect(Brush.radialGradient(0f to pal.ember.copy(alpha = (0.40f * lit * breath).coerceAtMost(1f)), 0.45f to pal.ember.copy(alpha = 0.12f * lit), 1f to Color.Transparent, center = c, radius = 220 * u * breath)) }
            if (!hand) withTransform({ translate(fire.x, fire.y); scale(4.2f * flame * (2 - breath) * u, 4.2f * flame * breath * u, Offset.Zero); translate(-24.6f, -37f) }) { drawPath(fireFlame, pal.mark) }
        }
        // Hearth's own flame never goes out: it leaves its arch and grows into this fire
        val dp = s.mark.width / 48   // one step of the logo's grid
        if (hand && t >= HEARTH) withTransform({
            translate(mix(s.mark.left + 24 * dp, fire.x, lit), mix(s.mark.top + 37 * dp, fire.y, lit)); scale(mix(dp, 4.2f * u, lit) * (2 - breath), mix(dp, 4.2f * u, lit) * breath, Offset.Zero); translate(-mix(24f, 24.6f, lit), -37f)
        }) { drawPath(fireFlame, pal.mark) }
        if (hand && t < 0.6f) return@Canvas
        val glow = pal.ember.copy(alpha = 0.42f * lit * warm)
        rotate(tilt, at) {
            if (t > comes) {
                val far = (1 - out(t, comes, comes + 0.43f)) * (size.width / 2 + 160 * u)
                translate(at.x - far, at.y) {
                    drawLine(pal.markDim, Offset(-141 * u, 0f), Offset(155 * u, 0f), 12.6f * u, StrokeCap.Round)
                    drawCircle(pal.markDim, 12.6f * u, Offset(-156 * u, 0f), style = Stroke(9.3f * u))
                }
                for (sg in intArrayOf(-1, 1)) translate(at.x + sg * (91.3f - 4.7f * hit) * u + sg * far, at.y) {
                    val o = Offset(-23.3f * u, -32.7f * u); val z = Size(46.6f * u, 65.4f * u); val r = CornerRadius(13.3f * u)
                    drawRoundRect(pal.mark, o, z, r)
                    if (lit > 0f) drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, glow), startY = -6.7f * u, endY = 32.7f * u), o, z, r)
                }
            }
            val q = 1 - 0.05f * hit
            withTransform({ translate(at.x, at.y); scale(q, 2 - q, Offset.Zero) }) {
                val corner = if (hand) mix(14 * u, d / 2, smooth(t, 0.65f, 1.1f)) else if (f == null) d / 2 else f[3] + (d / 2 - f[3]) * smooth(t, 0.1f, 0.6f)
                val box = Rect(-d / 2, -d / 2, d / 2, d / 2)
                val shape = Path().apply { addRoundRect(RoundRect(box, CornerRadius(corner))) }
                val shown = if (f == null && !still && !hand) smooth(t, 0.35f, 0.65f) else 1f
                clipPath(shape) {
                    if (image != null) { val m = minOf(image.width, image.height); drawImage(image, IntOffset((image.width - m) / 2, (image.height - m) / 2), IntSize(m, m), IntOffset((-d / 2).toInt(), (-d / 2).toInt()), IntSize(d.toInt() + 1, d.toInt() + 1), alpha = shown, filterQuality = FilterQuality.High) }
                    else drawRect(pal.mark, box.topLeft, box.size, alpha = shown)
                    if (lit > 0f) drawRect(Brush.verticalGradient(listOf(Color.Transparent, glow), startY = -d * 0.05f, endY = d / 2), box.topLeft, box.size)
                }
                drawPath(shape, pal.mark.copy(alpha = 0.30f * shown), style = Stroke(1.3.dp.toPx()))
            }
        }
    }
    if (s.hand) { HandWords(s, time); return }
    // the words under it
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val (k, top) = stage(maxHeight.value)
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = (top + 244 * k).dp).graphicsLayer { alpha = smooth(time.value, 1.25f, 1.65f) }, horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Starting", style = fireText(FireType.STARTING, pal.sub))
            if (s.title.isNotEmpty()) BasicText(s.title, Modifier.padding(top = 4.dp), style = fireTitle(FireType.STARTING_NAME, pal.text).copy(textAlign = TextAlign.Center), maxLines = if (upright()) 2 else 1, overflow = TextOverflow.Ellipsis)
            StartBar(s, 220.dp, 5.dp, 13, Modifier.padding(top = 12.dp))
        }
    }
}

private fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
/** Until here (seconds) the handover's picture is Hearth's own. */
private const val HEARTH = 0.3f

/** Hearth's arch and its words, laid out as FireStarting does: the arch fades, and the words slide down under the skewer with the flame. */
@Composable
private fun HandWords(s: Starting, time: State<Float>) {
    val pal = LocalFire.current
    // where the two lines stand in Hearth's picture, and how high they are
    val one = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }; val two = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val oneHigh = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }; val twoHigh = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    fun at(y: androidx.compose.runtime.MutableFloatState, h: androidx.compose.runtime.MutableFloatState) = Modifier.onGloballyPositioned { y.floatValue = it.positionInRoot().y; h.floatValue = it.size.height.toFloat() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = androidx.compose.ui.platform.LocalDensity.current.density
        val (k, top) = stage(maxHeight.value)
        val end = (top + 244 * k) * d
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(64.dp).onGloballyPositioned { s.mark = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())) }) {
                FireMark(FireApp.Hearth, pal, 64.dp, Modifier.graphicsLayer { val gone = seg(time.value, 0.35f, 0.75f); alpha = 1 - gone; scaleX = 1 - 0.1f * gone; scaleY = scaleX }, flame = 0f, label = null)
            }
            BasicText("Starting", at(one, oneHigh).graphicsLayer { translationY = (end - one.floatValue) * smooth(time.value, 0.3f, 0.85f) }, style = fireText(FireType.STARTING, pal.sub))
            BasicText(s.title, at(two, twoHigh).graphicsLayer { translationY = (end + oneHigh.floatValue + 4 * d - two.floatValue) * smooth(time.value, 0.3f, 0.85f) }, style = fireTitle(FireType.STARTING_NAME, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Box(Modifier.size(24.dp))
        }
        Box(Modifier.fillMaxWidth().graphicsLayer { translationY = end + oneHigh.floatValue + twoHigh.floatValue + 16 * d; alpha = smooth(time.value, 1.9f, 2.1f) }, contentAlignment = Alignment.TopCenter) { StartBar(s, 220.dp, 5.dp, 13) }
    }
}

private fun preparing(done: Int, all: Int) = String.format(java.util.Locale.US, "Preparing shaders, %,d of %,d", done, all)

/** The bar under the name: full to where the shaders are when they are counted, else only a moving light. */
@Composable
private fun StartBar(s: Starting?, width: Dp, height: Dp, words: Int, modifier: Modifier = Modifier) {
    val pal = LocalFire.current
    val count = s?.shaders
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (count == null) FireLoadingLine(pal, Modifier.width(width), animate = LocalAnim.current)
        else {
            FireBarTrack(count.first / count.second.coerceAtLeast(1).toFloat(), pal, pal.text.copy(alpha = 0.16f), Modifier.width(width), height = height)
            BasicText(s.note ?: preparing(count.first, count.second), Modifier.padding(top = (words / 3).dp), style = fireText(words.sp, pal.sub).copy(textAlign = TextAlign.Center))
        }
    }
}

/** The second screen while a game starts: its name and the bar, nothing else. Afterwards, when nothing else belongs there, the cover with its name. */
class SecondStart {
    private var name by mutableStateOf("")
    private var picture by mutableStateOf<Bitmap?>(null)
    var line by mutableStateOf("")
    var quiet by mutableStateOf(false)
    fun bind(n: String?, b: Bitmap?) { name = n.orEmpty(); picture = b }
    fun icon(b: Bitmap) { picture = b }
    fun view(c: android.content.Context): View = skewerView(c) { Screen() }

    @Composable internal fun Screen() {
        val pal = Starting.now?.look?.takeIf { !quiet }?.pal ?: LocalFire.current
        androidx.compose.runtime.CompositionLocalProvider(LocalFire provides pal) { Page(pal) }
    }

    @Composable private fun Page(pal: app.hearth.skewer.firelight.FirePal) {
        FireBackdrop(pal, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            val b = picture
            if (quiet && b != null) Image(b.asImageBitmap(), null, Modifier.padding(bottom = 10.dp).size(200.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
            BasicText(if (quiet) line.ifEmpty { "Now playing" } else "Starting", style = fireText(21.sp, pal.sub))
            BasicText(name, style = fireTitle(FireType.GAME_TITLE, pal.text).copy(textAlign = TextAlign.Center), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!quiet) StartBar(Starting.now, 330.dp, 8.dp, 19, Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun StartingScreen(s: Starting) {
    val look = s.look
    if (look == null) { StartingPage(s); return }
    // a start by Hearth: its colours until the game shows, and its units, counted from the whole screen with Android's text size left out
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val real = androidx.compose.ui.platform.LocalContext.current.resources.displayMetrics.density
        val unit = real * app.hearth.skewer.SkewerScale.of(constraints.maxWidth / real, constraints.maxHeight / real)
        androidx.compose.runtime.CompositionLocalProvider(LocalFire provides look.pal, androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(unit, 1f)) { StartingPage(s) }
    }
}

@Composable
private fun StartingPage(s: Starting) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {}) {
        val t = s.time(anim)
        val roost = s.roost
        if (roost != null && s.stopped == null) {   // what Skewer has to say stands under the card
            val late = s.late()
            app.hearth.skewer.firelight.FireStartingCard(s.title, roost.cover, roost.glow, pal, Modifier.fillMaxSize(), note = if (late) s.note ?: s.shaders?.let { (n, all) -> preparing(n, all) } else null, animate = anim)
            return@Box
        }
        FireBackdrop(pal, Modifier.fillMaxSize().graphicsLayer { alpha = if (s.home) smooth(t.value, 0.05f, 0.45f) else 1f })
        if (s.stopped == null) SkewerCover(s, t)
        if (s.hand && s.stopped == null) {   // first exactly what Hearth shows
            val hearths by remember { androidx.compose.runtime.derivedStateOf { t.value < HEARTH } }
            if (hearths) app.hearth.skewer.firelight.FireStarting(FireApp.Hearth, s.title, pal, Modifier.fillMaxSize())
        }
        Column {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val why = s.stopped
                if (why != null) FireStateScreen("${s.title.ifEmpty { "The game" }} stopped", why, pal, mark = { ColdEmber() }) {
                    s.buttons.forEachIndexed { i, (name, run) -> Box(Modifier.clickable(remember { MutableInteractionSource() }, null) { run.run() }) { FireButton(name, pal, s.at == i, animate = anim) } }
                }
            }
            val play = s.skip
            val close = s.close
            if (s.stopped != null) SkewerBar(pal, listOf(FireHint("A", s.buttons.getOrNull(s.at)?.first ?: "Select", onClick = { s.buttons.getOrNull(s.at)?.second?.run() }), FireHint("B", "Library", onClick = { close?.run() })), side = side())
            else if (s.shaders != null) SkewerBar(pal, listOfNotNull(if (play != null && s.note == null) FireHint("X", "Play now", onClick = { s.play() }) else null, FireHint("B", "Close", onClick = { if (close != null) s.leave() })), side = side()) {
                if (!hinted()) {
                    Tap("Close", app.hearth.skewer.firelight.FireButtonStyle.Glass, FireSound.Back) { if (close != null) s.leave() }
                    ToTheRight()
                    if (play != null && s.note == null) Tap("Play now", app.hearth.skewer.firelight.FireButtonStyle.Primary, null) { s.play() }
                }
            }
        }
    }
}
