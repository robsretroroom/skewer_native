package app.hearth.skewer.ui

import app.hearth.skewer.MenuSounds
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireType
import android.app.Activity
import android.content.Context
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.hearth.skewer.SplashOwner
import app.hearth.skewer.firelight.FireButton
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.FireStateScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** A Compose view of Skewer's in a window that is not the app's own (over a game, on a second screen); it ends with its window. */
internal fun skewerView(c: Context, content: @Composable () -> Unit): ComposeView {
    val o = SplashOwner()
    val v = ComposeView(c)
    // a recomposer of its own: this window's root knows no lifecycle Compose could follow
    val on = androidx.compose.ui.platform.AndroidUiDispatcher.Main
    val recomposer = androidx.compose.runtime.Recomposer(on)
    CoroutineScope(on).launch(start = CoroutineStart.UNDISPATCHED) { recomposer.runRecomposeAndApplyChanges() }
    v.setViewTreeLifecycleOwner(o)
    v.setViewTreeSavedStateRegistryOwner(o)
    v.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(x: View) {}
        override fun onViewDetachedFromWindow(x: View) { o.end(); recomposer.cancel() }
    })
    v.setParentCompositionContext(recomposer)
    v.setContent { SkewerTheme(content = content) }
    return v
}

/** The game waits: Resume, or the quick menu. The controller's focus is this screen's own, since the game's window never gives it to a view. */
object SkewerPaused {
    private var menu by mutableStateOf(false)
    /** A was pressed here: the release of the press that paused the game does not count. */
    private var pressed = false
    @JvmStatic fun shown() { menu = false; pressed = false }
    private var go: Runnable? = null
    private var quick: Runnable? = null
    private var view: View? = null

    @JvmStatic fun make(a: Activity, name: String, go: Runnable, quick: Runnable): View {
        this.go = go; this.quick = quick; menu = false; pressed = false
        return skewerView(a) { PausedScreen(name, menu, { MenuSounds.now(FireSound.Select); go.run() }, { MenuSounds.now(FireSound.Select); quick.run() }) }.also { view = it }
    }

    private fun to(other: Boolean) { MenuSounds.now(if (menu == other) FireSound.Edge else FireSound.Move); menu = other }

    /** GameActivity.dispatchKeyEvent while the game is paused; [confirm]: this controller's A. */
    @JvmStatic fun key(e: KeyEvent, confirm: Int): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (down) to(false)
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (down) to(true)
            confirm, KeyEvent.KEYCODE_DPAD_CENTER -> if (down) pressed = true else if (e.action == KeyEvent.ACTION_UP && pressed) { pressed = false; MenuSounds.now(FireSound.Select); if (menu) quick?.run() else go?.run() }
            else -> return false
        }
        return true
    }
}

@Composable
internal fun PausedScreen(name: String, onMenu: Boolean, go: () -> Unit, quick: () -> Unit) {
    val pal = LocalFire.current
    val anim = LocalAnim.current
    Box(Modifier.fillMaxSize().background(pal.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = go)) {
        Column {
            Box(Modifier.weight(1f)) {
                FireStateScreen("Paused", "$name waits until you resume.", pal, mark = { PauseMark(pal) }) {
                    Box(Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = go)) { FireButton("Resume", pal, !onMenu, icon = FireIcons.play, animate = anim) }
                    Box(Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = quick)) { FireButton("Quick menu", pal, onMenu, icon = FireIcons.quickMenu, animate = anim) }
                }
            }
            SkewerBar(pal, listOf(FireHint("A", if (onMenu) "Open" else "Resume", onClick = if (onMenu) quick else go), FireHint("Back", "Quick menu", onClick = quick)), side = side())
        }
    }
}

@Composable
private fun PauseMark(pal: FirePal) = Canvas(Modifier.size(52.dp)) {
    val w = size.width / 24f
    for (x in floatArrayOf(8f, 16f)) drawLine(pal.text, Offset(x * w, 5 * w), Offset(x * w, 19 * w), 2.2f * w, StrokeCap.Round)
}

/** The end of a build: the game runs hidden behind this and makes its graphics. Nobody can say how far it is, so the line only moves. */
object GraphicsCover {
    private var stop: Runnable? = null
    private var down = false
    @JvmStatic fun make(a: Activity, cancel: Runnable): View {
        val name = a.intent.getStringExtra("name").let { if (it == null || it == "null") "" else it }
        val ask = Runnable { dev.peanuts.ingame.SkewerAsk.cancelBuild(a, name, cancel) }   // the question goes with the game's process when the build ends
        stop = ask; down = false
        return skewerView(a) { GraphicsScreen(name) { ask.run() } }.also { it.isClickable = true }
    }
    /** GameActivity.dispatchKeyEvent while it shows; [back]: this controller's B. */
    @JvmStatic fun key(e: KeyEvent, back: Int): Boolean {
        if (e.keyCode == back || e.keyCode == KeyEvent.KEYCODE_BACK) { if (e.action == KeyEvent.ACTION_DOWN) down = true else if (down) { down = false; stop?.run() } }
        return true
    }
}

@Composable
internal fun GraphicsScreen(name: String, cancel: () -> Unit) {
    val pal = LocalFire.current
    val say = "This ends on its own."
    Box(Modifier.fillMaxSize()) {
        app.hearth.skewer.firelight.FireStarting(app.hearth.skewer.firelight.FireApp.Hearth, name, pal, Modifier.fillMaxSize(), mark = { app.hearth.skewer.firelight.FireMark(app.hearth.skewer.firelight.FireApp.Skewer, pal, 64.dp, label = null) }, loading = true, animate = LocalAnim.current, word = "Preparing the graphics")
        Column(Modifier.align(Alignment.BottomCenter)) {
            if (upright()) androidx.compose.foundation.text.BasicText(say, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp), style = app.hearth.skewer.firelight.fireText(FireType.HINT, pal.sub))
            if (!hinted()) WideBar { WideTap("Cancel the build", sound = null, run = cancel) }
            else SkewerBar(pal, listOf(FireHint("B", "Cancel the build", onClick = cancel)), side = side(), left = { if (!upright()) androidx.compose.foundation.text.BasicText(say, style = app.hearth.skewer.firelight.fireText(FireType.HINT, pal.sub)) })
        }
    }
}
