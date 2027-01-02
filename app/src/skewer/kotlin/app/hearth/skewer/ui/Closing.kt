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
 * Closing Skewer (the guide, "Closing an app"): B and Android's back go back one step everywhere; only on the library, or on the setup's first step, the first
 * one asks for a second within 3 seconds, by either of them. B closes only when it is let go: whoever is in front then must not get that release. Any other press or tap takes the message away. It only leaves the app: builds, copies and a
 * running game carry on.
 */
internal object Closing {
    private const val WAITS = 3000L
    /** When the first press came; 0: nobody asked. */
    var asked by mutableStateOf(0L)
    /** Whether the first press was Android's back, by gesture or button: the words follow the press itself. */
    var system by mutableStateOf(false)
        private set
    /** Whether the press that comes now is Android's back ([Layer]). */
    private var by = false
    /** B is down since a press that began here. */
    private var down = false
    /** What closes when that B comes up. */
    private var leaving: java.lang.ref.WeakReference<Activity>? = null
    /** A button goes down: B and Android's back count, everything else takes the message away. */
    fun pressed(code: Int) { by = code == android.view.KeyEvent.KEYCODE_BACK; down = code == android.view.KeyEvent.KEYCODE_BUTTON_B; leaving = null; if (!by && code != android.view.KeyEvent.KEYCODE_BUTTON_B) asked = 0L }
    /** B comes up. One that Android takes away ([cancelled]) closes nothing, and neither does one that went down in another app. */
    fun released(cancelled: Boolean) { val a = leaving?.get(); forget(); if (!cancelled) a?.finishAndRemoveTask() }
    /** Another app is in front: a press that began here is over. */
    fun forget() { down = false; leaving = null }
    /** A finger tapped somewhere: only once it is up, as Android's back gesture begins like a tap and is then taken away. */
    fun tapped() { asked = 0L }

    fun back(a: Activity?) {
        val now = SystemClock.uptimeMillis()
        FireSounds.play(FireSound.Back)
        if (asked != 0L && now - asked < WAITS) { asked = 0L; if (down) leaving = a?.let { java.lang.ref.WeakReference(it) } else a?.finishAndRemoveTask(); return }
        system = by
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
            if (system) FireKeyMessage("Go back again to close Skewer", LocalFire.current, m) else FireKeyMessage("Press", LocalFire.current, m, key = if (a == null) "B" else app.hearth.skewer.SkewerLook.letter(a, false), after = "again to close Skewer")
        }
    }
}
