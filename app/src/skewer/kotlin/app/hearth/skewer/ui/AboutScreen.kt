package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import app.hearth.skewer.firelight.FIRE_LICENCES_WIDE
import app.hearth.skewer.firelight.FireAboutDialog
import app.hearth.skewer.firelight.FireAboutWords
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireLicencePage
import app.hearth.skewer.firelight.fireScreenWidth
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireLicence
import app.hearth.skewer.firelight.FireLicences
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSettingValue
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireCaps
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.FireMark
import dev.peanuts.app.R
import kotlinx.coroutines.launch

private fun raw(c: Context, id: Int): String = runCatching { c.resources.openRawResource(id).bufferedReader().use { it.readText() } }.getOrDefault("")
internal fun web(c: Context, url: String) { runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

private val ruleLine = Regex("""[ \t]*[-=]{5,}[ \t\r]*""")
/** A licence without the lines made only of dashes or equals signs: an empty line stands there, so what they part stays apart. Every word stays. */
internal fun withoutRules(text: String): String = text.split("\n").joinToString("\n") { if (ruleLine.matches(it)) "" else it }

/** Everything Skewer is based on or carries, with the full texts it ships; what has a notice of its own points to it. */
internal fun licences(c: Context): List<FireLicence> {
    val gpl by lazy { raw(c, R.raw.licence_gpl3) }
    val ofl by lazy { raw(c, R.raw.licence_ofl) }
    val apache by lazy { raw(c, R.raw.licence_apache2) }
    val notice by lazy { raw(c, R.raw.licence_notice) }
    return listOf(FireLicence("Skewer", "GPL-3.0-or-later", FireAboutWords.COPYRIGHT, withoutRules(gpl))) + dev.peanuts.ui.SkewerBridge.licences().map { (name, what, licence, url) ->
        val text = when {
            name == "All notices" -> notice
            licence.startsWith("GPL-3") -> gpl
            licence.startsWith("OFL") && name == "Fraunces" -> ofl
            licence.startsWith("Apache") -> apache
            else -> "$what.\n\nLicence: $licence\n\n$url\n\nIts notice, with the others of this app:\n\n$notice"
        }
        FireLicence(name, licence, what, withoutRules(text))
    }
}

/** Where Skewer's source is. */
const val SOURCE = "github.com/robsretroroom/skewer_native"
/** Skewer's own version, as every page shows it. */
fun version(): String = dev.peanuts.update.Shown.version(dev.peanuts.app.BuildConfig.VERSION_NAME)

/** The window behind "About Skewer". What it is based on and who made the quick menu always stand in it. */
object AboutWindow {
    internal val BASED = listOf("Based on Peanuts Native ${dev.peanuts.app.BuildConfig.NX_KITS_APP} by igawa6, davdxpx and contributors.", "Menu by davdxpx, design by Rob\u2019s Retro Room")

    @JvmStatic fun open(a: Activity) {
        var p: Popup? = null
        val close = { FireSounds.play(FireSound.Back); p?.let { Popups.closed(it) }; Unit }
        val facts = PopupFacts(FireAboutWords.about(FireApp.Skewer), emptyList(), emptyList(), -1)
        p = Popup(a, { facts }) { close() }
        p.draw = { x, keys -> AboutCard(x, keys, close) }
        Popups.open(p)
    }
}

@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
internal fun AboutCard(p: Popup, setKeys: (Keys?) -> Unit, close: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val first = remember { FocusRequester() }
    var has by remember { mutableStateOf(false) }
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(Unit) { setKeys(Keys(b = close)) }
    LaunchedEffect(p) {   // as every popup here: asked again until it really has the focus
        kotlinx.coroutines.delay(60)
        for (i in 0 until 30) { if (!has) { runCatching { fm.clearFocus(true) }; runCatching { first.requestFocus() } }; kotlinx.coroutines.delay(if (i < 8) 80 else 200) }
    }
    val at = if (has) "Close" else null
    SideEffect { p.title = FireAboutWords.about(FireApp.Skewer); if (p.first == null) p.first = "Close"; p.at = at }
    val scroll = rememberScrollState()
    WindowPlace(close, listOf(FireHint("A", "Close", onClick = close))) {
        FireAboutDialog(
            FireApp.Skewer, version(), "Switch games, running natively on Android.", pal,
            Modifier.align(Alignment.Center).pointerInput(Unit) { detectTapGestures { } }.scrolledBy(scroll, 90f)
                .focusProperties { exit = { if (Popups.letsGo) FocusRequester.Default else FocusRequester.Cancel } }.onFocusChanged { has = it.hasFocus }.focusGroup(),
            basedOn = AboutWindow.BASED, scroll = scroll,
        ) { Press(close, focus = first, sound = null) { f -> FireButton("Close", pal, f, animate = anim) } }
    }
}

/** Up and down move a text beside which nothing else can have the focus; [step] in the kit's units. */
@Composable
private fun Modifier.scrolledBy(state: androidx.compose.foundation.ScrollState, step: Float): Modifier {
    val anim = LocalAnim.current
    val scope = rememberCoroutineScope()
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { step.dp.toPx() }
    return onPreviewKeyEvent {
        val by = when (it.key) { Key.DirectionUp -> -px; Key.DirectionDown -> px; else -> return@onPreviewKeyEvent false }
        if (it.type == KeyEventType.KeyDown) scope.launch { if (anim) state.animateScrollBy(by, tween(160)) else state.scrollTo(state.value + by.toInt()) }
        true
    }
}

/** The kit's licences page: L1 and R1 scroll the text of the one with the focus. Where there is no room for both, a row opens its text on a page of its own. */
@Composable
fun LicencesScreen(setKeys: (Keys) -> Unit, back: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val c = LocalContext.current
    val all = remember { licences(c) }
    var on by remember { mutableStateOf(0) }
    val scroll = remember(on) { androidx.compose.foundation.ScrollState(0) }
    val scope = rememberCoroutineScope()
    val leave = { FireSounds.play(FireSound.Back); back() }
    fun turn(by: Int) { Focused.answers++; scope.launch { if (anim) scroll.animateScrollBy(by * 700f, tween(260)) else scroll.scrollTo(scroll.value + by * 700) } }
    val spots = remember { all.map { FocusRequester() } }
    var backOn by remember { mutableStateOf(false) }
    var reads by remember { mutableStateOf(false) }
    val narrow = fireScreenWidth() < FIRE_LICENCES_WIDE
    if (narrow && reads) {
        val shut = { FireSounds.play(FireSound.Back); reads = false }
        SideEffect { setKeys(Keys(b = shut, l1 = { turn(-1) }, r1 = { turn(1) })) }
        val first = remember { FocusRequester() }
        var shutOn by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { scroll.scrollTo(0); first.take() }
        Ground {
            FireLicencePage(all[on], pal, Modifier.scrolledBy(scroll, 90f), side = side(), animate = anim, headerRight = { Status() }, textScroll = scroll, onBack = shut, backFocused = shutOn,
                backModifier = Modifier.pressed({ shut() }, focus = first, sound = null) { shutOn = it },
                hints = shownHints(listOfNotNull(if (scroll.maxValue in 1 until Int.MAX_VALUE) FireHint("L1/R1", "Scroll", onClick = { turn(1) }) else null, FireHint("B", "Back", onClick = shut))))
        }
        return
    }
    SideEffect { setKeys(Keys(b = leave, l1 = { turn(-1) }, r1 = { turn(1) })) }
    LaunchedEffect(Unit) { spots.getOrNull(on)?.take() }
    Ground {
        FireLicences(
            FireApp.Skewer, all, on, pal, side = side(), animate = anim, headerRight = { Status() }, textScroll = scroll, onBack = leave, narrow = narrow,
            backFocused = backOn, backModifier = Modifier.pressed({ leave() }, sound = null) { backOn = it },
            rowModifier = { i -> Modifier.pressed({ if (narrow) { on = i; reads = true } else turn(1) }, focus = spots[i], sound = if (narrow) FireSound.Select else null) { f -> if (f) on = i } },
            hints = shownHints(listOfNotNull(if (backOn) FireHint("A", "Select") else if (narrow) FireHint("A", "Open") else null, if (!narrow && scroll.maxValue in 1 until Int.MAX_VALUE) FireHint("L1/R1", "Scroll", onClick = { turn(1) }) else null, FireHint("B", "Back", onClick = leave))),
        )
    }
}

private class Answer(val topic: String, val question: String, val text: List<String>)

private fun answers(c: Context): List<Answer> {
    val out = ArrayList<Answer>()
    var topic = ""
    var q = ""
    val text = ArrayList<String>()
    fun put() { if (q.isNotEmpty()) out += Answer(topic, q, text.toList()); q = ""; text.clear() }
    for (l in raw(c, R.raw.skewer_answers).lines()) when {
        l.startsWith("## ") -> { put(); topic = l.drop(3).trim() }
        l.startsWith("**") -> { put(); q = l.trim('*', ' ') }
        l.isNotBlank() && q.isNotEmpty() -> text += l.trim()
    }
    put()
    return out
}

/** Short answers of Skewer's own, by topic; Peanuts' longer ones are online. */
@Composable
fun AnswersScreen(setKeys: (Keys) -> Unit, online: () -> Unit, back: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val c = LocalContext.current
    val all = remember { answers(c) }
    val topics = remember { all.map { it.topic }.distinct() }
    var on by remember { mutableStateOf(0) }
    val spots = remember { all.map { FocusRequester() } }
    val leave = { FireSounds.play(FireSound.Back); back() }
    val scope = rememberCoroutineScope()
    fun topic(by: Int) {
        val t = topics[(topics.indexOf(all[on].topic) + by + topics.size) % topics.size]
        FireSounds.play(FireSound.Tab)
        scope.launch { spots[all.indexOfFirst { it.topic == t }].take() }
    }
    SideEffect { setKeys(Keys(b = leave, l1 = { topic(-1) }, r1 = { topic(1) })) }
    LaunchedEffect(Unit) { spots.firstOrNull()?.take() }
    var backOn by remember { mutableStateOf(false) }
    val state = rememberScrollState()
    val narrow = upright()
    Ground {
        PageFrame("Questions and answers", if (narrow) null else "${topics.size} topics", backOn, Modifier.pressed({ leave() }, sound = null) { backOn = it }, listOf(FireHint("L1/R1", "Topic", onClick = { topic(1) }), FireHint("B", "Back", onClick = leave)),
            barLeft = { if (!narrow) Press({ online() }) { f -> FireButton("Peanuts\u2019 answers online", pal, f, animate = anim) } }) {
            ListAndAside(state, if (narrow) null else ({
                all.getOrNull(on)?.let { a -> Aside(Modifier.width(360.dp)) {
                    BasicText(a.topic.uppercase(), style = fireCaps(pal.sub))
                    BasicText(a.question, style = fireTitle(FireType.CARD_TITLE, pal.text))
                    a.text.forEach { t -> BasicText(t, style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 23.sp)) }
                } }
            })) {
                all.forEachIndexed { i, a ->
                    if (i == 0 || all[i - 1].topic != a.topic) FireSettingGroup(a.topic, pal)
                    Press({ on = i }, focus = spots[i], onFocus = { on = i }, sound = null) { f -> FireScrollEnds(f, i == 0, i == all.lastIndex, state, anim); FireSettingRow(a.question, pal, f, animate = anim) }
                    if (narrow && i == on) a.text.forEach { t -> BasicText(t, Modifier.padding(horizontal = 18.dp, vertical = 6.dp), style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 22.sp)) }
                }
                if (narrow) Press({ online() }, Modifier.padding(18.dp)) { f -> FireButton("Peanuts\u2019 answers online", pal, f, animate = anim) }
            }
        }
    }
}
