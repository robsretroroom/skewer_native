package app.hearth.skewer.ui

import android.app.Activity
import android.os.storage.StorageManager
import app.hearth.skewer.firelight.HearthFolder
import java.io.File

/**
 * Where every game's save goes (Settings, Players and saves, and the setup). Skewer may suggest a folder of its own in the Hearth folder, which outlives Skewer and
 * which other apps can reach. It is only a suggestion: nothing is made, copied or set before the player's yes, and Skewer writes only inside its own folder there.
 */
object SavesPlace {
    /** A Hearth folder on this device: its place in words, and Skewer's folder for saves in it. */
    class Suggestion(@JvmField val name: String, @JvmField val line: String, @JvmField val dir: File)

    /** The Hearth folders there are, the internal storage first. */
    @JvmStatic fun suggestions(a: Activity): List<Suggestion> {
        val roots = runCatching { a.getSystemService(StorageManager::class.java).storageVolumes.filter { it.state == "mounted" }.sortedBy { !it.isPrimary }.mapNotNull { v -> v.directory?.let { it to !v.isPrimary } } }.getOrDefault(emptyList())
        val all = roots.mapNotNull { (root, card) -> hearthIn(root)?.let { it to card } }
        return all.map { (hearth, card) ->
            val saves = hearth.child(HearthFolder.SAVES) ?: File(hearth, HearthFolder.SAVES)
            val dir = saves.child(HearthFolder.SAVES_SKEWER) ?: File(saves, HearthFolder.SAVES_SKEWER)
            Suggestion(if (all.size == 1) "In the Hearth folder" else if (card) "Hearth folder on the SD card" else "Hearth folder on internal storage", place(dir.path) + if (card) ". While the card is out, games with saves there don\u2019t start" else "", dir)
        }
    }
    internal fun hearthIn(root: File): File? = root.child(HearthFolder.NAME)?.takeIf { d -> HearthFolder.isHearthFolder(d.name) { d.child(it) != null } }
    /** What is in a folder by this name, however it is written. */
    private fun File.child(name: String): File? = File(this, name).takeIf { it.exists() } ?: runCatching { listFiles()?.firstOrNull { it.name.equals(name, true) } }.getOrNull()

    /** The question. [other]: Android's own choice of a folder; [take]: the folder is the one from now on (Peanuts copies the saves there and checks them; nothing is deleted). */
    @JvmStatic fun ask(a: Activity, other: Runnable, take: java.util.function.Consumer<String>) {
        val all = suggestions(a)
        val v = a.window.decorView
        var p: Popup? = null
        val close = { p?.let { Popups.closed(it) }; Unit }
        fun row(name: String, line: String, run: () -> Unit) = PageItem(PageItem.ROW, name, line, v).also { it.opens = true; it.act = Runnable { close(); run() } }
        val items = listOf(PageItem(PageItem.TEXT, "Skewer plays from this folder. Your saves are copied there and checked, and nothing is deleted.", "", v)) +
            all.map { s -> row(s.name, s.line) { if (s.dir.isDirectory || s.dir.mkdirs()) take.accept(s.dir.path) else SkewerMessage.show("That folder can\u2019t be made", ok = false) } } +
            row(if (all.isEmpty()) "Choose a folder" else "Another folder", if (all.isEmpty()) "One that is only for saves" else "Choose one yourself") { other.run() }
        val facts = PopupFacts(ASK, items, listOf(PopupButton("Cancel", false, true, false) { app.hearth.skewer.firelight.FireSounds.play(app.hearth.skewer.firelight.FireSound.Back); close() }), -1)
        p = Popup(a, { facts }) { app.hearth.skewer.firelight.FireSounds.play(app.hearth.skewer.firelight.FireSound.Back); close() }
        Popups.open(p)
    }
    internal const val ASK = "Where should your saves go?"

    /** "Saves of 6 games": the games' folders in it, by their title IDs. */
    @JvmStatic fun count(dir: String): String {
        val n = runCatching { File(dir).listFiles()?.count { it.isDirectory && Regex("[0-9A-Fa-f]{16}").matches(it.name) && it.list()?.isNotEmpty() == true } }.getOrNull() ?: return if (File(dir).isDirectory) "No saves yet" else "Not there now"
        return if (n == 0) "No saves yet" else if (n == 1) "Saves of 1 game" else "Saves of $n games"
    }
}
