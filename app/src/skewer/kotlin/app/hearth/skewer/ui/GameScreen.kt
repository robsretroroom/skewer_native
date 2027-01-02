package app.hearth.skewer.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.FireScrollEnds
import androidx.compose.foundation.border
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import app.hearth.skewer.firelight.FireGameUpright
import app.hearth.skewer.firelight.FireLogoBox
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireArtLabel
import app.hearth.skewer.firelight.FireBanner
import app.hearth.skewer.firelight.FireBannerSpec
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireFact
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireIcon
import app.hearth.skewer.firelight.FireIconButton
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.FireType
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireGlow
import app.hearth.skewer.firelight.fireHalos
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.onArt
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireMark
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The wide picture of a game: the banner the player chose or a frontend scraped (GamePictures); null when there is none. */
private fun banner(c: Context, id: String): Bitmap? = runCatching {
    val f = File(File(File(c.filesDir, "peanuts-pictures"), id.uppercase(Locale.ROOT)), "banner.jpg")
    if (!f.isFile) null else {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = if (o.outWidth > 2600) 2 else 1 })
    }
}.getOrNull()

/** Any view, for a row of Skewer's own. */
private fun a0(c: android.content.Context) = android.view.View(c)

/** The icon of each area's tile, from the kit's set. */
internal fun areaIcon(area: String): List<String> = when (area) {
    "graphics" -> FireIcons.display
    "mods" -> FireIcons.layers
    "saves" -> FireIcons.save
    "options" -> FireIcons.sliders
    "controls" -> FireIcons.pad
    "companion" -> SkewerIcons.screens
    "build" -> SkewerIcons.kit
    "files" -> SkewerIcons.disk
    "help" -> FireIcons.activity
    "advanced" -> FireIcons.chip
    "@kit" -> SkewerIcons.newer
    "@local" -> FireIcons.wifi
    "@news" -> FireIcons.rows
    "online" -> FireIcons.globe
    "amiibo" -> SkewerIcons.figure
    else -> FireIcons.settings
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun GameScreen(g: GameFacts, setKeys: (Keys) -> Unit) {
    val c = LocalContext.current
    val pal = LocalFire.current
    val art = pal.onArt()
    val anim = LocalAnim.current
    val fav = g.id in Model.favorites
    val run = { if (g.run != null) { FireSounds.play(if (g.action == "Play") FireSound.Launch else FireSound.Select); g.run.run() } }
    val favorite = {
        if (fav) Model.favorites -= g.id else Model.favorites += g.id
        SkewerLook.prefs(c).edit().putStringSet("favorites", Model.favorites.toSet()).apply()
        FireSounds.play(if (fav) FireSound.Back else FireSound.Favorite)
    }
    val back = { FireSounds.play(FireSound.Back); g.back.run() }
    val home = Model.games.firstOrNull { it.id.equals(g.id, true) }
    var menu by remember { mutableStateOf(false) }
    val phone = upright()
    var more by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }   // the round button "Options"
    var thumbs by remember { mutableStateOf(0f) }   // from the lower edge of the screen to the upper one of a phone's buttons
    // X and the three dots: held upright everything, sideways only what has neither a tile nor a button on this page
    val here = g.tiles.map { it.key }.toSet() + if (g.parts != null) setOf("build") else emptySet()
    val rows = if (home == null) emptyList() else pageRows(home, { favorite() }).let { l -> if (phone) l else l.filter { x -> x.lit == null && x.label != g.action && (x.area == null || x.area !in here) } }
    val options: (() -> Unit)? = if (home != null) (if (rows.isEmpty()) null else ({ menu = true })) else g.more?.takeIf { phone || it !in here }?.let { m -> { g.open.accept(m) } }
    val first = remember(g.id) { FocusRequester() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun closeMenu() { menu = false; scope.launch { first.take() } }
    LaunchedEffect(g.id) { if (home != null && g.id !in Model.details) home.actions.details { d -> Model.details[g.id] = d } }
    val size = g.size ?: Model.details[home?.id ?: g.id]?.size
    val open = menu   // read here, so the keys are set anew when it opens and closes
    SideEffect { setKeys(if (open) Keys(b = { FireSounds.play(FireSound.Back); closeMenu() }, x = { FireSounds.play(FireSound.Back); closeMenu() }) else Keys(x = options?.let { o -> { FireSounds.play(FireSound.Select); OptionsHint.byKey = true; o() } }, y = favorite, b = back)) }
    val picture by produceState<Bitmap?>(null, g.id, Model.pictures) { value = withContext(Dispatchers.IO) { banner(c, g.id) } }
    val cover = Model.icons[g.id]
    val glow = remember(picture ?: cover, pal.isDark) { (picture ?: cover)?.let { runCatching { fireGlow(it, pal.isDark) }.getOrNull() } }
    LaunchedEffect(g.id) { first.take() }

    // where the name begins on the screen: both fades of the picture follow it
    var nameAt by remember { androidx.compose.runtime.mutableFloatStateOf(FireBannerSpec.NAME) }
    // what has the focus, for the word of A: the main button, a row at the right, or another one
    var on by remember { mutableStateOf(if (g.action != null) "main" else "") }
    val name = @Composable {
        val (wide, close) = fireHalos(pal)
        val size = app.hearth.skewer.firelight.fireGameTitle(g.name, androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 640)
        Box(Modifier.onGloballyPositioned { nameAt = it.positionInRoot().y / it.findRootCoordinates().size.height.coerceAtLeast(1) }) {
            BasicText(g.name, style = fireTitle(size, pal.text).copy(shadow = wide, lineHeight = size), maxLines = 2, overflow = TextOverflow.Ellipsis)
            BasicText(g.name, style = fireTitle(size, pal.text).copy(shadow = close, lineHeight = size), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    val buttons = @Composable {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (g.action != null) Press({ run() }, onFocus = { on = "main" }, focus = first, sound = null) { f -> FireButton(g.action, art, f, style = FireButtonStyle.Primary, icon = if (g.action == "Play") FireIcons.play else null, iconFilled = true, animate = anim, height = 48.dp) }
            Press({ favorite() }, sound = null, onFocus = { on = "" }, focus = if (g.action == null) first else null) { f -> StarButton(fav, f) }
            if (options != null) Press({ options() }, Modifier.onGloballyPositioned { more = it.boundsInRoot() }, onFocus = { on = "" }) { f -> FireIconButton(FireIcons.more, "Options", art, f, animate = anim) }
        }
    }
    val facts = listOfNotNull(
        g.version?.let { FireFact("Version", it) }, g.played?.let { FireFact("Played", it) }, size?.let { FireFact("Size", it) }, g.builtOn?.let { FireFact("Built", it) }, g.publisher?.takeIf { g.played == null }?.let { FireFact("Publisher", it) },
    )
    val tight = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val factsRow = @Composable {
        if (facts.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(if (tight < 700) 16.dp else 28.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            facts.forEach { x -> Column { BasicText(x.label, style = fireText(FireType.CAPS, art.sub), maxLines = 1); Spacer(Modifier.height(2.dp)); BasicText(x.value, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold), maxLines = 1) } }
        }
    }
    val status = @Composable {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FireEmberDot(g.lit, pal)
            BasicText(listOfNotNull(g.status, g.lastPlayed?.let { "Played $it" }).joinToString(" · "), style = fireText(FireType.SMALL, pal.sub), maxLines = 1)
        }
    }
    // a newer kit: Peanuts looks for one while the page shows
    val notice by produceState(g.notice?.get(), g) { while (true) { kotlinx.coroutines.delay(1000); value = g.notice?.get() } }
    val parts = g.parts?.let { p -> remember(p) { RowsState(p) { false } } }
    if (parts != null) LaunchedEffect(parts) { while (true) { kotlinx.coroutines.delay(300); parts.again() } }
    val build = parts?.laid?.lines.orEmpty()
    fun part(name: String) = build.firstOrNull { it.item.title == name }
    val note = g.note ?: if (parts == null) null else listOfNotNull(part("Time")?.item?.line?.substringBefore(", ")?.takeIf { it.isNotBlank() }?.let { "Building takes " + it.replaceFirstChar { c -> c.lowercase() } + "." }, part("Space")?.item?.line?.let(::say)).joinToString(" ").ifEmpty { null }
    val tiles = @Composable { m: Modifier ->
        val list = rememberScrollState()
        Column(m.onFocusChanged { if (it.hasFocus) on = "row" }.fireListFade(list).verticalScroll(list).padding(top = 2.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            notice?.let { t -> Press({ g.open.accept(t.key) }) { f -> FireScrollEnds(f, true, false, list, anim); AreaTile(t, f, true) } }
            if (parts != null) Column(Modifier.fillMaxWidth().fireGlass(art, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(6.dp)) {
                val now = build.dropWhile { it.title != "Right now" }.drop(1).takeWhile { it.kind != PageItem.HEAD }
                app.hearth.skewer.firelight.FireSettingGroup("Goes into the build", pal)
                val rows = now + listOf("Update", "DLC", "Build kit", "Install the companion too", "Destination").mapNotNull(::part)
                rows.forEach { l -> androidx.compose.runtime.key(l.item.title) { ItemRow(l, null, { parts.press(l) }, { parts.again() }) { on = if (l.item.on != null) "" else "row" } } }
                val more = remember(parts) { Line(PageItem(PageItem.ROW, "@more", "", a0(c)).also { it.opens = true }, "More about this build", "Time, space, a build from elsewhere") }
                ItemRow(more, null, { g.open.accept("build") }, {})
            }
            g.tiles.forEachIndexed { i, t -> Press({ g.open.accept(t.key) }) { f -> FireScrollEnds(f, i == 0 && notice == null && parts == null, i == g.tiles.lastIndex, list, anim); AreaTile(t, f) } }
        }
    }
    Screen(
        head = {
            Press({ back() }, sound = null) { f -> FireIconButton(FireIcons.back, "Back", art, f, animate = anim) }
            if (picture != null) FireArtLabel(art) { BasicText("Library", style = fireText(FireType.HINT, art.sub, FontWeight.SemiBold)) }
            else { FireMark(FireApp.Skewer, pal, 30.dp, label = null); BasicText("Library", style = fireText(FireType.HINT, pal.sub, FontWeight.SemiBold)) }
        },
        onPicture = picture != null,
        hints = listOfNotNull(if (on == "row") FireHint("A", "Open") else if (on == "main" && g.action != null) FireHint("A", g.action, onClick = { run() }) else FireHint("A", "Select"), options?.let { FireHint("X", "Options", onClick = it) }, if (phone) null else FireHint("Y", "Favorite", onClick = favorite), FireHint("B", "Back", onClick = back)),
        barLeft = { if (!phone) status() },
        background = if (phone) ({ SoftArt(cover) }) else if (picture == null && glow == null) null else ({
            Box(Modifier.fillMaxSize().stands()) { FireBanner(nameTop = { nameAt }, glow = glow?.let { b -> { Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High) } }) {
                picture?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = FireBannerSpec.ALIGN, filterQuality = FilterQuality.High) }
            } }
        }),
        over = {
            app.hearth.skewer.firelight.FireOverlays(if (menu && home != null) "options" else null, anim, from = more) { if (menu && home != null) { androidx.compose.runtime.SideEffect { HomeState.bounds.remove("@page") }; OptionsMenu(home, "@page", 1, ::closeMenu, rows, if (phone && !hinted()) with(androidx.compose.ui.platform.LocalDensity.current) { (thumbs - WindowInsets.navigationBars.getBottom(this)).toDp() } + FireSpec.EDGE else menuLine(false)) } }   // without hints above its row of buttons, as in the library
        },
    ) {
        val said = @Composable { (note ?: g.publisher?.let { "By $it" })?.let { BasicText(it, Modifier.widthIn(max = 420.dp), style = fireText(FireType.BODY, pal.sub), maxLines = 3, overflow = TextOverflow.Ellipsis) } ?: Unit }
        val square = @Composable { m: Modifier -> if (cover != null) Image(cover.asImageBitmap(), null, m.clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop, filterQuality = FilterQuality.High) }
        if (phone) FireGameUpright(
            g.name, facts, note ?: g.publisher?.let { "By $it" }, listOfNotNull(g.status, g.lastPlayed?.let { "Played $it" }).joinToString(" \u00B7 "), pal, Modifier.weight(1f), lit = g.lit, bottom = 10.dp, aspect = 1f,
            cover = cover?.let { b -> { m -> Image(b.asImageBitmap(), null, m.clip(RoundedCornerShape(FireSpec.TILE_RADIUS)), contentScale = ContentScale.Crop, filterQuality = FilterQuality.High) } },
            logoBox = { w, h -> FireLogoBox(g.name, pal, w, h, center = true) },
            buttons = { ThumbButtons(g.action, fav, { run() }, { favorite() }, { options?.invoke() }, first, Modifier.onGloballyPositioned { more = it.boundsInRoot(); thumbs = it.findRootCoordinates().size.height - it.boundsInRoot().top }) },
        )
        else Row(Modifier.fillMaxSize().padding(horizontal = side()), horizontalArrangement = Arrangement.spacedBy(if (tight < 600) 16.dp else 28.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Bottom)) {
                if (picture == null) square(Modifier.size(if (parts == null) 120.dp else 108.dp))
                name(); if (parts != null) said(); g.marks?.let { BasicText(it, style = fireText(FireType.SMALL, art.sub, FontWeight.SemiBold), maxLines = 1) }; buttons()
                if (parts == null) { factsRow(); said() }
            }
            tiles((if (tight < 600) Modifier.weight(1f) else Modifier.width(if (parts == null) 288.dp else 330.dp)).fillMaxHeight())   // a square screen: half for the name and its buttons
        }
    }
}

