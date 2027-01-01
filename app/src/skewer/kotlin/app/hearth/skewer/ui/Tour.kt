package app.hearth.skewer.ui

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireTourCard
import app.hearth.skewer.firelight.FireTourSpec
import app.hearth.skewer.firelight.FireTourVeil
import app.hearth.skewer.firelight.FireTouchSpec
import dev.peanuts.ingame.Pop

/** One card: what it says, the item it explains ([target], a name from [tourSpot]; null: none), and its buttons' own words. */
class TourStep(val title: String, val text: String, val target: String? = null, val corner: Dp = 16.dp, val next: String = "Next", val done: (() -> Unit)? = null,
    /** A row of a list: the hole leaves the next row alone. */ val row: Boolean = false,
    /** On a square screen: the card at the top, over the header, and the library gives way until the whole item stands clear under it ([tourPush]). */ val clear: Boolean = false)

/** Where the items a tour shows really are on this screen, however it is held. */
internal val tourSpots = mutableStateMapOf<String, Rect>()
internal fun Modifier.tourSpot(name: String): Modifier = this.onGloballyPositioned { tourSpots[name] = it.boundsInRoot() }
/** How far the library moves down for a card with [TourStep.clear]. */
internal var tourPush by mutableStateOf(0.dp)
/** Where the card stands, for the tests. */
internal var tourCard = Rect.Zero
/** One of several items that a card explains together, by its number: the hole goes round them all. */
internal val tourParts = mutableStateMapOf<String, Map<Int, Rect>>()
internal fun Modifier.tourSpot(name: String, part: Int): Modifier = this.onGloballyPositioned { c ->
    tourParts[name] = tourParts[name].orEmpty() + (part to c.boundsInRoot())
    tourSpots[name] = tourParts.getValue(name).values.let { l -> Rect(l.minOf { it.left }, l.minOf { it.top }, l.maxOf { it.right }, l.maxOf { it.bottom }) }
}

