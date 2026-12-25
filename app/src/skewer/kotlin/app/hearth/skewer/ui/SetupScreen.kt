package app.hearth.skewer.ui

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireBackdrop
import app.hearth.skewer.firelight.FireBottomBar
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireCaps
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireSetupFlame
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelightextra.fireSkewerMarkWithFlame

/** What the first start still needs; Peanuts' setup knows it and does the choosing (SkewerBridge.setup). */
class SetupFacts(
    @JvmField val access: Boolean, @JvmField val keys: Boolean, @JvmField val keysWrong: Boolean, @JvmField val firmware: Boolean, @JvmField val firmwareState: String?,
    @JvmField val games: List<String>, @JvmField val found: Int, @JvmField val builds: String?, @JvmField val kits: Boolean,
    @JvmField val allow: Runnable, @JvmField val pickKeys: Runnable, @JvmField val pickFirmware: Runnable, @JvmField val pickGames: Runnable, @JvmField val pickBuilds: Runnable,
    /** The games folder of Hearth on this device when there is one, and taking it. */
    @JvmField val hearthFolder: String?, @JvmField val useHearth: Runnable,
    @JvmField val finish: java.util.function.Consumer<Boolean>,
)

private val STEPS = listOf("Welcome", "From your console", "Controls", "Hearth", "Done")

