package app.hearth.skewer.ui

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import app.hearth.skewer.firelight.FireHintKey
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIconButton
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireKeyGrid
import app.hearth.skewer.firelight.FireKeys
import app.hearth.skewer.firelight.FireField
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireMenuPanel
import app.hearth.skewer.firelight.FireMenuScrim
import app.hearth.skewer.firelight.FireMissingCover
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.FirePopupMenu
import app.hearth.skewer.firelight.FireRow
import app.hearth.skewer.firelight.FireScrim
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
import app.hearth.skewer.firelightextra.FireSkewerMark
import kotlinx.coroutines.launch

/** What the library does that is not a game's: Peanuts' screens behind it. */
interface HomeActions {
    fun settings()
    fun builds()
    fun buildAll()
    fun addGames()
    fun access()
    fun rescan()
}

/** Kept while the app runs, so coming back from a game's page finds the same place. */
internal object HomeState {
    var tab by mutableStateOf("all")
    /** The game or card the controller stood on last. */
    var at: String? = null
    var options by mutableStateOf<HomeGame?>(null)
    var start by mutableStateOf(false)
    var search by mutableStateOf(false)
    val bounds = HashMap<String, Rect>()
}

internal val TABS = listOf(FireScrollTab("all", "All"), FireScrollTab("favorites", "Favorites"), FireScrollTab("recent", "Recent"), FireScrollTab("ready", "Ready", lineBefore = true), FireScrollTab("build", "To build"))

internal fun shownIn(tab: String, games: List<HomeGame>, favorites: List<String>): List<HomeGame> = when (tab) {
    "favorites" -> games.filter { it.id in favorites }
    "recent" -> games.filter { it.used > 0 }.sortedByDescending { it.used }
    "ready" -> games.filter { it.kind == 0 }
    "build" -> games.filter { it.kind == 1 || it.kind == 2 }
    else -> games   // Peanuts' order: what builds first, not supported last
}