/** The veil with its hole round the whole item and the card beside it; the real focus is on the card's button. */
@Composable
fun Tour(steps: List<TourStep>, at: Int, go: (Int) -> Unit, end: () -> Unit, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val d = LocalDensity.current
    val s = steps[at]
    val target = s.target?.let { tourSpots[it] }?.takeIf { it.width > 0 && it.height > 0 }
    val first = remember(at) { FocusRequester() }
    val back: (() -> Unit)? = if (at > 0) ({ FireSounds.play(FireSound.Back); go(at - 1) }) else null
    val skip = { FireSounds.play(FireSound.Back); end() }
    val next: () -> Unit = { if (at == steps.lastIndex) { end(); s.done?.invoke() } else go(at + 1) }
    // Start only ends the tour, on every card. "Start Skip tour" stands in the bar, or where no hints show a button on the card, never both; a last card whose button only ends the tour has neither
    val ends = at == steps.lastIndex && s.done == null
    SideEffect { setKeys(Keys(b = back ?: {}, start = skip)) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LaunchedEffect(at) { first.take() }
        FireTourVeil(pal, target, s.corner, hole = if (s.row) FireTourSpec.HOLE_ROW else FireTourSpec.HOLE)
        val room = maxHeight - FireSpec.BAR - 12.dp
        val gap = 12.dp + FireTourSpec.HOLE
        val strip = stripHigh()
        val spot = if (target == null) null else with(d) { androidx.compose.ui.unit.DpRect(target.left.toDp(), target.top.toDp(), target.right.toDp(), target.bottom.toDp()) }
        // it never covers what it marks: where it has no room over the item, under it or beside it, it gets narrower and stands beside it
        var slim by remember(at) { mutableStateOf(false) }
        var high by remember { mutableStateOf(230.dp) }
        // and where large letters alone take the last room, its letters are the usual ones, as in "About this setting"
        var usual by remember(at) { mutableStateOf(false) }
        val floor = maxHeight - (if (hinted()) FireSpec.BAR else FireTouchSpec.HEIGHT)
        val (before, behind) = if (spot == null) 0.dp to 0.dp else spot.left - gap - 8.dp to maxWidth - 8.dp - spot.right - gap
        val w = minOf(FireTourSpec.CARD_WIDTH, maxWidth - 32.dp, if (slim) maxOf(before, behind) else maxWidth)
        val over = 4.dp; val apart = 14.dp   // the same closer, where every dp counts
        SideEffect {
            val to = if (!s.clear || spot == null) 0.dp
            else if (slim) (floor - 2.dp - (spot.bottom - tourPush)).coerceIn(-FireSpec.EDGE, 0.dp)   // beside it: only up, as far as its lower edge needs
            else (tourPush + over + high + apart - spot.top).coerceAtLeast(0.dp)
            if (to - tourPush > 0.5.dp || tourPush - to > 0.5.dp) tourPush = to
        }
        DisposableEffect(Unit) { onDispose { tourPush = 0.dp } }
        // beside the item where there is room: right of it, left of it, under it, over it
        val (x, y) = when {
            slim && spot != null -> (if (behind >= before) spot.right + gap else spot.left - gap - w) to (spot.top + (spot.bottom - spot.top - high) / 2).coerceAtMost(floor - 8.dp - high)
            s.clear && spot != null -> spot.left to over
            spot == null -> (maxWidth - w) / 2 to ((room - high) / 2)
            spot.right + gap + w <= maxWidth - 8.dp && spot.bottom - spot.top > 60.dp -> spot.right + gap to (if (spot.bottom - spot.top > 60.dp) spot.top + (spot.bottom - spot.top - high) / 2 else spot.top)
            spot.left - gap - w >= 4.dp && spot.left > maxWidth / 2 && spot.top > 60.dp || spot.left - gap - w >= 4.dp && spot.bottom - spot.top > 200.dp -> spot.left - gap - w to (if (spot.bottom - spot.top > 200.dp) spot.top + (spot.bottom - spot.top - high) / 2 else spot.top)
            spot.bottom + gap + high <= room -> (if (spot.right > maxWidth * 0.7f) spot.right - w else spot.left) to spot.bottom + gap
            // a small item at the left edge: the card begins where it does
            else -> (if (spot.left < maxWidth / 4 && spot.right - spot.left < w / 2) spot.left else spot.left + (spot.right - spot.left - w) / 2) to spot.top - gap - high
        }
        Box(Modifier.offset(x.coerceIn(8.dp, (maxWidth - w - 8.dp).coerceAtLeast(8.dp)), y.coerceIn(if (s.clear) over else strip + 8.dp, (room - high).coerceAtLeast(if (s.clear) over else strip + 8.dp))).onGloballyPositioned {
            high = with(d) { it.size.height.toDp() }; tourCard = it.boundsInRoot()
            if (!slim && spot != null && maxOf(before, behind) >= 280.dp) slim = if (s.clear) over + high + apart + (spot.bottom - spot.top) > floor
                else tourCard.overlaps(target!!) && spot.top - gap - high < strip + 8.dp && spot.bottom + gap + high > room
            else if (!usual && !slim && !s.clear && spot != null && d.fontScale > 1f && tourCard.overlaps(target!!) && spot.top - gap - high < strip + 8.dp && spot.bottom + gap + high > room) usual = true
        }) { androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides if (usual) androidx.compose.ui.unit.Density(d.density, 1f) else d) {
            FireTourCard(s.title, s.text, at, steps.size, pal, Modifier.widthIn(max = w)) {
                TourButtons(Modifier.weight(1f)) {
                    if (back != null) Press(back, sound = null) { f -> FireButton("Back", pal, f, style = FireButtonStyle.Quiet, animate = anim) }
                    if (!ends && !hinted()) Press({ end() }, sound = FireSound.Back) { f -> FireButton("Skip tour", pal, f, style = FireButtonStyle.Quiet, animate = anim) }
                    Press(next, focus = first) { f -> FireButton(s.next, pal, f, style = FireButtonStyle.Primary, animate = anim) }
                }
            }
        } }
        // the lit item stands in the bar itself (Builds): its room stays free, and the kit's bar drops "B Back" first, which the card's own button says too
        val inBar = if (spot != null && spot.top >= maxHeight - FireSpec.BAR - 1.dp) (spot.right - side()).coerceAtLeast(0.dp) else 0.dp
        Box(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars)) {
            SkewerBar(pal, listOfNotNull(FireHint("A", if (at == steps.lastIndex) s.next else "Next", onClick = next), back?.let { FireHint("B", "Back", onClick = it) }, if (ends) null else FireHint("Start", "Skip tour", onClick = skip)), side = side()) { if (inBar > 0.dp) androidx.compose.foundation.layout.Spacer(Modifier.width(inBar)) }
        }
    }
}

