package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSettingValue
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import dev.peanuts.ui.SkewerChanges
import kotlinx.coroutines.launch

/** The right stick scrolls the text of a page, wherever the focus is. */
internal object Stick {
    var text: ScrollState? = null
    private var push = 0f
    private var runs = false
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val step = object : Runnable {
        override fun run() {
            val s = text
            if (push == 0f || s == null) { runs = false; return }
            s.dispatchRawDelta(push * 14f * android.content.res.Resources.getSystem().displayMetrics.density)
            main.postDelayed(this, 16)
        }
    }
    fun moves(e: MotionEvent): Boolean {
        if (text == null || !e.isFromSource(InputDevice.SOURCE_JOYSTICK) || e.actionMasked != MotionEvent.ACTION_MOVE) return false
        val y = e.getAxisValue(MotionEvent.AXIS_RZ)
        push = if (kotlin.math.abs(y) < 0.2f) 0f else y
        if (push != 0f && !runs) { runs = true; main.post(step) }
        return push != 0f
    }
}

/** While it is there the right stick scrolls [state]. */
@Composable
internal fun StickScrolls(state: ScrollState) = DisposableEffect(state) { Stick.text = state; onDispose { if (Stick.text === state) Stick.text = null } }

/** A panel that is read, not pressed: it holds the controller's focus without showing it, and up and down scroll [state]. At its end the focus may go on. */
internal fun Modifier.reads(state: ScrollState, focus: FocusRequester, onFocus: (Boolean) -> Unit = {}): Modifier = composed {
    val scope = rememberCoroutineScope()
    val far = with(LocalDensity.current) { 72.dp.toPx() }
    val to = remember(state) { intArrayOf(-1) }
    val anim = LocalAnim.current
    this.pressed({}, focus = focus, sound = null) { on ->
        Focused.read = if (!on) null else ({ by ->
            if (if (by > 0) !state.canScrollForward else !state.canScrollBackward) false
            else {
                val from = if (state.isScrollInProgress && to[0] >= 0) to[0] else state.value
                to[0] = (from + by * far).toInt().coerceIn(0, state.maxValue)
                scope.launch { if (anim) state.animateScrollTo(to[0]) else state.scrollTo(to[0]) }
                true
            }
        })
        onFocus(on)
    }
}

/** What changed: the versions at the left, the notes of the one with the focus beside them. A goes into the text, which up and down then scroll. */
@Composable
internal fun ChangesPage(host: Popup, setKeys: (Keys) -> Unit, given: List<SkewerChanges.One>? = null) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var all by remember { mutableStateOf(given ?: SkewerChanges.first()) }
    var bad by remember { mutableStateOf<String?>(null) }
    var waits by remember { mutableStateOf(given == null) }
    LaunchedEffect(Unit) { if (given == null) SkewerChanges.load(host.owner) { l, b -> all = l; bad = b; waits = false } }
    var at by remember { mutableStateOf(all.firstOrNull { it.state == "now" }?.version ?: all[0].version) }
    var reading by remember { mutableStateOf(false) }
    val one = all.firstOrNull { it.version == at } ?: all[0]
    val list = rememberScrollState()
    val text = remember(at, waits) { ScrollState(0) }
    StickScrolls(text)
    val row = remember { FocusRequester() }
    val page = remember { FocusRequester() }
    val view = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(reading) {
        val to = if (reading) page else row
        val keys = Focused.keys
        to.take()
        // until a button is pressed the focus belongs there, also when the page was laid out once more meanwhile
        repeat(30) { kotlinx.coroutines.delay(100); if (Focused.keys != keys) return@LaunchedEffect; if (Focused.who !== to && !view.isInTouchMode) runCatching { to.requestFocus() } }
    }
    val back: () -> Unit = { FireSounds.play(FireSound.Back); if (reading) reading = false else Popups.back(host) }
    val read = { if (!reading) reading = true }
    SideEffect { setKeys(Keys(b = back)); host.title = CHANGES; if (host.first == null) host.first = at }
    val wide = !upright() && LocalConfiguration.current.screenWidthDp >= 700
    var backOn by remember { mutableStateOf(false) }
    val notes: @Composable (Modifier) -> Unit = { m ->
        Aside(m, state = text, frame = Modifier.reads(text, page) { on -> if (on && !reading) reading = true }) {
            BasicText(one.version, style = fireTitle(FireType.CARD_TITLE, pal.text))
            if (waits) FireLoadingLine(pal, Modifier.fillMaxWidth(), progress = null, animate = anim)
            else if (one.notes.isEmpty()) BasicText("This version has no notes.", style = fireText(FireType.BODY, pal.sub))
            one.notes.forEach { n ->
                when (n[0]) {
                    "head" -> BasicText(n[1], Modifier.padding(top = 6.dp), style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold))
                    "point" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BasicText("\u2022", style = fireText(FireType.BODY, pal.accent)); BasicText(n[1], style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 22.sp)) }
                    else -> BasicText(n[1], style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 22.sp))
                }
            }
            if (bad != null) BasicText(bad!!, Modifier.padding(top = 6.dp), style = fireText(FireType.SMALL, pal.sub).copy(lineHeight = 19.sp))
        }
    }
    val rows: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        all.forEachIndexed { i, o ->
            Press({ read() }, onFocus = { reading = false; at = o.version; RowsState.focused = o.version; RowsState.held = true; host.at = o.version }, focus = if (o.version == at) row else null) { f ->
                FireScrollEnds(f, i == 0, i == all.lastIndex, list, anim)
                val now = o.state == "now"
                FireSettingRow(o.version, pal, f, sub = if (now) "You have this one" else if (o.state == "new") (if (o.day.isEmpty()) "Newer than yours" else "${o.day}, newer than yours") else o.day.ifEmpty { null }, animate = anim) {
                    if (now) app.hearth.skewer.firelight.FireEmberDot(true, pal)
                    FireSettingValue(if (now) "Now" else "", pal, f, opens = !now, animate = anim)
                }
            }
        }
    }
    Ground {
        PageFrame(CHANGES, if (upright()) null else "Skewer", backOn, Modifier.pressed({ back() }, sound = null) { backOn = it }, listOfNotNull(if (reading) FireHint("D-pad", "Scroll") else FireHint("A", "Read", onClick = read), FireHint("B", "Back", onClick = back))) {
            if (wide) {
                val half = (LocalConfiguration.current.screenWidthDp.dp - side() * 2 - FireSpec.GAP) / 2
                ListAndAside(list, { notes(Modifier.width(half)) }, rows = rows)
            } else {
                Column(Modifier.weight(0.42f)) { ListAndAside(list, null, rows = rows) }
                Column(Modifier.weight(0.58f).padding(start = side(), end = side(), bottom = FireSpec.EDGE)) { notes(Modifier.fillMaxWidth().fillMaxHeight()) }
            }
        }
    }
}
