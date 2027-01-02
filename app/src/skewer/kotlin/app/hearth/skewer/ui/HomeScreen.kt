package app.hearth.skewer.ui

import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.hearth.skewer.firelight.fireSearchOrder
import app.hearth.skewer.firelight.FireSearchEmpty
import app.hearth.skewer.firelight.FireWork
import app.hearth.skewer.firelight.FireTouchSpec
import app.hearth.skewer.firelight.FireTouchItem
import app.hearth.skewer.firelight.FireTouchBar
import app.hearth.skewer.firelight.FireBarButton
import app.hearth.skewer.firelight.FireType
import android.graphics.Bitmap
import android.text.format.DateUtils
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireContinueTile
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireHintItem
import app.hearth.skewer.firelight.FireHintKey
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIconButton
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireKeyGrid
import app.hearth.skewer.firelight.FireKeys
import app.hearth.skewer.firelight.FireField
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireMenuPanel
import app.hearth.skewer.firelight.FireMenuRows
import app.hearth.skewer.firelight.FireMenuScrim
import app.hearth.skewer.firelight.FireMissingCover
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.FirePopupMenu
import app.hearth.skewer.firelight.FireRow
import app.hearth.skewer.firelight.FireScrim
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.FireScrollTab
import app.hearth.skewer.firelight.FireScrollTabLabel
import app.hearth.skewer.firelight.FireScrollTabs
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireStatus
import app.hearth.skewer.firelight.FireTile
import app.hearth.skewer.firelight.fireCaps
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireMark
import kotlinx.coroutines.launch

/** What the library does that is not a game's: Peanuts' screens behind it. */
interface HomeActions {
    fun settings()
    fun builds()
    fun buildAll()
    fun addGames()
    fun access()
    fun rescan()
    fun setup() {}
}

/** Kept while the app runs, so coming back from a game's page finds the same place. */
internal object HomeState {
    var tab by mutableStateOf("all")
    /** The game or card the controller stood on last. */
    var at: String? = null
    var options by mutableStateOf<HomeGame?>(null)
    var start by mutableStateOf(false)
    var search by mutableStateOf(false)
    /** What is typed there, still there after a game's page. */
    var words by mutableStateOf("")
    val bounds = HashMap<String, Rect>()
    /** The lower edge of the menu on X while it is open, for the tests. */
    var menuEnds: Float? = null
    var menuTop = 0f
    var menuStrip = 0f
    /** Opens a tab with the focus on its first game: what L1, R1, a tap on the tab and the button of an empty tab do. The library sets it. */
    var go: (String) -> Unit = { tab = it }
}

internal val TABS = listOf(FireScrollTab("all", "All"), FireScrollTab("favorites", "Favorites"), FireScrollTab("recent", "Recent"), FireScrollTab("ready", "Ready", lineBefore = true), FireScrollTab("build", "To build"))

internal fun shownIn(tab: String, games: List<HomeGame>, favorites: List<String>, sort: Int = 1): List<HomeGame> = when (tab) {
    "favorites" -> sorted(games.filter { it.id in favorites }, sort)
    "recent" -> games.filter { it.used > 0 }.sortedByDescending { it.used }
    "ready" -> sorted(games.filter { it.kind == 0 }, sort)
    "build" -> sorted(games.filter { it.kind == 1 || it.kind == 2 }, sort).sortedBy { it.kind != 2 }
    else -> sorted(games, sort)
}

/** Peanuts' four orders (Settings, Library, Sort by); what cannot be played yet stands at the end. */
private fun sorted(l: List<HomeGame>, sort: Int): List<HomeGame> {
    val most: (HomeGame) -> Long = when (sort) { 0 -> { g -> g.used }; 2 -> { g -> g.added }; 3 -> { g -> g.playedMs }; else -> { _ -> 0L } }
    return l.sortedWith(compareBy({ it.kind == 3 }, { -most(it) }, { it.name.lowercase() }))
}

