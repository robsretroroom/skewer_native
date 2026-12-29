package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import android.app.Activity
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireLoadingLine
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import app.hearth.skewer.firelight.fireText
import app.hearth.skewer.firelight.fireTitle
import kotlinx.coroutines.delay

/** Peanuts' graphics self-test: its picture in a pane of Skewer's page, and what it says in Skewer's words. The test itself, its log and its end stay Peanuts'. */
internal object Selftest {
    /** How long it draws (600 frames). */
    private const val SECONDS = 10

    /** The words Peanuts writes over its picture. */
    private fun says(under: ViewGroup): String = (0 until under.childCount).map { under.getChildAt(it) }.filterIsInstance<TextView>().firstOrNull()?.text?.toString().orEmpty()

    /** Before the window shows: only the picture stays of Peanuts' screen, and it waits for its place, so that its surface is made once. */
    fun prepare(under: ViewGroup) { for (i in 0 until under.childCount) under.getChildAt(i).let { if (it !is android.view.SurfaceView) it.visibility = View.GONE }; under.visibility = View.INVISIBLE }

    private fun put(under: ViewGroup, r: Rect) {
        val w = r.width.toInt(); val h = r.height.toInt()
        if (w <= 0 || h <= 0) return
        val p = under.layoutParams as? FrameLayout.LayoutParams ?: return
        if (p.width != w || p.height != h || p.leftMargin != r.left.toInt() || p.topMargin != r.top.toInt()) under.layoutParams = FrameLayout.LayoutParams(w, h).also { it.leftMargin = r.left.toInt(); it.topMargin = r.top.toInt() }
        if (under.visibility != View.VISIBLE) under.visibility = View.VISIBLE
    }

    private fun again(a: Activity) = java.io.File(a.filesDir, "selftest-again")

    /** The test needs a process of its own each time, so the screen behind it opens it anew. */
    fun resumed(a: Activity) {
        if (a.javaClass.simpleName != "MainActivity" || !again(a).delete()) return
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ if (!a.isFinishing) a.startActivity(Intent().setClassName(a, "dev.peanuts.app.SelftestActivity")) }, 700)
    }

    @Composable
    fun Page(a: Activity, under: ViewGroup, setKeys: (Keys) -> Unit) {
        var say by remember { mutableStateOf(says(under)) }
        LaunchedEffect(under) { while (true) { delay(150); say = says(under) } }
        Page(say, { put(under, it) }, { dev.peanuts.app.SkewerPort.shareNewest(a) }, { runCatching { again(a).createNewFile() }; dev.peanuts.app.SkewerPort.back(a) }, { dev.peanuts.app.SkewerPort.back(a) }, setKeys)
    }

    @Composable
    fun Page(say: String, place: (Rect) -> Unit, share: () -> Unit, anew: () -> Unit, leave: () -> Unit, setKeys: (Keys) -> Unit, start: Float = 0f) {
        val pal = LocalFire.current
        val anim = LocalAnim.current
        val passed = say.startsWith("PASS"); val ended = passed || say.startsWith("FAIL")
        var at by remember { mutableStateOf(start) }
        LaunchedEffect("running" in say) { if ("running" in say) { val t = android.os.SystemClock.uptimeMillis(); while (true) { delay(100); at = (start + (android.os.SystemClock.uptimeMillis() - t) / (SECONDS * 1000f)).coerceAtMost(1f) } } }
        val back = { FireSounds.play(FireSound.Back); leave() }
        val first = remember { FocusRequester() }
        var does by remember { mutableStateOf("Share the log") }
        var backOn by remember { mutableStateOf(false) }
        var hole by remember { mutableStateOf<Rect?>(null) }
        SideEffect { setKeys(Keys(b = back)) }
        LaunchedEffect(ended) { if (ended) first.take() }
        val words = @Composable { m: Modifier ->
            Column(m, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (ended) FireEmberDot(passed, pal)
                    BasicText(if (passed) "The test passed" else if (ended) "The test did not pass" else if ("running" in say) "Drawing, ${(at * SECONDS).toInt()} of $SECONDS s" else "One moment", style = fireTitle(FireType.CARD_TITLE, pal.text))
                }
                if (!ended) FireLoadingLine(pal, Modifier.fillMaxWidth(), progress = at, animate = anim)
                BasicText(
                    if (passed) "Your chip and its driver draw as Skewer needs. If a game still looks wrong, share the log of this test."
                    else if (ended) "Your chip or its driver did not draw as Skewer needs. Another GPU driver can help: Settings, Playing. " + (Regex("return code (-?[0-9]+)").find(say)?.groupValues?.get(1)?.let { "Its code was $it." } ?: say.removePrefix("FAIL:").trim())
                    else "Skewer draws a small picture and checks what your chip makes of it. Afterwards you can share the log.",
                    style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 22.sp),
                )
                if (ended) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Press(share, focus = first, onFocus = { does = "Share the log" }) { f -> FireButton("Share the log", pal, f, animate = anim) }
                    Press(anew, onFocus = { does = "Start again" }) { f -> FireButton("Again", pal, f, animate = anim) }
                }
            }
        }
        // the page is drawn as one picture with a hole in it: the test's own surface lies under the window
        Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            Ground {
                PageFrame("Graphics self-test", null, backOn, Modifier.pressed({ back() }, sound = null) { backOn = it }, listOfNotNull(if (ended) FireHint("A", if (backOn) "Back" else does) else null, FireHint("B", if (ended) "Back" else "Stop", onClick = back))) {
                    val pane = @Composable { m: Modifier -> Box(m.aspectRatio(5f / 3f).onGloballyPositioned { val r = it.boundsInRoot(); if (r != hole) { hole = r; place(r) } }) }
                    if (upright()) Column(Modifier.weight(1f).padding(horizontal = side()), verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)) { pane(Modifier.fillMaxWidth()); words(Modifier.fillMaxWidth()) }
                    else Row(Modifier.weight(1f).padding(horizontal = side()), horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) { pane(Modifier.width(400.dp)); words(Modifier.weight(1f)) }
                }
            }
            Canvas(Modifier.fillMaxSize()) { hole?.let { r -> drawRoundRect(Color.Black, Offset(r.left, r.top), Size(r.width, r.height), CornerRadius(FireSpec.TILE_RADIUS.toPx()), blendMode = BlendMode.Clear) } }
        }
    }
}
