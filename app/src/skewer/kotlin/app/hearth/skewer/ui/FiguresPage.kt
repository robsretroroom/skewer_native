package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireSwitch
import app.hearth.skewer.firelight.FireTab
import app.hearth.skewer.firelight.FireTabs
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.fireText
import kotlinx.coroutines.delay
import java.util.function.Consumer

/** One amiibo as a card. [key]: which one of the player's own, or any of that figure; [id]: the figure, for its picture. */
class Figure(@JvmField val key: String, @JvmField val id: String, @JvmField val name: String, @JvmField val line: String, @JvmField val own: Boolean)

/** The amiibo of a game: Peanuts keeps the lists, the switch, the import and the questions. */
abstract class FiguresFacts {
    /** Counts what changed, also behind the page (an import, a question that was answered). */
    abstract fun version(): Int
    abstract fun game(): String
    abstract fun on(): Boolean
    abstract fun turn(on: Boolean)
    abstract fun bring()
    abstract fun yours(): List<Figure>
    /** How many the player has in all, for any game. */
    abstract fun all(): Int
    abstract fun fit(): List<Figure>
    abstract fun find(words: String): List<Figure>
    abstract fun about(): String
    abstract fun remove(f: Figure)
    abstract fun picture(figure: String, px: Int, done: Consumer<Bitmap>)
    abstract fun details(f: Figure): List<PageItem>?

    companion object { @JvmStatic var now: FiguresFacts? = null }
}

/** A figure on its stand. */
private val STAND = listOf("M12 4a3 3 0 1 0 0 6a3 3 0 1 0 0-6", "M8 18c0-10 8-10 8 0", "M5 18h14v2H5z")
private const val MOST = 120

/** The picture of a figure, or the stand while there is none (pictures are off, offline, none known). */
@Composable
internal fun FigurePicture(id: String, size: Dp, ink: Color = LocalFire.current.text) {
    val d = LocalDensity.current
    var b by remember(id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(id) { FiguresFacts.now?.picture(id, with(d) { size.roundToPx() }) { b = it } }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) { b?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } ?: FireIcon(STAND, ink, size = size * 0.72f) }
}

private class CardRow(val head: String? = null, val text: String? = null, val cards: List<Figure> = emptyList(), val add: Boolean = false, val turn: Boolean = false)

/** The amiibo area of a game's page: the switch, the player's own as cards with Import after them, and every one that fits the game. */
@Composable
internal fun FiguresPage(m: FiguresFacts, p: RowsFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var version by remember { mutableStateOf(m.version()) }
    LaunchedEffect(m) { while (true) { delay(250); m.version().let { if (it != version) version = it } } }
    var query by remember { mutableStateOf("") }
    var typing by Typed::open
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { Typed.open = false } }
    var at by remember { mutableStateOf<Figure?>(null) }
    if (typing) { TextEntry("Search amiibo", query, setKeys, { query = it; typing = false }, { typing = false }); return }

    val real = p.tabs.filter { it.second.isNotEmpty() }
    fun step(by: Int) { val i = real.indexOfFirst { it.first == p.key }; if (i >= 0 && real.size > 1) { FireSounds.play(FireSound.Tab); p.go.accept(real[(i + by + real.size) % real.size].first) } }
    var menu by remember { mutableStateOf<TouchMenu?>(null) }
    val back = { FireSounds.play(FireSound.Back); if (menu != null) menu = null else if (query.isNotEmpty()) query = "" else p.back.run() }
    val open: (Figure) -> Unit = { f -> SkewerPages.activity()?.let { a -> OwnPages.show(a, FIGURE) { m.details(f) ?: emptyList<PageItem>().also { OwnPages.closeNow() } } } }
    val gone = { at?.takeIf { it.own }?.let { FireSounds.play(FireSound.Select); m.remove(it) }; Unit }
    val search = { FireSounds.play(FireSound.Select); typing = true }
    SideEffect { setKeys(Keys(x = if (at?.own == true) gone else null, y = search, b = back, l1 = { step(-1) }, r1 = { step(1) })) }
    var backOn by remember { mutableStateOf(false) }
    val hints = listOfNotNull(if (at != null || backOn) FireHint("A", if (backOn) "Select" else "Open") else null, if (at?.own == true) FireHint("X", "Remove", onClick = gone) else null, FireHint("Y", "Search", onClick = search), FireHint("B", "Back", onClick = back), FireHint("L1/R1", "Page", onFirst = { step(-1) }, onClick = { step(1) }))
    val start = remember { FocusRequester() }
    val list = rememberLazyListState()
    Ground(over = { TouchMenuHost(menu) { menu = null } }) {
        PageFrame(
            Model.game?.name ?: m.game(), if (upright()) null else p.title, backOn, Modifier.pressed({ back() }, sound = null) { backOn = it }, hints,
            wide = if (hinted() || query.isEmpty()) null else ({ WideBar(end = { WideSearch("Search", sound = null, run = search) }) { WideAct("Show all") { query = "" } } }),
            barLeft = { if (query.isNotEmpty()) Press({ query = "" }) { f -> FireButton("Show all", pal, f, animate = anim) }
                if (!hinted()) { ToTheRight(); Press(search, sound = null) { f -> app.hearth.skewer.firelight.FireIconButton(FireIcons.search, "Search", pal, f, animate = anim) } } },
            tabs = {
                FireTabs(p.tabs.map { if (it.second.isEmpty()) FireTab("", separator = true) else FireTab(it.second) }, p.tabs.indexOfFirst { it.first == p.key }.coerceAtLeast(0), pal, Modifier.padding(start = side(), end = side(), bottom = 6.dp), focused = false, keys = hinted(), animate = anim,
                    tabModifier = { i -> val t = p.tabs[i]; if (t.second.isEmpty()) Modifier else Modifier.tapOnly { if (t.first != p.key) { FireSounds.play(FireSound.Tab); p.go.accept(t.first) } } }, onL1 = { step(-1) }, onR1 = { step(1) }, scrolls = true)
            },
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val per = ((maxWidth - side() * 2 + 14.dp) / (WIDE + 14.dp)).toInt().coerceAtLeast(2)
                val rows = remember(version, query, per) { rowsOf(m, query, per) }
                LaunchedEffect(query) {
                    val i = rows.indexOfFirst { it.cards.isNotEmpty() || it.add }
                    if (i > 1) list.scrollToItem(0)
                    start.take()
                }
                val first = rows.firstOrNull { it.cards.isNotEmpty() || it.add }
                LazyColumn(
                    Modifier.fillMaxSize().fireListFade(list), list,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(start = side(), end = side(), top = FireSpec.EDGE, bottom = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(rows.size) { i ->
                        val r = rows[i]
                        when {
                            r.turn -> Press({ m.turn(!m.on()); version = m.version() }, Modifier.fillMaxWidth().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(6.dp), onFocus = { at = null }) { f ->
                                FireScrollEnds(f, true, false, list, anim)
                                FireSettingRow("amiibo in ${m.game()}", pal, f, sub = if (m.on()) "The game finds the ones you place" else "Off: the game finds none. Turned on, it does from its next start", animate = anim) { FireSwitch(m.on(), pal, onFocusFill = f) }
                            }
                            r.head != null -> FireSettingGroup(r.head, pal)
                            r.text != null -> BasicText(r.text, Modifier.padding(horizontal = 6.dp), style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 22.sp))
                            else -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                r.cards.forEachIndexed { k, c -> Box { FigureCard(c, if (r === first && k == 0) start else null, { open(c) }, { at = c }) { f -> FireScrollEnds(f, false, r === rows.last { it.cards.isNotEmpty() || it.add }, list, anim) }
                                    if (c.own && !hinted()) Round(FireIcons.more, "Options", Modifier.align(Alignment.TopEnd), size = 32.dp) { at -> menu = TouchMenu(c.name, listOf("Open" to { open(c) }, "Remove\u2026" to { m.remove(c) }), at) } } }
                                if (r.add) FigureCard(null, if (r === first && r.cards.isEmpty()) start else null, { m.bring() }, { at = null }) {}
                            }
                        }
                    }
                }
            }
        }
    }
}

