package app.hearth.skewer

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.WindowRecomposerPolicy
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer

/**
 * "Animations" off (or Android's "Remove animations") for everything Compose moves by itself, above all the list that follows the focus: every movement
 * takes no time then, so lists jump. What follows a finger is no such movement and stays.
 */
@OptIn(InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
internal object SkewerMotion {
    private var set = false

    /** Once in a process, before its first screen. */
    fun start(c: Context) {
        if (set) return
        set = true
        val app = c.applicationContext ?: return
        val scale = object : MotionDurationScale {
            override val scaleFactor: Float get() = if (SkewerLook.animations(app)) Settings.Global.getFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) else 0f
        }
        WindowRecomposerPolicy.setFactory { it.createLifecycleAwareWindowRecomposer(scale) }
    }
}
