package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireSearchEmpty
import app.hearth.skewer.firelight.FireType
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

/** [last]: the card of the page that was open last, however it was opened, until Skewer is closed. */
internal object SettingsState { var last = ""; var search by androidx.compose.runtime.mutableStateOf(false) }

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
    val at = cards.indexOfFirst { it.key == SettingsState.last }.coerceAtLeast(0)
    // from the cards L1 and R1 open the page that was open last, as in Hearth
    val turn = { cards.getOrNull(at)?.let { FireSounds.play(FireSound.Tab); firstRow("settings"); actions.open(it.key) }; Unit }
    SideEffect { setKeys(Keys(y = { FireSounds.play(FireSound.Select); SettingsState.search = true }, b = back, l1 = turn, r1 = turn)) }
    val spots = remember(cards.size) { List(cards.size) { FocusRequester() } }
    var on by remember { mutableStateOf(-1) }
    var backOn by remember { mutableStateOf(false) }
    val state = androidx.compose.foundation.rememberScrollState()
    LaunchedEffect(cards.size) { spots.getOrNull(at)?.take() }
    val columns = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 800) 3 else 2
    FireScrollEnds(on in 0 until columns, true, false, state, anim)
    FireScrollEnds(on >= (cards.size - 1) / columns * columns && on >= 0, false, true, state, anim)
    val specs = cards.map(::specOf).let { l -> if (!upright()) l else l.map { it.copy(sub = it.sub.split(", ").let { w -> if (w.size > 2) w.take(2).joinToString(", ") else it.sub }) } }
    Ground {
        FireSettingsHome(
            FireApp.Skewer, "Skewer", specs.dropLast(3), pal, on, animate = anim, headerRight = { Status() }, shared = specs.takeLast(3), gridState = state,
            hints = shownHints(listOfNotNull(FireHint("A", if (backOn) "Select" else "Open"), FireHint("Y", "Search", onClick = { SettingsState.search = true }), FireHint("B", "Back", onClick = back), if (upright()) null else FireHint("L1/R1", "Page", onFirst = turn, onClick = turn))),
            // the left of the bar belongs to the library's own button (the guide): beside the hints the search is one of them
            barLeft = { if (!hinted()) androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Press({ SettingsState.search = true }) { f -> if (upright()) FireIconButton(FireIcons.search, "Search settings", pal, f, animate = anim) else FireButton("Search settings", pal, f, icon = FireIcons.search, animate = anim) } } },
            cardModifier = { i -> Modifier.pressed({ firstRow("settings"); actions.open(cards[i].key) }, focus = spots[i]) { f -> if (f) on = i else if (on == i) on = -1 } },
            onBack = {}, backFocused = backOn, backModifier = Modifier.pressed({ back() }, sound = null) { backOn = it },
        )
    }
}

/** Every setting by a word of its name, of what it does or its value (Peanuts' own search), on the kit's search. */
@Composable
private fun SettingsSearchScreen(actions: SettingsActions, setKeys: (Keys) -> Unit, close: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var q by remember { androidx.compose.runtime.mutableStateOf("") }
    val rows = remember(q) { if (q.isBlank()) emptyList() else actions.search(q).filter { it.kind == PageItem.ROW } }
    val spot = remember { SearchPlace() }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val open = { x: PageItem -> jumpTo = x.title; x.press(); close() }
    SearchPage(
        spot, { q }, { q = it }, "Type a name", if (rows.size == 1) "1 setting" else "${rows.size} settings", rows.isNotEmpty(),
        if (q.isBlank()) FireSearchEmpty("Search the settings", pickLetters()) else if (rows.isEmpty()) FireSearchEmpty("Nothing found", "No setting has \u201C${q.trim()}\u201D in its name or its text.") else null,
        "Open", { spot.at?.toIntOrNull()?.let(rows::getOrNull)?.let(open) }, null, setKeys, close,
    ) {
        androidx.compose.foundation.lazy.LazyColumn(Modifier.wider(8.dp).fillMaxSize().fireListFade(list), list, contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (searchLow()) 2.dp else 8.dp)) {
            items(rows.size) { i ->
                val x = rows[i]
                Press({ open(x) }, onFocus = { spot.at = "$i" }, focus = spot.spot("$i", i)) { f ->
                    FireScrollEnds(f, i == 0, i == rows.lastIndex, list, anim)
                    app.hearth.skewer.firelight.FireSettingRow(named(x.title), pal, f, sub = (if (x.title == SAVES_ROW) place(x.line).ifBlank { "In Skewer\u2019s own storage" } else say(x.line)).ifBlank { null }, animate = anim) { app.hearth.skewer.firelight.FireSettingValue("", pal, f, opens = true, animate = anim) }
                }
            }
        }
    }
}
