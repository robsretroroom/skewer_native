package app.hearth.skewer.ui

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

interface SettingsActions { fun open(key: String); fun search(); fun back() }

private object SettingsState { var at = 0 }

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
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val back = { FireSounds.play(FireSound.Back); actions.back() }
    SideEffect { setKeys(Keys(y = { FireSounds.play(FireSound.Select); actions.search() }, b = back)) }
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
        hints = listOf(FireHint("A", "Open"), FireHint("Y", "Search", onClick = { actions.search() }), FireHint("B", "Back", onClick = back)),
        barLeft = { Press({ actions.search() }) { f -> FireButton("Search settings", pal, f, icon = FireIcons.search, animate = anim) } },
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
                            BasicText(s.title, style = fireTitle(23.sp, fireInk(f, pal.onFocus, pal.text, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            BasicText(s.sub, style = fireText(14.sp, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