/** A card's buttons: from the left, the last one exactly at the right edge. With large letters three may not fit beside each other: the last one then stands below, still at the right. */
@Composable
private fun TourButtons(modifier: Modifier, buttons: @Composable () -> Unit) = Layout(buttons, modifier) { all, room ->
    val gap = 10.dp.roundToPx()
    val wide = room.maxWidth
    val l = all.map { it.measure(Constraints(maxWidth = wide)) }
    val spots = ArrayList<Pair<Int, Int>>()
    var x = 0; var y = 0; var high = 0
    l.forEachIndexed { i, b ->
        if (x > 0 && x + b.width > wide) { x = 0; y += high + gap; high = 0 }
        spots += (if (i == l.lastIndex) wide - b.width else x) to y
        x += b.width + gap; high = maxOf(high, b.height)
    }
    layout(wide, y + high) { l.forEachIndexed { i, b -> b.placeRelative(spots[i].first, spots[i].second) } }
}

/** The tour of the library, once after the first setup and again from Settings, System. */
object SkewerTour {
    var on by mutableStateOf(false)
    var at by mutableStateOf(0)
    /** The first setup is done, or the player asked for the tour again: it starts with the library, and the quick menu's in the next game. */
    @JvmStatic fun due(a: Activity) { SkewerLook.prefs(a).edit().putBoolean("tour_due", true).commit(); MenuTour.seen(a, false) }
    fun start(a: android.content.Context) { if (SkewerLook.prefs(a).getBoolean("tour_due", false)) { SkewerLook.prefs(a).edit().putBoolean("tour_due", false).apply(); at = 0; on = true } }

    /** [phone]: Builds, Search and Menu stand in a row at the bottom, and no hints. [square]: a square screen, where the card of a game is short so that the whole game stands clear (Paul, 1 January 2027); [moves]: the library there can give way (the grid). */
    internal fun steps(games: Boolean, touch: Boolean, phone: Boolean, square: Boolean = false, moves: Boolean = true, choose: () -> Unit): List<TourStep> = listOfNotNull(
        TourStep("Welcome to Skewer", "A few short cards show the buttons that matter. You can see this tour again in Settings, System."),
        TourStep("Your games", (if (touch) "The tabs" else "L1 and R1 switch the tabs") + (if (touch) " show " else ": ") + "all games, your favorites, the ones you played last, the ones ready to play and the ones still to build.", "tabs", 23.dp),
        if (!games) null else if (square) TourStep("One game", if (touch) "Tap it for its page, hold it for its options." else SkewerPages.letter() + " opens its page, X its options, Y makes it a favorite.", "game", 14.dp, clear = moves)
        else TourStep("One game", if (touch) "Tap it to open its page, where you play or build it. Hold it for its options." else SkewerPages.letter() + " opens its page, where you play or build it. X opens its options. Y makes it a favorite. L2 and R2 jump to the next letter.", "game", 14.dp),
        TourStep("Each game is built once", "That takes a few minutes, and you can play other games meanwhile. Builds shows what is being built and what waits.", "builds", if (phone) 28.dp else 22.dp),
        TourStep("Search and menu", "Search finds a game by its name. " + (if (phone) "The button beside it" else "After the tour, Start") + " opens the menu, with Settings, the view of your games, sorting and looking for new ones.", "buttons", 22.dp),
        if (games) TourStep("You\u2019re set", "If a game doesn\u2019t start, its page has Help with the log. In a game, the quick menu has everything else. It has a tour of its own.", next = "Start playing")
        else TourStep("Now add your games", "Choose the folder with the games you dumped yourself. Skewer finds them there, and builds them when you say so.", next = "Choose a folder", done = choose),
    )
}

