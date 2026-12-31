package app.hearth.skewer.ui

import android.app.Activity
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireMessage
import app.hearth.skewer.firelight.FireSpec
import kotlinx.coroutines.delay

/** Skewer's own messages: one line on the kit's pill, 12 above the hint bar; it never takes the focus, and a new one takes the old one's place. */
object SkewerMessage {
    private class One(val text: String, val ok: Boolean, val ms: Long)
    private var now by mutableStateOf<One?>(null)

    fun show(text: String, ms: Long = 3000, ok: Boolean = true) { SkewerLook.chime(); now = One(text, ok, ms) }

    /** For the pictures of the pages: the line of an earlier press is not part of the next one. */
    internal fun gone() { now = null }

    /** In every screen of Skewer's ([Layer]). */
    @Composable
    internal fun Host(scope: BoxScope) = with(scope) {
        val m = now
        LaunchedEffect(m) { if (m != null) { delay(m.ms); if (now === m) now = null } }
        if (m != null) FireMessage(m.text, LocalFire.current, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = maxOf(FireSpec.BAR, wideHigh) + 12.dp), ok = m.ok)
    }

    /** Over a running game, for five seconds; without a sound, which would lie over the game's. */
    @JvmStatic fun overGame(a: Activity, text: String) {
        val frame = a.findViewById<FrameLayout>(android.R.id.content) ?: return
        val v = skewerView(a) { Box(Modifier.fillMaxSize()) { FireMessage(text, LocalFire.current, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 24.dp)) } }
        v.isFocusable = false; v.isClickable = false
        frame.addView(v, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        v.postDelayed({ frame.removeView(v) }, 5000)
    }
}
