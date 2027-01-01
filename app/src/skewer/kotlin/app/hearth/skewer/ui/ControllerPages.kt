package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import app.hearth.skewer.SkewerLook
import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireBarTrack
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireHeader
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireHintKey
import app.hearth.skewer.firelight.FireScreenTitle
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.fireCaps
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import dev.peanuts.controllers.SkewerPads
import kotlinx.coroutines.delay

/** Peanuts' Controllers screen: its pages of rows, and the three where every press belongs to the drawing. */
@Composable
internal fun ControllersPage(a: Activity, p: RowsFacts, setKeys: (Keys) -> Unit) {
    var mode by remember { mutableStateOf(SkewerPads.mode(a)) }
    LaunchedEffect(Unit) { while (true) { delay(60); mode = SkewerPads.mode(a) } }
    when (mode) {
        SkewerPads.WIZARD, SkewerPads.DONE -> StepsPage(a, p, mode == SkewerPads.DONE, setKeys)
        SkewerPads.TEST -> TestPage(p, setKeys)
        else -> DeepPage(p, setKeys)
    }
}

@Composable
private fun rows(p: RowsFacts): List<PageItem> {
    var l by remember(p) { mutableStateOf(p.read.get()) }
    LaunchedEffect(p) { while (true) { delay(120); val n = p.read.get(); if (n.size != l.size || n.indices.any { !n[it].same(l[it]) }) l = n } }
    return l
}

/** What the set-up shows now. The step's own state is asked from Peanuts, the words are its own on the hidden page. */
internal class StepFacts(val who: String, val groups: List<Pair<String, Int>>, val at: Int, val of: Int, val prompt: String, val note: String, val buttons: List<PageItem>, val found: List<Pair<String, String>>)

