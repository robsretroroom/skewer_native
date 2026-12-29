package app.hearth.skewer.ui

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import app.hearth.skewer.firelight.fireListFade
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireCardSpec
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingsHome
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIconButton
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireMark
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.markOnFocus

interface SettingsActions { fun open(key: String); fun search(words: String): List<PageItem>; fun back() }

internal object SettingsState { var at = 0; var search by androidx.compose.runtime.mutableStateOf(false) }

private fun iconOf(key: String): List<String> = when (key) {
    "library" -> FireIcons.folder
    "graphics" -> FireIcons.display
    "screens" -> SkewerIcons.screens
    "mods" -> FireIcons.layers
    "users" -> FireIcons.save
    "hearth" -> FireIcons.home
    "look" -> FireIcons.theme
    "controls" -> FireIcons.pad
    else -> FireIcons.system
}

/** The logo on its own Building card (Paul's decision, in the guide) and Hearth's on Hearth's; the shared three keep the kit's names with Skewer's lines. */
private fun specOf(s: SettingsCard): FireCardSpec = when (s.key) {
    "building" -> FireCardSpec(SkewerIcons.kit, s.title, s.sub, mark = FireApp.Skewer)
    "hearth" -> FireCardSpec(FireIcons.home, s.title, s.sub, mark = FireApp.Hearth)
    "app" -> FireCardSpec(iconOf(s.key), s.title, s.sub, badge = SkewerPages.activity()?.let { if (SkewerUpdate.now(it).available != null) "Update" else null })
    else -> FireCardSpec(iconOf(s.key), s.title, s.sub)
}

/** The first page of Settings: the kit's cards, Skewer's seven first. */
@Composable
fun SettingsScreen(cards: List<SettingsCard>, actions: SettingsActions, setKeys: (Keys) -> Unit) {
    if (SettingsState.search) { SettingsSearchScreen(actions, setKeys) { SettingsState.search = false }; return }
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val back = { FireSounds.play(FireSound.Back); actions.back() }
    // from the cards L1 and R1 open the page that was open last, as in Hearth
    val turn = { cards.getOrNull(SettingsState.at)?.let { FireSounds.play(FireSound.Tab); actions.open(it.key) }; Unit }
    SideEffect { setKeys(Keys(y = { FireSounds.play(FireSound.Select); SettingsState.search = true }, b = back, l1 = turn, r1 = turn)) }
    val spots = remember(cards.size) { List(cards.size) { FocusRequester() } }
    var on by remember { mutableStateOf(-1) }
    var backOn by remember { mutableStateOf(false) }
    val state = androidx.compose.foundation.rememberScrollState()
    LaunchedEffect(cards.size) { spots.getOrNull(SettingsState.at)?.take() }
    val columns = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 800) 3 else 2
    FireScrollEnds(on in 0 until columns, true, false, state, anim)
    FireScrollEnds(on >= (cards.size - 1) / columns * columns && on >= 0, false, true, state, anim)
    val specs = cards.map(::specOf).let { l -> if (!upright()) l else l.map { it.copy(sub = it.sub.split(", ").let { w -> if (w.size > 2) w.take(2).joinToString(", ") else it.sub }) } }
    Ground {
        FireSettingsHome(
            FireApp.Skewer, "Skewer", specs.dropLast(3), pal, on, animate = anim, headerRight = { Status() }, shared = specs.takeLast(3), gridState = state,
            hints = shownHints(listOfNotNull(FireHint("A", "Open"), FireHint("B", "Back", onClick = back), if (upright()) null else FireHint("L1/R1", "Page", onClick = turn))),
            barLeft = { androidx.compose.foundation.layout.Row(if (hinted()) Modifier else Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Press({ SettingsState.search = true }) { f -> if (upright()) FireIconButton(FireIcons.search, "Search settings", pal, f, animate = anim) else FireButton("Search settings", pal, f, icon = FireIcons.search, animate = anim) } } },
            cardModifier = { i -> Modifier.pressed({ SettingsState.at = i; actions.open(cards[i].key) }, focus = spots[i]) { f -> if (f) { on = i; SettingsState.at = i } else if (on == i) on = -1 } },
            onBack = {}, backFocused = backOn, backModifier = Modifier.pressed({ back() }, sound = null) { backOn = it },
        )
    }
}

