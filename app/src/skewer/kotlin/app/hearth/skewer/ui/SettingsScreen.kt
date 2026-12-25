package app.hearth.skewer.ui

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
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
import app.hearth.skewer.firelightextra.FireSkewerMark

interface SettingsActions { fun open(key: String); fun search(words: String): List<PageItem>; fun back() }

internal object SettingsState { var at = 0; var search by androidx.compose.runtime.mutableStateOf(false) }

private fun iconOf(key: String): List<String> = when (key) {
    "library" -> FireIcons.folder
    "graphics" -> FireIcons.display
    "screens" -> SkewerIcons.screens
    "mods" -> FireIcons.layers
    "users" -> SkewerIcons.save
    "look" -> FireIcons.theme
    "controls" -> FireIcons.pad
    else -> FireIcons.system
}

@Composable
fun SettingsScreen(cards: List<SettingsCard>, actions: SettingsActions, setKeys: (Keys) -> Unit) {
    if (SettingsState.search) { SettingsSearchScreen(actions, setKeys) { SettingsState.search = false }; return }
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val back = { FireSounds.play(FireSound.Back); actions.back() }
    SideEffect { setKeys(Keys(y = { FireSounds.play(FireSound.Select); SettingsState.search = true }, b = back)) }
    val spots = remember(cards.size) { List(cards.size) { FocusRequester() } }
    val grid = rememberLazyGridState()
    LaunchedEffect(cards.size) { if (SettingsState.at > 2) grid.scrollToItem((SettingsState.at - 1).coerceAtLeast(0)); spots.getOrNull(SettingsState.at)?.take() }
    Screen(
        head = {
            Press({ back() }, sound = null) { f -> FireIconButton(FireIcons.back, "Back", pal, f, animate = anim) }
            if (!upright()) FireSkewerMark(pal, 34.dp, label = null)
            BasicText("Settings", style = fireTitle(30.sp, pal.text), maxLines = 1)
            if (!upright()) BasicText("Skewer", style = fireText(15.sp, pal.sub), maxLines = 1)
        },
        hints = listOf(FireHint("A", "Open"), FireHint("Y", "Search", onClick = { SettingsState.search = true }), FireHint("B", "Back", onClick = back)),
        barLeft = { Press({ SettingsState.search = true }) { f -> FireButton("Search settings", pal, f, icon = FireIcons.search, animate = anim) } },
    ) {
        LazyVerticalGrid(
            GridCells.Adaptive(if (upright()) 150.dp else 220.dp), Modifier.fillMaxSize(), grid, contentPadding = PaddingValues(horizontal = side(), vertical = FireSpec.EDGE),
            horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
        ) {
            items(cards.size) { i ->
                val s = cards[i]
                Press({ SettingsState.at = i; actions.open(s.key) }, focus = spots[i], onFocus = { SettingsState.at = i }) { f ->
                    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
                    Column(
                        Modifier.fillMaxWidth().height(138.dp).fireFocus(f, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, anim).clip(shape).fireFocusFill(f, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(horizontal = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    ) {
                        when (s.key) {
                            "building" -> FireSkewerMark(if (f) pal.markOnFocus() else pal, 28.dp, label = null)   // the logo on its own Building card: one of Paul's three exceptions from the kit
                            "hearth" -> FireMark(FireApp.Hearth, if (f) pal.markOnFocus() else pal, 28.dp, label = null)
                            else -> FireIcon(iconOf(s.key), fireInk(f, pal.onFocusAccent, pal.text, anim), size = 25.dp)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BasicText(s.title, style = fireTitle(if (upright()) 19.sp else 23.sp, fireInk(f, pal.onFocus, pal.text, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            BasicText(s.sub, style = fireText(14.sp, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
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
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val leave = { FireSounds.play(FireSound.Back); close() }
    val toResults: () -> Unit = { if (rows > 0) { FireSounds.play(FireSound.Move); scope.launch { result.take() } } }
    val phone = upright() && androidx.compose.ui.platform.LocalView.current.isInTouchMode && !dev.peanuts.ingame.Pop.padAttached()
    SideEffect { setKeys(Keys(x = { keys.type("Delete") }, y = { keys.type("Space") }, b = leave, l1 = { keys.type("Shift") }, r1 = toResults, select = { keys.type("Clear") })) }
    Screen(
        head = {
            FireSkewerMark(pal, 30.dp, label = null)
            if (phone) PhoneField(q, "Search every setting", { q = it }, Modifier.weight(1f))
            else app.hearth.skewer.firelight.FireField(q, "Search every setting", pal, false, Modifier.weight(1f, fill = false).widthIn(max = 640.dp).fillMaxWidth(), height = 42.dp, animate = anim)
        },
        hints = listOf(FireHint("A", "Select"), FireHint("X", "Delete", onClick = { keys.type("Delete") }), FireHint("Y", "Space", onClick = { keys.type("Space") }), FireHint("R1", "Results", onClick = toResults), FireHint("B", "Back", onClick = leave)),
    ) {
        val list = @Composable { m: Modifier ->
            androidx.compose.foundation.lazy.LazyColumn(m.fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).clip(RoundedCornerShape(FireSpec.TILE_RADIUS)), contentPadding = PaddingValues(8.dp)) {
                if (q.isBlank()) item { app.hearth.skewer.firelight.FireSettingGroup("Every setting", pal); BasicText("A name, a word of what it does, or its value.", Modifier.padding(horizontal = 18.dp), style = fireText(15.sp, pal.sub)) }
                else if (rows == 0) item { app.hearth.skewer.firelight.FireSettingGroup("Nothing found", pal) }
                else item { app.hearth.skewer.firelight.FireSettingGroup(if (rows == 1) "1 setting" else "$rows settings", pal) }
                val real = hits.filter { it.kind == PageItem.ROW }
                items(real.size) { i ->
                    val x = real[i]
                    Press({ jumpTo = x.title; x.press(); close() }, focus = if (i == 0) result else null) { f -> app.hearth.skewer.firelight.FireSettingRow(x.title, pal, f, sub = x.line.ifBlank { null }, animate = anim) { app.hearth.skewer.firelight.FireSettingValue("", pal, f, opens = true, animate = anim) } }
                }
            }
        }
        if (upright()) Column(Modifier.fillMaxSize().padding(horizontal = side(), vertical = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) { if (!phone) keys.Grid(); list(Modifier.weight(1f).fillMaxWidth()) }
        else androidx.compose.foundation.layout.Row(Modifier.fillMaxSize().padding(horizontal = side(), vertical = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(28.dp)) { keys.Grid(); list(Modifier.weight(1f).fillMaxHeight()) }
    }
}
