package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireHintKey
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireScrollEnds
import app.hearth.skewer.firelight.FireSettingGroup
import app.hearth.skewer.firelight.FireSettingRow
import app.hearth.skewer.firelight.FireSettingValue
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

/** The Mii in Peanuts' editor, and what the editor does with it. */
interface MiiDo {
    fun get(field: String): Int
    fun least(field: String): Int
    fun most(field: String): Int
    fun set(field: String, value: Int)
    fun name(): String
    fun isNew(): Boolean
    fun canUndo(): Boolean
    fun undo()
    fun random()
    fun save()
    fun leave()
    fun rename()
    /** These fields as on a first Mii. */
    fun back(fields: Array<String>)
    /** Whether the firmware's Mii parts are there, without which there are no pictures. */
    fun parts(): Boolean
    /** Another number after every change. */
    fun stamp(): Int
    /** The few colours of a field that stand first, as on a console. */
    fun first(field: String): IntArray
    fun rgb(palette: Int, k: Int): Int
    /** The live Mii, turned by a finger or the right stick. */
    fun look(): View?
    fun show(v: View)
    fun picture(field: String, k: Int, zoom: Float, px: Int, done: Consumer<Bitmap>)
}

private const val COMMON = 0; private const val SKIN = 1; private const val FAVORITE = 2

private sealed class Bit(val title: String)
/** Something with styles, a picture of each behind A, and mostly a colour. */
private class Look(title: String, val field: String, val count: Int, val zoom: Float, val color: String? = null, val palette: Int = COMMON, val none: Boolean = false) : Bit(title)
/** A size or a place. [turned]: more of it lies towards the smaller number (a height). */
private class Much(title: String, val field: String, val less: String, val more: String, val turned: Boolean = false) : Bit(title)
private class Back(title: String, vararg val fields: String) : Bit(title)
private class Other(title: String) : Bit(title)

/** Every part of a Mii, from the hair down: Peanuts' editor has them on eight tabs. */
private val PARTS = listOf(
    Look("Hair", "hair_type", 132, 0.95f, "hair_color"), Other("Part the hair on the other side"),
    Look("Face", "faceline_type", 12, 1.35f, "faceline_color", SKIN), Look("Wrinkles", "faceline_wrinkle", 12, 1.6f, none = true), Look("Make-up", "faceline_make", 12, 1.6f, none = true),
    Look("Eyes", "eye_type", 60, 2.1f, "eye_color"), Much("Size of the eyes", "eye_scale", "Smaller", "Bigger"), Much("Shape of the eyes", "eye_aspect", "Rounder", "Taller"), Much("Turn of the eyes", "eye_rotate", "Less", "More"),
    Much("Height of the eyes", "eye_y", "Lower", "Higher", true), Much("Space between the eyes", "eye_x", "Closer", "Wider"), Back("Put the eyes back", "eye_y", "eye_x", "eye_scale", "eye_aspect", "eye_rotate"),
    Look("Brows", "eyebrow_type", 24, 2.1f, "eyebrow_color"), Much("Size of the brows", "eyebrow_scale", "Smaller", "Bigger"), Much("Shape of the brows", "eyebrow_aspect", "Flatter", "Taller"), Much("Turn of the brows", "eyebrow_rotate", "Less", "More"),
    Much("Height of the brows", "eyebrow_y", "Lower", "Higher", true), Much("Space between the brows", "eyebrow_x", "Closer", "Wider"), Back("Put the brows back", "eyebrow_y", "eyebrow_x", "eyebrow_scale", "eyebrow_aspect", "eyebrow_rotate"),
    Look("Nose", "nose_type", 18, 2.1f), Much("Size of the nose", "nose_scale", "Smaller", "Bigger"), Much("Height of the nose", "nose_y", "Lower", "Higher", true), Back("Put the nose back", "nose_y", "nose_scale"),
    Look("Mouth", "mouth_type", 36, 2.1f, "mouth_color"), Much("Size of the mouth", "mouth_scale", "Smaller", "Bigger"), Much("Shape of the mouth", "mouth_aspect", "Flatter", "Taller"), Much("Height of the mouth", "mouth_y", "Lower", "Higher", true), Back("Put the mouth back", "mouth_y", "mouth_scale", "mouth_aspect"),
    Look("Glasses", "glass_type", 20, 1.6f, "glass_color", none = true), Much("Size of the glasses", "glass_scale", "Smaller", "Bigger"), Much("Height of the glasses", "glass_y", "Lower", "Higher", true), Back("Put the glasses back", "glass_y", "glass_scale"),
    Look("Beard", "beard_type", 6, 1.4f, "beard_color", none = true),
    Look("Mustache", "mustache_type", 6, 1.8f, "beard_color", none = true), Much("Size of the mustache", "mustache_scale", "Smaller", "Bigger"), Much("Height of the mustache", "mustache_y", "Lower", "Higher", true), Back("Put the mustache back", "mustache_y", "mustache_scale"),
    Look("Mole", "mole_type", 2, 1.8f, none = true), Much("Size of the mole", "mole_scale", "Smaller", "Bigger"), Much("Height of the mole", "mole_y", "Lower", "Higher", true), Much("Mole from side to side", "mole_x", "Left", "Right"), Back("Put the mole back", "mole_x", "mole_y", "mole_scale"),
    Other("Name"), Other("Favorite color"), Other("Body"), Much("Height", "height", "Shorter", "Taller"), Much("Build", "build", "Slimmer", "Wider"),
)
private val FAVORITES = listOf("Red", "Orange", "Yellow", "Light green", "Green", "Blue", "Light blue", "Pink", "Purple", "Brown", "White", "Black")
private val COLORS = Look("Favorite color", "favorite_color", 12, 1f, "favorite_color", FAVORITE)