/** "2 h ago", "Yesterday": when a game was played last. */
internal fun ago(ms: Long): String = DateUtils.getRelativeTimeSpanString(ms, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
internal fun hours(ms: Long): String? = when { ms < 60_000 -> null; ms < 3_600_000 -> "${ms / 60_000} min"; else -> "${ms / 3_600_000} h" }

/** Starts a game: its sound is the launch, not the press. */
private fun start(g: HomeGame) { FireSounds.play(FireSound.Launch); g.actions.start() }

/** What a list of games does, the same objects for as long as the library shows. */
internal class Stay(val spot: (String) -> FocusRequester, val on: (HomeGame) -> Unit, val tap: (HomeGame) -> Unit, val options: (HomeGame) -> Unit, val now: () -> HomeGame?)

@Composable
fun HomeScreen(actions: HomeActions, setKeys: (Keys) -> Unit) {
    val c = LocalContext.current
    val games = Model.games
    val look = SkewerLook.version
    val sort = remember(look) { SkewerLook.sort(c) }
    // the tour shows the library as Grid: only there every card has room beside the game it marks. The player's own view comes back with its end
    val view = if (SkewerTour.on) 0 else remember(look) { SkewerLook.view(c) }
    val showcase = view == 2
    val list = remember(games, HomeState.tab, sort, Model.favorites.toList()) { shownIn(HomeState.tab, games, Model.favorites, sort) }
    val scope = rememberCoroutineScope()
    val grid = rememberLazyGridState()
    val lazy = rememberLazyListState()
    val row = rememberLazyListState()
    val spots = remember { mutableStateMapOf<String, FocusRequester>() }
    fun spot(id: String) = spots.getOrPut(id) { FocusRequester() }
    val pageFirst = remember(look) { SkewerLook.gamePageFirst(c) }
    var focused by remember { mutableStateOf(HomeState.at) }

    val last = if (HomeState.tab == "all") games.filter { it.kind == 0 && it.used > 0 && it.listed }.maxByOrNull { it.used } else null
    // the three cards stand over the grid; in Showcase the game played last is the wide one at the start
    val goOn = last.takeIf { view == 0 }
    val update = if (HomeState.tab == "all" && view == 0) games.firstOrNull { it.found != null } else null
    val queue = if (HomeState.tab == "all" && view == 0) Model.queue else null
    val shown = remember(list, showcase, last) { if (showcase && last != null) listOf(last) + list.filter { it.id != last.id } else list }

    fun favorite(g: HomeGame) {
        val on = g.id !in Model.favorites
        if (on) Model.favorites += g.id else Model.favorites -= g.id
        SkewerLook.prefs(c).edit().putStringSet("favorites", Model.favorites.toSet()).apply()
        FireSounds.play(if (on) FireSound.Favorite else FireSound.Back)
    }
    val upShow = showcase && upright()
    fun tap(g: HomeGame) { if (g.kind == 2) g.actions.builds() else if (g.kind != 0 || pageFirst && !upShow) g.actions.page(null) else start(g) }
    /** Whether A on it opens its page; where it does something else, the menu has a row for the page. */
    fun leads(g: HomeGame, at: String) = g.kind != 2 && (g.kind != 0 || at != "continue" && pageFirst && !upShow)
    suspend fun reveal(i: Int) {
        if (i < 0) return
        when { upShow -> {}; showcase -> row.scrollToItem(i); view == 1 -> lazy.scrollToItem((i - 1).coerceAtLeast(0)); else -> grid.scrollToItem(i + (if (goOn != null || update != null || queue != null) 1 else 0)) }
        androidx.compose.runtime.withFrameNanos { }
    }
    fun back(id: String?) = scope.launch { (when {
        shown.isNotEmpty() && upShow -> spot("showcase")
        id != null && (shown.any { it.id == id } || id == "continue" && goOn != null || id == "update" && update != null || id == "queue" && queue != null) -> spot(id)
        goOn != null -> spot("continue")
        shown.isNotEmpty() -> spot(shown.first().id)
        else -> spot("empty")
    }).take() }
    fun closeMenus() { val g = HomeState.options?.id; HomeState.options = null; HomeState.start = false; back(if (HomeState.at == "continue") "continue" else g ?: HomeState.at) }
    fun open(tab: String) {
        HomeState.tab = tab
        scope.launch {
            androidx.compose.runtime.withFrameNanos { }
            grid.scrollToItem(0); lazy.scrollToItem(0); row.scrollToItem(0)
            androidx.compose.runtime.withFrameNanos { }
            val first = shownIn(HomeState.tab, Model.games, Model.favorites, sort).firstOrNull()
            val best = if (HomeState.tab == "all" && view != 1) games.filter { it.kind == 0 && it.used > 0 && it.listed }.maxByOrNull { it.used } else null
            HomeState.at = if (best != null && view == 0) "continue" else (best ?: first)?.id
            (if (upShow) spots["showcase"] else if (best != null) spots[if (view == 0) "continue" else best.id] else if (first != null) spots[first.id] else spots["empty"])?.take()
        }
    }
    fun step(by: Int) { FireSounds.play(FireSound.Tab); open(TABS[(TABS.indexOfFirst { it.id == HomeState.tab } + by + TABS.size) % TABS.size].id) }
    SideEffect { HomeState.go = ::open }
    fun letter(by: Int) {
        val i = shown.indexOfFirst { it.id == HomeState.at }.coerceAtLeast(0)
        val sorted = shown.map { it.name.firstOrNull()?.uppercaseChar() ?: '#' }
        if (shown.isEmpty()) return
        val now = sorted[i]
        val next = if (by > 0) sorted.indices.firstOrNull { it > i && sorted[it] != now } ?: shown.lastIndex
        else { val before = sorted.indices.lastOrNull { it < i && sorted[it] != now }; if (before == null) 0 else sorted.indexOf(sorted[before]) }
        FireSounds.play(FireSound.Tab)
        if (upShow) { focused = shown[next].id; HomeState.at = shown[next].id; return }
        scope.launch { reveal(next); spot(shown[next].id).take() }
    }
    val game = shown.find { it.id == focused } ?: last.takeIf { focused == "continue" } ?: shown.firstOrNull().takeIf { upShow }
    val menus = HomeState.options != null || HomeState.start
    val a = LocalContext.current
    val chooseSort = { choose(a, "Sort by", listOf("Last played" to "Most recent first", "A to Z" to null, "Recently added" to "Newest in the library first", "Play time" to "Most hours first"), sort) { SkewerLook.sort(c, it) } }
    SideEffect {
        if (!HomeState.search && !SkewerTour.on) setKeys(
            if (menus) Keys(b = { FireSounds.play(FireSound.Back); closeMenus() }, start = { FireSounds.play(FireSound.Back); closeMenus() }, x = if (HomeState.options == null) null else ({ FireSounds.play(FireSound.Back); closeMenus() }))
            else Keys(
                x = { game?.let { FireSounds.play(FireSound.Select); OptionsHint.byKey = true; HomeState.options = it } }, y = { game?.let { favorite(it) } }, b = { Closing.back(SkewerPages.activity()) },
                start = { FireSounds.play(FireSound.Select); HomeState.start = true },
                l1 = { step(-1) }, r1 = { step(1) }, l2 = { letter(-1) }, r2 = { letter(1) },
            ),
        )
    }
    LaunchedEffect(Model.scanned, app.hearth.skewer.SkewerSplash.shows) {
        if (Model.scanned && !app.hearth.skewer.SkewerSplash.shows) { kotlinx.coroutines.delay(300); SkewerTour.start(c); if (SkewerTour.on) { HomeState.tab = "all"; grid.scrollToItem(0) } }
    }
    LaunchedEffect(view) {
        if (SkewerTour.on) { grid.scrollToItem(0); return@LaunchedEffect }   // its card has the focus
        repeat(3) { androidx.compose.runtime.withFrameNanos { } }
        val at = HomeState.at.let { if (it == "continue" && view != 0) last?.id else it }
        val i = shown.indexOfFirst { it.id == at }
        if (i > 0) reveal(i)
        back(at)
    }
    // the game with the focus says more about itself once it rests there
    LaunchedEffect(game?.id) { game?.let { g -> if (g.id !in Model.details) { kotlinx.coroutines.delay(250); g.actions.details { d -> Model.details[g.id] = d } } } }

    if (HomeState.search) {
        SearchScreen(games, setKeys, { tap(it) }, { g -> if (g.kind == 0 && !(pageFirst && !upShow)) "Play" else "Open" }, { favorite(it) }, { leads(it, it.id) }) { HomeState.words = ""; HomeState.search = false; back(HomeState.at) }
        return
    }

    val pal = LocalFire.current
    val anim = LocalAnim.current
    val primary = when { focused == "continue" -> "Play"; game != null && game.kind == 0 && (!pageFirst || upShow) -> "Play"; else -> "Open" }
    val on: (HomeGame) -> Unit = { g -> focused = g.id; HomeState.at = g.id }
    // the second screen follows once the focus rests: its card is made anew for each game
    LaunchedEffect(game?.id) { game?.let { g -> kotlinx.coroutines.delay(90); g.actions.focused() } }
    // the list's rows are given the same functions at every step, so only the two rows that change are drawn anew
    val tapNow by androidx.compose.runtime.rememberUpdatedState<(HomeGame) -> Unit>(::tap)
    val gameNow by androidx.compose.runtime.rememberUpdatedState(game)
    val stay = remember { Stay({ id -> spots.getOrPut(id) { FocusRequester() } }, { g -> focused = g.id; HomeState.at = g.id }, { g -> tapNow(g) }, { g -> HomeState.options = g }, { gameNow }) }
    // on a phone without a controller the row at the bottom has Builds, Search and Menu, and the header neither of the two
    val touchRow = !hinted()
    var barOn by remember { mutableStateOf(-1) }
    val tour = SkewerTour.steps(games.isNotEmpty(), androidx.compose.ui.platform.LocalView.current.isInTouchMode, touchRow, square = !upright() && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600, moves = view == 0) { actions.addGames() }
    val building = games.firstOrNull { it.kind == 2 && it.percent >= 0 }
    val work = building?.let { if (it.failed) FireWork.Failed else FireWork.Working }
    val progress = building?.takeIf { !it.failed }?.let { it.percent / 100f }
    val many = shown.size > 9 && !(upright() && view != 0)
    Screen(
        head = {
            FireMark(FireApp.Skewer, pal, 34.dp)
            Box(Modifier.tourSpot("tabs")) { FireScrollTabs(
                TABS, HomeState.tab, pal, animate = anim, keys = !upright() && hinted(), onL1 = { step(-1) }, onR1 = { step(1) },
                item = { _, t, isOn ->
                    Press({ if (HomeState.tab != t.id) open(t.id) }, sound = FireSound.Tab) { f ->
                        Box(Modifier.fireFocus(f, FireFocusKind.Dense, 18.dp, pal, anim)) { FireScrollTabLabel(t, isOn, f, pal, anim) }
                    }
                },
            ) }
        },
        right = {
            if (!touchRow) Box(Modifier.tourSpot("buttons")) { Press({ HomeState.search = true }) { f -> FireIconButton(FireIcons.search, "Search", pal, f, animate = anim) } }
        },
        barLeft = {
            if ((!SkewerTour.on || tour[SkewerTour.at.coerceAtMost(tour.lastIndex)].target == "builds")) FireBarButton("Builds", FireIcons.layers, pal, barOn == 0, Modifier.tourSpot("builds").upTo { back(HomeState.at) }.pressed({ actions.builds() }) { barOn = if (it) 0 else -1 }, work = work, progress = progress, animate = anim)
        },
        // a phone without a controller has no hints: the same three buttons stand there in every app
        bar = if (!touchRow) null else ({
            FireTouchBar(
                listOf(FireTouchItem("Builds", FireIcons.layers, work, progress), FireTouchItem("Search", FireIcons.search), FireTouchItem("Menu", FireIcons.more)), pal, focused = barOn.takeIf { it >= 0 }, animate = anim,
                itemModifier = { i -> (if (i == 0) Modifier.tourSpot("builds") else Modifier.tourSpot("buttons", i)).upTo { back(HomeState.at) }.pressed({ when (i) { 0 -> actions.builds(); 1 -> HomeState.search = true; else -> HomeState.start = true } }) { if (it) barOn = i else if (barOn == i) barOn = -1 } },
            )
        }),
        leftVerb = "Open",
        // the Start menu and the menu on X open from the bar and leave it as it is, dimmed
        hints = if (SkewerTour.on) emptyList() else buildList {
            if (many) add(FireHint("L2/R2", "Letter", onFirst = { letter(-1) }, onClick = { letter(1) }))
            if (shown.isEmpty()) emptyVerb(actions)?.let { (word, run) -> add(FireHint("A", word, onClick = run)) }
            else if (game != null || focused == "continue") add(FireHint("A", primary, onClick = { if (focused == "continue") goOn?.let { start(it) } else game?.let { tap(it) } }))
            if (game != null && barOn < 0) add(FireHint("X", "Options", onClick = { game?.let { HomeState.options = it } }))
            if (game != null && barOn < 0 && !upright()) add(FireHint("Y", "Favorite", onClick = { game?.let { favorite(it) } }))
            add(FireHint("Start", "Menu", onClick = { HomeState.start = true }))
        },
        background = if (showcase && game != null) ({ SoftArt(Model.icons[game.id]) }) else null,
        over = {
            if (!menus) Closing.Note(this)
            // what opened a menu by finger, where no hint stays lit for it: the game that was held
            val held = if (focused == "continue") "continue" else HomeState.options?.id
            app.hearth.skewer.firelight.FireOverlays(HomeState.options?.let { "options " + it.id } ?: if (HomeState.start) "start" else null, anim, from = HomeState.bounds[held]?.takeIf { HomeState.options != null }) {
            HomeState.options?.let { g -> OptionsMenu(g, if (focused == "continue") "continue" else g.id, view, { closeMenus() }, menuRows(g, leads(g, if (focused == "continue") "continue" else g.id)) { favorite(g) }, menuLine(touchRow)) }
            if (HomeState.start) StartMenu(actions, { closeMenus() }, view, sort, chooseSort, touchRow)
            }
            if (SkewerTour.on) {
                Tour(tour, SkewerTour.at, { SkewerTour.at = it }, { SkewerTour.on = false; back(HomeState.at) }, setKeys)
            }
        },
    ) {
        if (Model.scanning) FireLoadingLine(pal, animate = anim) else Spacer(Modifier.height(3.dp))
        if (shown.isEmpty()) { Empty(actions, spot("empty")); return@Screen }
        val build = HomeState.tab == "build"
        if (build && !upright() && !showcase) BuildBar(list, actions)
        when {
            view == 1 -> GameList(shown, stay.now, lazy, stay.spot, stay.on, stay.tap, stay.options)
            upShow -> UprightShowcase(shown, shown.indexOfFirst { it.id == game?.id }.coerceAtLeast(0), spot("showcase"), { i -> on(shown[i]) }, { tap(it) }, { favorite(it) }) { HomeState.options = it }
            showcase -> CoversAir { Showcase(shown, game ?: shown.first(), last, row, ::spot, on, ::tap, if (build) ({ BuildBar(list, actions, Modifier) }) else null) { HomeState.options = it } }
            else -> CoversAir { CoverGrid(list, grid, header = if (goOn != null || update != null || queue != null) ({ TopCards(goOn, update, queue, { focused = it; HomeState.at = it }, ::spot, { start(it) }, { HomeState.options = it }) }) else null, ::spot, on, ::tap) { HomeState.options = it } }
        }
    }
}

@Composable
private fun TopCards(goOn: HomeGame?, update: HomeGame?, queue: HomeQueue?, at: (String) -> Unit, spot: (String) -> FocusRequester, play: (HomeGame) -> Unit, options: (HomeGame) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    // a 4:3 screen: the cards share the row so that the name of the game has room
    val narrow = !upright() && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 700
    val high = (if (roomy()) 96.dp else 104.dp) * (1 + (androidx.compose.ui.platform.LocalDensity.current.fontScale - 1).coerceIn(0f, 1f) * 0.6f)   // large letters: the third line stays whole
    val small = @Composable { m: Modifier ->
        if (update != null) Press({ update.actions.start() }, m.fillMaxHeight(), onFocus = { at("update") }, focus = spot("update")) { f -> if (roomy()) Note("Update found", update.name, update.found ?: "", f) else Note("Update", update.name, update.found?.removeSuffix(" found") ?: "", f) }
        if (queue != null) Press({ queue.open.run() }, m.fillMaxHeight(), onFocus = { at("queue") }, focus = spot("queue")) { f ->
            if (!roomy()) Note("Next", if (queue.count == 1) "1 game" else "${queue.count} games", if (queue.minutes > 0) "${queue.minutes} min in all" else "In the queue", f)
            else Note("Next on the fire", if (queue.count == 1) (if (narrow) "1 game" else "1 game waiting") else "${queue.count} games" + (if (narrow) "" else " waiting"), if (queue.minutes > 0) "About ${queue.minutes} min in all" else "In the queue", f)
        }
    }
    val big = @Composable { m: Modifier ->
        if (goOn != null) Press({ play(goOn) }, m, onHold = { options(goOn) }, onFocus = { at("continue"); goOn.actions.focused() }, focus = spot("continue"), sound = null) { f ->
            Box(Modifier.onGloballyPositioned { HomeState.bounds["continue"] = it.boundsInRoot() }) {
                if (narrow) ContinueNarrow(goOn, f)
                else FireContinueTile(
                    "Continue", goOn.name, listOfNotNull("Played " + ago(goOn.used), hours(goOn.playedMs)).joinToString(" · "), pal, f, Modifier.fillMaxSize(), titleSize = FireType.CARD_TITLE.value, animate = anim,
                    cover = { Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))) { Art(goOn) } },
                    trailing = { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FireIcon(FireIcons.play, fireInk(f, pal.onFocusAccent, pal.text, anim), size = 18.dp, filled = true)
                        BasicText("Play", style = fireText(FireType.BODY, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold))
                    } },
                )
            }
        }
    }
    if (upright()) Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        big(Modifier.fillMaxWidth().height(high))
        if (update != null || queue != null) Row(Modifier.fillMaxWidth().height(high), horizontalArrangement = Arrangement.spacedBy(16.dp)) { small(Modifier.weight(1f)) }
    } else Row(Modifier.fillMaxWidth().height(high), horizontalArrangement = Arrangement.spacedBy(if (roomy()) FireSpec.GAP else 12.dp)) { big(Modifier.weight(if (narrow) 230f else 1f).fillMaxHeight()); small(if (narrow) Modifier.weight(165f) else Modifier.width(180.dp)) }
}