private val WIDE = 122.dp

private fun rowsOf(m: FiguresFacts, query: String, per: Int): List<CardRow> {
    val out = ArrayList<CardRow>()
    if (query.isNotEmpty()) {
        val all = m.find(query)
        out += CardRow(head = if (all.isEmpty()) "No amiibo found for \u201C$query\u201D" else if (all.size == 1) "1 amiibo" else "${all.size} amiibo")
        all.take(MOST).chunked(per).forEach { out += CardRow(cards = it) }
        if (all.isEmpty()) out += CardRow(add = true)
        return out
    }
    out += CardRow(turn = true)
    val mine = m.yours()
    out += CardRow(head = "Yours")
    val own = mine.chunked(per).ifEmpty { listOf(emptyList()) }
    own.forEachIndexed { i, c -> out += CardRow(cards = c, add = i == own.lastIndex && c.size < per) }
    if (own.last().size == per) out += CardRow(add = true)
    val other = m.all() - mine.size
    out += CardRow(text = (if (mine.isEmpty() && other == 0) "None of yours yet. " else if (mine.isEmpty()) "None of yours fits this game yet. " else if (other == 1) "1 more of yours does not fit this game. " else if (other > 0) "$other more of yours do not fit this game. " else "") + "Files of figures you own. Skewer brings none.")
    val fit = m.fit()
    if (fit.isNotEmpty()) { out += CardRow(head = "Fit ${m.game()}"); fit.chunked(per).forEach { out += CardRow(cards = it) } }
    else if (mine.isEmpty()) out += CardRow(text = "AmiiboAPI lists no amiibo for this game. It looked for one, so any of yours can be placed.")
    out += CardRow(text = m.about())
    return out
}

/** A figure's card, or Import when there is none. */
@Composable
private fun FigureCard(c: Figure?, focus: FocusRequester?, press: () -> Unit, onFocus: () -> Unit, ends: @Composable (Boolean) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Press(press, Modifier.width(WIDE).height(138.dp), onFocus = { onFocus(); RowsState.focused = c?.name ?: "Import" }, focus = focus) { f ->
        ends(f)
        Column(
            Modifier.fillMaxSize().fireFocus(f, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, anim).clip(shape).fireFocusFill(f, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (c == null) { FireIcon(FireIcons.plus, fireInk(f, pal.onFocus, pal.text, anim), size = 24.dp); BasicText("Import", Modifier.padding(top = 6.dp), style = fireText(FireType.HINT, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold)) }
            else {
                FigurePicture(c.id, 74.dp, fireInk(f, pal.onFocusAccent, pal.hintKey, anim))
                BasicText(c.name, style = fireText(FireType.HINT, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold).copy(textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
                BasicText(c.line, style = fireText(FireType.CAPS, fireInk(f, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
