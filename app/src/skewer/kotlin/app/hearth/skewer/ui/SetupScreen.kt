package app.hearth.skewer.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireOptionCard
import app.hearth.skewer.firelight.FireSetupFrame
import app.hearth.skewer.firelight.FireSetupTask
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireSetupFlame
import app.hearth.skewer.firelight.fireSetupNext

/** What the first start still needs; Peanuts' setup knows it and does the choosing (SkewerBridge.setup). */
class SetupFacts(
    @JvmField val access: Boolean, @JvmField val keys: Boolean, @JvmField val keysWrong: Boolean, @JvmField val firmware: Boolean, @JvmField val firmwareState: String?,
    @JvmField val games: List<String>, @JvmField val found: Int, @JvmField val builds: String?, @JvmField val kits: Boolean,
    @JvmField val allow: Runnable, @JvmField val pickKeys: Runnable, @JvmField val pickFirmware: Runnable, @JvmField val pickGames: Runnable, @JvmField val pickBuilds: Runnable,
    /** The games folder of Hearth on this device when there is one, and taking it. */
    @JvmField val hearthFolder: String?, @JvmField val useHearth: Runnable,
    @JvmField val finish: java.util.function.Consumer<Boolean>,
    /** "about 4 hours" for all that can be built, null when nobody can say; and Build all. */
    @JvmField val time: String?, @JvmField val buildAll: Runnable,
) {
    /** How many of [found] still need a build. */
    @JvmField var open = found
    /** How many of [found] lie in Hearth's folder, -1 while the folders are looked through; and taking that folder off the list. */
    @JvmField var hearthFound = 0
    @JvmField var dropHearth: Runnable? = null
    /** The saves folder, null while the saves are in Skewer's own storage, and the question where they go. */
    @JvmField var saves: String? = null
    @JvmField var pickSaves: Runnable? = null
    /** Run again from Settings: the way back there from the first step, and what the kits are set to now. */
    @JvmField var leave: Runnable? = null
    @JvmField var kitsNow = true
}

private val STEPS = listOf("Welcome", "From your console", "Folders", "Controls", "Hearth", "Done")

/** One card of a step: what it is, its line, and for a task whether it is done. */
private class Choice(val title: String, val sub: String, val done: Boolean? = null, val run: () -> Unit)

