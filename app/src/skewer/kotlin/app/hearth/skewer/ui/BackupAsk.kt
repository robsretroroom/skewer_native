package app.hearth.skewer.ui

import android.app.Activity
import android.content.Context
import android.text.format.DateFormat
import app.hearth.skewer.SkewerBackup
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireSound
import app.hearth.skewer.firelight.FireSounds
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Settings, System, Backup: what its three rows say and do. The backup itself is [SkewerBackup]'s. */
object BackupAsk {
    // ---- What the rows say

    @JvmStatic fun line(c: Context): String = SkewerBackup.folders(c).let { there -> SkewerBackup.place(c, there).let { if (it.lost) LOST else if (it.folder == null && there.isEmpty()) "Needs a Hearth folder" else "Into Backups in the Hearth folder" } }
    private const val LOST = "Hearth folder not found"
    @JvmStatic fun newest(c: Context): String = SkewerBackup.place(c).let { p -> if (p.lost) LOST else p.folder?.let { SkewerBackup.list(it).firstOrNull() }?.let { "Newest: " + day(c, it) } ?: "No backup yet" }
    /** "28 Dec 2026, 16:10", in the phone's 12 or 24 hours. */
    internal fun day(c: Context, f: File): String = SkewerBackup.made(f)?.let { d -> SimpleDateFormat("d MMM yyyy, ", Locale.US).format(d) + DateFormat.getTimeFormat(c).format(d) } ?: f.name

    // ---- What they do

    @JvmStatic fun now(a: Activity, done: Runnable) = hearth(a, true) { f ->
        work(a, { SkewerBackup.write(a, f)!! }) { w ->
            SkewerMessage.show(if (w.missing == 0) "Settings backed up" else "Settings backed up, but " + pictures(w.missing) + " could not be copied", ok = w.missing == 0)
            done.run()
        }
    }

    @JvmStatic fun restore(a: Activity) {
        dev.peanuts.app.SkewerRestart.busy(a)?.let { SkewerMessage.show(it, ok = false); return }
        hearth(a, false) { f ->
            val all = SkewerBackup.list(f)
            if (all.isEmpty()) { SkewerMessage.show("No backup in the Hearth folder yet", ok = false); return@hearth }
            choose(a, "Restore a backup", "", all.mapIndexed { i, b -> Triple(day(a, b), if (i == 0) "The newest" else "") { sure(a, b) } })
        }
    }

    // ---- In the setup

    /** Every backup there is, the newest first; with two Hearth folders the ones of both. None while the card with the folder is out. */
    private fun all(c: Context): List<File> {
        val there = SkewerBackup.folders(c)
        val p = SkewerBackup.place(c, there)
        return if (p.lost) emptyList() else (p.folder?.let { listOf(it) } ?: there).flatMap { SkewerBackup.list(it) }.sortedByDescending { it.name }
    }

    /** The card of the setup's first step, null without a backup. [again]: see [SetupMarks.restored]. */
    @JvmStatic fun offer(a: Activity, again: Int): SetupBackup? {
        val l = all(a)
        if (l.isEmpty()) return null
        val done = app.hearth.skewer.SetupMarks.restored(a)
        return SetupBackup(day(a, if (done != null) File(done) else l.first()), done != null) {
            val now = all(a)
            val why = dev.peanuts.app.SkewerRestart.busy(a)
            when {
                why != null -> SkewerMessage.show(why, ok = false)
                now.isEmpty() -> SkewerMessage.show("The backup is not there any more", ok = false)
                now.size == 1 -> inSetup(a, now[0], again)
                else -> choose(a, "Restore a backup", "", now.mapIndexed { i, b -> Triple(day(a, b), if (i == 0) "The newest" else "") { inSetup(a, b, again) } })
            }
        }
    }

    /** What was chosen by hand in this setup stays, and the setup goes on after the restart. */
    internal fun inSetup(a: Activity, b: File, again: Int) = question(a, "Restore this backup?", "From ${day(a, b)}. Your settings, players, Miis and amiibo come back. Games, builds and saves stay as they are. Skewer starts again, and the setup goes on.", "Restore") {
        go(a, b, app.hearth.skewer.SetupMarks.chosen(a)) { app.hearth.skewer.SetupMarks.restored(a, b.name, again) }
    }

    private fun sure(a: Activity, b: File) = question(a, "Restore this backup?", "From ${day(a, b)}. Your settings of now are replaced, and the pictures you chose come back. Games, builds and saves stay as they are. Skewer starts again.", "Restore") { go(a, b, emptySet()) {} }

