package app.hearth.skewer.ui

import android.app.Activity
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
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
import app.hearth.skewer.firelight.FireIcons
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
 * "Share" for a log or a report: the kit's window in place of Android's popup, in which a controller can't choose anything. Over a running game Android's popup stays.
 * The app chosen gets the very intent Android's popup would have sent, and may read exactly the files in it.
 */
object SkewerShare {
    /** One entry of another app. */
    internal class App(val name: String, val at: ComponentName)
    /** What the window shows. [send] goes to the app that is chosen; [title] is the one of Android's own popup. */
    internal class Sharing(val a: Activity, val send: Intent, val name: String, val detail: String, val title: String, val apps: List<App>) {
        val tiles = mutableStateListOf<FireShareApp>().apply { apps.forEach { add(FireShareApp(it.name)) }; add(FireShareApp(FireShareWords.ANDROID, lines = FireIcons.more)) }
    }

    private val main = Handler(Looper.getMainLooper())
    private var finding = false

    /** [none]: what is said where no app can take it; null for the usual message. */
    @JvmStatic fun open(a: Activity, send: Intent, name: String, detail: String, title: String, none: Runnable?) {
        if (!Popups.hosts(a)) { android(a, send, title); return }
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
    @JvmStatic fun overStopped(a: Activity, send: Intent, name: String, detail: String, title: String) = find(a, send, name, detail, title, null) { s ->
        var keys = Keys()
        var close = {}
        val v = skewerView(a) { Card(s, null, { keys = it ?: Keys() }, { FireSounds.play(FireSound.Back); close() }) { i -> close(); choose(s, i) } }
        val d = Pop.full(a, v) { _, code, e ->
            val down = e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0
            val cb = Pop.keys.apply(e.deviceId)
            when {
                e.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT -> { if (e.action == KeyEvent.ACTION_DOWN) Focused.moved = true; false }
                code == cb[1] || code == KeyEvent.KEYCODE_BACK -> { if (down) keys.b?.invoke(); true }
                code == cb[0] || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER -> { if (down) Focused.click?.invoke(); true }
                else -> code in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_MODE
            }
        }
        close = { d.dismiss() }
    }

    /** "1.2 MB" of these files. */
    @JvmStatic fun size(c: Context, vararg f: File?): String = android.text.format.Formatter.formatShortFileSize(c, f.sumOf { it?.length() ?: 0L })

    // ---- the apps ----

    /** Which apps there are is asked away from the main thread; the window comes with their names, and the icons as soon as they are read. */
    internal fun find(a: Activity, send: Intent, name: String, detail: String, title: String, none: Runnable?, then: (Sharing) -> Unit) {
        if (finding) return
        finding = true
        Thread({
            val apps = runCatching { apps(a, send) }.getOrElse { android.util.Log.w("skewer", "share: $it"); emptyList() }
            main.post {
                finding = false
                if (a.isFinishing || a.isDestroyed) return@post
                if (apps.isEmpty()) { if (none != null) none.run() else say(a, "No app here can share this"); return@post }
                val s = Sharing(a, send, name, detail, title, apps)
                then(s)
                Thread({ apps.forEachIndexed { i, x -> icon(a, x)?.let { b -> val t = FireShareApp(x.name, b.asImageBitmap(), fireLightOutline(b)); main.post { s.tiles[i] = t } } } }, "skewer-share-icons").start()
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
            .map { App(it.loadLabel(pm).toString().trim().ifEmpty { it.activityInfo.packageName }, ComponentName(it.activityInfo.packageName, it.activityInfo.name)) }
            .distinctBy { it.at }
            .sortedWith(compareByDescending<App> { it.at.flattenToString() == last }.thenComparing({ it.name }, order))
    }

    private fun icon(c: Context, x: App): Bitmap? = runCatching {
        val px = (FireShareSpec.ICON.value * c.resources.displayMetrics.density).toInt().coerceAtLeast(1)
        val d = c.packageManager.getActivityIcon(x.at)
        Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also { b -> d.setBounds(0, 0, px, px); d.draw(Canvas(b)) }
    }.getOrNull()

    /** Which one was used last: a file of this device, in no backup. */
    internal fun lastFile(c: Context) = File(c.applicationContext.noBackupFilesDir, "skewer-share-last")

    internal fun choose(s: Sharing, i: Int) {
        val x = s.apps.getOrNull(i) ?: return android(s.a, s.send, s.title)
        try {
            s.a.startActivity(Intent(s.send).setComponent(x.at), here(s.a))
            runCatching { lastFile(s.a).writeText(x.at.flattenToString()) }
        } catch (e: RuntimeException) {   // it is gone by now, or doesn't let itself be opened
            android.util.Log.w("skewer", "share with ${x.at.packageName}: $e")
            say(s.a, "${x.name} can\u2019t be opened")
        }
    }

    private fun android(a: Activity, send: Intent, title: String) {
        try { a.startActivity(Intent.createChooser(send, title), here(a)) }
        catch (e: RuntimeException) { android.util.Log.w("skewer", "share: $e"); say(a, "No app here can share this") }
    }

    private fun say(a: Activity, text: String) { if (Popups.hosts(a)) SkewerMessage.show(text, 5000, ok = false) else android.widget.Toast.makeText(a, text, android.widget.Toast.LENGTH_LONG).show() }

    /** On the display the app is on. */
    private fun here(a: Activity): android.os.Bundle? = runCatching { a.display?.let { ActivityOptions.makeBasic().setLaunchDisplayId(it.displayId).toBundle() } }.getOrNull()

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
                icon = FireIcons.document, glass = p?.solid == false, animate = LocalAnim.current,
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
