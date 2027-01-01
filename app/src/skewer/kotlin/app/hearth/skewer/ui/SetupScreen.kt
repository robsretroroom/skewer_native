package app.hearth.skewer.ui

import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsPadding
import app.hearth.skewer.firelight.FireType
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import app.hearth.skewer.firelight.FireController
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSettingValue
import app.hearth.skewer.firelight.FireSwitch
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.FireFocusKind
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import app.hearth.skewer.firelight.fireListFade
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.SetupMarks
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireOptionCard
import app.hearth.skewer.firelight.FireSetupFrame
import app.hearth.skewer.firelight.FireSetupRows
import app.hearth.skewer.firelight.FireHearthWords
import app.hearth.skewer.firelight.FireSetupTask
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireWideButton
import app.hearth.skewer.firelight.FireWideSpec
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
    /** The page that brings saves over, null without Peanuts on this device. */
    @JvmField var bringSaves: Runnable? = null
    /** The newest backup of Skewer's settings that was found, or the one this setup restored. */
    @JvmField var backup: SetupBackup? = null
}

/** [day]: when it was made; pressing asks which one, and before anything is replaced. */
class SetupBackup(@JvmField val day: String, @JvmField val restored: Boolean, @JvmField val press: Runnable)

/** One card of a step: what it is, its line, and for a task whether it is done. */
private class Choice(val title: String, val sub: String, val done: Boolean? = null, val run: () -> Unit)
/** One row of the box under the cards: a switch ([on]) or something that opens and shows its [value]. */
private class SetupRow(val title: String, val sub: String?, val on: Boolean? = null, val value: String = "", /** An open task of the last step: a coal. */ val open: Boolean = false, val run: () -> Unit)

private const val LOOK = "Look"
private const val CONFIRM = FireHearthWords.CONFIRM
private fun stepsOf(look: Boolean) = listOfNotNull("Welcome", "From your console", "Folders", if (look) LOOK else null, "Done")

/** The screen that shows the setup now, null without one. */
internal var setupOf by mutableStateOf<android.app.Activity?>(null)