/** "2 h ago", "Yesterday": when a game was played last. */
internal fun ago(ms: Long): String = DateUtils.getRelativeTimeSpanString(ms, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
internal fun hours(ms: Long): String? = when { ms < 60_000 -> null; ms < 3_600_000 -> "${ms / 60_000} min"; else -> "${ms / 3_600_000} h" }

/** Starts a game: its sound is the launch, not the press. */
private fun start(g: HomeGame) { FireSounds.play(FireSound.Launch); g.actions.start() }

@Composable
fun HomeScreen(actions: HomeActions, setKeys: (Keys) -> Unit) {
    val c = LocalContext.current
    val games = Model.games
    val list = shownIn(HomeState.tab, games, Model.favorites)
    val scope = rememberCoroutineScope()
    val grid = rememberLazyGridState()
    val spots = remember { mutableStateMapOf<String, FocusRequester>() }
    fun spot(id: String) = spots.getOrPut(id) { FocusRequester() }
    val pageFirst = remember(SkewerLook.version) { SkewerLook.gamePageFirst(c) }
    var focused by remember { mutableStateOf(HomeState.at) }

    val goOn = if (HomeState.tab == "all") games.filter { it.kind == 0 && it.used > 0 && it.listed }.maxByOrNull { it.used } else null
    val update = if (HomeState.tab == "all") games.firstOrNull { it.found != null } else null
    val queue = if (HomeState.tab == "all") Model.queue else null

    fun favorite(g: HomeGame) {
        val on = g.id !in Model.favorites
        if (on) Model.favorites += g.id else Model.favorites -= g.id
        SkewerLook.prefs(c).edit().putStringSet("favorites", Model.favorites.toSet()).apply()
        FireSounds.play(if (on) FireSound.Favorite else FireSound.Back)
    }
    fun tap(g: HomeGame) { if (g.kind == 2) g.actions.builds() else if (pageFirst || g.kind != 0) g.actions.page(null) else start(g) }
    fun back(id: String?) = scope.launch { (when {
        id != null && (list.any { it.id == id } || id == "continue" && goOn != null || id == "update" && update != null || id == "queue" && queue != null) -> spot(id)
        Model.accessNeeded -> spot("access")
        goOn != null -> spot("continue")
        list.isNotEmpty() -> spot(list.first().id)
        else -> spot("empty")
    }).take() }
    fun closeMenus() { val g = HomeState.options?.id; HomeState.options = null; HomeState.start = false; back(g ?: HomeState.at) }
    fun step(by: Int) {
        val i = TABS.indexOfFirst { it.id == HomeState.tab }
        HomeState.tab = TABS[(i + by + TABS.size) % TABS.size].id
        FireSounds.play(FireSound.Tab)
        scope.launch {
            grid.scrollToItem(0)
            androidx.compose.runtime.withFrameNanos { }
            val first = shownIn(HomeState.tab, Model.games, Model.favorites).firstOrNull()
            (if (HomeState.tab == "all" && goOn == null && games.any { it.used > 0 && it.kind == 0 }) spots["continue"] else first?.let { spots[it.id] })?.take()
        }
    }
    fun letter(by: Int) {
        val i = list.indexOfFirst { it.id == HomeState.at }.coerceAtLeast(0)
        val sorted = list.map { it.name.firstOrNull()?.uppercaseChar() ?: '#' }
        if (list.isEmpty()) return
        val now = sorted[i]
        val next = if (by > 0) sorted.indices.firstOrNull { it > i && sorted[it] != now } ?: list.lastIndex
        else { val before = sorted.indices.lastOrNull { it < i && sorted[it] != now }; if (before == null) 0 else sorted.indexOf(sorted[before]) }
        FireSounds.play(FireSound.Tab)
        scope.launch { grid.scrollToItem(next + (if (goOn != null || update != null || queue != null) 1 else 0)); androidx.compose.runtime.withFrameNanos { }; spot(list[next].id).take() }
    }
    val game = list.find { it.id == focused } ?: goOn.takeIf { focused == "continue" }
    val menus = HomeState.options != null || HomeState.start
    SideEffect {
        if (!HomeState.search) setKeys(
            if (menus) Keys(b = { FireSounds.play(FireSound.Back); closeMenus() }, start = { FireSounds.play(FireSound.Back); closeMenus() })
            else Keys(
                x = { game?.let { FireSounds.play(FireSound.Select); HomeState.options = it } }, y = { game?.let { favorite(it) } }, b = {},
                start = { FireSounds.play(FireSound.Select); HomeState.start = true },
                l1 = { step(-1) }, r1 = { step(1) }, l2 = { letter(-1) }, r2 = { letter(1) },
            ),
        )
    }
    LaunchedEffect(Unit) {
        repeat(3) { androidx.compose.runtime.withFrameNanos { } }
        val at = HomeState.at
        val i = list.indexOfFirst { it.id == at }
        if (i > 0) { grid.scrollToItem(i); androidx.compose.runtime.withFrameNanos { } }
        back(at)
    }

    if (HomeState.search) { SearchScreen(games, setKeys, { tap(it) }) { HomeState.search = false }; return }

    var startAt by remember { mutableStateOf<Rect?>(null) }
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val primary = when { focused == "continue" -> "Play"; game != null && game.kind == 0 && !pageFirst -> "Play"; else -> "Open" }
    Screen(
        head = {
            FireSkewerMark(pal, 34.dp)
            FireScrollTabs(
                TABS, HomeState.tab, pal, animate = anim, keys = !upright(), onL1 = { step(-1) }, onR1 = { step(1) },
                item = { _, t, on ->
                    Press({ if (HomeState.tab != t.id) { HomeState.tab = t.id; scope.launch { grid.scrollToItem(0) } } }, sound = FireSound.Tab) { f ->
                        Box(Modifier.fireFocus(f, FireFocusKind.Dense, 18.dp, pal, anim)) { FireScrollTabLabel(t, on, f, pal, anim) }
                    }
                },
            )
        },
        right = {
            games.firstOrNull { it.kind == 2 && it.percent >= 0 }?.let { b ->
                if (!upright()) Press({ actions.builds() }) { f ->
                    Row(
                        Modifier.fireFocus(f, FireFocusKind.Dense, 21.dp, pal, anim).height(42.dp).clip(RoundedCornerShape(50)).fireFocusFill(f, pal, RoundedCornerShape(50), anim, Modifier.fireGlass(pal, RoundedCornerShape(50))).padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                    ) { FireEmberDot(!b.failed, pal); BasicText(if (b.failed) "Build stopped" else if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 960) "${b.percent}%" else "Building ${b.percent}%", style = fireText(14.sp, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1) }
                }
            }
            Press({ HomeState.search = true }) { f -> FireIconButton(FireIcons.search, "Search", pal, f, animate = anim) }
            Press({ HomeState.start = true }) { f -> FireIconButton(FireIcons.list, "Menu", pal, f, animate = anim) }
        },
        hints = buildList {
            if (list.size > 9) add(FireHint("L2/R2", "Letter", onClick = { letter(1) }))
            add(FireHint("A", primary, onClick = { if (focused == "continue") goOn?.let { start(it) } else game?.let { tap(it) } }))
            if (game != null) add(FireHint("X", "Options", onClick = { game?.let { HomeState.options = it } }))
            if (game != null) add(FireHint("Y", "Favorite", onClick = { game?.let { favorite(it) } }))
            add(FireHint("Start", "Menu", onClick = { HomeState.start = true }))
        },
        over = {
            HomeState.options?.let { g -> OptionsMenu(g, if (focused == "continue") "continue" else g.id, { closeMenus() }, { favorite(g) }, actions) }
            if (HomeState.start) StartMenu(actions) { closeMenus() }
        },
    ) {
        if (Model.scanning) FireLoadingLine(pal, animate = anim) else Spacer(Modifier.height(3.dp))
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val gap = if (upright()) 16.dp else FireSpec.GAP
            val min = if (maxWidth < 420.dp) 100.dp else 128.dp
            LazyVerticalGrid(
                GridCells.Adaptive(min), Modifier.fillMaxSize(), grid,
                contentPadding = PaddingValues(start = side(), end = side(), top = FireSpec.EDGE, bottom = FireSpec.EDGE),
                horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                if (Model.accessNeeded) item(span = { GridItemSpan(maxLineSpan) }) {
                    Press({ actions.access() }, focus = spot("access")) { f ->
                        Box(Modifier.fireGlass(pal, RoundedCornerShape(FireSpec.ROW_RADIUS))) { FireRow("Allow file access", pal, f, sub = "Skewer needs it to read your game folder", icon = FireIcons.folder, animate = anim) }
                    }
                }
                if (goOn != null || update != null || queue != null) item(span = { GridItemSpan(maxLineSpan) }) {
                    TopCards(goOn, update, queue, { focused = it; HomeState.at = it }, ::spot, { start(it) }, { HomeState.options = it })
                }
                if (list.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Empty(actions, spot("empty")) }
                items(list, key = { it.id }) { g ->
                    Press(
                        { tap(g) }, Modifier.onGloballyPositioned { HomeState.bounds[g.id] = it.boundsInRoot() },
                        onHold = { HomeState.options = g }, onFocus = { focused = g.id; HomeState.at = g.id; g.actions.focused() }, focus = spot(g.id),
                    ) { f -> Cover(g, f) }
                }
            }
        }
    }
}