/** Whether the cards of a narrow screen have room for more than words: not on a square one, and not on a 4:3 one with large letters. */
@Composable
private fun roomy() = upright() || androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / androidx.compose.ui.platform.LocalDensity.current.fontScale >= 600

/** Continue on a 4:3 screen: a smaller cover, the icon without its word, and the name in up to two lines. */
@Composable
private fun ContinueNarrow(g: HomeGame, focused: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Row(
        Modifier.fillMaxSize().fireFocus(focused, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, anim).clip(shape).fireFocusFill(focused, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (roomy()) Box(Modifier.size(60.dp).clip(RoundedCornerShape(14.dp))) { Art(g) }   // else the name needs the room
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText("CONTINUE", style = fireCaps(fireInk(focused, pal.onFocusAccent, pal.accentText, anim)), maxLines = 1)
            WholeWords(g.name, fireTitle(FireType.CARD_TITLE_NARROW, fireInk(focused, pal.onFocus, pal.text, anim), FontWeight.Medium).copy(lineHeight = 21.sp))
        }
        FireIcon(FireIcons.play, fireInk(focused, pal.onFocusAccent, pal.text, anim), size = 14.dp, filled = true)
    }
}

/** A name in up to two lines that is never broken inside a word: one too long for its line ends in "\u2026". */
@Composable
private fun WholeWords(name: String, style: androidx.compose.ui.text.TextStyle) {
    val measure = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(Modifier.clearAndSetSemantics { text = androidx.compose.ui.text.AnnotatedString(name) }) {
        val room = constraints.maxWidth
        val lines = remember(name, room, style.fontSize) { wholeWords(name) { measure.measure(it, style, softWrap = false, maxLines = 1).size.width <= room } }
        Column { lines.forEach { BasicText(it, style = style, maxLines = 1, softWrap = false) } }
    }
}