/** Every setting by a word of its name, of what it does or its value (Peanuts' own search), with Hearth's keys beside the results. */
@Composable
private fun SettingsSearchScreen(actions: SettingsActions, setKeys: (Keys) -> Unit, close: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var q by remember { androidx.compose.runtime.mutableStateOf("") }
    val hits = remember(q) { if (q.isBlank()) emptyList() else actions.search(q) }
    val rows = hits.count { it.kind == PageItem.ROW }
    val keys = rememberTyping({ q }) { q = it }
    val result = remember { FocusRequester() }
    val found = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val leave = { FireSounds.play(FireSound.Back); close() }
    val toResults: () -> Unit = { if (rows > 0) { FireSounds.play(FireSound.Move); scope.launch { result.take() } } }
    var finger by remember { androidx.compose.runtime.mutableStateOf(Hand.touch) }
    val phone = upright() && finger
    SideEffect { setKeys(Keys(x = { keys.type("Delete") }, y = { keys.type("Space") }, b = leave, l1 = { keys.type("Shift") }, r1 = toResults, select = { keys.type("Clear") })) }
    Screen(
        head = {
            if (hinted()) FireMark(FireApp.Skewer, pal, 30.dp, label = null) else Press(leave, sound = null) { f -> FireIconButton(FireIcons.back, "Back", pal, f, animate = anim) }
            if (phone) PhoneField(q, "Search every setting", { q = it }, Modifier.weight(1f))
            else app.hearth.skewer.firelight.FireField(q, "Search every setting", pal, false, Modifier.weight(1f, fill = false).widthIn(max = 640.dp).fillMaxWidth().touchedUpright { finger = true }, height = 42.dp, animate = anim, typing = keys.on != null)
        },
        hints = listOfNotNull(if (keys.on != null) FireHint("A", "Type") else if (rows > 0) FireHint("A", "Open") else null, *keys.hints(q), if (rows > 0) FireHint("R1", "Results", onClick = toResults) else null, FireHint("B", "Back", onClick = leave)),
    ) {
        val list = @Composable { m: Modifier ->
            androidx.compose.foundation.lazy.LazyColumn(m.fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).clip(RoundedCornerShape(FireSpec.TILE_RADIUS)).fireListFade(found), found, contentPadding = PaddingValues(8.dp)) {
                if (q.isBlank()) item { app.hearth.skewer.firelight.FireSettingGroup("Every setting", pal); BasicText("A name, a word of what it does, or its value.", Modifier.padding(horizontal = 18.dp), style = fireText(15.sp, pal.sub)) }
                else if (rows == 0) item { app.hearth.skewer.firelight.FireSettingGroup("Nothing found", pal) }
                else item { app.hearth.skewer.firelight.FireSettingGroup(if (rows == 1) "1 setting" else "$rows settings", pal) }
                val real = hits.filter { it.kind == PageItem.ROW }
                items(real.size) { i ->
                    val x = real[i]
                    Press({ jumpTo = x.title; x.press(); close() }, focus = if (i == 0) result else null) { f -> app.hearth.skewer.firelight.FireSettingRow(named(x.title), pal, f, sub = (if (x.title == SAVES_ROW) place(x.line).ifBlank { "In Skewer\u2019s own storage" } else say(x.line)).ifBlank { null }, animate = anim) { app.hearth.skewer.firelight.FireSettingValue("", pal, f, opens = true, animate = anim) } }
                }
            }
        }
        if (upright()) Column(Modifier.fillMaxSize().padding(horizontal = side(), vertical = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) { if (!phone) keys.Grid(); list(Modifier.weight(1f).fillMaxWidth()) }
        else androidx.compose.foundation.layout.Row(Modifier.fillMaxSize().padding(horizontal = side(), vertical = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(28.dp)) { keys.Grid(); list(Modifier.weight(1f).fillMaxHeight()) }
    }
}
