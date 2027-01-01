package app.hearth.skewer.ui

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.SkewerSplash
import app.hearth.skewer.firelight.FireDownload
import app.hearth.skewer.firelight.FireScrim
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.FireUpdate
import app.hearth.skewer.firelight.FireUpdateAnswer
import app.hearth.skewer.firelight.FireUpdateDialog
import app.hearth.skewer.firelight.fireStillDownloading
import app.hearth.skewer.firelight.fireUpdateNotes
import dev.peanuts.ui.SkewerBridge
import dev.peanuts.update.Updates
import dev.peanuts.update.Updates.Phase
import kotlinx.coroutines.delay

/**
 * Skewer's own update as one row under Settings, System (the kit's FireUpdateRow) with its dialog. Looking on GitHub, the download, its checks and the installation
 * stay Peanuts' (dev.peanuts.update.Updates); here is what a press does, when Skewer looks by itself, and what it says.
 */
object SkewerUpdate {
    private const val DAY = 86_400_000L
    /** Counts what changed in Peanuts' updater. */
    internal var turn by mutableStateOf(0)
        private set
    /** Asked for on another page (a kit that needs a newer Skewer): the answer comes as a dialog or a message. */
    private var asked = false
    /** The player pressed "Check for updates": its answer is news, also where only the row says it. */
    private var looks = false
    private var was: Phase? = null
    private var started = 0L
    private var listens = false

    @JvmStatic fun automatic(c: Context): Boolean = SkewerLook.prefs(c).getBoolean("update_check", true)
    @JvmStatic fun automatic(c: Context, on: Boolean) = SkewerLook.prefs(c).edit().putBoolean("update_check", on).apply()
    private fun due(c: Context) = System.currentTimeMillis() - SkewerLook.prefs(c).getLong("update_looked", 0) !in 0 until DAY

    /** The start of the app: whether Peanuts' check runs now, at most once a day. */
    @JvmStatic fun start(a: Activity): Boolean {
        if (!listens) { listens = true; val app = a.applicationContext; Updates.listen { heard(app) }; Updates.before = java.util.function.Predicate { x -> backedUp(x) } }
        started = android.os.SystemClock.uptimeMillis()
        app.hearth.skewer.SkewerBackup.opened(a, dev.peanuts.PeanutsPrefs.setupDone(a))
        return waits(a) || automatic(a) && due(a)   // back from Android's settings, which can end the app: the update goes on
    }

    /** The player went to Android's settings to allow installing apps: the update goes on by itself after that, also when Android ended Skewer for it. */
    @JvmStatic fun permission(a: Activity) { SkewerLook.prefs(a).edit().putLong("update_waits", System.currentTimeMillis()).commit(); Updates.openPermission(a) }
    private fun waits(c: Context) = System.currentTimeMillis() - SkewerLook.prefs(c).getLong("update_waits", 0) in 0 until 600_000L && c.packageManager.canRequestPackageInstalls()

    /** What is downloaded goes on to Android when it only waited for that permission. */
    internal fun ready(a: Activity): Boolean { if (!waits(a)) return false; SkewerLook.prefs(a).edit().remove("update_waits").apply(); Updates.install(a); return true }

    private var saved = false
    private var saving = false
    /** Updates.install, right before Android's own window: a backup first, by the rules of the weekly one. Silent when it works; else, and without a Hearth folder, the player is asked. */
    internal fun backedUp(a: Activity): Boolean {
        if (saved) return true
        if (saving) return false
        saving = true
        val on = { saving = false; saved = true; try { Updates.install(a) } finally { saved = false } }
        Thread({
            val bad = app.hearth.skewer.SkewerBackup.beforeUpdate(a.applicationContext)
            a.runOnUiThread {
                saving = false
                if (a.isFinishing || a.isDestroyed) return@runOnUiThread   // the update waits as "Install"
                if (bad == null) on() else BackupAsk.anyway(a, bad) { on() }
            }
        }, "skewer-backup").start()
        return false
    }

