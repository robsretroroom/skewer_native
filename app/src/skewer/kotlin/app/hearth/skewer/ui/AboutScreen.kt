package app.hearth.skewer.ui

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
import app.hearth.skewer.firelight.FireApp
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

/** Everything Skewer is based on or carries, with the full texts it ships; what has a notice of its own points to it. */
private fun licences(c: Context): List<FireLicence> {
    val gpl by lazy { raw(c, R.raw.licence_gpl3) }
    val ofl by lazy { raw(c, R.raw.licence_ofl) }
    val apache by lazy { raw(c, R.raw.licence_apache2) }
    val notice by lazy { raw(c, R.raw.licence_notice) }
    return dev.peanuts.ui.SkewerBridge.licences().map { (name, what, licence, url) ->
        val text = when {
            name == "All notices" -> notice
            licence.startsWith("GPL-3") -> gpl
            licence.startsWith("OFL") && name == "Fraunces" -> ofl
            licence.startsWith("Apache") -> apache
            else -> "$what.\n\nLicence: $licence\n\n$url\n\nIts notice, with the others of this app:\n\n$notice"
        }
        FireLicence(name, licence, what, text)
    }
}

/** Settings, System, "Licences": the page of the licences at once, and back from it to Settings. */
private var atLicences = false
fun openLicences() { atLicences = true }

/** About Skewer: what it is built on, the licences and the source. */
@Composable
fun AboutScreen(a: Activity, setKeys: (Keys) -> Unit, back: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val c = LocalContext.current
    val direct = remember { atLicences.also { atLicences = false } }
    var texts by remember { mutableStateOf<Int?>(if (direct) 0 else null) }
    val all = remember { licences(c) }
    texts?.let { LicencesPage(all, it, setKeys) { if (direct) back() else texts = null }; return }
    val leave = { FireSounds.play(FireSound.Back); back() }
    SideEffect { setKeys(Keys(b = leave)) }
    var backOn by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.take() }
    val state = rememberScrollState()
    val rows = listOf(
        Triple("Peanuts Native", "igawa6, davdxpx and contributors \u00B7 GPL-3.0") { texts = 0 }, Triple("Banana Native", "moceure \u00B7 GPL-3.0") { texts = 1 },
        Triple("All licences", "Fraunces, ZeroFG, Eden and the others") { texts = 0 }, Triple("The source on GitHub", "github.com/robsretroroom/skewer_native") { web(c, "https://github.com/robsretroroom/skewer_native") },
        Triple("The people behind it", "Everyone who worked on Peanuts Native") { web(c, "https://github.com/igawa6/peanuts-native/graphs/contributors") }, Triple("Games Skewer can build", "With what each one needs") { dev.peanuts.ui.SkewerBridge.catalog(a) },
    )
    Ground {
        PageFrame("About Skewer", null, backOn, Modifier.pressed({ leave() }, sound = null) { backOn = it }, listOf(FireHint("A", "Open"), FireHint("B", "Back", onClick = leave))) {
            Row(Modifier.weight(1f).padding(start = side(), end = side(), top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                if (!upright()) Column(Modifier.width(270.dp).fillMaxHeight().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
                    FireMark(FireApp.Skewer, pal, 96.dp)
                    BasicText("Skewer", style = fireTitle(28.sp, pal.text))
                    BasicText(remember { dev.peanuts.update.Shown.version(dev.peanuts.app.BuildConfig.VERSION_NAME) }, style = fireText(14.sp, pal.sub))
                }
                Row(Modifier.weight(1f)) {
                    Column { ListPanel(state) {
                        rows.forEachIndexed { i, (name, sub, run) ->
                            if (i == 0) FireSettingGroup("Built on", pal)
                            if (i == 2) FireSettingGroup("In the app", pal)
                            Press(run, focus = if (i == 0) first else null) { f -> FireScrollEnds(f, i == 0, i == rows.lastIndex, state, anim); FireSettingRow(name, pal, f, sub = sub, animate = anim) { FireSettingValue("", pal, f, animate = anim) } }
                        }
                    } }
                }
            }
        }
    }
}

/** The kit's licences page: L1 and R1 scroll the text of the one with the focus. */
@Composable
private fun LicencesPage(all: List<FireLicence>, at: Int, setKeys: (Keys) -> Unit, close: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var on by remember { mutableStateOf(at) }
    val scroll = remember(on) { androidx.compose.foundation.ScrollState(0) }
    val scope = rememberCoroutineScope()
    val leave = { FireSounds.play(FireSound.Back); close() }
    fun turn(by: Int) { Focused.answers++; scope.launch { if (anim) scroll.animateScrollBy(by * 700f, tween(260)) else scroll.scrollTo(scroll.value + by * 700) } }
    SideEffect { setKeys(Keys(b = leave, l1 = { turn(-1) }, r1 = { turn(1) })) }
    val spots = remember { all.map { FocusRequester() } }
    var backOn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { spots.getOrNull(at)?.take() }
    var reads by remember { mutableStateOf(false) }
    val narrow = upright() || LocalConfiguration.current.screenWidthDp < 760
    if (narrow && reads) {   // too narrow for both: the text has the screen
        LaunchedEffect(Unit) { setKeys(Keys(b = { FireSounds.play(FireSound.Back); reads = false })) }
        val state = rememberScrollState()
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { first.take() }
        Ground { PageFrame(all[on].name, null, false, Modifier.tapOnly { reads = false }, listOf(FireHint("B", "Back", onClick = { reads = false }))) { ListAndAside(state, null) {
            all[on].text.split("\n\n").filter { it.isNotBlank() }.forEachIndexed { i, t -> Press({}, sound = null, focus = if (i == 0) first else null) { f -> Paragraph(t.trim(), f, 13f) } }
        } } }
        return
    }
    Ground {
        FireLicences(
            FireApp.Skewer, if (narrow) all.map { it.copy(text = "") } else all, if (narrow) -1 else on, pal, side = side(), animate = anim, headerRight = { Status() }, textScroll = scroll, onBack = leave,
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
                    BasicText(a.question, style = fireTitle(24.sp, pal.text))
                    a.text.forEach { t -> BasicText(t, style = fireText(15.sp, pal.sub, androidx.compose.ui.text.font.FontWeight.Normal).copy(lineHeight = 23.sp)) }
                } }
            })) {
                all.forEachIndexed { i, a ->
                    if (i == 0 || all[i - 1].topic != a.topic) FireSettingGroup(a.topic, pal)
                    Press({ on = i }, focus = spots[i], onFocus = { on = i }, sound = null) { f -> FireScrollEnds(f, i == 0, i == all.lastIndex, state, anim); FireSettingRow(a.question, pal, f, animate = anim) }
                    if (narrow && i == on) a.text.forEach { t -> BasicText(t, Modifier.padding(horizontal = 18.dp, vertical = 6.dp), style = fireText(15.sp, pal.sub, androidx.compose.ui.text.font.FontWeight.Normal).copy(lineHeight = 22.sp)) }
                }
                if (narrow) Press({ online() }, Modifier.padding(18.dp)) { f -> FireButton("Peanuts\u2019 answers online", pal, f, animate = anim) }
            }
        }
    }
}