/** A colour in a word. */
internal fun colorName(rgb: Int): String {
    val h = FloatArray(3).also { android.graphics.Color.colorToHSV(rgb, it) }
    return when {
        h[2] < 0.24f -> "Black"
        h[1] < 0.13f -> if (h[2] > 0.88f) "White" else "Gray"
        h[0] < 14f || h[0] >= 345f -> if (h[2] < 0.42f) "Red brown" else if (h[2] < 0.55f) "Dark red" else if (h[1] < 0.45f) "Pink" else "Red"
        h[0] < 46f -> if (h[2] < 0.72f) "Brown" else if (h[1] < 0.7f) "Blond" else "Orange"
        h[0] < 68f -> if (h[2] < 0.6f) "Olive" else "Yellow"
        h[0] < 165f -> "Green"
        h[0] < 200f -> "Turquoise"
        h[0] < 255f -> "Blue"
        h[0] < 295f -> "Purple"
        else -> "Pink"
    }
}

/** Which part's pictures show now, for the layer: they are a place of their own. */
internal var miiPlace = ""

/** The Mii editor: every part as a row, the pictures of its styles behind A, and the live Mii beside them. */
@Composable
internal fun MiiEditPage(m: MiiDo, setKeys: (Keys) -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var stamp by remember { mutableStateOf(m.stamp()) }
    var name by remember { mutableStateOf(m.name()) }
    LaunchedEffect(m) { while (true) { delay(150); m.stamp().let { if (it != stamp) stamp = it }; if (m.name() != name) name = m.name() } }
    fun did() { stamp = m.stamp() }
    var at by remember { mutableStateOf<Bit>(PARTS[0]) }
    var open by remember { mutableStateOf<Look?>(null) }
    var colors by remember { mutableStateOf(false) }
    val wide = !upright() && LocalConfiguration.current.screenWidthDp >= 700
    val undo = { if (m.canUndo()) { FireSounds.play(FireSound.Select); m.undo(); did() } else FireSounds.play(FireSound.Edge) }
    val random = { FireSounds.play(FireSound.Select); m.random(); did() }
    val save = { FireSounds.play(FireSound.Select); m.save() }
    val back = { FireSounds.play(FireSound.Back); if (open != null) open = null else m.leave() }
    val o = open
    SideEffect { miiPlace = o?.title.orEmpty() }
    fun next(by: Int) { val l = o ?: at as? Look ?: return; if (l === COLORS || o != null && colors) return; FireSounds.play(FireSound.Move); m.set(l.field, (m.get(l.field) + by + l.count) % l.count); did() }
    val tabs = o != null && o !== COLORS && o.color != null
    val turn = { if (tabs) { FireSounds.play(FireSound.Tab); colors = !colors } }
    SideEffect { setKeys(Keys(x = undo, y = random, b = back, start = save, l1 = if (tabs) turn else null, r1 = if (tabs) turn else null, l2 = { next(-1) }, r2 = { next(1) })) }
    val hints = if (o != null) listOfNotNull(FireHint("A", "Choose"), if (wide && m.canUndo()) FireHint("X", "Undo", onClick = undo) else null, if (wide) FireHint("Y", "Random", onClick = random) else null, FireHint("B", "Back", onClick = back), if (tabs) FireHint("L1/R1", "Page", onFirst = turn, onClick = turn) else null)
    else listOfNotNull(if (at is Much || !wide) null else FireHint("A", "Change"), if (at is Much && wide) FireHint("D-pad", "Change") else null, if (wide && m.canUndo()) FireHint("X", "Undo", onClick = undo) else null, if (wide) FireHint("Y", "Random", onClick = random) else null, FireHint("Start", "Save", onClick = save), FireHint("B", "Back", onClick = back))
    // for a finger
    val touch: @Composable () -> Unit = {
        Press({ undo() }, sound = null) { f -> FireButton("Undo", pal, f, Modifier.alpha(if (m.canUndo()) 1f else GREYED), animate = anim) }
        Press({ random() }, sound = null) { f -> FireButton("Random", pal, f, animate = anim) }
    }
    val live: @Composable ColumnScope.() -> Unit = {
        if (m.parts()) AndroidView({ m.look() ?: View(it) }, Modifier.size(if (wide) 176.dp else 150.dp), update = { v -> stamp; runCatching { m.show(v) } })
        else BasicText("Your firmware's Mii parts are missing, so there is no picture. Add your firmware in Settings, Library.", style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 22.sp, textAlign = TextAlign.Center))
        val b = at
        if (o == null && b is Look && b !== COLORS) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hinted()) { FireHintKey("L2", pal, onTap = { next(-1) }); FireHintKey("R2", pal, onTap = { next(1) }); BasicText("Next style", Modifier.padding(start = 4.dp), style = fireText(FireType.HINT, pal.sub)) }
            else { Round(FireIcons.back, "Style before", sound = FireSound.Move) { next(-1) }; BasicText("Next style", style = fireText(FireType.HINT, pal.sub)); Round(listOf("M9 5l7 7-7 7"), "Next style", sound = FireSound.Move) { next(1) } }
        }
        if (o == null && b is Much) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((word, by) in listOf(b.less to -1, b.more to 1)) Press({ step(m, b, by); did() }) { f -> FireButton(word, pal, f, animate = anim) }
        }
    }
    val title = if (o != null) o.title else if (m.isNew()) "New Mii" else "Edit this Mii"
    var backOn by remember { mutableStateOf(false) }
    Ground {
        PageFrame(title, if (o != null && !colors && o !== COLORS) "${o.count} styles" else name, backOn, Modifier.pressed({ back() }, sound = null) { backOn = it }, hints, barLeft = { if (wide) touch() },
            wide = if (hinted()) null else ({ WideBar { WideAct("Undo", able = m.canUndo(), sound = null, run = undo); WideAct("Random", sound = null, run = random); WideAct("Save", main = true, sound = null, run = save) } }),
            tabs = if (!tabs) null else ({ FireTabs(listOf(FireTab("Style"), FireTab("Color")), if (colors) 1 else 0, pal, Modifier.padding(start = side(), bottom = 6.dp), focused = false, keys = hinted(), animate = anim, tabModifier = tabTap(turn, colors), onL1 = turn, onR1 = turn) })) {
            val beside: (@Composable () -> Unit)? = if (!wide) null else ({ Aside(middle = true) { live() } })
            if (!wide) Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { live(); if (hinted()) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { touch() } }
            if (o == null) Rows(m, stamp, name, at, beside, { at = it }, { l, c -> open = l; colors = c }, ::did)
            else Tiles(m, o, colors || o === COLORS, stamp, beside, ::did)
        }
    }
}