@Composable
private fun TopCards(goOn: HomeGame?, update: HomeGame?, queue: HomeQueue?, at: (String) -> Unit, spot: (String) -> FocusRequester, play: (HomeGame) -> Unit, options: (HomeGame) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val small = @Composable { m: Modifier ->
        if (update != null) Press({ update.actions.start() }, m.fillMaxHeight(), onFocus = { at("update") }, focus = spot("update")) { f -> Note("Update found", update.name, update.found ?: "", f) }
        if (queue != null) Press({ queue.open.run() }, m.fillMaxHeight(), onFocus = { at("queue") }, focus = spot("queue")) { f ->
            Note("Next on the fire", if (queue.count == 1) "1 game waiting" else "${queue.count} games waiting", if (queue.minutes > 0) "About ${queue.minutes} min in all" else "In the queue", f)
        }
    }
    val big = @Composable { m: Modifier ->
        if (goOn != null) Press({ play(goOn) }, m, onHold = { options(goOn) }, onFocus = { at("continue"); goOn.actions.focused() }, focus = spot("continue"), sound = null) { f ->
            Box(Modifier.onGloballyPositioned { HomeState.bounds["continue"] = it.boundsInRoot() }) {
                FireContinueTile(
                    "Continue", goOn.name, listOfNotNull("Played " + ago(goOn.used), hours(goOn.playedMs)).joinToString(" · "), pal, f, Modifier.fillMaxSize(), titleSize = 24f, animate = anim,
                    cover = { Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))) { Art(goOn) } },
                    trailing = { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FireIcon(FireIcons.play, fireInk(f, pal.onFocusAccent, pal.text, anim), size = 18.dp, filled = true)
                        BasicText("Play", style = fireText(15.sp, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold))
                    } },
                )
            }
        }
    }
    if (upright()) Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        big(Modifier.fillMaxWidth().height(96.dp))
        if (update != null || queue != null) Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) { small(Modifier.weight(1f)) }
    } else Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) { big(Modifier.weight(1f).fillMaxHeight()); small(Modifier.width(180.dp)) }
}