/** The quick menu's tour over the running game: three cards, the menu opening behind the second. */
object MenuTour {
    interface Host { fun open(); fun close(); /** Where an item is on the screen, null when it is not there. */ fun spot(name: String): android.graphics.Rect? }

    /**
     * Whether it was seen. A file of its own and not a setting: the game's process writes it, and the library's, which holds the settings in memory, wrote its
     * older ones over it. "menu_tour_seen": where it stood before.
     */
    private fun mark(c: android.content.Context) = java.io.File(c.applicationContext.filesDir, "skewer-menu-tour-seen")
    @JvmStatic fun seen(c: android.content.Context): Boolean = mark(c).exists() || SkewerLook.prefs(c).getBoolean("menu_tour_seen", false)
    @JvmStatic fun seen(c: android.content.Context, on: Boolean) {
        if (on) runCatching { mark(c).createNewFile() } else { mark(c).delete(); SkewerLook.prefs(c).edit().remove("menu_tour_seen").commit() }
    }

    @JvmStatic fun start(a: Activity, host: Host) {
        var at by mutableStateOf(0)
        var keys = Keys()
        var end = {}
        val v = skewerView(a) {
            LaunchedEffect(at) {
                if (at > 0) repeat(40) {   // the menu slides in, and its rows settle: the hole follows their real places
                    for (n in listOf("menu-tabs", "menu-saves")) host.spot(n)?.let { r -> tourSpots[n] = Rect(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat()) } ?: tourSpots.remove(n)
                    kotlinx.coroutines.delay(50)
                }
            }
            Tour(menuSteps(), at, { i -> if (i == 1 && at == 0) host.open(); if (i == 0) host.close(); at = i }, { end() }, { keys = it })
        }
        var start = false
        val d = Pop.full(a, v) { _, code, e ->
            val down = e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0
            val cb = Pop.keys.apply(e.deviceId)
            when {
                // when it comes up again: the game behind sees nothing of that press
                code == KeyEvent.KEYCODE_BUTTON_START -> { if (down) start = true else if (e.action == KeyEvent.ACTION_UP && start) keys.start?.invoke(); true }
                e.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT -> { if (e.action == KeyEvent.ACTION_DOWN) Focused.moved = true; false }
                code == cb[1] || code == KeyEvent.KEYCODE_BACK -> { if (down) keys.b?.invoke(); true }
                code == cb[0] || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER -> { if (down) Focused.click?.invoke(); true }
                code in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_MODE -> { if (down) keys.of(code)?.invoke(); true }
                else -> false
            }
        }
        d.window?.setDimAmount(0f)   // the veil dims, with its hole
        end = { d.dismiss() }
        d.setOnDismissListener { seen(a, true); host.close() }
    }

    internal fun menuSteps() = listOf(
        TourStep("The quick menu", "Back opens it while you play, by button or by swipe, and closes it again. The game goes on until you pause it there."),
        TourStep("Its tabs", "L1 and R1 switch them: the game, performance, display, mods and cheats, controls, and the menu itself.", "menu-tabs", 21.dp),
        TourStep("Go back to a save", "When the game saves, Skewer keeps a copy with its picture. From here you go back to one. Your newest save stays.", "menu-saves", 16.dp, next = "Close the tour", row = true),
    )
}
