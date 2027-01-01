package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import android.content.Context
import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireBackdrop
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireStatus
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireMark
import app.hearth.skewer.firelight.FireSkewerProgress

// The second screen takes no controller focus: everything on it is for a finger, so nothing shows a ring.

/** The game the controller stands on in the library, large on the second screen. */
class SecondCard(@JvmField val name: String, @JvmField val line: String, @JvmField val rows: List<Pair<String, String>>, @JvmField val note: String?, @JvmField val buttons: List<Pair<String, Runnable>>)
class SecondBuild(@JvmField val name: String, @JvmField val line: String, @JvmField val detail: String, @JvmField val percent: Int, @JvmField val steps: List<Float>, @JvmField val buttons: List<Pair<String, Runnable>>)

/** BottomPanel's two pages; what is on them changes in place. */
class SecondPages {
    private var card by mutableStateOf<SecondCard?>(null)
    private var picture by mutableStateOf<Bitmap?>(null)
    private var build by mutableStateOf<SecondBuild?>(null)
    fun card(c: SecondCard, icon: Bitmap?) { card = c; picture = icon }
    fun icon(b: Bitmap?) { picture = b }
    fun build(b: SecondBuild) { build = b }
    fun cardView(c: Context): View = skewerView(c) { card?.let { SecondCardScreen(it, picture) } }
    fun buildView(c: Context): View = skewerView(c) { build?.let { SecondBuildScreen(it) } }
}

@Composable
private fun Tap(go: () -> Unit, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.clickable(remember { MutableInteractionSource() }, null) { FireSounds.play(FireSound.Select); go() }, content = content)