private fun tabTap(turn: () -> Unit, colors: Boolean): (Int) -> Modifier = { i -> Modifier.tapOnly { if ((i == 1) != colors) turn() } }

private fun step(m: MiiDo, b: Much, by: Int) {
    val far = ((m.most(b.field) - m.least(b.field)) / 32).coerceAtLeast(1)
    val was = m.get(b.field)
    m.set(b.field, was + (if (b.turned) -by else by) * far)
    if (m.get(b.field) == was) FireSounds.play(FireSound.Edge)
}

@Composable
private fun ColumnScope.Rows(m: MiiDo, stamp: Int, name: String, at: Bit, beside: (@Composable () -> Unit)?, on: (Bit) -> Unit, open: (Look, Boolean) -> Unit, did: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val state = rememberScrollState()
    val start = remember { FocusRequester() }
    val was = remember { at }
    LaunchedEffect(Unit) { start.take() }
    ListAndAside(state, beside) {
        PARTS.forEachIndexed { i, b ->
            Press({
                when (b) {
                    is Look -> open(b, false)
                    is Back -> { m.back(arrayOf(*b.fields)); did() }
                    is Other -> when (b.title) { "Name" -> m.rename(); "Favorite color" -> open(COLORS, true); "Body" -> { m.set("gender", 1 - m.get("gender")); did() }; else -> { m.set("hair_flip", 1 - m.get("hair_flip")); did() } }
                    is Much -> {}
                }
            }, onFocus = { on(b); RowsState.focused = b.title; RowsState.held = true }, focus = if (b === was) start else null, sound = if (b is Much) null else FireSound.Select, onStep = if (b is Much) ({ by -> step(m, b, by); did() }) else null) { f ->
                FireScrollEnds(f, i == 0, i == PARTS.lastIndex, state, anim)
                stamp
                val sub = when {
                    b is Look && b.color != null && !(b.none && m.get(b.field) == 0) && b.palette == COMMON -> colorName(m.rgb(COMMON, m.get(b.color)))
                    b is Back -> "Size and place as on a first Mii"
                    else -> null
                }
                if (b is Much) { val lo = m.least(b.field); val hi = m.most(b.field); val v = if (b.turned) hi - m.get(b.field) else m.get(b.field) - lo; BarRow(b.title, "${v + 1}", v / (hi - lo).toFloat(), f) }
                else FireSettingRow(b.title, pal, f, sub = sub, animate = anim) {
                    when (b) {
                        is Look -> FireSettingValue(if (b.none && m.get(b.field) == 0) "None" else "Style ${m.get(b.field) + if (b.none) 0 else 1}", pal, f, animate = anim)
                        is Much -> {}
                        is Back -> {}
                        is Other -> when (b.title) {
                            "Name" -> FireSettingValue(name, pal, f, animate = anim)
                            "Favorite color" -> FireSettingValue(FAVORITES[m.get("favorite_color").coerceIn(0, 11)], pal, f, animate = anim)
                            "Body" -> FireSettingValue(if (m.get("gender") == 0) "Male" else "Female", pal, f, animate = anim)
                            else -> FireSwitch(m.get("hair_flip") != 0, pal, onFocusFill = f)
                        }
                    }
                }
            }
        }
    }
}