/** A small card beside Continue: small capitals, a serif name, one line. */
@Composable
private fun Note(caps: String, title: String, sub: String, focused: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Column(
        Modifier.fillMaxSize().fireFocus(focused, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, anim).clip(shape).fireFocusFill(focused, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(caps.uppercase(), style = fireCaps(fireInk(focused, pal.onFocusAccent, pal.sub, anim)).copy(fontSize = 11.sp), maxLines = 1)
        Column {
            BasicText(title, style = fireTitle(17.sp, fireInk(focused, pal.onFocus, pal.text, anim), FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(sub, style = fireText(13.sp, fireInk(focused, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A game's picture: the square one the game brings or the player chose; without one a warm tile with its name. */
@Composable
internal fun BoxScope.Art(g: HomeGame, name: Boolean = false) {
    val b: Bitmap? = Model.icons[g.id]
    if (b == null) FireMissingCover(g.name, LocalFire.current, Modifier.fillMaxSize(), showTitle = name)
    else Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, filterQuality = FilterQuality.High, colorFilter = if (g.kind == 3) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null)
}

/** A cover: the square picture, the name on the dark band under it, and its state only where it is not simply ready. */
@Composable
internal fun Cover(g: HomeGame, focused: Boolean, modifier: Modifier = Modifier) {
    val pal = LocalFire.current
    val shape = RoundedCornerShape(14.dp)
    val state = when { g.kind == 0 && g.found == null -> null; g.kind == 0 -> "Update found"; g.kind == 3 -> "Not supported yet"; g.failed -> "Build stopped"; g.kind == 2 && g.percent >= 0 -> "Building ${g.percent}%"; g.kind == 1 && g.state == "Build needed" -> "Not built"; else -> g.state }
    Column(
        modifier.fillMaxWidth().fireFocus(focused, FireFocusKind.Grow, 14.dp, pal, LocalAnim.current).clip(shape).background(pal.solid)
            .semantics { contentDescription = listOfNotNull(g.name, state).joinToString(", ") },
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).alpha(if (g.kind == 3) 0.45f else 1f)) {
            Art(g)
            if (g.id in Model.favorites) FireIcon(FireIcons.star, if (pal.isDark) Color(0xFFF2D14B) else Color(0xFFD99A00), Modifier.align(Alignment.TopEnd).padding(8.dp), size = 18.dp, filled = true)
        }
        Column(Modifier.fillMaxWidth().height(50.dp).background(pal.tint(if (pal.isDark) Color(0xFF1C0E08) else Color(0xFFEDE2D6))).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            BasicText(g.name, style = fireText(13.sp, pal.text, FontWeight.SemiBold), maxLines = if (state == null) 2 else 1, overflow = TextOverflow.Ellipsis)
            if (state != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FireEmberDot(g.kind == 0 || g.kind == 2 && !g.failed, pal, size = 7.dp)
                BasicText(state, style = fireText(12.sp, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun Empty(actions: HomeActions, focus: FocusRequester) {
    val pal = LocalFire.current
    val none = Model.games.isEmpty()
    val (title, text) = when {
        none && Model.scanning -> "Looking for games" to "In your game folder"
        none -> "No games yet" to "Put the files of games you dumped yourself into your game folder. Skewer brings none."
        HomeState.tab == "favorites" -> "No favorites yet" to "Y on a game makes it a favorite"
        HomeState.tab == "recent" -> "Nothing played yet" to "Games you play show up here"
        HomeState.tab == "ready" -> "Nothing is ready yet" to "Build a game first"
        else -> "Everything is built" to "New games show up here"
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FireSkewerMark(pal.copy(mark = pal.markDim), 72.dp, label = null)
        BasicText(title, style = fireTitle(26.sp, pal.text))
        BasicText(text, style = fireText(15.sp, pal.sub))
        if (none && !Model.scanning) Press({ actions.addGames() }, Modifier.padding(top = 8.dp), focus = focus) { f -> FireButton("Choose a folder", pal, f, style = FireButtonStyle.Primary, animate = LocalAnim.current) }
    }
}

/** The small menu beside a game: its cover stays lit, the rest dims about half. */
@Composable
private fun BoxScope.OptionsMenu(g: HomeGame, at: String, close: () -> Unit, favorite: () -> Unit, actions: HomeActions) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val d = LocalDensity.current
    val r = HomeState.bounds[at]
    val first = remember { FocusRequester() }
    val tap = Modifier.clickable(remember { MutableInteractionSource() }, null) { FireSounds.play(FireSound.Back); close() }
    FireScrim(pal, tap, light = true)
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = FireSpec.BAR)) {
        val w = 300.dp
        LaunchedEffect(g.id) { first.take() }   // in here: the rows exist only once this is laid out
        if (r != null && at == g.id) Box(Modifier.offset(with(d) { r.left.toDp() }, with(d) { r.top.toDp() }).size(with(d) { r.width.toDp() }, with(d) { r.height.toDp() })) { Cover(g, true) }
        val left = if (r == null) (maxWidth - w) / 2 else with(d) { if (at != g.id) r.left.toDp() + 24.dp else if (r.right.toDp() + 20.dp + w < maxWidth) r.right.toDp() + 20.dp else (r.left.toDp() - 20.dp - w).coerceAtLeast(12.dp) }
        var high by remember { mutableStateOf(330.dp) }
        val top = if (r == null) 40.dp else with(d) { r.top.toDp() }.coerceAtMost(maxHeight - high - 12.dp).coerceAtLeast(12.dp)
        Box(Modifier.offset(left, top).onGloballyPositioned { high = with(d) { it.size.height.toDp() } }) {
            FirePopupMenu(pal) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    BasicText(g.name, Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp), style = fireTitle(20.sp, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    BasicText(if (g.kind == 0 && g.used > 0) "Ready · Played " + ago(g.used) else g.state, Modifier.padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 8.dp), style = fireText(13.sp, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val rows = buildList<Triple<String, String?, () -> Unit>> {
                        when (g.kind) {
                            0 -> add(Triple("Play", null) { start(g) })
                            1 -> add(Triple("Build", null) { g.actions.page("build") })
                            2 -> add(Triple("Show the build", null) { g.actions.builds() })
                        }
                        add(Triple("Favorite", if (g.id in Model.favorites) "On" else "Off", favorite))
                        if (g.kind != 3 && g.listed) { add(Triple("Mods and cheats", null) { g.actions.page("mods") }); add(Triple("Saves", null) { g.actions.page("saves") }) }
                        if (g.kind == 0) add(Triple("Build again", null) { g.actions.page("build") })
                        add(Triple("Remove…", null) { g.actions.page("files") })
                    }
                    rows.forEachIndexed { i, (label, value, run) ->
                        Press({ if (label == "Favorite") run() else { close(); run() } }, focus = if (i == 0) first else null, sound = if (label == "Favorite" || label == "Play") null else FireSound.Select) { f ->
                            FireRow(label, pal, f, animate = anim, trailing = value?.let { v -> { BasicText(v, style = fireText(14.sp, fireInk(f, pal.onFocusSub, pal.sub, anim))) } })
                        }
                    }
                }
            }
        }
    }
}

/** Start: the app's own things, at the bottom right above its hint. */
@Composable
private fun BoxScope.StartMenu(actions: HomeActions, close: () -> Unit) {
    val c = LocalContext.current
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.take() }
    FireMenuScrim(pal, null, null, Modifier.clickable(remember { MutableInteractionSource() }, null) { FireSounds.play(FireSound.Back); close() })
    Box(Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.navigationBars).windowInsetsPadding(WindowInsets.statusBars).padding(end = side() - 12.dp, bottom = FireSpec.BAR)) {
        FireMenuPanel(null, pal) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val follows = SkewerLook.followsHearth(c) && SkewerLook.hearthThere(c)
                val v = SkewerLook.version
                val mode = remember(v) { SkewerLook.modeName(c).replaceFirstChar { it.uppercase() }.replace("Amoled", "AMOLED") }
                val sounds = remember(v) { SkewerLook.sounds(c) }
                val row = @Composable { label: String, icon: List<String>, value: String?, focus: FocusRequester?, stay: Boolean, run: () -> Unit ->
                    Press({ if (!stay) close(); run() }, focus = focus) { f ->
                        FireRow(label, pal, f, icon = icon, animate = anim, trailing = value?.let { x -> { BasicText(x, style = fireText(14.sp, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1) } })
                    }
                }
                row("Settings", FireIcons.settings, null, first, false) { actions.settings() }
                row("Builds", FireIcons.layers, null, null, false) { actions.builds() }
                if (Model.games.any { it.kind == 1 }) row("Build all", FireIcons.play, null, null, false) { actions.buildAll() }
                row("Game folder", FireIcons.folder, null, null, false) { actions.addGames() }
                row("Look for new games", FireIcons.search, null, null, false) { actions.rescan() }
                row("Look", if (pal.isDark) FireIcons.moon else FireIcons.sun, if (follows) "As in Hearth" else mode, null, true) {
                    SkewerLook.choose(c, "mode", SkewerLook.MODES.let { it[(it.indexOf(SkewerLook.modeName(c)) + 1) % it.size] })
                }
                row("Sounds", if (sounds) FireIcons.volume else FireIcons.mute, if (sounds) "On" else "Off", null, true) { SkewerLook.set(c) { putBoolean("sounds", !SkewerLook.sounds(c)) } }
            }
        }
    }
}

@Composable
private fun SearchScreen(games: List<HomeGame>, setKeys: (Keys) -> Unit, open: (HomeGame) -> Unit, close: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var q by remember { mutableStateOf("") }
    var shift by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    val hits = if (q.isBlank()) emptyList() else games.filter { it.name.contains(q.trim(), true) }.sortedBy { !it.name.startsWith(q.trim(), true) }
    fun type(k: String) {
        when (k) {
            "Shift" -> shift = !shift
            "Space" -> { if (q.isNotEmpty()) q += " "; FireSounds.play(FireSound.KeySpace) }
            "Delete" -> { q = q.dropLast(1); FireSounds.play(FireSound.KeyDelete) }
            "Clear" -> { q = ""; FireSounds.play(FireSound.KeyDelete) }
            else -> { q += k; shift = false; FireSounds.play(FireSound.Key) }
        }
    }
    val leave = { FireSounds.play(FireSound.Back); close() }
    SideEffect { setKeys(Keys(x = { type("Delete") }, y = { type("Space") }, b = leave, l1 = { type("Shift") }, select = { type("Clear") })) }
    LaunchedEffect(Unit) { first.take() }
    val keys = @Composable { m: Modifier ->
        BoxWithConstraints(m) {
            val key = ((maxWidth - 45.dp) / 10).coerceAtMost(46.dp)
            val rows = if (shift) FireKeys.SHIFTED else FireKeys.PLAIN
            var on by remember { mutableStateOf<Pair<Int, Int>?>(null) }
            // the keys draw themselves; a press on one goes through its own focus
            FireKeyGrid(rows, pal, on, key = key, shift = shift, animate = anim, keyModifier = { r, k -> Modifier.searchKey(r, k, rows, if (r == 0 && k == 0) first else null, { on = it }, ::type) })
        }
    }
    val results = @Composable { m: Modifier ->
        LazyColumn(m, contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (q.isNotBlank() && hits.isEmpty()) item { BasicText("Nothing found", Modifier.padding(16.dp), style = fireText(15.sp, pal.sub)) }
            items(hits, key = { it.id }) { g ->
                Press({ close(); open(g) }) { f ->
                    FireRow(g.name, pal, f, sub = if (g.kind == 0) "Ready" else g.state, animate = anim, leading = { Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))) { Art(g) } })
                }
            }
        }
    }
    Screen(
        head = { FireField(q, "Search your games", pal, true, Modifier.weight(1f), animate = anim, trailing = if (q.isBlank()) null else ({ BasicText(if (hits.size == 1) "1 result" else "${hits.size} results", style = fireText(13.sp, pal.onFocusSub)) })) },
        hints = listOf(FireHint("A", "Type or open"), FireHint("X", "Delete", onClick = { type("Delete") }), FireHint("Y", "Space", onClick = { type("Space") }), FireHint("B", "Back", onClick = leave)),
    ) {
        if (upright()) Column(Modifier.fillMaxSize().padding(horizontal = side())) { keys(Modifier.fillMaxWidth().padding(top = 12.dp)); results(Modifier.weight(1f).fillMaxWidth()) }
        else Row(Modifier.fillMaxSize().padding(horizontal = side()), horizontalArrangement = Arrangement.spacedBy(24.dp)) { keys(Modifier.weight(1.2f).padding(top = 12.dp)); results(Modifier.weight(1f).fillMaxHeight()) }
    }
}