    private fun go(a: Activity, b: File, stay: Set<String>, done: () -> Unit) {
        // a game may have been started while the question was open
        val why = dev.peanuts.app.SkewerRestart.busy(a)
        if (why != null) SkewerMessage.show(why, ok = false) else work(a, { SkewerBackup.restore(a, b, stay).also { done() } }) { missing ->
            if (missing > 0) SkewerMessage.later(a, "Restored, but " + pictures(missing) + (if (missing == 1) " is" else " are") + " not there any more", false)   // said after the restart: before it nobody could read it
            dev.peanuts.app.SkewerRestart.now(a)
        }
    }

    /** Its yes takes nothing away: the accent, as in the other apps. */
    internal const val UPDATE = "Update without a backup?"
    /** Before an update, when its backup failed: it starts on "Not now". */
    internal fun anyway(a: Activity, why: String, go: () -> Unit) { SkewerLook.news(); question(a, UPDATE, "$why The update keeps your settings; a backup is only for the case that something goes wrong.", "Update anyway", "Not now", go) }

    private fun pictures(n: Int) = if (n == 1) "1 picture" else "$n pictures"

    /** The Hearth folder, then [go]. Two: the player says which. None: one can be made ([make]), on the internal storage or an SD card. The card with it is out: that is said, and nothing else is offered. Nothing is made before the yes. */
    private fun hearth(a: Activity, make: Boolean, go: (File) -> Unit) {
        val there = SkewerBackup.folders(a)
        val p = SkewerBackup.place(a, there)
        if (p.lost) { SkewerMessage.show(LOST, ok = false); return }
        p.folder?.let { go(it); return }
        if (there.isNotEmpty()) {
            choose(a, "Which Hearth folder?", "Skewer keeps its backups in it.", there.map { f -> Triple(where(a, f), place(f.path)) { SkewerBackup.chosen(a, f); go(f) } })
            return
        }
        if (!make) { SkewerMessage.show("There is no Hearth folder yet", ok = false); return }
        val roots = runCatching { a.getSystemService(android.os.storage.StorageManager::class.java).storageVolumes.filter { it.state == "mounted" }.sortedBy { !it.isPrimary }.mapNotNull { v -> v.directory?.let { it to v.isPrimary } } }.getOrDefault(emptyList())
        choose(a, "Make a Hearth folder?", "One folder for Hearth and its apps. Skewer keeps its backups in it, and nothing else changes.", roots.map { (r, own) ->
            Triple(if (own) "On internal storage" else "On the SD card", place(File(r, "Hearth").path)) { work(a, { SkewerBackup.make(r) }) { go(it) } }
        })
    }
    private fun where(a: Activity, f: File) = if (f.path.startsWith(android.os.Environment.getExternalStorageDirectory().path)) "On internal storage" else "On the SD card"

    /** Off the main thread, then the rest on it. What went wrong is said in its own words. */
    private fun <T> work(a: Activity, job: () -> T, then: (T) -> Unit) {
        Thread({
            val r = runCatching(job)
            a.runOnUiThread {
                if (a.isDestroyed) return@runOnUiThread
                r.onSuccess(then).onFailure { e -> android.util.Log.w("skewer", "backup", e); SkewerMessage.show(Notes.wrong(e), ok = false) }
            }
        }, "skewer-backup").start()
    }

    // ---- The questions, as SavesPlace asks

    private fun choose(a: Activity, title: String, text: String, rows: List<Triple<String, String, () -> Unit>>) {
        val v = a.window.decorView
        open(a, title, (if (text.isEmpty()) emptyList() else listOf(PageItem(PageItem.TEXT, text, "", v))), rows, emptyList())
    }
    private fun question(a: Activity, title: String, text: String, yes: String, no: String = "Cancel", go: () -> Unit) =
        open(a, title, listOf(PageItem(PageItem.TEXT, text, "", a.window.decorView)), emptyList(), listOf(yes to go), no)

    /** Every one starts on what changes nothing: Cancel, where a button does something. */
    private fun open(a: Activity, title: String, head: List<PageItem>, rows: List<Triple<String, String, () -> Unit>>, buttons: List<Pair<String, () -> Unit>>, no: String = "Cancel") {
        val v = a.window.decorView
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        val back = { FireSounds.play(FireSound.Back); close() }
        val items = head + rows.map { (name, line, run) -> PageItem(PageItem.ROW, name, line, v).also { it.opens = true; it.act = Runnable { close(); run() } } }
        // a list where choosing closes it has no buttons
        val all = (if (rows.isEmpty()) listOf(PopupButton(no, false, true, false) { back() }) else emptyList()) + buttons.map { (name, run) -> PopupButton(name, true, true, true) { FireSounds.play(FireSound.Select); close(); run() } }
        val facts = PopupFacts(title, items, all, -1)
        p = Popup(a, { facts }) { back() }.also { it.solid = true }
        Popups.open(p)
    }
}