    /** The library or Settings are in front again: the check of a new day, and a message that had to wait. */
    internal fun resumed(a: Activity) {
        if (!listens) return
        if (Updates.phase() == Phase.FAILED && Updates.problem()?.why == dev.peanuts.update.Problem.Why.NOT_ALLOWED && ready(a)) return   // allowed meanwhile
        if (android.os.SystemClock.uptimeMillis() - started > 60_000 && automatic(a) && due(a) && (Updates.phase() == Phase.NONE || Updates.phase() == Phase.FOUND)) SkewerBridge.lookQuietly(a)
        note()
    }

    private fun heard(c: Context) {
        turn++
        val p = Updates.phase()
        val before = was; was = p
        val o = Updates.offer()
        if (p == Phase.NONE || p == Phase.FOUND) SkewerLook.prefs(c).edit().putLong("update_looked", System.currentTimeMillis()).putString("update_known", o?.version).apply()
        if (p == Phase.CHECKING || p == Phase.RUNNING) return
        if (p == Phase.INSTALLING) SkewerLook.prefs(c).edit().remove("update_waits").apply()
        // one chime: for the answer to "Check for updates", for a download that is done, and for one that didn't work
        if (looks || p == Phase.READY && before == Phase.RUNNING || p == Phase.FAILED && Updates.failedIn() != Phase.CHECKING) SkewerLook.news()
        looks = false
        val a = SkewerPages.activity() ?: return
        if (p == Phase.READY && ready(a)) return
        if (p == Phase.FAILED && Updates.failedIn() != Phase.CHECKING) { SkewerBridge.updateFailed(a, Updates.problem()); return }
        if (asked) {
            asked = false
            when (p) { Phase.FOUND, Phase.PAUSED, Phase.READY -> press(a); Phase.NONE -> SkewerMessage.show("Skewer is up to date"); else -> SkewerMessage.show("No connection", ok = false) }
        } else if (p == Phase.FOUND) note()
    }

    /** The version of the newer Skewer there is, also one that an earlier start found; null without one. */
    @JvmStatic fun version(c: Context): String? = (Updates.offer()?.version ?: SkewerLook.prefs(c).getString("update_known", null)?.takeIf { it != dev.peanuts.app.BuildConfig.VERSION_NAME })?.let { SkewerBridge.offered(it) }

    /** Once for each version, and never over the splash, the setup or the tour: then it waits. */
    private fun note() {
        val a = SkewerPages.activity() ?: return
        val o = Updates.offer() ?: return
        if (Updates.phase() != Phase.FOUND || a.getSharedPreferences("peanuts_update", Context.MODE_PRIVATE).getString("shown", null) == o.tag) return
        if (SkewerSplash.shows || SkewerTour.on || Model.page == "setup" || !a.hasWindowFocus() || !dev.peanuts.PeanutsPrefs.setupDone(a)) { a.window.decorView.removeCallbacks(later); a.window.decorView.postDelayed(later, 3000); return }
        Updates.shown(a)
        SkewerMessage.show("Skewer ${SkewerBridge.offered(o.version)} is available, in Settings, System", 5000)
    }
    private val later = Runnable { note() }

    /** A press on the row. */
    @JvmStatic fun press(a: Activity) {
        when (Updates.phase()) {
            Phase.NONE -> look(a)
            Phase.CHECKING -> {}
            Phase.FOUND -> dialog(a)
            Phase.RUNNING -> SkewerMessage.tell(fireStillDownloading(if (Updates.total() > 0) Updates.done() / Updates.total().toFloat() else null))
            Phase.PAUSED -> { Updates.onPage(true); Updates.download(a, false) }
            Phase.READY, Phase.INSTALLING -> Updates.install(a)
            Phase.FAILED -> if (Updates.failedIn() == Phase.CHECKING) look(a) else SkewerBridge.updateFailed(a, Updates.problem())
            null -> {}
        }
    }