/** [name] in at most two lines of whole words; what does not fit, a word or the rest of the name, ends in "\u2026". */
internal fun wholeWords(name: String, fits: (String) -> Boolean): List<String> {
    fun cut(s: String): String { var n = s.length; while (n > 1 && !fits(s.take(n).trimEnd() + "\u2026")) n--; return s.take(n).trimEnd() + "\u2026" }
    val words = name.trim().split(Regex("\\s+"))
    var one = ""; var i = 0
    while (i < words.size && fits((one + " " + words[i]).trim())) one = (one + " " + words[i++]).trim()
    if (one.isEmpty()) return listOf(cut(words[0]))
    if (i == words.size) return listOf(one)
    val rest = words.drop(i)
    if (fits(rest.joinToString(" "))) return listOf(one, rest.joinToString(" "))
    val whole = (rest.size - 1 downTo 1).map { rest.take(it).joinToString(" ") + "\u2026" }.firstOrNull(fits)   // whole words first, before one is cut
    return listOf(one, whole ?: cut(rest[0]))
}

/** A small card beside Continue: small capitals, a serif name, one line. */
@Composable
private fun Note(caps: String, title: String, sub: String, focused: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Column(
        Modifier.fillMaxSize().fireFocus(focused, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, anim).clip(shape).fireFocusFill(focused, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(horizontal = if (roomy()) 16.dp else 12.dp, vertical = if (roomy()) 13.dp else 11.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(caps.uppercase(), style = fireCaps(fireInk(focused, pal.onFocusAccent, pal.sub, anim)), maxLines = 1)
        Column {
            if (roomy()) BasicText(title, style = fireTitle(FireType.CARD_TITLE_NARROW, fireInk(focused, pal.onFocus, pal.text, anim), FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            else WholeWords(title, fireTitle(FireType.CARD_TITLE_NARROW, fireInk(focused, pal.onFocus, pal.text, anim), FontWeight.Medium).copy(lineHeight = 20.sp))
            BasicText(sub, style = fireText(FireType.SMALL, fireInk(focused, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A game's picture: the square one the game brings or the player chose; without one a warm tile with its name. */
@Composable
internal fun BoxScope.Art(g: HomeGame, name: Boolean = false) {
    val b: Bitmap? = Model.icons[g.id]
    Box(Modifier.fillMaxSize().then(with(StartLift) { Modifier.picture(g.id) }))
    if (StartLift.away == g.id) return
    if (b == null) FireMissingCover(g.name, LocalFire.current, Modifier.fillMaxSize(), showTitle = name)
    else Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, filterQuality = FilterQuality.High, colorFilter = if (g.kind == 3) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null)
}

/** One row of a game's menu; [area]: the area of the game's page it opens, null for what is not one. [stays]: the menu stays open. */
internal class MenuRow(val label: String, val icon: List<String>, val value: String? = null, val area: String? = null, val lit: Boolean? = null, val sound: FireSound? = FireSound.Select, val run: () -> Unit) { val stays get() = lit != null }

private fun favoriteRow(g: HomeGame, favorite: () -> Unit) = (g.id in Model.favorites).let { MenuRow("Favorite", FireIcons.star, if (it) "On" else "Off", lit = it, sound = null, run = favorite) }
private fun removeRow(g: HomeGame) = if (g.listed) MenuRow("Remove from list\u2026", FireIcons.close) { g.actions.remove() } else null
private fun areaRow(g: HomeGame, label: String, area: String, value: String? = null) = MenuRow(label, areaIcon(area), value, area) { g.actions.page(area) }
private fun mostUsed(g: HomeGame): List<MenuRow> = if (g.kind == 3 || !g.listed) emptyList() else Model.details[g.id].let { d ->
    listOf(areaRow(g, "Mods and cheats", "mods", d?.mods?.takeIf { it > 0 }?.let { "$it on" }), areaRow(g, "Saves", "saves", d?.saves?.takeIf { it > 0 }?.toString()), areaRow(g, "Picture and speed", "graphics"))
}
private fun firstRow(g: HomeGame): MenuRow? = when (g.kind) {
    0 -> MenuRow("Play", FireIcons.play, sound = null) { start(g) }
    2 -> MenuRow("Show the build", FireIcons.layers) { g.actions.builds() }
    else -> null
}
/** X, or holding, on a game in the library and its search. [leads]: A opens its page; else a row does, for all that is only there. */
internal fun menuRows(g: HomeGame, leads: Boolean, favorite: () -> Unit): List<MenuRow> = listOfNotNull(
    if (g.kind == 1) MenuRow("Build", SkewerIcons.kit) { g.actions.page(null) } else firstRow(g),   // the page, on its Build
    if (leads) null else MenuRow("Game page", FireIcons.page) { g.actions.page(null) },
    favoriteRow(g, favorite),
) + mostUsed(g) + listOfNotNull(if (g.kind == 0) areaRow(g, "Build again", "build") else null, removeRow(g))
/** X on the game's page, held upright: everything, as nothing else on that page leads there. */
@Composable internal fun pageRows(g: HomeGame, favorite: () -> Unit): List<MenuRow> {
    val amiibo = remember(g.id) { SkewerPages.activity()?.let { dev.peanuts.ui.SkewerBridge.has(it, g.id, "amiibo") } == true }
    return listOfNotNull(
    if (g.kind == 1) (if (upright()) areaRow(g, "What goes into the build", "build") else null) else firstRow(g), favoriteRow(g, favorite),
) + mostUsed(g) + (if (g.kind == 3 || !g.listed) emptyList() else listOfNotNull(
    areaRow(g, "Game options", "options"), areaRow(g, "Controls", "controls"), areaRow(g, "Companion", "companion"),
    if (amiibo) areaRow(g, "amiibo", "amiibo") else null,
)) + listOfNotNull(
    if (g.kind == 0) areaRow(g, "Build again", "build") else null, if (g.kind != 3 && g.listed) areaRow(g, "Advanced", "advanced") else null, areaRow(g, "Help", "help"), removeRow(g),
) }

/** From the lower edge of the screen (without Android's own bar) to that of the Start menu and of the menu on X: right above the hints, or above the buttons on a phone. */
internal fun menuLine(touchRow: Boolean): Dp = if (touchRow) FireTouchSpec.HEIGHT - 10.dp + FireSpec.EDGE else app.hearth.skewer.firelight.FireMenuSpec.LOW

/** The menu on X: beside its game, whose cover stays lit; the page dims, and with it its bar, where "X Options" stays lit. [line]: where its lower edge is, the Start menu's own. */
@Composable
internal fun BoxScope.OptionsMenu(g: HomeGame, at: String, view: Int, close: () -> Unit, rows: List<MenuRow>, line: Dp = if (wideHigh > 0.dp) app.hearth.skewer.firelight.FireWideSpec.run { wideHigh - TOP } + FireSpec.EDGE else menuLine(false)) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val d = LocalDensity.current
    val r = HomeState.bounds[at]?.takeIf { it.width > 0f && it.right <= androidx.compose.ui.platform.LocalView.current.width }   // not where it stood before the screen was turned
    val first = remember { FocusRequester() }
    LaunchedEffect(g.id) { first.take() }
    DisposableEffect(Unit) { OptionsHint.byKey = false; onDispose { HomeState.menuEnds = null } }
    val root = androidx.compose.ui.platform.LocalView.current
    val lit = remember { OptionsHint.byKey || !root.isInTouchMode }   // opened with a finger: nothing is lit
    var key by remember { mutableStateOf(0f) }
    Box(Modifier.alpha(0f)) { FireHintKey("X", pal, Modifier.onGloballyPositioned { key = it.size.width.toFloat() }) }
    val hint = OptionsHint.at?.takeIf { lit }
    FireMenuScrim(pal, hint, hint?.let { Rect(it.left, it.top, it.left + key, it.bottom) }, Modifier.clickable(remember { MutableInteractionSource() }, null) { FireSounds.play(FireSound.Back); close() }.focusProperties { canFocus = false })
    if (r != null && at == g.id && view == 0) Box(Modifier.offset(with(d) { r.left.toDp() }, with(d) { r.top.toDp() }).size(with(d) { r.width.toDp() }, with(d) { r.height.toDp() })) { Cover(g, true) }
    // one that fits below the header stands below it, as its lower edge is fixed; one too high for that reaches over the header, at most to here
    val top = (if (upright()) stripHigh() else with(d) { WindowInsets.statusBars.getTop(d).toDp() }) + FireSpec.EDGE
    HomeState.menuStrip = (top - FireSpec.EDGE).value
    val under = WindowInsets.navigationBars.getBottom(d)
    Layout({
        FirePopupMenu(pal, animate = anim) {
            val state = rememberScrollState()
            BasicText(g.name, Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp), style = fireTitle(FireType.MENU_TITLE, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
            BasicText(if (g.kind == 0 && g.used > 0) "Ready \u00B7 Played " + ago(g.used) else g.state, Modifier.padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 8.dp), style = fireText(FireType.SMALL, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
            FireMenuRows(rows.size, scroll = state) { i ->
                val x = rows[i]
                Press({ if (!x.stays) close(); x.run() }, focus = if (i == 0) first else null, sound = x.sound) { f ->
                    FireScrollEnds(f, i == 0, i == rows.lastIndex, state, anim)
                    FireRow(x.label, pal, f, icon = x.icon, animate = anim, trailing = x.value?.let { v -> { if (x.lit != null) FireEmberDot(x.lit, pal); BasicText(v, Modifier.padding(start = 8.dp), style = fireText(FireType.HINT, fireInk(f, pal.onFocusSub, pal.sub, anim))) } })
                }
            }
        }
    }, Modifier.fillMaxSize()) { all, c ->
        val edge = FireSpec.EDGE.toPx()
        val room = Rect(edge, top.toPx(), c.maxWidth - edge, c.maxHeight - under - line.toPx())
        val menu = all.single().measure(androidx.compose.ui.unit.Constraints(maxWidth = room.width.toInt(), maxHeight = room.height.toInt().coerceAtLeast(0)))
        val place = app.hearth.skewer.firelight.firePopupPlace(r, androidx.compose.ui.geometry.Size(menu.width.toFloat(), menu.height.toFloat()), room, 20.dp.toPx())
        HomeState.menuEnds = place.y + menu.height; HomeState.menuTop = place.y
        layout(c.maxWidth, c.maxHeight) { menu.place(place.x.toInt(), place.y.toInt()) }
    }
}

/** One row of the Start menu. [stay]: a window opens over the menu, which stays. */
private class StartRow(val label: String, val icon: List<String>, val value: String? = null, val stay: Boolean = false, val run: () -> Unit)

/** Start: the app's own things, at the bottom right above its hint. */
@Composable
private fun BoxScope.StartMenu(actions: HomeActions, close: () -> Unit, view: Int, sort: Int, chooseSort: () -> Unit, touchRow: Boolean) {
    val c = LocalContext.current
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.take() }
    // "Start Menu" in the hint bar stays lit, with a ring round its key; on a phone the button "Menu"
    var opener by remember { mutableStateOf<Rect?>(null) }
    var wide by remember { mutableStateOf(0f) }
    if (!touchRow) Box(Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.navigationBars).height(FireSpec.BAR).padding(end = side()).alpha(0f), contentAlignment = Alignment.CenterEnd) {
        FireHintItem(FireHint("Start", "Menu"), pal, Modifier.onGloballyPositioned { opener = it.boundsInRoot() })
        FireHintKey("Start", pal, Modifier.onGloballyPositioned { wide = it.size.width.toFloat() })
    }
    val button = if (touchRow) tourParts["buttons"]?.get(2) else null
    FireMenuScrim(pal, button ?: opener, button ?: opener?.let { Rect(it.left, it.top, it.left + wide, it.bottom) }, Modifier.clickable(remember { MutableInteractionSource() }, null) { FireSounds.play(FireSound.Back); close() })
    Box(Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.navigationBars).underTop().padding(end = side() - 12.dp, bottom = menuLine(touchRow) - FireSpec.EDGE)) {
        FireMenuPanel("Menu", pal, animate = anim) {
            val state = rememberScrollState()
            val rows = listOfNotNull(
                StartRow("Settings", FireIcons.settings) { actions.settings() },
                StartRow("View", VIEWS[view].icon, VIEWS[view].title, true) { chooseView(c, null) },
                // Recent always goes by when a game was played
                if (HomeState.tab != "recent") StartRow("Sort by", FireIcons.sortBy, listOf("Last played", "A to Z", "Recently added", "Play time")[sort], true) { chooseSort() } else null,
                StartRow("Look for new games", FireIcons.lookForGames) { actions.rescan() },
                // held sideways the tab "To build" has the button for it
                if (upright() && Model.games.any { it.kind == 1 }) StartRow("Build all", FireIcons.play) { actions.buildAll() } else null,
            )
            FireMenuRows(rows.size, scroll = state) { i ->
                val x = rows[i]
                Press({ if (!x.stay) close(); x.run() }, focus = if (i == 0) first else null) { f ->
                    FireScrollEnds(f, i == 0, i == rows.lastIndex, state, anim)
                    FireRow(x.label, pal, f, icon = x.icon, animate = anim, trailing = x.value?.let { v -> { BasicText(v, style = fireText(FireType.HINT, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1) } })
                }
            }
        }
    }
}

/** The search of the library: every game by a part of its name, those that begin with it first. A on a result does what it does in the library. */
@Composable
private fun SearchScreen(games: List<HomeGame>, setKeys: (Keys) -> Unit, open: (HomeGame) -> Unit, word: (HomeGame) -> String, favorite: (HomeGame) -> Unit, leads: (HomeGame) -> Boolean, close: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val q = HomeState.words
    val hits = remember(q, games) { if (q.isBlank()) emptyList() else fireSearchOrder(games.filter { it.name.contains(q.trim(), true) }, q) { it.name } }
    val spot = remember { SearchPlace() }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf<HomeGame?>(null) }
    val short = !upright() && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp in 600..699   // 4:3: the results stand in a narrow column beside the keys
    val now = hits.firstOrNull { it.id == spot.at }
    val go = { g: HomeGame -> close(); open(g) }
    val shut = { val g = menu; menu = null; scope.launch { spot.spot(g?.id.orEmpty(), hits.indexOfFirst { it.id == g?.id }).take() }; Unit }
    SearchPage(
        spot, { HomeState.words }, { HomeState.words = it }, "Type a title", if (hits.size == 1) "1 game" else "${hits.size} games", hits.isNotEmpty(),
        if (q.isBlank()) FireSearchEmpty("Search your games", pickLetters()) else if (hits.isEmpty()) FireSearchEmpty("Nothing found", "No game has \u201C${q.trim()}\u201D in its name.") else null,
        now?.let(word) ?: "Open", { now?.let(go) }, { now?.let { FireSounds.play(FireSound.Select); menu = it } }, setKeys, close, menu != null, { FireSounds.play(FireSound.Back); shut() },
        over = { app.hearth.skewer.firelight.FireOverlays(menu?.id, anim, from = menu?.let { HomeState.bounds[it.id] }) { menu?.let { g -> OptionsMenu(g, g.id, 1, shut, menuRows(g, leads(g)) { favorite(g) }) } } },
    ) {
        LazyColumn(Modifier.wider(8.dp).fillMaxSize().fireListFade(list), list, contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (searchLow()) 2.dp else 8.dp), verticalArrangement = Arrangement.spacedBy(if (searchLow()) 2.dp else 4.dp)) {
            itemsIndexed(hits, key = { _, g -> g.id }) { i, g ->
                Press({ go(g) }, Modifier.onGloballyPositioned { HomeState.bounds[g.id] = it.boundsInRoot() }, onHold = { spot.at = g.id; menu = g }, onFocus = { spot.at = g.id }, focus = spot.spot(g.id, i)) { f ->
                    FireScrollEnds(f, i == 0, i == hits.lastIndex, list, anim)
                    FireRow(g.name, pal, f, sub = if (g.kind == 0) "Ready" + (if (g.used > 0) " \u00B7 " + (if (short) "" else "Played ") + ago(g.used) else "") else g.state, animate = anim, leading = { Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))) { Art(g) } })
                }
            }
        }
    }
}