@Composable
fun SetupScreen(s: SetupFacts, setKeys: (Keys) -> Unit, start: Int = 0) {
    val c = LocalContext.current
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var step by rememberSaveable { mutableStateOf(start) }
    var kits by rememberSaveable { mutableStateOf(true) }
    val v = SkewerLook.version
    val first = remember(step) { FocusRequester() }
    val nextSpot = remember(step) { FocusRequester() }
    val can = when (step) { 0 -> s.access; 1 -> s.games.isNotEmpty(); else -> true }
    val next: () -> Unit = { if (can) { FireSounds.play(FireSound.Select); if (step == STEPS.lastIndex) s.finish.accept(kits) else step++ } else FireSounds.play(FireSound.Edge) }
    val back: () -> Unit = { if (step > 0) { FireSounds.play(FireSound.Back); step-- } }
    SideEffect { setKeys(Keys(b = back, start = next)) }
    LaunchedEffect(step, s.access, s.games.size) { (if (can && step != 1) nextSpot else first).take() }

    class Card(val title: String, val sub: String, val on: Boolean?, val run: () -> Unit)
    val (title, text, cards) = when (step) {
        0 -> Triple("Welcome to Skewer", "Skewer turns Switch games you dumped yourself into Android games. It brings no games, keys or firmware, and never downloads any.",
            listOf(Card(if (s.access) "File access allowed" else "Allow file access", if (s.access) "Skewer can read your game folder" else "Needed to read your game folder", s.access) { s.allow.run() }))
        1 -> Triple("What comes from your console", "Everything here is from your own console. Skewer brings no games, keys or firmware, and never downloads any.", listOf(
            Card("Keys", if (s.keysWrong) "That file has no keys Skewer can use. Choose another" else if (s.keys) "Set. Press to change" else "Choose your prod.keys", s.keys && !s.keysWrong) { s.pickKeys.run() },
            Card("Firmware", if (s.firmware) "Added. Press to change" else s.firmwareState ?: "Choose your dump, a folder or a zip", s.firmware) { s.pickFirmware.run() },
            Card("Games", if (s.games.isEmpty()) "Choose the folder with your games" else s.games.first().substringAfterLast('/') + (if (s.games.size > 1) " and ${s.games.size - 1} more" else "") + ", " + (if (s.found == 1) "1 game found" else "${s.found} games found"), s.games.isNotEmpty()) { s.pickGames.run() },
            if (s.games.isEmpty() && s.hearthFolder != null) Card("Use the Hearth folder", s.hearthFolder, null) { s.useHearth.run() }
            else Card("Build folder", s.builds?.substringAfterLast('/') ?: "Optional, else on this device", s.builds != null) { s.pickBuilds.run() },
        ))
        2 -> Triple("How it feels", "You can change all of this later in Settings.", listOf(
            Card("Open the game page first", if (remember(v) { SkewerLook.gamePageFirst(c) }) "On. A on a game opens its page" else "Off. A on a game starts it", SkewerLook.gamePageFirst(c)) { SkewerLook.put(c, "game_page_first", !SkewerLook.gamePageFirst(c)) },
            Card("Menu sounds", if (remember(v) { SkewerLook.sounds(c) }) "On" else "Off", SkewerLook.sounds(c)) { SkewerLook.put(c, "sounds", !SkewerLook.sounds(c)) },
            Card("New build kits", if (kits) "Looked for online, each one signed" else "Never looked for", kits) { kits = !kits },
            Card("Only while charging", if (remember(v) { dev.peanuts.PeanutsPrefs.buildOnlyCharging(c) }) "Builds wait for the charger" else "Builds run on battery too", dev.peanuts.PeanutsPrefs.buildOnlyCharging(c)) { dev.peanuts.PeanutsPrefs.buildOnlyCharging(c, !dev.peanuts.PeanutsPrefs.buildOnlyCharging(c)); SkewerLook.changed(c) },
        ))
        3 -> if (remember(v) { SkewerLook.hearthThere(c) }) Triple("Together with Hearth", "Hearth is installed. Skewer can look like it.", listOf(
            Card("Match Hearth", if (remember(v) { SkewerLook.followsHearth(c) }) "On. Colours and sound volume follow Hearth" else "Off. Skewer has its own look", SkewerLook.followsHearth(c)) { SkewerLook.put(c, "follow_hearth", !SkewerLook.followsHearth(c)) },
        )) else Triple("The look of Skewer", "Hearth is not installed, so Skewer uses its own look. If you add Hearth later, Skewer follows it.", listOf(
            Card("Theme", remember(v) { SkewerLook.modeName(c) }.let { if (it == "amoled") "AMOLED" else if (it == "system") "As in Android" else it.replaceFirstChar { x -> x.uppercase() } }, null) { SkewerLook.choose(c, "mode", SkewerLook.MODES.let { it[(it.indexOf(SkewerLook.modeName(c)) + 1) % it.size] }) },
        ))
        else -> Triple("The fire is lit", if (s.found > 0) "${s.found} ${if (s.found == 1) "game is" else "games are"} waiting to be built. A game's page builds it, and Build all does them one after the other." else "Put your games into the folder you chose, and they show up in the library.", emptyList())
    }
    Box(Modifier.fillMaxSize()) {
        FireBackdrop(pal, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)) {
            Row(Modifier.weight(1f)) {
                if (!upright()) Column(
                    Modifier.padding(start = FireSpec.EDGE, top = FireSpec.EDGE, bottom = FireSpec.EDGE).width(235.dp).fillMaxHeight().fireGlass(pal, RoundedCornerShape(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.size(120.dp)) { fireSkewerMarkWithFlame(pal, fireSetupFlame(step, STEPS.size)) }
                    Column {
                        STEPS.forEachIndexed { i, x ->
                            Row(Modifier.height(24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.width(10.dp), contentAlignment = Alignment.Center) { FireEmberDot(i <= step, pal, size = 8.dp) }
                                BasicText(x, style = fireText(14.sp, when { i == step -> pal.text; i < step -> pal.sub; else -> pal.sub.copy(alpha = 0.55f) }, if (i == step) FontWeight.Bold else FontWeight.Medium), maxLines = 1)
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = if (upright()) 20.dp else 34.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicText("STEP ${step + 1} OF ${STEPS.size}", style = fireCaps(pal.accent))
                    BasicText(title, style = fireTitle(30.sp, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    BasicText(text, style = fireText(15.sp, pal.sub, FontWeight.Normal).copy(lineHeight = 22.sp))
                    val per = if (upright()) 1 else 2
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        cards.chunked(per).forEachIndexed { r, row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                row.forEachIndexed { k, o -> Press(o.run, Modifier.weight(1f), focus = if (r == 0 && k == 0) first else null) { f -> SetupCard(o.title, o.sub, o.on, f) } }
                                if (row.size < per) Box(Modifier.weight(1f))
                            }
                        }
                    }
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (step > 0) Press(back, sound = null) { f -> FireButton("Back", pal, f, animate = anim) }
                        Press(next, focus = nextSpot, sound = null) { f -> FireButton(if (step == STEPS.lastIndex) "Show my games" else "Next", pal.copy(focusFill = if (can) pal.focusFill else pal.coal), f, style = FireButtonStyle.Primary, animate = anim) }
                    }
                }
            }
            FireBottomBar(pal, listOfNotNull(FireHint("A", "Select"), if (step > 0) FireHint("B", "Back", onClick = back) else null, FireHint("Start", if (step == STEPS.lastIndex) "Show my games" else "Next", onClick = next)), side = side())
        }
    }
}

/** A choice of the setup: an ember that is lit when it is set, its name and a line. */
@Composable
private fun SetupCard(title: String, sub: String, on: Boolean?, f: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.CARD_RADIUS)
    Column(
        Modifier.fillMaxWidth().fireFocus(f, FireFocusKind.Grow, FireSpec.CARD_RADIUS, pal, anim).heightIn(min = 74.dp).clip(shape).fireFocusFill(f, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(horizontal = 18.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
            if (on != null) FireEmberDot(on, pal)
            BasicText(title, style = fireText(17.sp, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicText(sub, style = fireText(13.sp, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