/** The first start, in the kit's setup frame: four steps with Hearth's look, five with Skewer's own. The kit's logo grows with each. */
@Composable
fun SetupScreen(s: SetupFacts, setKeys: (Keys) -> Unit, start: Int = 0) {
    val c = LocalContext.current
    val pal = LocalFire.current
    val anim = LocalAnim.current
    // the windows over it show no hints, as it has none itself ([WindowPlace])
    androidx.compose.runtime.DisposableEffect(c) { val a = activityOf(c); setupOf = a; onDispose { if (setupOf === a) setupOf = null } }
    val v = SkewerLook.version
    val there = remember(v) { SkewerLook.hearthThere(c) }
    val steps = stepsOf(look = !(there && remember(v) { SkewerLook.followsHearth(c) }))
    var at by rememberSaveable { mutableStateOf(start) }
    val step = at.coerceIn(steps.indices)
    val name = steps[step]
    val first = remember(name) { FocusRequester() }
    val nextSpot = remember(name) { FocusRequester() }
    val usesHearth = s.hearthFolder != null && s.hearthFolder in s.games
    fun games(n: Int) = if (n == 1) "1 game" else "$n games"
    val access = Choice("File access", if (s.access) "Allowed. Skewer can read your game folder" else "Allow it, so Skewer can read your game folder", s.access) { s.allow.run() }
    val keys = Choice(if (name == "Done") "Choose your keys" else "Keys", if (s.keysWrong) "No keys in that file. Choose another" else if (s.keys) "Set, from your own console" else if (name == "Done") "Your prod.keys file" else "Choose your prod.keys", s.keys && !s.keysWrong) { s.pickKeys.run() }
    val firmware = Choice(if (name == "Done") "Choose the firmware" else "Firmware", if (s.firmware) "Added, from your own console" else if (name == "Done") "A folder or a zip from your console" else "Choose a folder or a zip", s.firmware) { s.pickFirmware.run() }
    // offered before anything it would replace is chosen; what was chosen by hand here stays all the same (SetupMarks)
    val backup = s.backup?.let { b -> if (b.restored) Choice("Restored", "From ${b.day}. Press to choose another", true) { b.press.run() } else Choice("Restore a backup", "Found: ${b.day}") { b.press.run() } }
    val missing = ArrayList<Choice>()
    var title = ""; var text = ""; var theme: String? = null
    var cards = emptyList<Choice>(); var rows = emptyList<SetupRow>()
    when (name) {
        "Welcome" -> {
            title = "Welcome to Skewer"; text = "Skewer turns Switch games you dumped yourself into Android games."
            cards = listOfNotNull(access, backup)
            val hearths = there && remember(v) { SkewerLook.hearthButtons(c) }
            rows = listOfNotNull(
                if (there) SetupRow(FireHearthWords.MATCH, FireHearthWords.matchSub(), on = SkewerLook.followsHearth(c)) { SetupMarks.choose(c, SetupMarks.MATCH); SkewerLook.put(c, "follow_hearth", !SkewerLook.followsHearth(c)) } else null,
                if (there && SkewerLook.hearthConfirms(c)) SetupRow(FireHearthWords.LAYOUT, FireHearthWords.LAYOUT_SUB, on = hearths) { SetupMarks.choose(c, SetupMarks.LAYOUT); SkewerLook.put(c, "hearth_buttons", !SkewerLook.hearthButtons(c)) } else null,
                if (s.hearthFolder != null) SetupRow("Hearth\u2019s game folder", if (!usesHearth) "Use the same games" else when (s.hearthFound) { -1 -> "Looking for games"; 0 -> "No Switch games in it yet"; else -> "${games(s.hearthFound)} in it" }, on = usesHearth) { if (usesHearth) s.dropHearth?.run() else s.useHearth.run() } else null,
                if (!FireController.inUse) null
                else if (!hearths) SetupRow(CONFIRM, if (remember(v) { SkewerLook.letterKnown(c) }) FireHearthWords.confirmSet(SkewerLook.letter(c, true)) else FireHearthWords.CONFIRM_SUB) { ConfirmAsk.learn(c, setup = true) }
                else if (!SkewerLook.hearthLetter(c)) SetupRow(LETTER_ROW, "As printed on the button you confirm with", value = if (remember(v) { SkewerLook.letterKnown(c) }) SkewerLook.letter(c, true) else "") { ConfirmAsk.letter(c) }
                else null,
            )
            // without a row of Hearth's it is a card like the others
            if (rows.size == 1 && rows[0].title == CONFIRM) {
                val r = rows[0]
                cards = cards + Choice(CONFIRM, r.sub!!, run = r.run)
                rows = emptyList()
            }
        }
        "From your console" -> {
            title = "What comes from your console"; text = "Skewer only builds games you dumped yourself. It brings no games, keys or firmware, and never downloads any."
            cards = listOf(keys, firmware, Choice("Games", if (s.games.isEmpty()) "Choose the folder with your games" else (if (usesHearth) "Hearth folder" else s.games.first().substringAfterLast('/')) + ", ${games(s.found)} found", s.games.isNotEmpty()) { s.pickGames.run() })
        }
        "Folders" -> {
            title = "Where things go"; text = "All optional, and you can change them later in Settings."
            cards = listOfNotNull(
                Choice("Build folder", s.builds?.let(::place) ?: "On this device, with Skewer") { s.pickBuilds.run() },
                Choice("Saves folder", s.saves?.let(::place) ?: "In Skewer\u2019s storage. Deleted if you uninstall Skewer") { s.pickSaves?.run() },
                s.bringSaves?.let { b -> Choice(BRING, "All games at once, from its backups") { b.run() } },
            )
        }
        LOOK -> {
            title = "Make it yours"; text = "You find both in Settings too."
            val mode = remember(v) { SkewerLook.modeName(c) }
            val now = MODES.entries.firstOrNull { it.value == mode }?.key ?: "Dark"
            theme = now
        }
        else -> {
            if (!s.access) missing += access
            if (s.games.isEmpty()) missing += Choice("Choose a folder", "The folder with the games you dumped", false) { s.pickGames.run() }
            else if (s.found == 0 && !Model.scanning) missing += Choice("Another folder", "Or put your games into the one you chose", false) { s.pickGames.run() }
            val build = s.open > 0 || s.found == 0
            if (build && (!s.keys || s.keysWrong)) missing += keys
            if (build && !s.firmware) missing += firmware
            val what = listOfNotNull(if (keys in missing) "keys" else null, if (firmware in missing) "firmware" else null).joinToString(" and ")
            title = if (missing.isEmpty()) "The fire is lit" else "Almost ready"
            text = when {
                !s.access -> "Skewer can\u2019t read your files yet."
                s.games.isEmpty() -> "Skewer doesn\u2019t know yet where your games are."
                s.found == 0 -> if (Model.scanning) "Skewer is looking through your game folder." else "There are no games in your folder yet."
                missing.isNotEmpty() -> "${games(s.found)} found, but Skewer can only build ${if (s.found == 1) "it" else "them"} with the $what from your console."
                s.open > 0 -> (if (s.open == 1) "1 game is" else "${s.open} games are") + " waiting to be built." + (s.time?.let { " That takes $it, and you" } ?: " You") + " can play each one as soon as it is ready."
                s.found == 1 -> "Your game is built already and ready to play."
                else -> "Your ${s.found} games are built already and ready to play."
            }
            // several are rows of one box, what is missing first; a single one is a card
            if (missing.size == 1) cards = missing else rows = missing.map { m -> SetupRow(m.title, m.sub, open = true, run = m.run) }
        }
    }
    val last = step == steps.lastIndex
    val open = cards.firstOrNull { it.done == false } ?: missing.firstOrNull()
    val choice = last && missing.isEmpty() && s.open > 0   // Build later or Build all now
    val word = if (last) (if (choice) "Build all now" else if (!s.access || s.games.isEmpty()) "Open Skewer" else "Show my games") else fireSetupNext(cards.any { it.done != null }, open == null)
    val next: () -> Unit = { FireSounds.play(FireSound.Select); if (last) { s.finish.accept(s.kitsNow); if (choice) s.buildAll.run() } else at = step + 1 }
    val back: () -> Unit = { if (step > 0) { FireSounds.play(FireSound.Back); at = step - 1 } else if (s.leave != null) { FireSounds.play(FireSound.Back); s.leave?.run() } else Closing.back(SkewerPages.activity()) }
    SideEffect { setKeys(Keys(b = back)) }
    // Welcome starts on a backup that was found, then on "Confirm button" until that button is learned, then on Next
    val asks = rows.any { it.title == CONFIRM } || cards.any { it.title == CONFIRM }
    val learn = asks && !remember(v) { SkewerLook.letterKnown(c) }
    val learned = asks && !learn
    val knew = remember(name) { learned }
    val offered = backup?.takeIf { name == "Welcome" && it.done == null }
    // a controller that is noticed later brings its row, and the focus goes there too
    LaunchedEffect(name, s.access, learned, offered == null, FireController.inUse) { (if (offered != null && learned == knew) first else if (learn) first else if (learned) nextSpot else if (open != null || name == "Folders" || name == LOOK) first else nextSpot).take() }
    // a low screen or large letters: the step's words scroll with what it holds, so the title and the buttons keep their room
    val low = LocalConfiguration.current.screenHeightDp / androidx.compose.ui.platform.LocalDensity.current.fontScale < 400
    val narrow = upright() || LocalConfiguration.current.screenWidthDp < 700
    // a message stands above the large buttons
    androidx.compose.runtime.DisposableEffect(Unit) { wideHigh = FireWideSpec.run { BUTTON + EDGE }; onDispose { wideHigh = 0.dp } }
    Ground(over = { if (step == 0) Closing.Note(this, FireWideSpec.run { BUTTON + EDGE }) }) {
        FireSetupFrame(
            FireApp.Skewer, pal, steps, step, title, text = if (low) null else text, compact = narrow, upright = upright(), animate = anim,
            modifier = Modifier.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.ime),   // the buttons stand above an open keyboard
            content = {
                val per = if (upright()) 1 else 2
                val scroll = remember(name) { androidx.compose.foundation.ScrollState(0) }
                val lines = cards.chunked(per)
                val tasks: @Composable (Boolean) -> Unit = { scrolls ->
                    lines.forEachIndexed { at, row ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            row.forEach { o ->
                                Press(o.run, Modifier.weight(1f).fillMaxHeight(), onFocus = { RowsState.focused = o.title }, focus = if (o === (offered ?: if (learn) cards.firstOrNull { it.title == CONFIRM } else open ?: if (name == "Folders") cards[1] else null)) first else null) { f ->
                                    if (scrolls) FireScrollEnds(f, at == 0, at == lines.lastIndex && rows.isEmpty(), scroll, anim)
                                    FireOptionCard(o.title, o.sub, pal, f, Modifier.fillMaxWidth().fillMaxHeight(), animate = anim, task = o.done?.let { FireSetupTask(it, o === open) })
                                }
                            }
                            repeat(per - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                // the kit's box: Hearth's rows on the first step, what is still open on the last
                val box: @Composable (Modifier, androidx.compose.foundation.ScrollState?) -> Unit = { m, own ->
                    FireSetupRows(pal, m, own) {
                        rows.forEachIndexed { i, r ->
                            Press(r.run, onFocus = { RowsState.focused = r.title }, focus = if (r.open && i == 0 || offered == null && learn && r.title == CONFIRM) first else null) { f ->
                                FireScrollEnds(f, i == 0 && (own != null || cards.isEmpty()), i == rows.lastIndex, own ?: scroll, anim)
                                FireSettingRow(r.title, pal, f, sub = r.sub, ember = if (r.open) false else null, animate = anim) { if (r.on != null) FireSwitch(r.on, pal, onFocusFill = f) else FireSettingValue(r.value, pal, f, animate = anim) }
                            }
                        }
                    }
                }
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                    val air = 12.dp   // the room around keeps the focus's glow whole
                    val letters = androidx.compose.ui.platform.LocalDensity.current.fontScale
                    // the cards stand still and the box scrolls in the room that is left, as long as that holds a row and the next one's name; where it doesn't, all of it scrolls together
                    val left = maxHeight - (if (low) 60.dp * letters else 0.dp) - (96.dp * letters + air) * lines.size
                    if (rows.isNotEmpty() && left >= 100.dp * letters) Column(Modifier.wider(air).padding(air), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (low) BasicText(text, style = fireText(FireType.SETUP_TEXT, pal.sub, FontWeight.Normal).copy(lineHeight = 24.sp))
                        tasks(false)
                        box(Modifier.weight(1f, fill = false), scroll)
                    }
                    // what a step holds scrolls when it doesn't fit, never the title or the buttons
                    else Column(Modifier.wider(air).fireListFade(scroll).verticalScroll(scroll).padding(air), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (low) BasicText(text, style = fireText(FireType.SETUP_TEXT, pal.sub, FontWeight.Normal).copy(lineHeight = 24.sp))
                        tasks(true)
                        theme?.let { now -> ThemeRow(now, first); Column { AccentChoice() } }
                        if (rows.isNotEmpty()) box(Modifier, null)
                    }
                }
            },
            buttons = {
                // the key that goes back, with the letter printed on it, only while a controller is in use
                val key = if (app.hearth.skewer.firelight.fireControllerInUse(SkewerLook.controller(c))) SkewerLook.printed(c, "B") else null
                if (step > 0 || s.leave != null) Press(back, sound = null) { f -> FireWideButton("Back", pal, f, key = key, animate = anim) }
                if (choice) Press({ s.finish.accept(s.kitsNow) }) { f -> FireWideButton("Build later", pal, f, animate = anim) }
                Press(next, onFocus = { RowsState.focused = word }, focus = nextSpot, sound = null) { f -> FireWideButton(word, pal, f, main = word != "Skip", animate = anim) }
            },
        )
    }
}

/** The four themes side by side, as in the setup of Hearth and Wildfire. A finger or A takes one at once; the step starts on the current one. */
@Composable
private fun ThemeRow(now: String, focus: FocusRequester) {
    val c = LocalContext.current
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val pill = RoundedCornerShape(50)
    // too narrow for one line (a phone held upright, large letters): two and two
    val per = if (LocalConfiguration.current.screenWidthDp / androidx.compose.ui.platform.LocalDensity.current.fontScale < 380) 2 else 4
    Column(Modifier.fireGlass(pal, if (per == 4) pill else RoundedCornerShape(24.dp)).padding(3.dp)) {
        THEMES.chunked(per).forEach { line ->
            Row { line.forEach { name ->
                Press({ SkewerLook.choose(c, "mode", MODES.getValue(name)) }, focus = if (name == now) focus else null) { f ->
                    androidx.compose.foundation.layout.Box(
                        Modifier.height(40.dp).fireFocus(f, FireFocusKind.Dense, 20.dp, pal, anim).clip(pill)
                            .fireFocusFill(f, pal, pill, anim, if (name == now) Modifier.background(pal.text.copy(alpha = 0.14f), pill) else Modifier)
                            .padding(horizontal = 16.dp),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) { BasicText(name, style = fireText(FireType.BODY, fireInk(f, pal.onFocus, pal.text, anim), if (name == now) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1) }
                }
            } }
        }
    }
}
