package app.hearth.skewer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireAboutPanel
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireHintKey
import app.hearth.skewer.firelight.FireIconButton
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireSettingBar
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSettingValue
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireSwatches
import app.hearth.skewer.firelight.FireSwitch
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireSideFade
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelightextra.FireSkewerMark
import kotlinx.coroutines.delay

/** The row a found setting is on: its page opens there. */
internal var jumpTo: String? = null

/** Kept while the app runs: the row a page was left on. */
private val lastRow = HashMap<String, String>()

/** The words after a row's name: a short one is its value at the right, a longer one the line under it. */
internal fun splitLine(line: String): Pair<String?, String> {
    if (line.isBlank()) return null to ""
    if (line.length <= 24 && ". " !in line) return null to line
    val i = line.lastIndexOf(" \u00B7 ")
    if (i > 0 && line.length - i - 3 <= 18) return line.substring(0, i) to line.substring(i + 3)
    return line to ""
}

/** One of Settings' cards or an area of a game, as the kit's settings page: the tabs, the rows, and beside them what the row with the focus does. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun RowsPage(p: RowsFacts, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var items by remember(p) { mutableStateOf(p.read.get()) }
    LaunchedEffect(p) {
        while (true) {   // Peanuts' page writes its values when they are known, some a moment after a press
            delay(250)
            val now = p.read.get()
            if (now.size != items.size || now.indices.any { !now[it].same(items[it]) }) items = now
        }
    }
    val id = p.kind + "/" + p.key
    var at by remember(p.key) { mutableStateOf(jumpTo?.let { t -> PageItem.ROW.toString() + t } ?: lastRow[id]) }
    LaunchedEffect(p.key) { jumpTo = null }
    val groups = remember(items) { ArrayList<List<PageItem>>().apply { for (x in items) if (x.kind == PageItem.BUTTON && lastOrNull()?.last()?.kind == PageItem.BUTTON) set(lastIndex, last() + x) else add(listOf(x)) } }
    val takes = { i: PageItem -> i.kind != PageItem.HEAD && i.kind != PageItem.TEXT && i.does }
    fun name(i: PageItem) = i.kind.toString() + i.title + i.line.takeIf { i.kind == PageItem.BUTTON }.orEmpty()
    val now = items.firstOrNull { takes(it) && name(it) == at } ?: items.firstOrNull(takes)
    val start = remember(p.key) { FocusRequester() }
    val list = rememberLazyListState()
    var typing by remember { mutableStateOf<PageItem?>(null) }
    val back = { FireSounds.play(FireSound.Back); p.back.run() }
    fun step(by: Int) {
        val real = p.tabs.filter { it.second.isNotEmpty() }
        val i = real.indexOfFirst { it.first == p.key }
        if (i >= 0 && real.size > 1) { FireSounds.play(FireSound.Tab); p.go.accept(real[(i + by + real.size) % real.size].first) }
    }
    fun press(i: PageItem) { if (!i.enabled) FireSounds.play(FireSound.Edge) else if (i.kind == PageItem.FIELD) typing = i else { i.press(); items = p.read.get() } }
    typing?.let { f ->
        TextEntry(f.title, f.line, setKeys, { t -> (f.view as? android.widget.EditText)?.setText(t); typing = null }) { typing = null }
        return
    }
    val more: (() -> Unit)? = now?.takeIf { it.flip != null && it.view.hasOnClickListeners() }?.let { n -> { FireSounds.play(FireSound.Select); n.more() } }
    SideEffect { setKeys(Keys(x = more, b = back, l1 = { step(-1) }, r1 = { step(1) })) }
    LaunchedEffect(p.key) {
        val i = groups.indexOfFirst { now in it }
        if (i > 2) list.scrollToItem(i - 1)
        start.take()
    }
    val about = !upright() && LocalConfiguration.current.screenWidthDp >= 700
    val verb = when { now == null -> null; now.kind == PageItem.SLIDER -> null; now.on != null -> "Switch"; now.kind == PageItem.BUTTON -> "Select"; else -> "Change" }
    Screen(
        head = {
            Press({ back() }, sound = null) { f -> FireIconButton(FireIcons.back, "Back", pal, f, animate = anim) }
            if (p.kind == "settings") {
                if (!upright()) FireSkewerMark(pal, 34.dp, label = null)
                BasicText(if (upright()) p.title else "Settings", style = fireTitle(30.sp, pal.text), maxLines = 1)
                if (!upright()) BasicText("Skewer \u00B7 " + p.title, style = fireText(15.sp, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                val g = Model.game
                val b = g?.let { Model.icons[it.id] }
                if (b != null) Image(b.asImageBitmap(), null, Modifier.size(34.dp).clip(RoundedCornerShape(7.dp)), contentScale = ContentScale.Crop)
                BasicText(g?.name ?: "", Modifier.weight(1f, fill = false), style = fireTitle(24.sp, pal.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!upright()) BasicText(p.title, style = fireText(14.sp, pal.sub), maxLines = 1)
            }
        },
        hints = listOfNotNull(verb?.let { v -> FireHint("A", v, onClick = { now?.let { press(it) } }) }, if (now?.kind == PageItem.SLIDER) FireHint("D-pad", "Change") else null, more?.let { FireHint("X", "Details", onClick = it) }, FireHint("B", "Back", onClick = back), if (p.tabs.size > 1) FireHint("L1/R1", "Page", onClick = { step(1) }) else null),
    ) {
        if (p.tabs.size > 1) PageTabs(p) { step(it) }
        Row(Modifier.weight(1f).padding(start = side(), end = side(), top = 6.dp, bottom = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            LazyColumn(
                Modifier.weight(1f).fillMaxHeight().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).clip(RoundedCornerShape(FireSpec.TILE_RADIUS)), list,
                contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (items.isEmpty()) item { BasicText(p.line.ifEmpty { "Nothing here yet" }, Modifier.padding(18.dp), style = fireText(15.sp, pal.sub)) }
                itemsIndexed(groups, key = { i, g -> name(g[0]) + "#" + groups.take(i).count { name(it[0]) == name(g[0]) } }) { _, g ->
                    val x = g[0]
                    when (x.kind) {
                        PageItem.HEAD -> FireSettingGroup(x.title, pal)
                        PageItem.TEXT -> BasicText(x.title, Modifier.padding(horizontal = 18.dp, vertical = 6.dp), style = fireText(13.sp, pal.sub, FontWeight.Normal).copy(lineHeight = 19.sp))
                        PageItem.BUTTON -> androidx.compose.foundation.layout.FlowRow(Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            g.forEach { b -> Press({ press(b) }, onFocus = { at = name(b); lastRow[id] = name(b) }, focus = if (b === now) start else null) { f -> FireButton(b.title, pal, f, Modifier.alpha(if (b.view.isEnabled) 1f else 0.45f), animate = anim) } }
                        }
                        else -> if (!x.does) Box(Modifier.alpha(0.75f)) { Item(x, false) } else Press(
                            { press(x) }, onFocus = { at = name(x); lastRow[id] = name(x) }, focus = if (x === now) start else null, onHold = if (x.flip != null && x.view.hasOnClickListeners()) ({ x.more() }) else null,
                            onStep = if (x.kind == PageItem.SLIDER) ({ by -> x.step(by); items = p.read.get() }) else null, sound = if (x.kind == PageItem.SLIDER) null else FireSound.Select,
                        ) { f -> Box(Modifier.alpha(if (x.enabled) 1f else 0.45f)) { Item(x, f) } }
                    }
                }
            }
            if (about) FireAboutPanel(now?.title ?: p.title, now?.help ?: now?.let { splitLine(it.line).first } ?: p.line, pal, Modifier.width(244.dp).fillMaxHeight().verticalScroll(rememberScrollState()))
        }
    }
}

@Composable
private fun Item(x: PageItem, f: Boolean) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val (sub, value) = splitLine(x.line)
    val row = RoundedCornerShape(FireSpec.ROW_RADIUS)
    Row(if (x.picture != null && f) Modifier.fireFocus(true, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).clip(row).fireFocusFill(true, pal, row, anim) else Modifier, verticalAlignment = Alignment.CenterVertically) {
        val b = x.picture
        if (b != null) Image(b.asImageBitmap(), null, Modifier.padding(start = 10.dp).size(40.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
        if (b != null && f) Row(Modifier.weight(1f).heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { BasicText(x.title, style = fireTitle(19.sp, pal.onFocus), maxLines = 1, overflow = TextOverflow.Ellipsis); if (sub != null) BasicText(sub, style = fireText(13.sp, pal.onFocusSub), maxLines = 2, overflow = TextOverflow.Ellipsis) }
            if (x.on != null) FireSwitch(x.on == true, pal, onFocusFill = true) else FireSettingValue(value, pal, true, opens = x.opens, animate = anim)
        } else FireSettingRow(x.title, pal, f, Modifier.weight(1f), sub = if (x.on != null) x.line.ifBlank { null } else sub, animate = anim) {
            when {
                x.kind == PageItem.SLIDER -> FireSettingBar(x.at, "${(x.at * 100).toInt()}%", pal, f, anim)
                x.title == "Accent" -> { FireSettingValue(value, pal, f, opens = false, animate = anim); if (!upright()) FireSwatches(SkewerLook.ACCENTS.map { it.second }, SkewerLook.ACCENTS.indexOfFirst { it.first == SkewerLook.accentName(androidx.compose.ui.platform.LocalContext.current) }, pal) }
                x.on != null -> FireSwitch(x.on == true, pal, onFocusFill = f)
                else -> { if (x.lit) FireEmberDot(true, pal); FireSettingValue(value, pal, f, opens = x.opens, animate = anim) }
            }
        }
    }
}

/** The page's neighbours in the kit's tab row: longer than the screen, so it slides to the one that shows and fades at its ends. A finger can tap them; the controller uses L1 and R1. */
@Composable
private fun PageTabs(p: RowsFacts, step: (Int) -> Unit) {
    val pal = LocalFire.current
    val scroll = rememberScrollState()
    var spot by remember(p.key) { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(p.key, spot) { spot?.let { (x, w) -> val to = (x + w / 2 - scroll.viewportSize / 2).coerceIn(0, scroll.maxValue); if (kotlin.math.abs(to - scroll.value) > 4) scroll.animateScrollTo(to) } }
    Row(Modifier.fillMaxWidth().padding(start = side(), end = side(), bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!upright()) FireHintKey("L1", pal, dim = true, size = FireSpec.HINT_KEY_COMPACT, onTap = { step(-1) })
        Box(Modifier.weight(1f, fill = false).height(46.dp).fireGlass(pal, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).fireSideFade({ (scroll.value / 40f).coerceIn(0f, 1f) }, { ((scroll.maxValue - scroll.value) / 40f).coerceIn(0f, 1f) })) {
            Row(Modifier.horizontalScroll(scroll).padding(horizontal = 5.dp).height(46.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                p.tabs.forEach { (key, name) ->
                    if (name.isEmpty()) Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height(20.dp).background(pal.line.copy(alpha = 0.9f)))
                    else {
                        val on = key == p.key
                        Box(
                            Modifier.height(36.dp).clip(RoundedCornerShape(50)).then(if (on) Modifier.background(pal.text.copy(alpha = 0.14f)).onGloballyPositioned { val q = it.positionInParent().x.toInt() to it.size.width; if (spot != q) spot = q } else Modifier)
                                .notFocusable().clickable(remember { MutableInteractionSource() }, null) { if (!on) { FireSounds.play(FireSound.Tab); p.go.accept(key) } }.padding(horizontal = if (on) 14.dp else 12.dp),
                            contentAlignment = Alignment.Center,
                        ) { BasicText(name, style = fireText(14.sp, if (on) pal.text else pal.text.copy(alpha = 0.88f), if (on) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1) }
                    }
                }
            }
        }
        if (!upright()) FireHintKey("R1", pal, dim = true, size = FireSpec.HINT_KEY_COMPACT, onTap = { step(1) })
    }
}