/** The set-up: the controller with the button to press, and what to do in words. Every press of the controller is an answer, so the buttons here are for a finger. */
@Composable
private fun StepsPage(a: Activity, p: RowsFacts, done: Boolean, setKeys: (Keys) -> Unit) {
    val l = rows(p)
    SideEffect { setKeys(Keys()) }
    val texts = l.filter { it.kind == PageItem.TEXT || it.kind == PageItem.HEAD }.map { it.title }
    val who = texts.firstOrNull { it.startsWith("Set up ") }?.removePrefix("Set up ").orEmpty()
    val rest = texts.filter { !it.startsWith("Set up ") && !Regex("[0-9]+ of [0-9]+").matches(it) }
    val kept = rest.dropWhile { !it.startsWith("What Peanuts keeps") }.drop(1).takeWhile { !it.startsWith("In games") && !it.startsWith("The next ") }
    val (at, of) = SkewerPads.step(a).let { it[0] to it[1] }
    StepsScreen(StepFacts(who, SkewerPads.groups(a), at, of, say(rest.getOrElse(0) { "" }), rest.getOrElse(1) { "" }, l.filter { it.kind == PageItem.BUTTON }, kept.chunked(2).filter { it.size == 2 }.map { it[0] to it[1] }), done, l.firstOrNull { it.kind == PageItem.PICTURE })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StepsScreen(f: StepFacts, done: Boolean, picture: PageItem?, drawn: (@Composable (Modifier) -> Unit)? = null) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    Ground {
        Column {
            FireHeader(side = side(), right = { Status() }) { FireScreenTitle("Set up the buttons", pal, sub = if (upright()) null else f.who, animate = anim) }
            val pad: @Composable (Modifier) -> Unit = { m ->
                Column(m, verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (drawn != null) drawn(Modifier.fillMaxWidth()) else if (picture != null) Drawing(picture, Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        f.groups.forEach { (name, state) ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FireEmberDot(state == 2, pal)
                                BasicText(name, style = fireText(FireType.SMALL, if (state == 1) pal.text else if (state == 2) pal.sub else pal.sub.copy(alpha = 0.7f), if (state == 1) FontWeight.SemiBold else FontWeight.Medium))
                            }
                        }
                    }
                }
            }
            val words: @Composable (Modifier) -> Unit = { m ->
                Column(m, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
                    if (!done) BasicText("STEP ${f.at} OF ${f.of}", style = fireCaps(pal.accentText))
                    BasicText(f.prompt, style = fireTitle(FireType.SCREEN_TITLE, pal.text).copy(lineHeight = 34.sp))
                    BasicText(if (done) "Everything you press lights up." else if (f.note.startsWith("Hold B")) "The one that lights up." else say(f.note).replace("Peanuts knows", "Skewer knows").replace("Peanuts cannot", "Skewer cannot"), style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 22.sp))
                    if (!done) FireBarTrack(((f.at - 1) / f.of.toFloat()).coerceIn(0f, 1f), pal, pal.text.copy(alpha = 0.14f), Modifier.padding(top = 6.dp, bottom = 8.dp).fillMaxWidth(), height = 4.dp)
                    else Column(Modifier.padding(vertical = 6.dp).fireGlass(pal, androidx.compose.foundation.shape.RoundedCornerShape(app.hearth.skewer.firelight.FireSpec.ROW_RADIUS)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                        f.found.forEach { (k, v) -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) { BasicText(k, Modifier.weight(1f), style = fireText(FireType.HINT, pal.text, FontWeight.SemiBold)); BasicText(v.substringAfter(": ").replace("Rumble yes, motion yes", "Both there").removeSuffix(", 0 skipped").removeSuffix(", found by the set-up"), style = fireText(FireType.HINT, pal.sub)) } }
                    }
                    val order = f.buttons.filter { it.title in setOf("Back", "Skip", "Cancel", "Set up again", "Done") }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { order.forEach { b -> FireButton(b.title, pal, false, Modifier.tapOnly { FireSounds.play(FireSound.Select); b.press() }, animate = anim) } }
                    f.buttons.firstOrNull { it.title.startsWith("It has symbols") }?.let { b -> FireButton(b.title, pal, false, Modifier.tapOnly { FireSounds.play(FireSound.Select); b.press() }, animate = anim) }
                }
            }
            val whole = rememberScrollState()
            if (upright()) Column(Modifier.weight(1f).fireListFade(whole).verticalScroll(whole).padding(horizontal = side()), verticalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterVertically)) { pad(Modifier.fillMaxWidth()); words(Modifier.fillMaxWidth()) }
            else Row(Modifier.weight(1f).padding(horizontal = side()), horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.CenterVertically) { pad(Modifier.weight(1.12f)); words(Modifier.weight(1f)) }
            SkewerBar(pal, listOf(FireHint("B", if (done) "Hold to finish" else "Hold to stop", onClick = { f.buttons.firstOrNull { it.title == if (done) "Done" else "Cancel" }?.let { b -> FireSounds.play(FireSound.Select); b.press() } })), side = side(), left = { if (!upright()) BasicText(if (done) "" else "Every press is an answer. Use touch for the buttons here.", style = fireText(FireType.SMALL, pal.sub)) })
        }
    }
}

/** Every press only lights up. */
@Composable
private fun TestPage(p: RowsFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val l = rows(p)
    SideEffect { setKeys(Keys()) }
    val texts = l.filter { it.kind == PageItem.TEXT }.map { it.title }
    val leave = texts.firstOrNull { "hold " in it }?.substringAfter("hold ")?.substringBefore(" together") ?: "+ and \u2212"
    Ground {
        Column {
            FireHeader(side = side(), right = { Status() }) { FireScreenTitle("Test every button", pal, sub = if (upright()) null else texts.firstOrNull { it.startsWith("Player ") }?.substringAfter(": "), onBack = { l.firstOrNull { it.title == "Back" }?.press() }, animate = LocalAnim.current) }
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = side()), verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                l.firstOrNull { it.kind == PageItem.PICTURE }?.let { Drawing(it, Modifier.widthIn(max = 520.dp).fillMaxWidth()) }
                BasicText(texts.firstOrNull { !it.startsWith("Player ") && "hold " !in it } ?: "Press anything.", style = fireTitle(FireType.CARD_TITLE, pal.text).copy(textAlign = TextAlign.Center))
            }
            SkewerBar(pal, listOf(FireHint("$leave", "Hold both to leave", onClick = { l.firstOrNull { it.title == "Back" }?.press() })), side = side(), left = { if (!upright()) BasicText("Every press only lights up here.", style = fireText(FireType.SMALL, pal.sub)) })
        }
    }
}