@Composable
private fun SecondFrame(title: String, line: String, end: @Composable RowScope.() -> Unit = {}, foot: List<Triple<String, List<String>?, Runnable>>, main: Int, moved: () -> androidx.compose.ui.unit.IntOffset = { androidx.compose.ui.unit.IntOffset.Zero }, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalFire.current
    Box(Modifier.fillMaxSize()) {
        FireBackdrop(pal, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().offset { moved() }.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FireMark(FireApp.Skewer, pal, 34.dp, label = null)
                Column(Modifier.weight(1f)) {
                    BasicText(title, style = fireTitle(FireType.CARD_TITLE, pal.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (line.isNotBlank()) BasicText(line, style = fireText(FireType.SMALL, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                end()
                val t = clock()
                FireStatus(t.time, t.battery, pal)
            }
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
            if (foot.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                foot.forEachIndexed { i, (name, icon, run) -> Tap({ run.run() }, Modifier.weight(1f)) { Wide(name, icon, i == main) } }
            }
        }
    }
}

/** The main action, which Peanuts names first, stands at the right. */
private fun <T> mainLast(l: List<T>) = l.drop(1) + l.take(1)

/** A button as wide as its half of the screen, its words in the middle. */
@Composable
private fun Wide(name: String, icon: List<String>?, main: Boolean) {
    val pal = LocalFire.current
    val shape = RoundedCornerShape(50)
    val ink = if (main) pal.onAccent else pal.text
    Row(Modifier.fillMaxWidth().height(48.dp).clip(shape).then(if (main) Modifier.background(pal.accent) else Modifier.fireGlass(pal, shape)), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) FireIcon(icon, ink, size = 18.dp)
        BasicText(name, style = fireText(FireType.BODY, ink, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SecondCardScreen(k: SecondCard, icon: Bitmap?) {
    val pal = LocalFire.current
    SecondFrame(k.name, k.line, foot = mainLast(k.buttons).map { (n, r) -> Triple(n, if (n == "Play") FireIcons.play else null, r) }, main = k.buttons.lastIndex) {
        val rows = @Composable { m: Modifier ->
            Column(m, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                k.rows.forEach { (n, v) ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).fireGlass(pal, RoundedCornerShape(FireSpec.ROW_RADIUS)).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(n, style = fireText(FireType.BODY, pal.sub), maxLines = 1)
                        BasicText(v, Modifier.weight(1f), style = fireTitle(20.sp, pal.text).copy(textAlign = androidx.compose.ui.text.style.TextAlign.End), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                k.note?.let { BasicText(it, style = fireText(FireType.BODY, pal.sub), maxLines = 4, overflow = TextOverflow.Ellipsis) }
            }
        }
        val art = @Composable { m: Modifier -> if (icon != null) Image(icon.asImageBitmap(), null, m.clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop) else Box(m.fireGlass(pal, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { FireMark(FireApp.Skewer, pal, 72.dp, label = null) } }
        val whole = rememberScrollState()
        if (upright()) Column(Modifier.fillMaxSize().fireListFade(whole).verticalScroll(whole), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) { art(Modifier.size(220.dp)); rows(Modifier.fillMaxWidth()) }
        else Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) { art(Modifier.weight(0.8f, fill = false).widthIn(max = 280.dp).aspectRatio(1f)); rows(Modifier.weight(1f).fillMaxHeight()) }
    }
}

@Composable
fun SecondBuildScreen(b: SecondBuild) {
    val pal = LocalFire.current
    SecondFrame(b.name, b.line, foot = mainLast(b.buttons).map { (n, r) -> Triple(n, null, r) }, main = b.buttons.lastIndex) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1.2f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                if (pal.warmth > 0f && b.percent >= 0) Canvas(Modifier.fillMaxSize()) { drawRect(androidx.compose.ui.graphics.Brush.radialGradient(0f to pal.ember.copy(alpha = 0.28f), 0.6f to pal.ember.copy(alpha = 0.07f), 1f to androidx.compose.ui.graphics.Color.Transparent, center = Offset(size.width / 2, size.height * 0.56f), radius = size.minDimension * 0.52f)) }
                FireSkewerProgress(b.steps, pal, Modifier.fillMaxHeight().widthIn(max = 280.dp).aspectRatio(1f), 0f, null) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (b.percent >= 0) BasicText("${b.percent}%", style = fireTitle(54.sp, pal.text))
                BasicText(b.detail, style = fireText(FireType.BODY, pal.sub), maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** What the game's second screen asks the game (StatsView, GameControls). */
interface SecondHost {
    /** 0 the console mode, 1 the frame rate limit: Peanuts' own choice opens over this page. */
    fun choose(what: Int)
    fun mode(): String?
    fun limit(): String?
    fun mods(): String?
    fun menu(tab: String)
    fun picture(done: java.util.function.Consumer<Boolean>)
    fun paused(): Int
    fun pause(on: Boolean)
    fun swap(): Boolean
}

/** The numbers of the running game, set four times a second by StatsView while the page is lit. */
class SecondNumbers {
    var name by mutableStateOf("")
    var line by mutableStateOf("")
    var fps by mutableStateOf(Float.NaN)
    var low by mutableStateOf(Float.NaN)
    var chip by mutableStateOf(-1)
    /** What the graph draws, in ms: the newest frames ([live]), or the slowest frame of each quarter second for the last 30 seconds. */
    var frames by mutableStateOf(FloatArray(0))
    var live by mutableStateOf(false)
        private set
    private var black by mutableStateOf(false)
    /** Moved a little every half minute, against burn-in; in pixels. */
    internal var moved by mutableStateOf(androidx.compose.ui.unit.IntOffset.Zero)
        private set
    private val past = ArrayDeque<Float>()
    fun look(black: Boolean, live: Boolean) { this.black = black; this.live = live }
    fun shift(x: Int, y: Int) { moved = androidx.compose.ui.unit.IntOffset(x, y) }
    /** Four times a second: the newest frame times; [fresh]: the game shows new ones. */
    fun graph(newest: FloatArray, fresh: Boolean) {
        if (fresh) {
            var sum = 0f; var worst = 0f; var i = newest.size - 1
            while (i >= 0 && sum < 250f) { sum += newest[i]; worst = maxOf(worst, newest[i]); i-- }
            past.addLast(worst)
            while (past.size > PAST) past.removeFirst()
        }
        frames = if (live) newest else past.toFloatArray()
    }
    companion object { const val PAST = 120; const val NEWEST = 240 }
    /** What a frame may take at the game's own rate. */
    var aim by mutableStateOf(Float.NaN)
    fun set(fps: Float, low: Float, aim: Float) { this.fps = fps; this.low = low; this.aim = aim }
    fun view(c: Context, h: SecondHost): View = skewerView(c) { if (black) androidx.compose.runtime.CompositionLocalProvider(LocalFire provides app.hearth.skewer.SkewerLook.blackPal(c)) { SecondGameScreen(this, h) } else SecondGameScreen(this, h) }
}

@Composable
fun SecondGameScreen(n: SecondNumbers, h: SecondHost) {
    val pal = LocalFire.current
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(1000); tick++ } }
    var took by remember { mutableStateOf<String?>(null) }
    var swapped by remember { mutableStateOf(false) }
    val paused = remember(tick) { h.paused() }
    val foot = listOfNotNull(
        Triple(if (swapped) "From the next start" else "Swap screens", SkewerIcons.screens as List<String>?, Runnable { h.swap(); swapped = !swapped }),
        if (paused < 0) null else Triple(if (paused == 1) "Resume" else "Pause", if (paused == 1) FireIcons.play else FireIcons.pause, Runnable { h.pause(paused != 1); tick++ }),
    )
    SecondFrame(n.name, n.line, foot = foot, main = foot.lastIndex, moved = { n.moved }) {
        val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            fun f(v: Float, unit: String) = if (v.isNaN()) "\u2014" else "${Math.round(v)}$unit"
            for ((name, v) in listOf("Frame rate" to f(n.fps, " fps"), "1% low" to f(n.low, " fps"), "Chip" to if (n.chip < 0) "\u2014" else "${n.chip} \u00B0C")) Column(Modifier.weight(1f).fireGlass(pal, shape).padding(horizontal = 14.dp, vertical = 9.dp)) {
                BasicText(name, style = fireText(FireType.SMALL, pal.sub), maxLines = 1)
                BasicText(v, style = fireTitle(25.sp, pal.text), maxLines = 1)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().fireGlass(pal, shape).padding(horizontal = 14.dp, vertical = 9.dp)) {
            BasicText(if (n.live) "Frame time, live" else "Frame time, last 30 seconds", style = fireText(FireType.SMALL, pal.sub), maxLines = 1)
            Canvas(Modifier.fillMaxSize().padding(vertical = 6.dp)) {
                val a = n.frames
                if (a.size > 1) {
                    val top = maxOf(if (n.aim.isNaN()) 0f else n.aim * 2f, 20f)
                    val p = Path()
                    val all = maxOf(a.size, if (n.live) SecondNumbers.NEWEST else SecondNumbers.PAST)   // the newest at the right end; it fills from there
                    for (i in a.indices) { val x = size.width * (all - a.size + i) / (all - 1); val y = size.height * (1f - (a[i] / top).coerceIn(0f, 1f)); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
                    if (!n.aim.isNaN()) { val y = size.height * (1f - n.aim / top); drawLine(pal.line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx()) }
                    drawPath(p, pal.accent, style = Stroke(1.6.dp.toPx()))
                }
            }
        }
        class Quick(val icon: List<String>, val name: String, val line: String?, val go: () -> Unit)
        val quick = remember(tick, took) {
            listOfNotNull(
                h.mode()?.let { Quick(SkewerIcons.screens, "Console mode", it) { h.choose(0) } }, h.limit()?.let { Quick(SkewerIcons.gauge, "Limit", it) { h.choose(1) } },
                Quick(FireIcons.layers, "Mods and cheats", h.mods() ?: "Opens in the quick menu") { h.menu("Mods and cheats") },
                Quick(FireIcons.camera, "Screenshot", took ?: "Goes to Pictures, Skewer") { took = "Saving"; h.picture { ok -> took = if (ok) "Saved" else "It could not be saved" } },
            )
        }
        val cols = if (LocalConfiguration.current.screenWidthDp >= 420) 2 else 1
        quick.chunked(cols).forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                r.forEach { q ->
                    Tap(q.go, Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth().height(54.dp).fireGlass(pal, shape).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            FireIcon(q.icon, pal.text, size = 18.dp)
                            Column { BasicText(q.name, style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold), maxLines = 1); if (q.line != null) BasicText(q.line, style = fireText(FireType.SMALL, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
                if (r.size < cols) Box(Modifier.weight(1f))
            }
        }
    }
}