/** The first start, in the kit's setup frame with Skewer's own logo, whose flame grows with each step. */
@Composable
fun SetupScreen(s: SetupFacts, setKeys: (Keys) -> Unit, start: Int = 0) {
    val c = LocalContext.current
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var step by rememberSaveable { mutableStateOf(start) }
    var kits by rememberSaveable { mutableStateOf(s.kitsNow) }
    val v = SkewerLook.version
    val first = remember(step) { FocusRequester() }
    val nextSpot = remember(step) { FocusRequester() }
    val can = step != 0 || s.access
    fun onOff(on: Boolean, yes: String, no: String) = if (on) "On. $yes" else "Off. $no"
    val usesHearth = s.hearthFolder != null && s.hearthFolder in s.games
    val count = if (s.found == 1) "1 game found" else "${s.found} games found"
    val (title, text, cards) = when (step) {
        0 -> Triple("Welcome to Skewer", "Skewer turns Switch games you dumped yourself into Android games. It brings no games, keys or firmware, and never downloads any.",
            listOf(Choice(if (s.access) "File access allowed" else "Allow file access", if (s.access) "Skewer can read your game folder" else "To read your game folder", s.access) { s.allow.run() }))
        1 -> Triple("What comes from your console", "Skewer only builds games you dumped yourself. It brings no games, keys or firmware, and never downloads any.", listOf(
            Choice("Keys", if (s.keysWrong) "No keys in that file. Choose another" else if (s.keys) "Set, from your own console" else "Choose your prod.keys", s.keys && !s.keysWrong) { s.pickKeys.run() },
            Choice("Firmware", if (s.firmware) "Added, from your own console" else "Choose a folder or a zip", s.firmware) { s.pickFirmware.run() },
            Choice("Games", if (s.games.isEmpty()) "Choose the folder with your games" else (if (usesHearth) "Hearth folder" else s.games.first().substringAfterLast('/')) + ", $count", s.games.isNotEmpty()) { s.pickGames.run() },
        ))
        2 -> Triple("Where things go", "Both are optional, and you can change them later in Settings.", listOf(
            Choice("Build folder", s.builds?.let(::place) ?: "Else on this device, with Skewer") { s.pickBuilds.run() },
            Choice("Saves folder", s.saves?.let(::place) ?: "Else in Skewer\u2019s storage, deleted when you uninstall it") { s.pickSaves?.run() },
        ))
        3 -> Triple("How it feels", "You can change all of this later in Settings.", listOf(
            Choice("Game page first", onOff(remember(v) { SkewerLook.gamePageFirst(c) }, SkewerLook.letter(c, true) + " on a game opens its page", SkewerLook.letter(c, true) + " on a game starts it")) { SkewerLook.put(c, "game_page_first", !SkewerLook.gamePageFirst(c)) },
            Choice("Interface sounds", if (remember(v) { SkewerLook.sounds(c) }) "On" else "Off") { SkewerLook.put(c, "sounds", !SkewerLook.sounds(c)) },
            Choice("New build kits", onOff(kits, "Looked for once a day, each one signed", "Only when you look for them")) { kits = !kits },
            Choice("Only while charging", onOff(remember(v) { dev.peanuts.PeanutsPrefs.buildOnlyCharging(c) }, "Builds wait for the charger", "Builds run on battery too")) { dev.peanuts.PeanutsPrefs.buildOnlyCharging(c, !dev.peanuts.PeanutsPrefs.buildOnlyCharging(c)); SkewerLook.changed(c) },
        ))
        4 -> if (remember(v) { SkewerLook.hearthThere(c) }) Triple("Together with Hearth", if (s.hearthFolder != null) "Hearth is installed. Skewer can match its look and use its games." else "Hearth is installed. Skewer can look and sound like it.", listOfNotNull(
            Choice("Match Hearth", onOff(remember(v) { SkewerLook.followsHearth(c) }, "Colors, accent and sound volume", "Skewer has its own look")) { SkewerLook.put(c, "follow_hearth", !SkewerLook.followsHearth(c)) },
            if (s.hearthFolder != null) Choice("Hearth\u2019s game folder", if (usesHearth) "On. " + (when (s.hearthFound) { -1 -> "Looking for games"; 0 -> "No Switch games in it yet"; 1 -> "1 game in it"; else -> "${s.hearthFound} games in it" }) else "Off. Skewer can look for games there too") { if (usesHearth) s.dropHearth?.run() else s.useHearth.run() } else null,
        )) else Triple("The look of Skewer", "Hearth is not installed, so Skewer uses its own look. If you add Hearth later, Skewer can match it. That is in Settings, Hearth.", listOf(
            Choice("Theme", remember(v) { SkewerLook.modeName(c) }.let { if (it == "amoled") "AMOLED" else if (it == "system") "Follow system" else it.replaceFirstChar { x -> x.uppercase() } }) { SkewerLook.choose(c, "mode", SkewerLook.MODES.let { it[(it.indexOf(SkewerLook.modeName(c)) + 1) % it.size] }) },
        ))
        else -> if (s.open > 0) Triple("The fire is lit", "${s.open} ${if (s.open == 1) "game is" else "games are"} waiting to be built." + (s.time?.let { " That takes $it in all, and you" } ?: " You") + " can play each one as soon as it is ready.",
            listOf(Choice("Build all now", "Best while charging") { s.finish.accept(kits); s.buildAll.run() }, Choice("Choose later", "A game\u2019s own page builds it") { s.finish.accept(kits) }))
        else if (s.found > 0) Triple("The fire is lit", if (s.found == 1) "Your game is built already and ready to play." else "Your ${s.found} games are built already and ready to play.", emptyList())
        else Triple("The fire is lit", "Put your games into the folder you chose, and they show up in the library.", emptyList())
    }
    val tasks = cards.filter { it.done != null }
    val open = tasks.firstOrNull { it.done == false }
    val word = if (step == STEPS.lastIndex) "Show my games" else fireSetupNext(step == 1, open == null)
    val next: () -> Unit = { if (can) { FireSounds.play(FireSound.Select); if (step == STEPS.lastIndex) s.finish.accept(kits) else step++ } else FireSounds.play(FireSound.Edge) }
    val back: () -> Unit = { if (step > 0) { FireSounds.play(FireSound.Back); step-- } else if (s.leave != null) { FireSounds.play(FireSound.Back); s.leave?.run() } else Closing.back(SkewerPages.activity()) }
    SideEffect { setKeys(Keys(b = back)) }
    LaunchedEffect(step, s.access) { (if (open != null || step == 2) first else nextSpot).take() }
    val flame by animateFloatAsState(fireSetupFlame(step, STEPS.size), tween(if (anim) 500 else 0), label = "setupFlame")
    val narrow = upright() || LocalConfiguration.current.screenWidthDp < 700
    Ground(over = { if (step == 0) Closing.Note(this) }) {
        FireSetupFrame(
            FireApp.Skewer, pal, STEPS, step, title, text = text, compact = narrow, flame = flame,
            hints = shownHints(listOfNotNull(FireHint("A", "Select"), if (step > 0 || s.leave != null) FireHint("B", "Back", onClick = back) else null)),
            content = {
                val per = if (upright()) 1 else 2
                Column(verticalArrangement = Arrangement.spacedBy(if (upright()) 12.dp else FireSpec.GAP)) {
                    cards.chunked(per).forEach { row ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                            row.forEach { o ->
                                Press(o.run, Modifier.weight(1f).fillMaxHeight(), focus = if (o === (open ?: if (step == 2) cards.last() else cards.first())) first else null) { f ->
                                    FireOptionCard(o.title, o.sub, pal, f, Modifier.fillMaxWidth().fillMaxHeight(), animate = anim, task = o.done?.let { FireSetupTask(it, o === open) })
                                }
                            }
                            repeat(per - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            },
            buttons = {
                if (step > 0 || s.leave != null) Press(back, sound = null) { f -> FireButton("Back", pal, f, animate = anim) }
                Press(next, Modifier.alpha(if (can) 1f else 0.4f), focus = nextSpot, sound = null) { f -> FireButton(word, pal, f, style = if (word == "Skip") FireButtonStyle.Glass else FireButtonStyle.Primary, animate = anim) }
            },
        )
    }
}
