package app.hearth.skewer.ui

import android.app.Activity
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import app.hearth.skewer.firelight.FireHint
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireIconPack
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireOverlays
import app.hearth.skewer.firelight.FirePrint
import app.hearth.skewer.firelight.FireShareSign
import app.hearth.skewer.firelight.fireShareIconOf
import app.hearth.skewer.firelight.FireShareApp
import app.hearth.skewer.firelight.FireShareCard
import app.hearth.skewer.firelight.FireShareSpec
import app.hearth.skewer.firelight.FireShareWords
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.fireLightOutline
import app.hearth.skewer.firelight.rememberFireShareColumns
import dev.peanuts.ingame.Pop
import kotlinx.coroutines.delay
import java.io.File

/**
 * "Share" for a log or a report: the kit's window in place of Android's popup, in which a controller can't choose anything. Over a game it is a window of its own, always solid.
 * The app chosen gets the very intent Android's popup would have sent, and may read exactly the files in it.
 */
object SkewerShare {
    /** One entry of another app. */
    internal class App(val name: String, val at: ComponentName, val entry: android.content.pm.ActivityInfo? = null, /** "Print", with the kit's printer. */ val print: Boolean = false)
    /** What the window shows. [send] goes to the app that is chosen; [title] is the one of Android's own popup. */
    internal class Sharing(val a: Activity, val send: Intent, val name: String, val detail: String, val title: String, val apps: List<App>, /** The second screen, where the row was pressed there. */ val on: android.view.Display? = null) {
        val tiles = mutableStateListOf<FireShareApp>().apply { apps.forEach { add(FireShareApp(it.name, sign = if (it.print) FireShareSign.Print else null)) }; add(FireShareApp(FireShareWords.ANDROID, sign = FireShareSign.Android)) }
    }

    private val main = Handler(Looper.getMainLooper())
    private var finding = false

    /** [none]: what is said where no app can take it; null for the usual message. */
    @JvmStatic fun open(a: Activity, send: Intent, name: String, detail: String, title: String, none: Runnable?) {
        if (!Popups.hosts(a)) { val on = Pop.second.get(); find(a, send, name, detail, title, none, on) { above(it, true) }; return }   // over a running game
        find(a, send, name, detail, title, none) { show(it) }
    }

    internal fun show(s: Sharing) {
        val a = s.a
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        val facts = PopupFacts(FireShareWords.SHARE, s.tiles.mapIndexed { i, t -> PageItem(PageItem.ROW, t.name, "", a.window.decorView).also { it.act = Runnable { close(); choose(s, i) } } }, emptyList(), 0)
        p = Popup(a, { facts }) { FireSounds.play(FireSound.Back); close() }
        p.solid = Popups.open.any { it.owner === a && it.buttoned }   // from a window with buttons it is solid, as that one is
        p.draw = { x, keys -> Card(s, x, keys, { Popups.back(x) }) { i -> facts.items[i].act?.run() } }
        Popups.open(p)
    }

    /** Over a game that stopped: that screen is Skewer's own, in the game's window, so this one lies over it as the saves do. */
    @JvmStatic fun overStopped(a: Activity, send: Intent, name: String, detail: String, title: String) = find(a, send, name, detail, title, null) { above(it, false) }

    /** In a window of its own over the game's, always solid: every button and every touch is its own, and when it closes what was there is there again, with its focus. Where that can't be, Android's popup. */
    internal fun above(s: Sharing, game: Boolean) {
        try { if (s.on != null) Below(s, s.on).show() else window(s, game) }
        catch (e: RuntimeException) { android.util.Log.w("skewer", "share over a game: $e"); below?.gone(); android(s.a, s.send, s.title, s.on) }
    }

    private fun view(c: Context, s: Sharing, game: Boolean, keys: (Keys) -> Unit, close: () -> Unit) = skewerView(c) {
        androidx.compose.runtime.CompositionLocalProvider(app.hearth.skewer.firelight.LocalFireBand provides game) {   // over a game the hints stand on their band
            FireOverlays("share", LocalAnim.current) { Card(s, null, { keys(it ?: Keys()) }, { FireSounds.play(FireSound.Back); close() }) { i -> close(); choose(s, i) } }
        }
    }