    private fun look(a: Activity) { looks = true; SkewerBridge.look(a) }

    /** From another page: a look first where nothing newer is known. */
    @JvmStatic fun open(a: Activity) { if (Updates.phase() == Phase.NONE || Updates.phase() == Phase.FAILED && Updates.failedIn() == Phase.CHECKING) asked = true; press(a) }

    internal fun now(c: Context): FireUpdate {
        turn   // drawn again with each change
        val p = Updates.phase()
        val looked = SkewerLook.prefs(c).getLong("update_looked", 0) > 0
        return FireUpdate(
            "Skewer", SkewerBridge.offered(dev.peanuts.app.BuildConfig.VERSION_NAME), "",
            when { p == Phase.CHECKING -> FireUpdateAnswer.Looking; p == Phase.FAILED && Updates.failedIn() == Phase.CHECKING -> FireUpdateAnswer.Unreachable; p == Phase.NONE && looked -> FireUpdateAnswer.UpToDate; else -> null },
            if (p == Phase.CHECKING && Updates.offer() == null) null else version(c),
            if (p == Phase.RUNNING || p == Phase.PAUSED) FireDownload(if (Updates.total() > 0) Updates.done() / Updates.total().toFloat() else null) else null, p == Phase.PAUSED,
        )
    }

    private fun dialog(a: Activity) {
        val o = Updates.offer() ?: return
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        val facts = PopupFacts("Version ${SkewerBridge.offered(o.version)} is available", emptyList(), emptyList(), -1)
        p = Popup(a, { facts }) { FireSounds.play(FireSound.Back); close() }
        p.draw = { x, keys -> UpdateCard(x, now(a).copy(available = SkewerBridge.offered(o.version)), o.notes.orEmpty(), keys, { FireSounds.play(FireSound.Back); close() }) { close(); Updates.onPage(true); Updates.download(a, false) } }
        Popups.open(p)
    }
}

/** The kit's dialog of a new version, with the focus on Update. */
@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
internal fun UpdateCard(p: Popup, u: FireUpdate, notes: String, setKeys: (Keys?) -> Unit, later: () -> Unit, update: () -> Unit) {
    val pal = LocalFire.current
    LaunchedEffect(Unit) { setKeys(Keys(b = { Popups.back(p) })) }
    var has by remember { mutableStateOf(false) }
    var on by remember { mutableStateOf("") }
    val start = remember { FocusRequester() }
    val fm = LocalFocusManager.current
    LaunchedEffect(p) {   // as every popup here: asked again until it really has the focus
        delay(60)
        for (i in 0 until 30) { if (!has) { runCatching { fm.clearFocus(true) }; runCatching { start.requestFocus() } }; delay(if (i < 8) 80 else 200) }
    }
    val there = on.ifEmpty { null }   // read here, so a new focus draws this again
    SideEffect { p.title = u.title; if (p.first == null) p.first = "Update"; p.at = there }
    WindowPlace({ Popups.back(p) }, listOf(app.hearth.skewer.firelight.FireHint("A", "Select", onClick = { Focused.click?.invoke() }), app.hearth.skewer.firelight.FireHint("B", "Back", onClick = { Popups.back(p) }))) {
        FireUpdateDialog(
            u, remember(notes) { fireUpdateNotes(notes) }, pal,
            Modifier.align(Alignment.Center).pointerInput(Unit) { detectTapGestures { } }
                .focusProperties { exit = { if (Popups.letsGo) FocusRequester.Default else FocusRequester.Cancel } }.onFocusChanged { has = it.hasFocus }.focusGroup(),
            laterFocused = on == "Later", updateFocused = on == "Update",
            laterModifier = Modifier.pressed(later, sound = null) { if (it) on = "Later" else if (on == "Later") on = "" },
            updateModifier = Modifier.pressed(update, focus = start) { if (it) on = "Update" else if (on == "Update") on = "" },
            animate = LocalAnim.current,
        )
    }
}
