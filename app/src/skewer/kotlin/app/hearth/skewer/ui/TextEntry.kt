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
        FireKeyGrid(rows, LocalFire.current, on, key = FireKeys.KEY, gap = FireKeys.GAP, shift = shift, animate = LocalAnim.current, keyModifier = { r, k -> Modifier.searchKey(r, k, rows, if (r == 1 && k == 0) first else null, { on = it }, ::type) })
    }
}

@Composable
fun rememberTyping(text: () -> String, set: (String) -> Unit): Typing = remember { Typing(text, set) }
