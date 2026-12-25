package app.hearth.skewer.ui

import android.app.Activity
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
import app.hearth.skewer.firelight.FireBottomBar
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireStateScreen
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelightextra.fireSkewerMarkWithFlame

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
            cb[1], KeyEvent.KEYCODE_BACK -> if (go) close?.run()
            KeyEvent.KEYCODE_BUTTON_X -> if (go) play()
        }
        return true
    }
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

@Composable
fun StartingScreen(s: Starting) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {}) {
        FireBackdrop(pal, Modifier.fillMaxSize())
        Column {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val why = s.stopped
                if (why != null) FireStateScreen("${s.name.ifEmpty { "The game" }} stopped", why, pal, mark = { ColdEmber() }) {
                    s.buttons.forEachIndexed { i, (name, run) -> Box(Modifier.clickable(remember { MutableInteractionSource() }, null) { run.run() }) { FireButton(name, pal, s.at == i, animate = anim) } }
                } else Column(Modifier.padding(24.dp).widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // the flame breathes on the clock, which is the same in Home's process and the game's: the two windows show one picture
                    var t by remember { mutableStateOf(0L) }
                    if (anim) androidx.compose.runtime.LaunchedEffect(Unit) { while (true) withFrameMillis { t = android.os.SystemClock.uptimeMillis() } }
                    Canvas(Modifier.size(76.dp)) { fireSkewerMarkWithFlame(pal, if (anim) 0.94f + 0.06f * kotlin.math.sin(t % 2600L / 2600f * 6.2832f) else 1f) }
                    BasicText("Starting", style = fireText(14.sp, pal.sub))
                    if (s.name.isNotEmpty()) BasicText(s.name, style = fireTitle(30.sp, pal.text).copy(textAlign = TextAlign.Center), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    s.shaders?.let { (done, all) ->
                        FireBarTrack(done / all.coerceAtLeast(1).toFloat(), pal, pal.text.copy(alpha = 0.16f), Modifier.padding(top = 10.dp).width(220.dp))
                        BasicText(s.note ?: String.format(java.util.Locale.US, "Preparing shaders, %,d of %,d", done, all), style = fireText(13.sp, pal.sub).copy(textAlign = TextAlign.Center))
                        BasicText("Only once for each graphics driver", style = fireText(13.sp, pal.sub, FontWeight.Normal))
                    }
                }
            }
            val play = s.skip
            val close = s.close
            if (s.stopped != null) FireBottomBar(pal, listOf(FireHint("A", s.buttons.getOrNull(s.at)?.first ?: "Select", onClick = { s.buttons.getOrNull(s.at)?.second?.run() }), FireHint("B", "Library", onClick = { close?.run() })), side = side())
            else if (s.shaders != null) FireBottomBar(pal, listOfNotNull(if (play != null && s.note == null) FireHint("X", "Play now", onClick = { s.play() }) else null, FireHint("B", "Close", onClick = { close?.run() })), side = side())
        }
    }
}