private class Tray(val head: String? = null, val picks: List<Int> = emptyList(), val big: Boolean = true)

/** Every style as a picture of this very Mii with it; or the colours, the usual ones first. */
@Composable
private fun ColumnScope.Tiles(m: MiiDo, l: Look, colors: Boolean, stamp: Int, beside: (@Composable () -> Unit)?, did: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val field = if (colors) l.color!! else l.field
    val now = remember(stamp, field) { m.get(field) }
    val list = rememberLazyListState()
    val start = remember(field) { FocusRequester() }
    val opened = remember(field) { m.get(field) }
    Row(Modifier.weight(1f).padding(start = side(), end = side(), top = 6.dp, bottom = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS))) {
            val room = maxWidth - 28.dp
            fun per(size: Int) = ((room + 10.dp) / (size + 10).dp).toInt().coerceAtLeast(3)
            fun fill(size: Int) = per(size).let { (room - 10.dp * (it - 1)) / it }   // a full row reaches from edge to edge
            val tile = fill(84)
            val rows = remember(field, room) {
                if (!colors) (0 until l.count).chunked(per(84)).map { Tray(picks = it) }
                else if (l.palette != COMMON) (0 until (if (l.palette == SKIN) 10 else 12)).chunked(per(58)).map { Tray(picks = it) }
                else { val some = m.first(field).toList(); some.chunked(per(58)).map { Tray(picks = it) } + Tray(head = "Every color") + (0 until 100).filter { it !in some }.chunked(per(44)).map { Tray(picks = it, big = false) } }
            }
            LaunchedEffect(field) { val i = rows.indexOfFirst { opened in it.picks }; if (i > 0) list.scrollToItem((i - 1).coerceAtLeast(0)); start.take() }
            LazyColumn(
                Modifier.fillMaxSize().fireListFade(list), list,
                contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(rows.size) { i ->
                    val r = rows[i]
                    if (r.head != null) FireSettingGroup(r.head, pal)
                    else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        r.picks.forEach { k ->
                            Press({ m.set(field, k); did() }, focus = if (k == opened) start else null, onFocus = { RowsState.focused = "${l.title} ${k + 1}"; RowsState.held = true }) { f ->
                                FireScrollEnds(f, i == 0, i == rows.lastIndex, list, anim)
                                if (colors) Dot(Color(m.rgb(l.palette, k)), k == now, f, if (r.big) 58 else 44) else Style(m, l, k, k == now, f, stamp, tile)
                            }
                        }
                    }
                }
            }
        }
        beside?.invoke()
    }
}

