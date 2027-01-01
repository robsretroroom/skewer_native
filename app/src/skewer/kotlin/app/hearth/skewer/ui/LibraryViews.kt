package app.hearth.skewer.ui

import app.hearth.skewer.firelight.fireBarFade
import app.hearth.skewer.firelight.FireView
import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireGameWords
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIconButton
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireLogoSpec
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireStateScreen
import app.hearth.skewer.firelight.FireType
import app.hearth.skewer.firelight.fireCaps
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireLongName
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireDimMark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The library's views by the number they are stored under ([SkewerLook.view]); their words, icons and window are the kit's. */
internal val VIEWS = listOf(FireView.Grid, FireView.List, FireView.Showcase)
fun viewName(c: android.content.Context): String = VIEWS[SkewerLook.view(c)].title
/** The window "View": from the Start menu and from Settings, Library. It has no buttons: choosing closes it. */
fun chooseView(c: android.content.Context, then: Runnable?) = ViewWindow.open(c, SkewerLook.view(c)) { SkewerLook.view(c, it); then?.run() }

/** What a game's state is called, only where it is not simply ready. */
internal fun stateOf(g: HomeGame, minutes: Boolean = false): String? = when {
    g.kind == 0 && g.found == null -> null
    g.kind == 0 -> "Update found"
    g.kind == 3 -> "Not supported yet"
    g.failed -> "Build stopped"
    g.kind == 2 && g.percent >= 0 -> "Building ${g.percent}%"
    g.kind == 1 && g.state == "Build needed" -> if (minutes && g.minutes > 0) "${g.minutes} min" else "Not built"
    else -> g.state
}
internal fun litOf(g: HomeGame) = g.kind == 0 || g.kind == 2 && !g.failed

/** "Ready, played 2 h ago, 31 h" */
internal fun playedOf(g: HomeGame): String = listOfNotNull(if (g.kind == 0) "Ready" else stateOf(g), if (g.used > 0) "Played " + ago(g.used) else null, hours(g.playedMs)).joinToString(" \u00B7 ")
internal fun factsOf(g: HomeGame, size: Boolean): String = Model.details[g.id]?.let { d -> listOfNotNull(d.version?.let { "Version $it" }, if (d.mods == 1) "1 mod on" else if (d.mods > 0) "${d.mods} mods on" else null, if (size) d.size else null, if (!size && d.mods == 0) d.publisher?.let { "By $it" } else null).joinToString(" \u00B7 ") }.orEmpty()

@Composable internal fun Star(modifier: Modifier = Modifier, size: Float = 18f) =
    FireIcon(FireIcons.star, LocalFire.current.star, modifier, size = size.dp, filled = true)

/** What stands on a cover in every view: the star of a favorite at the top right, and "Last played" at the bottom left of the game played last. While the name lies over the cover ([named]: it has no picture) the sign goes. */
@Composable
internal fun BoxScope.OnCover(g: HomeGame, named: Boolean = false) {
    if (g.id in Model.favorites) Star(Modifier.align(Alignment.TopEnd).padding(8.dp))
    if (g.id == Model.last && !(named && Model.icons[g.id] == null)) BoxWithConstraints(Modifier.matchParentSize()) { if (maxWidth >= 104.dp) LastPlayed(Modifier.align(Alignment.BottomStart).padding(8.dp)) }   // a very small cover has no room for it
}

@Composable
private fun LastPlayed(modifier: Modifier) {
    val pal = LocalFire.current
    Box(modifier.clip(RoundedCornerShape(50)).background(pal.accent).padding(horizontal = 10.dp, vertical = 3.dp)) { BasicText("Last played", style = fireText(FireType.CAPS, pal.onAccent, FontWeight.SemiBold), maxLines = 1, softWrap = false) }
}

