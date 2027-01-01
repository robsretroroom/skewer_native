package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import android.app.Activity
import android.graphics.BitmapFactory
import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.hearth.skewer.SplashOwner
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireButtonStyle
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireFocusKind
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.fireFocus
import app.hearth.skewer.firelight.fireFocusFill
import app.hearth.skewer.firelight.fireGlass
import app.hearth.skewer.firelight.fireHalos
import app.hearth.skewer.firelight.fireListFade
import app.hearth.skewer.firelight.onArt
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.hearth.skewer.firelight.fireInk
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import app.hearth.skewer.firelight.FireSkewerRailSpec
import app.hearth.skewer.firelight.fireSkewerRail
import dev.peanuts.ingame.Pop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** One of the running game's saves (dev.peanuts.ingame.SaveTimeline.Save). [guard]: the timeline's own, which goes one day unless the player keeps it. */
class SaveFacts(@JvmField val name: String, @JvmField val whenIt: String, @JvmField val kind: String, @JvmField val picture: File, kept: Boolean, @JvmField val guard: Boolean) {
    var kept by mutableStateOf(kept)
}

/** "Go back to a save": the saves on a skewer that stands beside them, the chosen one's picture large over the game. */
object SkewerSaves {
    fun interface Keep { fun keep(name: String, on: Boolean) }
    /** Starts the game again on that save; why not, null when it is on its way. */
    fun interface Go { fun go(name: String): String? }

    @JvmStatic fun open(a: Activity, saves: List<SaveFacts>, keep: Keep, go: Go, closed: Runnable) {
        val o = SplashOwner()
        val v = ComposeView(a)
        v.setViewTreeLifecycleOwner(o)
        v.setViewTreeSavedStateRegistryOwner(o)
        var keys = Keys()
        var close = {}
        v.setContent { SkewerTheme { SavesScreen(saves, { s -> s.kept = !s.kept; keep.keep(s.name, s.kept) }, { go.go(it.name) }, { close() }, { keys = it }) { yes -> dev.peanuts.ingame.SkewerAsk.goBack(a) { yes() } } } }
        val d = Pop.full(a, v) { _, code, e ->
            val down = e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0
            val cb = Pop.keys.apply(e.deviceId)
            when {
                e.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT -> { if (e.action == KeyEvent.ACTION_DOWN) Focused.moved = true; false }
                code == cb[1] || code == KeyEvent.KEYCODE_BACK -> { if (down) keys.b?.invoke(); true }
                code == cb[0] || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER -> { if (down) Focused.click?.invoke(); true }
                code in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_MODE -> { if (down) keys.of(code)?.invoke(); true }
                else -> false
            }
        }
        // the dialog's own window looks for the owners at its top
        d.window?.decorView?.let { it.setViewTreeLifecycleOwner(o); it.setViewTreeSavedStateRegistryOwner(o) }
        close = { FireSounds.play(FireSound.Back); d.dismiss() }
        d.setOnDismissListener { o.end(); closed.run() }
    }
}

@Composable
private fun picture(f: File): ImageBitmap? = produceState<ImageBitmap?>(null, f) { value = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(f.path)?.asImageBitmap() }.getOrNull() } }.value