@Composable
private fun Dot(c: Color, on: Boolean, f: Boolean, size: Int) {
    val pal = LocalFire.current
    Box(Modifier.size(size.dp).fireFocus(f, FireFocusKind.Dense, (size / 2).dp, pal, LocalAnim.current).padding(5.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(c, RoundedCornerShape(50)).border(if (on) 3.dp else 1.dp, if (on) pal.accent else pal.line, RoundedCornerShape(50)))
        if (on) Box(Modifier.size(9.dp).background(pal.accent, RoundedCornerShape(50)).border(2.dp, pal.bg, RoundedCornerShape(50)))
    }
}

@Composable
private fun Style(m: MiiDo, l: Look, k: Int, on: Boolean, f: Boolean, stamp: Int, size: androidx.compose.ui.unit.Dp) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    val px = with(LocalDensity.current) { 96.dp.roundToPx() }
    var b by remember(k, l) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(k, l, stamp) { if (m.parts()) m.picture(l.field, k, l.zoom, px) { b = it } }
    Box(Modifier.width(size).height(84.dp).fireFocus(f, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).clip(shape).fireFocusFill(f, pal, shape, anim, Modifier.fireGlass(pal, shape)).then(if (on) Modifier.border(2.dp, pal.accent, shape) else Modifier), contentAlignment = Alignment.Center) {
        b?.let { Image(it.asImageBitmap(), "${l.title} ${k + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            ?: BasicText(if (l.none && k == 0) "None" else "${if (l.none) k else k + 1}", style = fireText(FireType.BODY, fireInk(f, pal.onFocus, pal.sub, anim), FontWeight.SemiBold))
    }
}