/** What Peanuts calls a button of the game, as a word. */
private fun name(x: PageItem): String = when (x.title) {
    "+" -> "Plus"; "\u2212" -> "Minus"; "\u2191" -> "D-pad up"; "\u2193" -> "D-pad down"; "\u2190" -> "D-pad left"; "\u2192" -> "D-pad right"
    "L", "R" -> if (x.line.startsWith("Stick press")) (if (x.title == "L") "Left stick, pressed" else "Right stick, pressed") else x.title
    else -> x.title
}
private val ORDER = listOf("A", "B", "X", "Y", "Plus", "Minus", "L", "R", "ZL", "ZR", "D-pad up", "D-pad down", "D-pad left", "D-pad right", "Left stick, pressed", "Right stick, pressed")

/** Which button of the controller presses which button of a game: a row for each, the controller's button at its right, and the controller itself beside them. */
@Composable
internal fun MappingPage(p: RowsFacts, setKeys: (Keys) -> Unit, host: Popup?) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val l = rows(p)
    val cells = l.filter { it.kind == PageItem.ROW }.sortedBy { ORDER.indexOf(name(it)).let { i -> if (i < 0) 99 else i } }
    val says = l.firstOrNull { it.kind == PageItem.TEXT }?.title.orEmpty()
    val waiting = says.startsWith("Press the button for ")
    var at by remember { mutableStateOf("A") }
    var backOn by remember { mutableStateOf(false) }
    val start = remember { FocusRequester() }
    LaunchedEffect(p) { start.take() }
    val save = l.firstOrNull { it.title == "Save" }
    val reset = l.firstOrNull { it.title == "Reset to default" }
    // leaving keeps what was changed: there is nothing to press for it on this page
    val back = { FireSounds.play(FireSound.Back); if (says.contains("changed") || says.contains("swapped") || says.contains("is set")) save?.press() ?: p.back.run() else p.back.run() }
    SideEffect {
        setKeys(Keys(b = back, x = { FireSounds.play(FireSound.Select); reset?.press() }))
        if (host != null) { host.title = MAPPING; if (host.first == null) host.first = "A"; host.at = at }
    }
    val state = rememberScrollState()
    val line = if (waiting) say(says) else if (says.isEmpty() || says.contains("from the next start")) "Press " + SkewerLook.letter(androidx.compose.ui.platform.LocalContext.current, true) + " on a row, then the button you want for it" else say(says)
    val picture = l.firstOrNull { it.kind == PageItem.PICTURE }
    val wide = !upright()
    val beside = androidx.compose.ui.platform.LocalConfiguration.current.run { padBeside(screenWidthDp, screenHeightDp) && screenWidthDp >= 640 }
    Ground {
        PageFrame(MAPPING, if (!wide) null else if (says.startsWith("This game")) "For this game" else "For every game", backOn, Modifier.pressed({ back() }, sound = null) { backOn = it }, listOfNotNull(FireHint("A", if (backOn) "Select" else "Change"), reset?.let { FireHint("X", "Reset to default", onClick = { it.press() }) }, FireHint("B", "Back", onClick = back)),
            barLeft = { if (reset != null) Press({ reset.press() }) { f -> FireButton("Reset to default", pal, f, animate = anim) } }) {
            // without a picture what to do stands below the title
            if (!beside) BasicText(line, Modifier.padding(start = side(), end = side(), bottom = 4.dp), style = fireText(FireType.HINT, if (waiting) pal.text else pal.sub))
            ListAndAside(state, if (!beside) null else ({ Aside(middle = true) { if (picture != null) PadPicture(picture.view, Modifier.fillMaxWidth(), always = true) {}; BasicText(line, style = fireText(FireType.HINT, if (waiting) pal.text else pal.sub).copy(textAlign = TextAlign.Center, lineHeight = 20.sp)) } })) {
                FireSettingGroup("Button of the game \u00B7 on your controller", pal)
                cells.forEachIndexed { i, x ->
                    val n = name(x)
                    Press({ x.press() }, focus = if (i == 0) start else null, onFocus = { at = n; RowsState.focused = n; x.view.requestFocusFromTouch() }) { f ->
                        FireScrollEnds(f, i == 0, i == cells.lastIndex, state, anim)
                        FireSettingRow(n, pal, f, animate = anim) { FireHintKey(x.line.substringAfterLast(" \u00B7 ").removePrefix("D-pad").ifBlank { x.title }, if (f) pal.copy(hintKey = pal.onFocus, onHintKey = pal.focusFill) else pal, dim = x.line.endsWith("Press")) }
                    }
                }
            }
        }
    }
}
