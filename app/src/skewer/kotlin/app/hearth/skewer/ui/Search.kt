package app.hearth.skewer.ui

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireSearchEmpty
import app.hearth.skewer.firelight.FireSearchScreen
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.fireSearchHints
import kotlinx.coroutines.launch

/** Where the focus of a search is, for its hints and its buttons: on a key, or on the result [at]. */
internal class SearchPlace {
    /** The result with the focus, by the name its list gives it; null while a key or the arrow has it. */
    var at by mutableStateOf<String?>(null)
    private val spots = HashMap<String, FocusRequester>()
    val first = FocusRequester()
    /** Leads to one result, also after its menu closed; the first of all is [first]. */
    fun spot(id: String, i: Int) = (if (i == 0) first else spots.getOrPut(id) { FocusRequester() })
}

/**
 * The search of the library and of the settings, as the kit draws it for four apps. L1 is Shift, R1 leads to the results; on a result L1 leads back to the
 * keys and X opens its [options], and B always closes. [open]: what A does on a result, in the word of the library ("Play" or "Open"). [menu]: a menu lies over
 * the search and has the buttons, until its [shut]. [empty] stands in the box while there is nothing to show.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun SearchPage(
    place: SearchPlace, read: () -> String, type: (String) -> Unit, hint: String, count: String, found: Boolean, empty: FireSearchEmpty?, open: String, press: () -> Unit, options: (() -> Unit)?,
    setKeys: (Keys) -> Unit, close: () -> Unit, menu: Boolean = false, shut: () -> Unit = {}, over: @Composable BoxScope.() -> Unit = {}, results: @Composable () -> Unit,
) {
    val pal = LocalFire.current
    val scope = rememberCoroutineScope()
    // a space only after a letter
    // [read] asks for the text itself: two buttons can come before the next frame
    val keys = rememberTyping(read) { if (!it.endsWith("  ")) type(it) }
    val words = read()
    var backOn by remember { mutableStateOf(false) }
    // held upright a finger gets Android's keyboard, a controller's button the app's own keys (the guide, "Search")
    var finger by remember { mutableStateOf(Hand.touch) }
    val phone = upright() && finger
    val on = place.at != null && found && keys.on == null && !backOn
    val leave = { FireSounds.play(FireSound.Back); close() }
    val toKeys: () -> Unit = { if (!phone) { FireSounds.play(FireSound.Move); scope.launch { keys.first.take() } } }
    val toResults: () -> Unit = { if (found && !on) { FireSounds.play(FireSound.Move); scope.launch { place.first.take() } } }
    val typed = words.isNotEmpty()
    SideEffect {
        setKeys(
            if (menu) Keys(b = shut, start = shut)
            else if (on) Keys(b = leave, x = options, l1 = toKeys)
            else Keys(x = { keys.type("Delete") }, y = { keys.type("Space") }, b = leave, l1 = { if (!phone) keys.type("Shift") }, r1 = toResults, select = { keys.type("Clear") }),
        )
    }
    val tap: (String) -> Unit = { k ->
        when (k) {
            "L1" -> if (on) toKeys() else keys.type("Shift")
            "R1" -> toResults()
            "A" -> if (on) press() else Focused.click?.invoke()
            "X" -> if (on) options?.invoke() else keys.type("Delete")
            "Y" -> keys.type("Space")
            "B" -> leave()
            "Select" -> keys.type("Clear")
        }
    }
    val hints = when {
        menu -> listOf(FireHint("A", "Select"), FireHint("B", "Back", onClick = shut))   // the small menu of a game: its own hints
        on || keys.on != null -> fireSearchHints(typed, found, on, open, options != null, tap).filter { !(phone && it.key == "L1") }
        else -> listOfNotNull(if (found) FireHint("R1", "Results", onClick = toResults) else null, if (backOn) FireHint("A", "Select", onClick = leave) else null, FireHint("B", "Back", onClick = leave))
    }
    Ground(over = { Box(Modifier.fillMaxSize().focusProperties { exit = { FocusRequester.Cancel } }.focusGroup(), content = over) }) {
        FireSearchScreen(
            FireApp.Skewer, words, hint, count, pal, keys = !phone, upright = searchBelow(), headerRight = { Status() }, keyGrid = { keys.Grid(search = true) },
            backFocused = backOn, backModifier = Modifier.pressed(leave, sound = null) { backOn = it }, typing = keys.on != null, fieldModifier = Modifier.touchedUpright { finger = true },
            low = !phone && searchLow(), field = if (phone) ({ m -> ByHand(words, hint, type, m) }) else null, empty = empty, side = side(), animate = LocalAnim.current, bar = { SkewerBar(pal, hints) }, results = results,
        )
    }
}

/** Whether the results stand below the keys: held upright and on a square screen. */
@Composable private fun searchBelow(): Boolean = androidx.compose.ui.platform.LocalConfiguration.current.let { app.hearth.skewer.firelight.fireSearchBelow(androidx.compose.ui.unit.Dp(it.screenWidthDp.toFloat()), androidx.compose.ui.unit.Dp(it.screenHeightDp.toFloat())) }
/** Whether the keys give way so that three results stand below them in full: a square or a very low screen. */
@Composable internal fun searchLow(): Boolean = androidx.compose.ui.platform.LocalConfiguration.current.let { app.hearth.skewer.firelight.fireSearchLow(androidx.compose.ui.unit.Dp(it.screenWidthDp.toFloat()), androidx.compose.ui.unit.Dp(it.screenHeightDp.toFloat())) }
/** The sentence under the logo while nothing is typed: where the letters are. */
@Composable internal fun pickLetters(): String = if (!searchBelow()) "Pick letters on the left. Results show up here." else if (upright() && Hand.touch) "Type above. Results show up here." else "Pick letters above. Results show up here."