/** A cover: the square picture with its label under it, glass on the screen and cream with dark words on focus, as Hearth's Systems tiles. */
@Composable
internal fun Cover(g: HomeGame, focused: Boolean, modifier: Modifier = Modifier) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(14.dp)
    val state = stateOf(g, HomeState.tab == "build")
    Column(
        modifier.fillMaxWidth().fireFocus(focused, FireFocusKind.Grow, 14.dp, pal, anim).clip(shape).fireGlass(pal, shape).semantics { contentDescription = listOfNotNull(g.name, state).joinToString(", ") },
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).alpha(if (g.kind == 3) 0.45f else 1f)) {
            Art(g)
            OnCover(g)
        }
        Column(Modifier.fillMaxWidth().height(50.dp).fireFocusFill(focused, pal, RectangleShape, anim).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            BasicText(g.name, if (state != null) Modifier.fireLongName(focused, anim) else Modifier, style = fireText(FireType.SMALL, fireInk(focused, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = if (state == null) 2 else 1, overflow = TextOverflow.Ellipsis)
            if (state != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FireEmberDot(litOf(g), pal, size = 7.dp)
                BasicText(state, style = fireText(FireType.CAPS, fireInk(focused, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The widths a cover of the grid can have at least; two fingers go from one to the next. */
private val WIDTHS = listOf(96, 112, 128, 156, 190, 230)

@Composable
internal fun ColumnScope.CoverGrid(list: List<HomeGame>, grid: LazyGridState, header: (@Composable () -> Unit)?, spot: (String) -> FocusRequester, on: (HomeGame) -> Unit, tap: (HomeGame) -> Unit, options: (HomeGame) -> Unit) {
    val c = LocalContext.current
    val square = !upright() && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600   // there the tour needs to know the whole cover, also what the lower edge hides
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val gap = if (upright()) 16.dp else FireSpec.GAP
        val small = maxWidth < 420.dp
        var size by remember { mutableStateOf(SkewerLook.prefs(c).getInt("grid_size", 2).coerceIn(WIDTHS.indices)) }
        val min = (WIDTHS[size] - if (small) 28 else 0).dp
        LazyVerticalGrid(
            GridCells.Adaptive(min),
            Modifier.fillMaxSize().fireBarFade().pointerInput(Unit) {
                awaitEachGesture {   // two fingers make the covers larger or smaller; one still scrolls
                    awaitFirstDown(false)
                    var zoom = 1f
                    do {
                        val e = awaitPointerEvent()
                        if (e.changes.count { it.pressed } > 1) {
                            zoom *= e.calculateZoom()
                            e.changes.forEach { it.consume() }
                            val to = if (zoom > 1.18f) size + 1 else if (zoom < 0.85f) size - 1 else size
                            if (to != size && to in WIDTHS.indices) { size = to; zoom = 1f; SkewerLook.prefs(c).edit().putInt("grid_size", to).apply(); FireSounds.play(FireSound.Move) }
                        }
                    } while (e.changes.any { it.pressed })
                }
            },
            grid, contentPadding = PaddingValues(start = side(), end = side(), top = FireSpec.EDGE + tourPush, bottom = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            if (header != null) item(key = "@cards", span = { GridItemSpan(maxLineSpan) }) { header() }
            items(list, key = { it.id }) { g ->
                Press(
                    { tap(g) }, Modifier.onGloballyPositioned { HomeState.bounds[g.id] = it.boundsInRoot(); if (g === list.first()) tourSpots["game"] = if (square) androidx.compose.ui.geometry.Rect(it.positionInRoot(), androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())) else it.boundsInRoot() },
                    onHold = { options(g) }, onFocus = { on(g) }, focus = spot(g.id),
                ) { f -> Cover(g, f) }
            }
        }
    }
}

/** Over To build: everything at once. What builds now has its button in the bar. */
@Composable
internal fun BuildBar(list: List<HomeGame>, actions: HomeActions, modifier: Modifier = Modifier.padding(start = side(), end = side(), top = 8.dp, bottom = 2.dp)) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val open = list.filter { it.kind == 1 }
    if (open.isEmpty()) return
    val min = open.sumOf { it.minutes }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Press({ actions.buildAll() }) { f -> FireButton("Build all" + if (min > 0) ", about " + (if (min < 60) "$min min" else "${min / 60} h ${min % 60}") else "", pal, f, style = FireButtonStyle.Primary, icon = FireIcons.play, animate = anim) }
    }
}

/** The names, one under the other, with their play time; beside them the cover and the facts of the one with the focus. */
@Composable
internal fun ColumnScope.GameList(list: List<HomeGame>, chosen: () -> HomeGame?, state: LazyListState, spot: (String) -> FocusRequester, on: (HomeGame) -> Unit, tap: (HomeGame) -> Unit, options: (HomeGame) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val phone = upright()
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Row(Modifier.weight(1f).fillMaxWidth().padding(start = side(), end = side(), top = 6.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        LazyColumn(Modifier.weight(1f).fillMaxHeight().fireGlass(pal, shape).padding(8.dp).fireListFade(state).clip(RoundedCornerShape(16.dp)), state, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            itemsIndexed(list, key = { _, g -> g.id }) { i, g ->
                Press({ tap(g) }, Modifier.onGloballyPositioned { HomeState.bounds[g.id] = it.boundsInRoot(); if (i == 0) tourSpots["game"] = it.boundsInRoot() }, onHold = { options(g) }, onFocus = { on(g) }, focus = spot(g.id)) { f ->
                    app.hearth.skewer.firelight.FireScrollEnds(f, i == 0, i == list.lastIndex, state, anim)
                    GameRow(g, f, phone)
                }
            }
        }
        if (!phone) ListAside(chosen)
    }
}

/** Beside the list: the cover and the facts of the game with the focus. It alone follows the focus, the list does not. */
@Composable
private fun ListAside(chosen: () -> HomeGame?) {
    val pal = LocalFire.current
    val now = chosen() ?: return
    Column(Modifier.width(240.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(240.dp).clip(RoundedCornerShape(18.dp))) { Art(now, true); OnCover(now, true) }
        Row(Modifier.padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            FireEmberDot(litOf(now), pal)
            BasicText((if (now.kind == 0) "Ready" else stateOf(now)) + if (now.used > 0) " \u00B7 Played " + ago(now.used) else "", style = fireText(FireType.HINT, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val d = Model.details[now.id]
        Row(Modifier.padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            for ((a, b) in listOf("Version" to d?.version, "Played" to hours(now.playedMs), "Size" to d?.size)) if (b != null) Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BasicText(a, style = fireText(FireType.CAPS, pal.sub), maxLines = 1); BasicText(b, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold), maxLines = 1)
            }
        }
    }
}

@Composable
private fun GameRow(g: HomeGame, f: Boolean, phone: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    val ink = fireInk(f, pal.onFocus, pal.text, anim)
    val sub = fireInk(f, pal.onFocusSub, pal.sub, anim)
    val state = stateOf(g)
    val chip = @Composable { Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) { FireEmberDot(litOf(g), pal, size = 8.dp); BasicText(state.orEmpty(), style = fireText(FireType.SMALL, sub), maxLines = 1) } }
    Row(
        Modifier.fillMaxWidth().fireFocus(f, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).height(if (phone) 58.dp else 54.dp).clip(shape).fireFocusFill(f, pal, shape, anim).padding(start = if (phone) 8.dp else 18.dp, end = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (phone) Box(Modifier.size(42.dp).clip(RoundedCornerShape(8.dp))) { Art(g) }
        Column(Modifier.weight(1f).alpha(if (g.kind == 3) 0.6f else 1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            BasicText(g.name, Modifier.fireLongName(f, anim), style = if (f) fireTitle(FireType.LIST_NAME_FOCUSED, ink) else fireText(FireType.LIST_NAME, ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (phone && state != null) chip() else if (phone || f && state == null) BasicText((if (g.kind == 0) "Ready" else state.orEmpty()) + if (!phone && g.used > 0) " \u00B7 " + ago(g.used) else "", style = fireText(FireType.SMALL, sub), maxLines = 1)
        }
        if (!phone && state != null) chip()
        if (g.id in Model.favorites) Star(size = 15f)
        hours(g.playedMs)?.let { BasicText(it, style = fireText(FireType.HINT, sub, FontWeight.SemiBold), maxLines = 1) }
    }
}

/** One row of covers with all about the one with the focus above it; the game played last stands first, wide, with its label beside it. */
@Composable
internal fun ColumnScope.Showcase(list: List<HomeGame>, now: HomeGame, last: HomeGame?, state: LazyListState, spot: (String) -> FocusRequester, on: (HomeGame) -> Unit, tap: (HomeGame) -> Unit, beside: (@Composable () -> Unit)? = null, options: (HomeGame) -> Unit) {
    val pal = LocalFire.current
    val gap = with(LocalDensity.current) { (136.dp + FireSpec.GAP).roundToPx() }
    val i = list.indexOfFirst { it.id == now.id }.coerceAtLeast(0)
    // the one before stays in sight, so the row shows that it goes on to the left
    val glide = LocalAnim.current
    LaunchedEffect(now.id) {
        if (i > 0 && state.layoutInfo.visibleItemsInfo.isEmpty()) return@LaunchedEffect
        val by = if (i > 0) -gap / 6 else 0
        if (glide) state.animateScrollToItem(i, by) else state.scrollToItem(i, by)
    }
    Column(Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.Bottom) {
        Column(Modifier.padding(horizontal = side())) {
            BasicText(now.name, Modifier.padding(bottom = 8.dp), style = fireTitle(FireType.SHOWCASE_TITLE, pal.text).copy(lineHeight = 38.sp, letterSpacing = (-0.03).em), maxLines = 2, overflow = TextOverflow.Ellipsis)
            // buttons of the tab stand beside the two lines: a row of their own would take the covers' room
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(Modifier.padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        FireEmberDot(litOf(now), pal)
                        BasicText("${i + 1} / ${list.size} \u00B7 " + playedOf(now), style = fireText(FireType.HINT, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    BasicText(factsOf(now, false), Modifier.height(24.dp), style = fireText(FireType.HINT, pal.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                beside?.invoke()
            }
        }
        LazyRow(state = state, contentPadding = PaddingValues(horizontal = side(), vertical = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            itemsIndexed(list, key = { _, g -> g.id }) { n, g ->
                Press(
                    { tap(g) }, Modifier.width(if (g.id == last?.id) 398.dp else 136.dp).height(186.dp).onGloballyPositioned { HomeState.bounds[g.id] = it.boundsInRoot(); if (n == 0) tourSpots["game"] = it.boundsInRoot() },
                    onHold = { options(g) }, onFocus = { on(g) }, focus = spot(g.id),
                ) { f -> if (g.id == last?.id) WideCover(g, f) else Cover(g, f) }
            }
        }
    }
}

/** The wide card of the game played last: its square cover, and the label beside it instead of under it. */
@Composable
private fun WideCover(g: HomeGame, f: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(14.dp)
    Row(Modifier.fillMaxSize().fireFocus(f, FireFocusKind.Grow, 14.dp, pal, anim).clip(shape).fireGlass(pal, shape).semantics { contentDescription = g.name + ", last played" }) {
        Box(Modifier.fillMaxHeight().aspectRatio(1f)) {
            Art(g)
            OnCover(g)
        }
        Column(Modifier.weight(1f).fillMaxHeight().fireFocusFill(f, pal, RectangleShape, anim).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            val sub = fireInk(f, pal.onFocusSub, pal.sub, anim)
            BasicText("CONTINUE", style = fireCaps(fireInk(f, pal.onFocusAccent, pal.accentText, anim)))
            BasicText(g.name, style = fireTitle(FireType.CARD_TITLE, fireInk(f, pal.onFocus, pal.text, anim)), maxLines = 3, overflow = TextOverflow.Ellipsis)
            BasicText(ago(g.used) + (hours(g.playedMs)?.let { " \u00B7 $it in all" } ?: ""), style = fireText(FireType.SMALL, sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val mods = Model.details[g.id]?.mods ?: 0
            if (mods > 0) BasicText(if (mods == 1) "1 mod on" else "$mods mods on", style = fireText(FireType.SMALL, sub), maxLines = 1)
        }
    }
}

/** Showcase held upright, which is the game's page there too: the cover in the middle, everything about it below, Play near the thumb (as Hearth's). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun ColumnScope.UprightShowcase(list: List<HomeGame>, at: Int, focus: FocusRequester, go: (Int) -> Unit, play: (HomeGame) -> Unit, favorite: (HomeGame) -> Unit, options: (HomeGame) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val g = list[at]
    val pager = rememberPagerState(at) { list.size }
    // on its way to another game the row passes the ones between; only a finger's swipe selects what comes to the middle
    var jumping by remember { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage, jumping) { if (!jumping && pager.currentPage != at) go(pager.currentPage) }
    LaunchedEffect(at) {
        if (pager.currentPage != at) {
            jumping = true
            try { if (!anim || kotlin.math.abs(pager.currentPage - at) > 2) pager.scrollToPage(at) else pager.animateScrollToPage(at) } finally { jumping = false }
        }
    }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val w = maxWidth
        val cover = minOf(w * FireLogoSpec.SHOWCASE_COVER, maxHeight - FireLogoSpec.WORDS - 106.dp).coerceAtLeast(120.dp)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(1f))
            Press({ play(g) }, Modifier.fillMaxWidth(), onHold = { options(g) }, onFocus = { go(at) }, focus = focus, sound = null, onStep = { by -> val to = at + by; if (to in list.indices) go(to) else FireSounds.play(FireSound.Edge) }) { f ->
                HorizontalPager(pager, Modifier.fillMaxWidth().height(cover + 24.dp), contentPadding = PaddingValues(horizontal = (w - cover) / 2), pageSize = PageSize.Fixed(cover), pageSpacing = 14.dp, verticalAlignment = Alignment.CenterVertically, key = { list[it].id }) { page ->
                    val x = list[page]
                    val off = kotlin.math.abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
                    Box(
                        Modifier.size(cover).graphicsLayer { val s = 1f - 0.14f * off; scaleX = s; scaleY = s; alpha = 1f - 0.45f * off }.onGloballyPositioned { if (page == at) HomeState.bounds[x.id] = it.boundsInRoot() }
                            .fireFocus(f && page == at, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, anim).clip(shape)
                            .notFocusable().combinedClickable(remember { MutableInteractionSource() }, null, onLongClick = { if (page == at) options(x) else go(page) }) { if (page != at) { FireSounds.play(FireSound.Move); go(page) } else if (!pager.isScrollInProgress) play(x) },
                    ) {
                        Art(x, true)
                        OnCover(x, true)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            FireGameWords(g.name, at, list.size, playedOf(g), factsOf(g, true), Model.details[g.id]?.publisher?.let { "By $it" }, pal, Modifier.padding(horizontal = 28.dp), lit = litOf(g))
            ThumbRow(when (g.kind) { 0 -> "Play"; 1 -> "Build"; 2 -> "Show the build"; else -> "Open" }, g.id in Model.favorites, { play(g) }, { favorite(g) }, { options(g) }, Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp))
        }
    }
}

/** Play as wide as it gets, the star and the menu: at the same height in Showcase and on the game's page, held upright. */
@Composable
internal fun ThumbRow(word: String?, fav: Boolean, run: () -> Unit, favorite: () -> Unit, options: () -> Unit, modifier: Modifier = Modifier, focus: FocusRequester? = null) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { ThumbButtons(word, fav, run, favorite, options, focus) }
}

@Composable
internal fun RowScope.ThumbButtons(word: String?, fav: Boolean, run: () -> Unit, favorite: () -> Unit, options: () -> Unit, focus: FocusRequester? = null) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    if (word != null) Press(run, Modifier.weight(1f), focus = focus, sound = null) { f -> FireButton(word, pal, f, Modifier.fillMaxWidth(), style = FireButtonStyle.Primary, icon = if (word == "Play") FireIcons.play else null, iconFilled = true, animate = anim, height = 56.dp) }
    Press(favorite, sound = null, focus = if (word == null) focus else null) { f -> StarButton(fav, f, 56.dp) }
    Press(options) { f -> FireIconButton(FireIcons.more, "Options", pal, f, Modifier.size(56.dp), animate = anim) }
}

/** The cover of a game as the ground of a screen: blurred as Hearth does it, by the setting "Background blur" (Hearth's while Skewer matches it), under the family's veil so words read on it. */
@Composable
internal fun BoxScope.SoftArt(cover: Bitmap?) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    // it waits a moment, so moving on quickly does not flicker, then it fades
    var shown by remember { mutableStateOf(cover) }
    LaunchedEffect(cover) { if (shown !== cover) { if (anim) kotlinx.coroutines.delay(300); shown = cover } }
    val c = LocalContext.current
    val blur = remember(SkewerLook.version) { SkewerLook.blur(c) }
    val soft by produceState<Bitmap?>(null, shown, blur) { value = withContext(Dispatchers.Default) { shown?.let { runCatching { app.hearth.skewer.firelight.fireBlur(if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it, blur) }.getOrNull() } } }
    Crossfade(soft, animationSpec = tween(if (anim) 300 else 0), label = "art") { b ->
        app.hearth.skewer.firelight.FireBackdrop(pal, Modifier.fillMaxSize(), art = if (b == null) null else ({
            Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, filterQuality = FilterQuality.High)
            app.hearth.skewer.firelight.FireVeil(pal)
        }))
    }
}

/** Every empty page, in the kit's layout: Skewer's logo, dim, a serif title, one sentence, and at most one button that helps. A very low screen leaves the logo out, so the words and the button stay in sight. */
@Composable
internal fun EmptyPage(title: String, text: String, modifier: Modifier = Modifier, button: (@Composable RowScope.() -> Unit)? = null) = Box(modifier) {
    val pal = LocalFire.current
    val low = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 400
    FireStateScreen(title, text, pal, mark = { if (!low) FireDimMark(FireApp.Skewer, pal) }) { button?.invoke(this) }
}

/** What the library says while it has nothing to show, and the one button that helps: its words, its icon and what it does. */
private class Absent(val title: String, val text: String, val button: String? = null, val icon: List<String>? = null, val second: Triple<String, List<String>, () -> Unit>? = null, val run: () -> Unit = {})

@Composable
internal fun ColumnScope.Empty(actions: HomeActions, focus: FocusRequester) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val c = LocalContext.current
    val n = nothing(actions, hinted() && !androidx.compose.ui.platform.LocalView.current.isInTouchMode, SkewerLook.printed(c, "Y"))
    EmptyPage(n.title, n.text, Modifier.weight(1f).fillMaxWidth(), if (n.button == null) null else ({
        Press(n.run, focus = focus, sound = null) { f -> FireButton(n.button, pal, f, style = FireButtonStyle.Primary, icon = n.icon, animate = anim) }
        n.second?.let { (word, icon, run) -> Press(run) { f -> FireButton(word, pal, f, icon = icon, animate = anim) } }
    }))
}

/** What A does there, for the hint: the button's first word; null without a button. */
internal fun emptyVerb(actions: HomeActions): Pair<String, () -> Unit>? = nothing(actions, false, "Y").let { n -> n.button?.let { (if (it == ACCESS) "Allow" else "Select") to n.run } }
private const val ACCESS = "Allow access"

private fun nothing(actions: HomeActions, pad: Boolean, y: String): Absent {
    val none = Model.games.isEmpty()
    fun select(run: () -> Unit): () -> Unit = { FireSounds.play(FireSound.Select); run() }
    return when {
        none && Model.accessNeeded -> Absent("Skewer can\u2019t see your games yet", "Android asks for it on its own page.", ACCESS, run = select(actions::access))
        none && Model.scanning -> Absent("Looking for games", "Skewer is looking in your game folder.")
        none && Model.folders.isEmpty() -> Absent("No game folder yet", "The setup helps you to choose it. Skewer needs it, and the keys from your console, to build your games.", "Back to the setup", null, Triple("Choose a folder", FireIcons.folder, actions::addGames), select(actions::setup))
        none -> Absent("No games yet", "Put the files of games you dumped yourself into your game folder. Skewer brings none.", "Choose a folder", FireIcons.folder, Triple("Look for new games", FireIcons.lookForGames, actions::rescan), select(actions::addGames))
        HomeState.tab == "favorites" -> Absent("No favorites yet", if (pad) "Press $y on a game to add it." else "Hold a game, then tap Favorite.")
        HomeState.tab == "recent" -> Absent("Nothing played yet", "Games you play show up here.")
        HomeState.tab == "ready" -> Absent("Nothing is ready yet", "Build a game first, then it shows up here.", "To build", run = { FireSounds.play(FireSound.Tab); HomeState.go("build") })
        else -> Absent("Everything is built", "New games show up here.", "Look for new games", FireIcons.lookForGames, run = select(actions::rescan))
    }
}
