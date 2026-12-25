package app.hearth.skewer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireField
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireKeyGrid
import app.hearth.skewer.firelight.FireKeys
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireSolid
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.fireText

/** It can be tapped, but the controller never stops on it. */
internal fun Modifier.notFocusable(): Modifier = this.focusProperties { canFocus = false }

/** A line of text with Hearth's own keys (the phone's keyboard without a controller on a narrow screen). */
@Composable
fun TextEntry(title: String, was: String, setKeys: (Keys) -> Unit, done: (String) -> Unit, close: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var t by remember { mutableStateOf(was) }
    val phone = upright() && LocalView.current.isInTouchMode && !dev.peanuts.ingame.Pop.padAttached()
    val keys = rememberTyping({ t }) { t = it }
    val save = { FireSounds.play(FireSound.Select); done(t.trim()) }
    val leave = { FireSounds.play(FireSound.Back); close() }
    SideEffect { setKeys(Keys(x = { keys.type("Delete") }, y = { keys.type("Space") }, b = leave, start = save, l1 = { keys.type("Shift") }, select = { keys.type("Clear") })) }
    Screen(
        head = { BasicText(title, style = fireTitle(24.sp, pal.text), maxLines = 1) },
        hints = listOf(FireHint("A", "Type"), FireHint("X", "Delete", onClick = { keys.type("Delete") }), FireHint("Y", "Space", onClick = { keys.type("Space") }), FireHint("Start", "Done", onClick = save), FireHint("B", "Cancel", onClick = leave)),
    ) {
        val right = @Composable { m: Modifier ->
            Column(m, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (phone) PhoneField(t, title, { t = it }, Modifier.fillMaxWidth()) else FireField(t, title, pal, false, Modifier.fillMaxWidth(), icon = null, height = 42.dp, animate = anim)
                Press(save, sound = null) { f -> FireButton("Done", pal, f, style = FireButtonStyle.Primary, animate = anim) }
            }
        }
        if (upright()) Column(Modifier.fillMaxSize().padding(horizontal = side(), vertical = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) { right(Modifier.fillMaxWidth()); if (!phone) keys.Grid() }
        else Row(Modifier.fillMaxSize().padding(horizontal = side(), vertical = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(28.dp)) { keys.Grid(); right(Modifier.weight(1f)) }
    }
}

/** Hearth's keys with their shift and their sounds, on any text. */
class Typing(private val text: () -> String, private val set: (String) -> Unit) {
    var shift by mutableStateOf(false)
    private var on by mutableStateOf<Pair<Int, Int>?>(null)
    fun type(k: String) {
        val q = text()
        when (k) {
            "Shift" -> shift = !shift
            "Space" -> { if (q.isNotEmpty()) set("$q "); FireSounds.play(FireSound.KeySpace) }
            "Delete" -> { set(q.dropLast(1)); FireSounds.play(FireSound.KeyDelete) }
            "Clear" -> { set(""); FireSounds.play(FireSound.KeyDelete) }
            else -> { set(q + k); shift = false; FireSounds.play(FireSound.Key) }
        }
    }

    @Composable fun Grid() {
        val rows = if (shift) FireKeys.SHIFTED else FireKeys.PLAIN
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { first.take() }
        androidx.compose.runtime.DisposableEffect(Unit) { val mine = ::type; GameKeys.letters = mine; onDispose { GameKeys.letters = null } }
        FireKeyGrid(rows, LocalFire.current, on, key = FireKeys.KEY, gap = FireKeys.GAP, shift = shift, animate = LocalAnim.current, keyModifier = { r, k -> Modifier.searchKey(r, k, rows, if (r == 1 && k == 0) first else null, { on = it }, ::type) })
    }
}

@Composable
fun rememberTyping(text: () -> String, set: (String) -> Unit): Typing = remember { Typing(text, set) }

/** A game asks for a name: Hearth's keys in a sheet from below, the game still in sight. Peanuts' own box stays for a finger on a narrow screen (the phone's keyboard). */
object GameKeys {
    @JvmStatic fun wanted(a: android.app.Activity): Boolean = dev.peanuts.ingame.Pop.padAttached() || a.resources.configuration.run { screenWidthDp > screenHeightDp }

    /** [typed] hears every change, so the text is there again when the screen is made anew. */
    @JvmStatic fun open(a: android.app.Activity, title: String, sub: String, was: String, min: Int, max: Int, typed: java.util.function.Consumer<String>, done: java.util.function.Consumer<String?>): android.app.Dialog {
        var keys = Keys()
        val v = skewerView(a) { KeySheet(title, sub, was, min, max, { typed.accept(it) }, { done.accept(it) }, { keys = it }) }
        val d = dev.peanuts.ingame.Pop.full(a, v) { _, code, e ->
            val down = e.action == android.view.KeyEvent.ACTION_DOWN && e.repeatCount == 0
            val cb = dev.peanuts.ingame.Pop.keys.apply(e.deviceId)
            when {
                e.keyCode in android.view.KeyEvent.KEYCODE_DPAD_UP..android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { if (e.action == android.view.KeyEvent.ACTION_DOWN) Focused.moved = true; false }
                code == cb[1] || code == android.view.KeyEvent.KEYCODE_BACK -> { if (down) keys.b?.invoke(); true }
                code == cb[0] || code == android.view.KeyEvent.KEYCODE_DPAD_CENTER -> { if (down) Focused.click?.invoke(); true }
                code in android.view.KeyEvent.KEYCODE_BUTTON_A..android.view.KeyEvent.KEYCODE_BUTTON_MODE -> { if (down) keys.of(code)?.invoke(); true }
                code == android.view.KeyEvent.KEYCODE_ENTER -> { if (down) keys.start?.invoke(); true }
                code == android.view.KeyEvent.KEYCODE_DEL -> { if (e.action == android.view.KeyEvent.ACTION_DOWN) keys.x?.invoke(); true }
                e.unicodeChar >= 32 -> { if (e.action == android.view.KeyEvent.ACTION_DOWN) letters?.invoke(e.unicodeChar.toChar().toString()); true }   // a real keyboard
                else -> false
            }
        }
        d.setCancelable(false)
        return d
    }
    internal var letters: ((String) -> Unit)? = null
}

@Composable
internal fun KeySheet(title: String, sub: String, was: String, min: Int, max: Int, typed: (String) -> Unit, done: (String?) -> Unit, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var t by remember { mutableStateOf(if (max > 0) was.take(max) else was) }
    val keys = rememberTyping({ t }) { x -> if (max <= 0 || x.length <= max) { t = x; typed(x) } else FireSounds.play(FireSound.Edge) }
    val save = { if (t.length >= min) { FireSounds.play(FireSound.Select); done(t) } else FireSounds.play(FireSound.Edge) }
    val leave = { FireSounds.play(FireSound.Back); done(null) }
    SideEffect { setKeys(Keys(x = { keys.type("Delete") }, y = { keys.type("Space") }, b = leave, start = save, l1 = { keys.type("Shift") }, select = { keys.type("Clear") })) }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
        val shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        Column(Modifier.fillMaxWidth().fireSolid(pal, shape)) {
            val side = @Composable { m: Modifier ->
                Column(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicText(title.ifEmpty { "Enter text" }, style = fireTitle(24.sp, pal.text), maxLines = 2)
                    if (sub.isNotBlank()) BasicText(sub, style = fireText(14.sp, pal.sub), maxLines = 3)
                    FireField(t, "", pal, false, Modifier.fillMaxWidth(), icon = null, height = 42.dp, animate = anim)
                    BasicText(when { t.length < min -> "At least $min letters"; max > 0 -> "${t.length} of $max letters"; else -> "${t.length} letters" }, style = fireText(13.sp, pal.sub))
                }
            }
            if (upright()) Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { side(Modifier.fillMaxWidth()); keys.Grid() }
            else Row(Modifier.padding(start = side(), end = side(), top = 14.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) { keys.Grid(); side(Modifier.weight(1f)) }
            app.hearth.skewer.firelight.FireBottomBar(pal, listOf(FireHint("A", "Type"), FireHint("X", "Delete", onClick = { keys.type("Delete") }), FireHint("Y", "Space", onClick = { keys.type("Space") }), FireHint("Start", "Done", onClick = save), FireHint("B", "Cancel", onClick = leave)), side = app.hearth.skewer.ui.side())
        }
    }
}