@Composable
internal fun StarButton(on: Boolean, focused: Boolean, size: androidx.compose.ui.unit.Dp = 44.dp) {
    val pal = LocalFire.current.onArt()
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(50)
    Box(Modifier.fireFocus(focused, FireFocusKind.Dense, size / 2, pal, anim).size(size).clip(shape).fireFocusFill(focused, pal, shape, anim, Modifier.fireGlass(pal, shape)), contentAlignment = Alignment.Center) {
        FireIcon(FireIcons.star, if (on) pal.star else fireInk(focused, pal.onFocus, pal.text, anim), size = 18.dp, filled = on, label = if (on) "Favorite, on" else "Favorite, off")
    }
}

/** What is set there, short: the companion is on the "second screen", as everywhere. */
internal fun tileLine(s: String): String = say(s).replace(", on the second screen", ", second screen")

/** An area of the game: its icon, its name and what is set in it. */
@Composable
private fun AreaTile(t: GameTile, focused: Boolean, notice: Boolean = false) {
    val pal = LocalFire.current.onArt()
    val anim = LocalAnim.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    val square = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600   // its rows are narrow: every word of the line counts
    Row(
        Modifier.fillMaxWidth().fireFocus(focused, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, anim).height(50.dp).clip(shape).fireFocusFill(focused, pal, shape, anim, Modifier.fireGlass(pal, shape).then(if (notice) Modifier.border(1.dp, pal.accent.copy(alpha = 0.6f), shape) else Modifier)).padding(horizontal = if (square) 11.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(if (square) 9.dp else 14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        FireIcon(areaIcon(t.key), fireInk(focused, pal.onFocusAccent, pal.text, anim), size = 18.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(t.label, style = fireText(FireType.ROW, fireInk(focused, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!t.line.isNullOrBlank()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { if (t.lit) FireEmberDot(true, pal, size = 7.dp); BasicText(tileLine(t.line), style = fireText(FireType.SMALL, fireInk(focused, pal.onFocusSub, pal.sub, anim)), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}
