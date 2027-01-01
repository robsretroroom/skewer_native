package app.hearth.skewer.ui

import android.app.Activity
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireDialogCard
import app.hearth.skewer.firelight.FireSliderBar
import app.hearth.skewer.firelight.FireSliderDialog
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.fireSliderHints
import app.hearth.skewer.firelight.fireSliderWord
import kotlinx.coroutines.delay

/**
 * What the window for a value changes: [now] is the value, [live] takes a new one at once, [heard] sounds when a finger lets go, [done] keeps it. Left and
 * right sound by themselves (Layer).
 */
internal class SliderFacts(val title: String, val min: Int, val max: Int, val step: Int, val now: () -> Int, val word: (Int) -> String, val live: (Int) -> Unit, val heard: () -> Unit = { FireSounds.play(FireSound.Move) }, val done: () -> Unit)

/** The kit's window for a value, for every value in Skewer but the ones whose effect stands beside them (touch controls, the Mii editor). Cancel, B and a tap beside it bring the old value back. */
object SliderWindow {
    fun interface Value { fun take(v: Int) }

    /** A value of Skewer's own. [live] hears every step and the old value again after Cancel, [done] the one that stays. */
    @JvmStatic fun open(a: Activity, title: String, min: Int, max: Int, step: Int, now: Int, unit: String, live: Value, done: Value) {
        var v = now
        show(a, { live.take(now) }) { close -> SliderFacts(title, min, max, step, { v }, { fireSliderWord(it, unit) }, { v = it; live.take(it) }) { close(); done.take(v) } }
    }

    /** A bar on one of Peanuts' pages: every step goes to it as the player's own. [word]: what the page says for its value now; [changed]: the page is read again. */
    internal fun bar(l: Line, word: () -> String, changed: () -> Unit) {
        val b = l.item.view as? android.widget.SeekBar ?: return
        val a = activityOf(b.context) ?: return
        val was = b.progress
        show(a, { l.item.slideTo(was); changed() }) { close -> SliderFacts(l.title, 0, b.max, maxOf(1, b.keyProgressIncrement), { b.progress }, { word() }, { l.item.slideTo(it); changed() }) { close(); changed() } }
    }

    private fun show(a: Activity, old: () -> Unit, facts: (close: () -> Unit) -> SliderFacts) {
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        val s = facts(close)
        val read = PopupFacts(s.title, emptyList(), emptyList(), -1)
        p = Popup(a, { read }) { FireSounds.play(FireSound.Back); old(); close() }
        p.draw = { x, keys -> SliderCard(x, s, keys) }
        Popups.open(p)
    }
}

/** In one of Peanuts' windows: the bar it is about, when it holds one value and at most the switch that leaves it at its default; else null. */
internal fun sliderOf(f: PopupFacts, say: PopupWords): Line? {
    if (f.buttons.size < 2 || f.buttons.none { it.main }) return null
    val rows = say.rows.filter { it.stops }
    return rows.singleOrNull { it.kind == PageItem.SLIDER }?.takeIf { rows.size == 1 || rows.size == 2 && rows[0].item.on != null }
}

/** One of Peanuts' windows for a value ([sliderOf]) as the kit's: its "OK" or "Save" is "Done". */
@Composable
internal fun SheetSlider(p: Popup, f: PopupFacts, bar: Line, again: () -> Unit, say: PopupWords, setKeys: (Keys?) -> Unit) {
    val main = f.buttons.last { it.main }
    val b = bar.item.view as? android.widget.SeekBar
    val default = say.rows.firstOrNull { it.stops && it !== bar }
    val title = say.title.substringBefore(": ")
    SliderCard(
        p,
        SliderFacts(title, 0, b?.max ?: 1, maxOf(1, b?.keyProgressIncrement ?: 1), { b?.progress ?: 0 }, { b?.stateDescription?.toString() ?: bar.value.ifEmpty { "${(bar.item.at * 100).toInt()}%" } }, { to ->
            if (default?.item?.on == true) default.item.press()   // who moves the bar means a value of his own
            bar.item.slideTo(to); again()
        }) { main.run.run() },
        setKeys, default, again,
    )
}

/** The card itself, with the focus rules of every window here: on the bar at first, asked again until it has it, and kept inside. [default]: a switch above the bar. */
@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
internal fun SliderCard(p: Popup, s: SliderFacts, setKeys: (Keys?) -> Unit, default: Line? = null, again: () -> Unit = {}) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val view = androidx.compose.ui.platform.LocalView.current
    val cancel = { Popups.back(p) }
    LaunchedEffect(Unit) { setKeys(Keys(b = cancel)) }
    var v by remember { mutableStateOf(s.now()) }
    var has by remember { mutableStateOf(false) }
    var on by remember { mutableStateOf("") }
    val start = remember { FocusRequester() }
    val fm = LocalFocusManager.current
    LaunchedEffect(p) {
        delay(60)
        for (i in 0 until 30) { if (!has) { runCatching { fm.clearFocus(true) }; runCatching { start.requestFocus() } }; delay(if (i < 8) 80 else 200) }
    }
    val there = on.ifEmpty { null }   // read here, so a new focus draws this again
    SideEffect { p.title = s.title; if (p.first == null) p.first = s.title; p.at = there }
    val to: (Int) -> Unit = { x -> if (x != v) { s.live(x); v = s.now() } }
    val done = { FireSounds.play(FireSound.Select); s.done() }
    fun at(name: String): (Boolean) -> Unit = { if (it) on = name else if (on == name) on = "" }
    val onBar = on == s.title
    val hints = fireSliderHints(onBar).map { h -> if (h.key == "B") h.copy(onClick = cancel) else if (onBar && h.key == "A") h.copy(onClick = done) else h }
    val bar = Modifier.pressed({ if (!view.isInTouchMode) done() }, focus = start, sound = null, onStep = { by -> to((v + by * s.step).coerceIn(s.min, s.max)) }, onFocus = at(s.title))
    val no = Modifier.pressed(cancel, sound = null, onFocus = at("Cancel"))
    val yes = Modifier.pressed(done, sound = null, onFocus = at("Done"))
    WindowPlace(cancel, hints) {
        val card = Modifier.align(Alignment.Center).pointerInput(Unit) { detectTapGestures { } }
            .focusProperties { exit = { if (Popups.letsGo) FocusRequester.Default else FocusRequester.Cancel } }.onFocusChanged { has = it.hasFocus }.focusGroup()
        if (default == null) FireSliderDialog(
            s.title, v, s.min, s.max, s.step, s.word(v), pal, card, barFocused = onBar, cancelFocused = on == "Cancel", doneFocused = on == "Done",
            barModifier = bar, cancelModifier = no, doneModifier = yes, animate = anim, onSlide = to, onLetGo = s.heard,
        )
        else FireDialogCard(s.title, pal, card, content = {
            Column {
                ItemRow(default, null, { default.item.press(); again() }, again) { at(default.title)(true) }
                FireSliderBar(s.title, v, s.min, s.max, s.step, s.word(v), pal, onBar, bar, anim, to, s.heard)
            }
        }) {
            FireButton("Cancel", pal, on == "Cancel", no, style = FireButtonStyle.Quiet, animate = anim)
            FireButton("Done", pal, on == "Done", yes, style = FireButtonStyle.Accent, animate = anim)
        }
    }
}
