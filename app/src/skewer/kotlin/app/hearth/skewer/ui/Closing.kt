package app.hearth.skewer.ui

import android.app.Activity
import android.os.SystemClock
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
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
import app.hearth.skewer.firelight.FireKeyMessage
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireSpec
import kotlinx.coroutines.delay

/**
 * Closing Skewer, as Cauldron does (the guide, "A message to finish a step"): B goes back one step everywhere; only on the library, or on the setup's first
 * step, the first one asks for a second within 3 seconds.
 */
internal object Closing {
    private const val WAITS = 3000L
    /** When the first press came; 0: nobody asked. */
    var asked by mutableStateOf(0L)
    var touch by mutableStateOf(false)

    fun back(a: Activity?) {
        val now = SystemClock.uptimeMillis()
        FireSounds.play(FireSound.Back)
        if (asked != 0L && now - asked < WAITS) { asked = 0L; a?.finishAndRemoveTask(); return }
        touch = Hand.touch
        asked = now
    }

    /** The message, 12 above the hint bar ([bar]: what stands there instead); it goes after its time, and with the page. */
    @Composable
    fun Note(scope: BoxScope, bar: androidx.compose.ui.unit.Dp = FireSpec.BAR) = with(scope) {
        val at = asked
        LaunchedEffect(at) { if (at != 0L) { delay(WAITS); if (asked == at) asked = 0L } }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { asked = 0L } }
        if (at != 0L) {
            val a = SkewerPages.activity()
            val m = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = bar + 12.dp)
            if (touch) FireKeyMessage("Swipe back again to close Skewer", LocalFire.current, m) else FireKeyMessage("Press", LocalFire.current, m, key = if (a == null) "B" else app.hearth.skewer.SkewerLook.letter(a, false), after = "again to close Skewer")
        }
    }
}