@Composable
fun SavesScreen(saves: List<SaveFacts>, keep: (SaveFacts) -> Unit, go: (SaveFacts) -> String?, close: () -> Unit, setKeys: (Keys) -> Unit, ask: (() -> Unit) -> Unit = { it() }) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    var at by remember { mutableStateOf(0) }
    var why by remember { mutableStateOf<String?>(null) }
    val spots = remember(saves.size) { mutableStateListOf<FocusRequester>().apply { repeat(saves.size) { add(FocusRequester()) } } }
    val now = saves.getOrNull(at)
    val keepNow: (() -> Unit)? = now?.takeIf { it.guard }?.let { s -> { FireSounds.play(FireSound.Select); keep(s) } }
    val back = close
    val up = upright()
    val press = { i: Int -> ask { why = go(saves[i]) } }
    SideEffect { setKeys(Keys(y = keepNow, b = back)) }
    val none = remember { FocusRequester() }
    LaunchedEffect(Unit) { (spots.firstOrNull() ?: if (up) none else null)?.take() }
    val list = rememberLazyListState()
    val gap = 10.dp

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panel = if (upright()) maxWidth else 450.dp.coerceAtMost(maxWidth * 0.55f)
        Box(Modifier.fillMaxSize().background(pal.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = close))
        Row(Modifier.fillMaxSize()) {
            if (!upright()) Column(Modifier.weight(1f).fillMaxHeight().padding(28.dp), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
                if (now != null) {
                    fun own(c: Color) = if (pal.neutral) pal.tint(c) else c   // grey with Flare
                    val light = !pal.isDark   // Light: dark words on the picture with the light halo behind them, as on the game page
                    val b = picture(now.picture)
                    Box(Modifier.fillMaxWidth().aspectRatio(16 / 9f).clip(RoundedCornerShape(18.dp)).background(own(Color(0xFF1F120C)))) { if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    val (wide, near) = fireHalos(pal)
                    val at = "You start where the game saved, not at this exact moment."
                    val big = fireTitle(FireType.CARD_TITLE, if (light) pal.onArt().text else own(Color(0xFFFFF3E6))); val small = fireText(FireType.SMALL, if (light) pal.onArt().text else own(Color(0xFFE8C9AE)))
                    for ((words, style) in listOf(now.whenIt to big, at to small)) Box {
                        if (light) BasicText(words, Modifier.clearAndSetSemantics {}, style = style.copy(shadow = wide))
                        BasicText(words, style = if (light) style.copy(shadow = near) else style)
                    }
                }
            }
            Column(Modifier.width(panel).fillMaxHeight().sheet(pal).clickable(remember { MutableInteractionSource() }, null) {}) {
                Strip(pal)
                Row(Modifier.padding(start = if (upright()) 16.dp else 22.dp, end = 22.dp, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    // the sheet fills the whole width there: nothing beside it to tap
                    if (upright() || !hinted()) Press(back, sound = null, focus = if (saves.isEmpty()) none else null) { f -> app.hearth.skewer.firelight.FireIconButton(app.hearth.skewer.firelight.FireIcons.back, "Back", pal, f, animate = anim) }
                    Column(Modifier.weight(1f)) {
                        BasicText("Go back to a save", style = fireTitle(FireType.CARD_TITLE, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        OneThatFits(if (saves.isEmpty()) listOf("Of this game") else listOf("The newest ones, and the ones you keep", "The newest and the kept ones", "Newest and kept"), fireText(FireType.SMALL, pal.sub))
                    }
                    if (!upright()) {   // there both stand in the strip
                        val c = clock()
                        BasicText(c.time, style = fireText(FireType.SMALL, pal.text, FontWeight.SemiBold))
                        if (c.battery != null) BasicText("${c.battery}%", Modifier.padding(start = 8.dp), style = fireText(FireType.SMALL, pal.sub, FontWeight.SemiBold))
                    }
                }
                if (saves.isEmpty()) EmptyPage("No saves yet", "When the game saves, Skewer keeps a copy with its picture here.", Modifier.weight(1f).fillMaxWidth())
                else LazyColumn(Modifier.weight(1f).fillMaxWidth().fireListFade(list), list, contentPadding = PaddingValues(start = 18.dp, end = 20.dp, top = 12.dp + FireSkewerRailSpec.TOP, bottom = FireSkewerRailSpec.BOTTOM), verticalArrangement = Arrangement.spacedBy(gap)) {
                    itemsIndexed(saves, key = { _, s -> s.name }) { i, s ->
                        val open = i == at
                        Row(Modifier.drawBehind {
                            inset(0f, 0f, size.width - 26.dp.toPx(), 0f) { fireSkewerRail(i, i == 0, i == saves.lastIndex, open, gap.toPx(), pal) }
                        }.padding(start = 38.dp)) {
                            Press({ press(i) }, Modifier.fillMaxWidth(), onFocus = { if (at != i) { at = i; why = null } }, focus = spots[i]) { f ->
                                val shape = RoundedCornerShape(16.dp)
                                Column(
                                    Modifier.fillMaxWidth().fireFocus(f, FireFocusKind.Dense, 16.dp, pal, anim).clip(shape).fireFocusFill(f, pal, shape, anim, Modifier.fireGlass(pal, shape)).padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        val b = picture(s.picture)
                                        if (upright() || !open && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) Box(Modifier.size(72.dp, 41.dp).clip(RoundedCornerShape(8.dp)).background(pal.coal)) { if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                                        Column(Modifier.weight(1f)) {
                                            BasicText(s.whenIt, style = fireText(FireType.BODY, fireInk(f, pal.onFocus, pal.text, anim), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            BasicText(s.kind, style = fireText(FireType.CAPS, fireInk(f, pal.onFocusSub, pal.sub, anim), FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (s.kept && s.guard) { FireEmberDot(true, pal, size = 7.dp); BasicText("Kept", style = fireText(FireType.CAPS, fireInk(f, pal.onFocusSub, pal.sub, anim), FontWeight.SemiBold)) }
                                    }
                                    if (open) {
                                        BasicText(why ?: "The game closes and starts again from this save. Your save of now stays here too.", style = fireText(FireType.CAPS, fireInk(f, if (why != null) pal.onFocusAccent else pal.onFocusSub, pal.sub, anim)).copy(lineHeight = 17.sp))
                                        Box(Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(50)).background(if (f) pal.onFocus else pal.accent), contentAlignment = Alignment.Center) {
                                            BasicText(if (upright() || androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / androidx.compose.ui.platform.LocalDensity.current.fontScale >= 450) "Go back to this save" else "Go back", style = fireText(FireType.HINT, if (f) pal.focusFill else pal.onAccent, FontWeight.Bold), maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (upright() && hinted() && keepNow != null) Press(keepNow, Modifier.padding(horizontal = 20.dp), sound = null) { f -> FireButton(if (now?.kept == true) "Kept for good" else "Keep for good", pal, f, style = FireButtonStyle.Glass, animate = anim) }
                if (!hinted()) keepNow?.let { k -> WideBar { WideAct(if (now?.kept == true) "Kept for good" else "Keep for good", sound = null, run = k) } }
                else SkewerBar(
                    pal,
                    listOfNotNull(
                        if (now != null) FireHint("A", "Go back") else null,
                        if (keepNow != null) FireHint("Y", if (now?.kept == true) "Do not keep" else "Keep for good", onClick = keepNow) else null,
                        FireHint("B", "Back", onClick = back),
                    ),
                    side = 16.dp,
                )
            }
        }
    }
}

/** Hearth's quick panel: solid, its two left corners round, and a thin line along the top, the left side and the bottom, none at the screen's edge. */
internal fun Modifier.sheet(pal: app.hearth.skewer.firelight.FirePal): Modifier = this.clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)).background(pal.solid).drawBehind {
    val r = 22.dp.toPx(); val h = 0.5.dp.toPx()
    val p = androidx.compose.ui.graphics.Path().apply {
        moveTo(size.width, h); lineTo(r, h); arcTo(androidx.compose.ui.geometry.Rect(h, h, 2 * r, 2 * r), 270f, -90f, false)
        lineTo(h, size.height - r); arcTo(androidx.compose.ui.geometry.Rect(h, size.height - 2 * r, 2 * r, size.height - h), 180f, -90f, false); lineTo(size.width, size.height - h)
    }
    drawPath(p, pal.line, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
}