    private fun window(s: Sharing, game: Boolean) {
        var keys = Keys()
        var close = {}
        val d = Pop.full(s.a, view(s.a, s, game, { keys = it }) { close() }) { _, code, e -> pressed(e, code, keys) { false } }
        d.window?.let { it.setWindowAnimations(0); it.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND) }   // the kit's movement and its dimmed layer do both
        close = { d.dismiss() }
    }

    /** True for a button that was used here. [arrow]: what becomes of the D-pad. */
    private fun pressed(e: KeyEvent, code: Int, keys: Keys, arrow: () -> Boolean): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0
        val cb = Pop.keys.apply(e.deviceId)
        return when {
            e.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT -> { if (e.action == KeyEvent.ACTION_DOWN) Focused.moved = true; arrow() }
            code == cb[1] || code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_ESCAPE -> { if (down) keys.b?.invoke(); true }
            code == cb[0] || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER -> { if (down) Focused.click?.invoke(); true }
            else -> code in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_MODE
        }
    }

    /** On the second screen, over the menu there. As that menu's window it never takes the focus of the buttons: the game's window has them and hands them over ([key]). */
    private class Below(val s: Sharing, on: android.view.Display) : android.app.Presentation(s.a, on) {
        private var keys = Keys()
        private var view: android.view.View? = null
        private var x = 0; private var y = 0
        override fun onCreate(saved: android.os.Bundle?) {
            super.onCreate(saved)
            val w = window!!
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
            w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
            w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0))
            w.setWindowAnimations(0)
            w.setDecorFitsSystemWindows(false)
            view = skewerView(context) {
                // Android leaves touch mode only for the screen with the focused window, and in touch mode nothing takes the focus: the buttons are in use here all the same
                androidx.compose.runtime.CompositionLocalProvider(app.hearth.skewer.firelight.LocalFireBand provides true, androidx.compose.ui.platform.LocalInputModeManager provides Buttons) {
                    FireOverlays("share", LocalAnim.current) { Card(s, null, { keys = it ?: Keys() }, { FireSounds.play(FireSound.Back); gone() }) { i -> gone(); choose(s, i) } }
                }
            }
            setContentView(view!!)
        }
        override fun show() { below?.gone(); super.show(); below = this; view?.requestFocus() }
        fun gone() { if (below === this) below = null; runCatching { dismiss() } }
        fun key(e: KeyEvent): Boolean = pressed(e, e.keyCode, keys) { view?.dispatchKeyEvent(e); true } || !e.isSystem   // the volume stays Android's
        /** The stick and a D-pad that comes as axes: one step for each push. */
        fun move(e: android.view.MotionEvent): Boolean {
            fun axis(hat: Int, stick: Int) = e.getAxisValue(hat).let { if (it != 0f) it else e.getAxisValue(stick) }.let { if (it > 0.6f) 1 else if (it < -0.6f) -1 else 0 }
            val nx = axis(android.view.MotionEvent.AXIS_HAT_X, android.view.MotionEvent.AXIS_X); val ny = axis(android.view.MotionEvent.AXIS_HAT_Y, android.view.MotionEvent.AXIS_Y)
            fun step(code: Int) { key(KeyEvent(KeyEvent.ACTION_DOWN, code)); key(KeyEvent(KeyEvent.ACTION_UP, code)) }
            if (nx != x) { x = nx; if (nx != 0) step(if (nx < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT) }
            if (ny != y) { y = ny; if (ny != 0) step(if (ny < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN) }
            return true
        }
        private object Buttons : androidx.compose.ui.input.InputModeManager {
            override val inputMode get() = androidx.compose.ui.input.InputMode.Keyboard
            @ExperimentalComposeUiApi override fun requestInputMode(inputMode: androidx.compose.ui.input.InputMode) = inputMode == androidx.compose.ui.input.InputMode.Keyboard
        }
    }
    private var below: Below? = null

    /** GameActivity's buttons and sticks while the window is on the second screen: all of them are its own. False while it isn't there. */
    @JvmStatic fun key(e: KeyEvent): Boolean = below?.takeIf { it.isShowing }?.key(e) ?: false
    @JvmStatic fun move(e: android.view.MotionEvent): Boolean = below?.takeIf { it.isShowing }?.move(e) ?: false
    /** The menu of the second screen goes, and what lies over it. */
    @JvmStatic fun gone() { below?.gone() }

    /** "1.2 MB" of these files. */
    @JvmStatic fun size(c: Context, vararg f: File?): String = android.text.format.Formatter.formatShortFileSize(c, f.sumOf { it?.length() ?: 0L })

    // ---- the apps ----

    /** Which apps there are is asked away from the main thread; the window comes with their names, and the icons as soon as they are read. */
    internal fun find(a: Activity, send: Intent, name: String, detail: String, title: String, none: Runnable?, on: android.view.Display? = null, then: (Sharing) -> Unit) {
        if (finding) return
        finding = true
        Thread({
            val apps = runCatching { apps(a, send) }.getOrElse { android.util.Log.w("skewer", "share: $it"); emptyList() }
            main.post {
                finding = false
                if (a.isFinishing || a.isDestroyed) return@post
                if (apps.isEmpty()) { if (none != null) none.run() else say(a, "No app here can share this"); return@post }
                val s = Sharing(a, send, name, detail, title, apps, on)
                then(s)
                Thread({ val pack = pack(a); apps.forEachIndexed { i, x -> if (!x.print) icon(a, x, pack)?.let { b -> val t = FireShareApp(x.name, b.asImageBitmap(), fireLightOutline(b)); main.post { s.tiles[i] = t } } } }, "skewer-share-icons").start()
            }
        }, "skewer-share").start()
    }

    /** Every entry that takes this: the one used last first, the others by their names; not Skewer itself, and none that other apps may not open. */
    internal fun apps(c: Context, send: Intent): List<App> {
        val pm = c.packageManager
        val last = runCatching { lastFile(c).readText() }.getOrNull()
        val order = java.text.Collator.getInstance()
        return pm.queryIntentActivities(Intent(send.action).setType(send.type), 0)
            .filter { r -> r.activityInfo.run { packageName != c.packageName && exported && (permission.isNullOrEmpty() || c.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED) } }
            .map { App(it.loadLabel(pm).toString().trim().ifEmpty { it.activityInfo.packageName }, ComponentName(it.activityInfo.packageName, it.activityInfo.name), it.activityInfo) }
            .distinctBy { it.at }
            .sortedWith(compareByDescending<App> { it.at.flattenToString() == last }.thenComparing({ it.name }, order))
            .let { all ->   // "Print" once, with the kit's printer
                val printers = pm.queryIntentServices(Intent(FirePrint.SERVICE), 0).mapNotNull { it.serviceInfo?.packageName }.toSet()
                val print = FirePrint.of(all, printers, { it.at.packageName }, { it.name })
                FirePrint.once(all, printers, { it.at.flattenToString() == last }, { it.at.packageName }, { it.name }).map { if (it in print) App(it.name, it.at, it.entry, true) else it }
            }
    }

    /** The icon pack of Hearth's, read once for each. */
    private var read: Pair<String, FireIconPack?>? = null
    internal fun pack(c: Context): FireIconPack? {
        val pkg = SkewerLook.iconPack(c)
        read?.let { if (it.first == pkg && (it.second != null || pkg.isEmpty())) return it.second }
        return FireIconPack.load(c, pkg).also { read = pkg to it }
    }

    internal fun icon(c: Context, x: App, pack: FireIconPack?): Bitmap? {
        val px = (FireShareSpec.ICON.value * c.resources.displayMetrics.density).toInt().coerceAtLeast(1)
        return fireShareIconOf(c, pack, x.entry ?: runCatching { c.packageManager.getActivityInfo(x.at, 0) }.getOrNull() ?: return null, px)
    }

    /** Which one was used last: a file of this device, in no backup. */
    internal fun lastFile(c: Context) = File(c.applicationContext.noBackupFilesDir, "skewer-share-last")

    internal fun choose(s: Sharing, i: Int) {
        val x = s.apps.getOrNull(i) ?: return android(s.a, s.send, s.title, s.on)
        try {
            s.a.startActivity(Intent(s.send).setComponent(x.at), here(s.a, s.on))
            runCatching { lastFile(s.a).writeText(x.at.flattenToString()) }
        } catch (e: RuntimeException) {   // it is gone by now, or doesn't let itself be opened
            android.util.Log.w("skewer", "share with ${x.at.packageName}: $e")
            say(s.a, "${x.name} can\u2019t be opened")
        }
    }

    private fun android(a: Activity, send: Intent, title: String, on: android.view.Display? = null) {
        try { a.startActivity(Intent.createChooser(send, title), here(a, on)) }
        catch (e: RuntimeException) { android.util.Log.w("skewer", "share: $e"); say(a, "No app here can share this") }
    }

    private fun say(a: Activity, text: String) { if (Popups.hosts(a)) SkewerMessage.show(text, 5000, ok = false) else android.widget.Toast.makeText(a, text, android.widget.Toast.LENGTH_LONG).show() }

    /** On the display the app is on, or the one where the row was pressed. */
    private fun here(a: Activity, on: android.view.Display? = null): android.os.Bundle? = runCatching { (on ?: a.display)?.let { ActivityOptions.makeBasic().setLaunchDisplayId(it.displayId).toBundle() } }.getOrNull()

    // ---- the window ----

    @Composable
    @OptIn(ExperimentalComposeUiApi::class)
    internal fun Card(s: Sharing, p: Popup?, setKeys: (Keys?) -> Unit, back: () -> Unit, pick: (Int) -> Unit) {
        LaunchedEffect(Unit) { setKeys(Keys(b = back)) }
        var has by remember { mutableStateOf(false) }
        var on by remember { mutableStateOf(-1) }
        val n = s.tiles.size
        val spots = remember { List(n) { FocusRequester() } }
        val names = remember { s.tiles.map { it.name } }
        val columns = rememberFireShareColumns(names)
        val fm = LocalFocusManager.current
        LaunchedEffect(Unit) {   // as every popup here: asked again until it really has the focus
            delay(60)
            for (i in 0 until 30) { if (!has) { runCatching { fm.clearFocus(true) }; runCatching { spots[0].requestFocus() } }; delay(if (i < 8) 80 else 200) }
        }
        val there = names.getOrNull(on)
        SideEffect { if (p != null) { p.title = FireShareWords.SHARE; if (p.first == null) p.first = names[0]; p.at = there } }
        WindowPlace(back, listOf(FireHint("A", "Select", onClick = { Focused.click?.invoke() }), FireHint("B", "Back", onClick = back))) {
            FireShareCard(
                FireShareWords.SHARE, s.name, s.detail, LocalFire.current, s.tiles, on, columns,
                Modifier.align(Alignment.Center).pointerInput(Unit) { detectTapGestures { } }
                    .focusProperties { exit = { if (p == null || Popups.letsGo) FocusRequester.Default else FocusRequester.Cancel } }.onFocusChanged { has = it.hasFocus }.focusGroup(),
                icon = if (s.send.type?.startsWith("image/") == true) FireIcons.image else FireIcons.document, glass = p?.solid == false, animate = LocalAnim.current,
                tileModifier = { i ->
                    Modifier.focusProperties {
                        val row = i / columns
                        left = if (i % columns > 0) spots[i - 1] else FocusRequester.Cancel
                        right = if (i % columns < columns - 1 && i < n - 1) spots[i + 1] else FocusRequester.Cancel
                        up = if (row > 0) spots[i - columns] else FocusRequester.Cancel
                        down = if (row < (n - 1) / columns) spots[minOf(i + columns, n - 1)] else FocusRequester.Cancel   // the last row may be shorter
                    }.pressed({ pick(i) }, focus = spots[i]) { if (it) on = i else if (on == i) on = -1 }
                },
            )
        }
    }
}
