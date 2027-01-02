package app.hearth.skewer.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import app.hearth.skewer.firelight.FireDialogCard
import app.hearth.skewer.firelight.FireDialogSpec
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireIconTile
import app.hearth.skewer.firelight.FireIconTileSpec
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.fireListFade
import kotlinx.coroutines.delay
import app.hearth.skewer.SetupMarks
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds

/** Settings, Controls. */
const val LEARN_ROW = app.hearth.skewer.firelight.FireSettingWords.LEARN
const val LETTER_ROW = "Letter on the button"
const val PLACE_ROW = "Place of the button"
private const val WHERE = "Where is that button?"
private const val SET = "Confirm button set"

/** The button that confirms is learned by pressing it; then its letter is asked, and where it sits (the setup and Settings, Controls). */
object ConfirmAsk {
    private fun activity(c: Context): Activity? { var x: Context? = c; while (x is ContextWrapper && x !is Activity) x = x.baseContext; return x as? Activity }

    /** [setup]: chosen by hand there, so a backup restored in it leaves the button, and whose layout counts, as they are. */
    @JvmStatic @JvmOverloads fun learn(c: Context, setup: Boolean = false) {
        val a = activity(c) ?: return
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        val cancel = Runnable { FireSounds.play(FireSound.Back); close() }
        var start = false
        val facts = PopupFacts("Press the button you use to confirm", listOf(PageItem(PageItem.TEXT, "Then choose the letter on it.", "", a.window.decorView)), listOf(PopupButton("Cancel", false, true, false, cancel)), -1)
        p = Popup(a, { facts }, cancel).also {
            it.setWaits { true }
            it.plain = true
            it.setRaw { e ->
                // Start cancels once it comes up again: the page behind sees nothing of that press
                if (e.keyCode == KeyEvent.KEYCODE_BUTTON_START) { if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) start = true else if (e.action == KeyEvent.ACTION_UP && start) cancel.run() }
                else if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) when (e.keyCode) {
                    KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B -> { FireSounds.play(FireSound.Select); close(); if (setup) SetupMarks.choose(a, SetupMarks.CONFIRM, SetupMarks.LAYOUT); SkewerLook.put(a, "confirm_b", e.keyCode == KeyEvent.KEYCODE_BUTTON_B); letters(a) { where(a) { SkewerMessage.show(SET) } } }
                    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> cancel.run()
                    else -> FireSounds.play(FireSound.Edge)
                }
                true
            }
        }
        Popups.open(p)
    }

    /** The letter on the button that confirms now, whoever set that button. */
    @JvmStatic fun letter(c: Context) { activity(c)?.let { a -> letters(a) { SkewerMessage.show(SET) } } }

    /** Solid, as in every app. [then]: once a letter was chosen. */
    private fun letters(a: Activity, then: () -> Unit) = choose(a, "Which letter is on that button?", listOf("A" to null, "B" to null), if (SkewerLook.letter(a, true) == "A") 0 else 1, solid = true) { i ->
        SkewerLook.setPrinted(a, if (i == 0) "A" else "B")
        then()
    }

    /** Where the button that confirms sits, for the picture in "Button mapping": Android never says it. */
    @JvmStatic fun place(c: Context) { activity(c)?.let { a -> where(a) { if (it) SkewerMessage.show(SET) } } }

    private val PLACES = listOf("right" to "Right", "bottom" to "Bottom")
    /** [then] hears whether a place was chosen; B closes the window and leaves the place as it was. */
    private fun where(a: Activity, then: (Boolean) -> Unit) {
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        val now = PLACES.indexOfFirst { it.first == SkewerLook.place(a) }
        val items = PLACES.mapIndexed { i, (key, name) -> PageItem(PageItem.ROW, name, "", a.window.decorView).also { it.picked = i == now; it.act = Runnable { close(); SkewerLook.setPlace(a, key); then(true) } } }
        val facts = PopupFacts(WHERE, items, emptyList(), now)
        p = Popup(a, { facts }) { FireSounds.play(FireSound.Back); close(); then(false) }.also { it.solid = true; it.draw = { p, keys -> Places(p, now, keys) } }
        Popups.open(p)
    }

    @Composable
    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun Places(p: Popup, now: Int, setKeys: (Keys?) -> Unit) {
        val pal = LocalFire.current
        val anim = LocalAnim.current
        val back = { Popups.back(p) }
        LaunchedEffect(Unit) { setKeys(Keys(b = back)) }
        var has by remember { mutableStateOf(false) }
        val start = remember { FocusRequester() }
        val fm = LocalFocusManager.current
        LaunchedEffect(p) {   // as every popup here: asked again until it really has the focus
            delay(60)
            for (i in 0 until 30) { if (!has) { runCatching { fm.clearFocus(true) }; runCatching { start.requestFocus() } }; delay(if (i < 8) 80 else 200) }
        }
        val items = p.read.get().items
        val first = now.coerceAtLeast(0)
        SideEffect { p.title = WHERE; if (p.first == null) p.first = items[first].title }
        WindowPlace(back, listOf(FireHint("A", "Select", onClick = { Focused.click?.invoke() }), FireHint("B", "Back", onClick = back))) {
            FireDialogCard(
                WHERE, pal,
                Modifier.align(Alignment.Center).pointerInput(Unit) { detectTapGestures { } }
                    .focusProperties { exit = { if (Popups.letsGo) FocusRequester.Default else FocusRequester.Cancel } }.onFocusChanged { has = it.hasFocus }.focusGroup(),
                maxWidth = FireDialogSpec.WIDE, animate = anim, buttons = null,
                content = {
                    val state = rememberScrollState()
                    val tile: @Composable (Int, Modifier) -> Unit = { i, m ->
                        Press({ items[i].act?.run() }, m, onFocus = { p.at = items[i].title }, focus = if (i == first) start else null) { f ->
                            FireScrollEnds(f, i == 0, i == items.lastIndex, state, anim)
                            BoxWithConstraints {
                                FireIconTile(items[i].title, pal, f, Modifier.fillMaxWidth().height(maxWidth * (216f / 470f) + 14.dp + FireIconTileSpec.BAR), animate = anim, picked = i == now) {
                                    HandheldPicture(Modifier.fillMaxWidth().padding(horizontal = 14.dp), lit = setOf(if (PLACES[i].first == "right") "east" else "south"))
                                }
                            }
                        }
                    }
                    // the tiles grow and glow: the room around them keeps both whole
                    Column(Modifier.weight(1f, fill = false).wider(12.dp).fireListFade(state).verticalScroll(state).padding(12.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        if (upright()) items.indices.forEach { tile(it, Modifier.fillMaxWidth()) }
                        else Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { items.indices.forEach { tile(it, Modifier.weight(1f)) } }
                    }
                },
            )
        }
    }
}
