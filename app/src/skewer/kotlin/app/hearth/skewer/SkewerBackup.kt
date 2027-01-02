package app.hearth.skewer

import android.content.Context
import android.content.SharedPreferences
import app.hearth.skewer.firelight.HearthFolder
import dev.peanuts.mii.MiiStore
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/**
 * The backup of Skewer's settings, as Hearth's and Cauldron's: one JSON file in Backups/ in the Hearth folder, the newest ten of them, and beside them in
 * Backups/Artwork/skewer/ the pictures the player chose or uploaded, each only once. It holds every setting, also those of single games, except what belongs only
 * to this device ([DEVICE], [STORES]), which mods and cheats are on ([SkewerSwitches]), the player's own Miis and amiibo. Never in it: games, builds, mods, cheat files, the console's keys, the firmware, and the sign-ins, which are sealed with a key only this
 * device holds. Games' saves have a backup of their own. SkewerBackupTest fails when a new setting is in neither.
 */
object SkewerBackup {
    const val KEEP = 10
    const val FORMAT = 1
    private const val APP = "skewer"
    private const val WEEK = 7L * 24 * 3600 * 1000
    private val PREFIX = HearthFolder.backupPrefix(APP)
    private const val MOST = 8L shl 20   // a small file of the player's, not something that got there by mistake

    /** The settings files that are in the backup, each with what in it belongs only to this device. One that ends in * stands for all that begin so. */
    val STORES: Map<String, List<String>> = linkedMapOf(
        // Skewer's own
        "skewer" to listOf(
            "hearth_mode", "hearth_accent", "hearth_dark", "hearth_roms", "hearth_confirm", "hearth_letter", "hearth_volume", "hearth_blur", "hearth_see_through", "hearth_icon_pack", "hearth_folder",   // what Hearth answered here
            "asked_files", "asked_alarms", "asked_notifications", "update_waits", "message_later",   // what Android was asked here, and a message on its way
            "backup_folder", "last_backup", "update_looked", "update_known", "setup_runs", "splash_full_seen", "tour_due", "menu_tour_seen", "buttons_note",
            "print_swapped", "a_right",   // the letters printed on this device's controller, and where its button A sits
            "setup_chosen", "setup_restored", "setup_again",   // the setup that runs here
        ),
        "skewer_game" to emptyList(),
        // Peanuts': the launcher and each game (<key>@<title ID>)
        "launcher" to listOf(
            "folder_*", "copied_from_*", "gpu_driver", "gpu_driver@*", "vk_facts@*", "vk_info@*",   // folders, and the drivers that are installed here
            "pad_first", "advfix:*", "untested_version_skip@*", "readiness_seen@*", "adb_control",   // the controller that is here, what was said about files here, control over USB
        ),
        "peanuts" to listOf(
            "game_dir", "game_dirs_extra", "update_dir", "dlc_dir", "addon_dirs_extra", "build_dir", "build_dirs_extra", "media_dirs", "frontend_dir", "save_dir",
            "firmware_read", "setup_done", "setup_*", "picture_for", "local_player_id",
        ),
        "peanuts_panel" to listOf("save_keep_*", "menu_layout_asked"),   // which saves here are kept for good
        "touch_controls" to emptyList(),
        "controllers" to listOf("last:*", "page_left"),
        "peanuts_users" to emptyList(),
        "peanuts_beside" to emptyList(),
        "peanuts_amiibo" to emptyList(),
        "peanuts_online" to emptyList(),
        "peanuts_online_choices" to emptyList(),
        "peanuts_devview" to emptyList(),
        "peanuts_unlocks" to emptyList(),
        "peanuts_custom" to listOf("missing_told", "had_picture"),
        "pnk_feed" to listOf("feed_base_url", "last_feed_serial", "last_generated_at", "last_fetched_ms", "last_error", "eval_app", "held_*"),
    )

    /** The settings files that belong only to this device, and why. */
    val DEVICE: Map<String, String> = linkedMapOf(
        "games" to "the builds that are here",
        "picked" to "files picked here",
        "packcheck" to "what was checked here",
        "ondevice" to "the build that runs here",
        "kit_file" to "the kit file being read",
        "pnk_trust" to "the kits' signatures",
        "pnk_migration" to "how far this installation is",
        "peanuts_game_return" to "the game that runs here",
        "peanuts_pc" to "the computer this device was connected to",
        "peanuts_site" to "sealed with a key only this device holds",
        "peanuts_site_send" to "a report on its way",
        "peanuts_online_versions" to "what the servers answered",
        "peanuts_update" to "this installation's updates",
        "peanuts_shader_upgrade" to "the builds that are here",
        "peanuts_pack" to "the builds that are here",
        "peanuts_drivers" to "the drivers that are installed here",
        "peanuts_buildlog" to "the build logs that are here",
        "peanuts_smaller_app" to "a question about this installation",
    )

    private const val MIIS = "mii/miis.tsv"
    /** One amiibo's folder, as AmiiboStore keeps it. */
    private val FIGURE = Regex("(amiibo/own/[0-9a-f]{16}-[0-9a-f]{14})/(tag\\.txt|common\\.txt|placed\\.tsv|area-[0-9a-f]{8}\\.(bin|title))")
    /** The small files that are settings too, in the app's own storage: play times, the players' pictures (which Mii or which of the console's, by name), the player's own Miis (database.bin
     *  is made from them), the player's amiibo with what games wrote on them, whether a game's own cheats are on, and the numbers of cheats. */
    private val FILES = listOf(Regex("peanuts-playtime\\.tsv"), Regex("peanuts-recent\\.json"), Regex("users/pictures\\.tsv"), Regex(MIIS.replace(".", "\\.")), FIGURE, Regex("cheats/[0-9A-Fa-f]{16}/(values\\.tsv|sources/\\.app\\.tsv)"))
    private val SKIN = Regex("touch-skins/[^/]+/.+")
    private val PICTURE = Regex("(?i).+\\.(png|jpe?g|webp)")

    /** Whether [key] of a settings file belongs only to this device. */
    fun device(store: String, key: String): Boolean = store !in STORES || STORES.getValue(store).any { if (it.endsWith("*")) key.startsWith(it.dropLast(1)) else key == it }

    /** A path a backup may write to: one of ours, and never out of the app's storage. */
    private fun mine(path: String) = ".." !in path.split('/') && !path.startsWith("/") && '\\' !in path && (FILES.any { it.matches(path) } || SKIN.matches(path) || path == OWN_BACKDROP || CHOSEN.matches(path))
    private const val OWN_BACKDROP = "touch-frames/own.jpg"
    /** A game's cover or banner: the names in a backup, not where Peanuts has them. */
    private val CHOSEN = Regex("games/[0-9A-F]{16}/(cover\\.png|banner\\.jpg)")

    // ---- The place

    /** The storages that are there now, the internal one first. */
    private fun roots(c: Context): List<File> = runCatching { c.getSystemService(android.os.storage.StorageManager::class.java).storageVolumes.filter { it.state == "mounted" }.sortedBy { !it.isPrimary }.mapNotNull { it.directory } }.getOrDefault(emptyList())
    /** The Hearth folders there are on this device. */
    fun folders(c: Context): List<File> = runCatching { roots(c).mapNotNull { app.hearth.skewer.ui.SavesPlace.hearthIn(it) } }.getOrDefault(emptyList())

    /** Where the backups lie. [lost]: the folder is known, but the SD card it is on is out. Nothing is written then, no other Hearth folder is used and none is offered. */
    class Place(@JvmField val folder: File?, @JvmField val lost: Boolean)

    /** The Hearth folder: the one Hearth names, else the one used before (or chosen of two), else the only one. No folder and not lost: none, or it has to be asked. */
    fun place(c: Context, there: List<File> = folders(c), mounted: List<File> = roots(c)): Place {
        val p = SkewerLook.prefs(c)
        for (k in listOf("hearth_folder", "backup_folder")) {
            val f = p.getString(k, null)?.takeIf { it.isNotEmpty() }?.let { File(it) } ?: continue
            if (f.isDirectory) return Place(f, false)
            if (mounted.none { f.startsWith(it) }) return Place(null, true)   // its storage is there, but the folder is not: it was taken away, and is forgotten
        }
        return Place(there.singleOrNull(), false)
    }
    /** The folder is the one from now on, so it is missed when its card is out. */
    @JvmStatic fun chosen(c: Context, f: File) { SkewerLook.prefs(c).edit().putString("backup_folder", f.path).apply() }

    /** A new Hearth folder on [root], the internal storage or an SD card: only the folder and its marker (the guide's rules: nothing that is there is changed). */
    fun make(root: File): File {
        val f = File(root, HearthFolder.NAME)
        if (!f.isDirectory && !f.mkdirs()) throw IOException("The Hearth folder can't be made")
        val m = File(f, HearthFolder.MARKER)
        if (!m.exists()) safely(m, HearthFolder.write(null).toByteArray())
        return f
    }

    private fun backups(hearth: File) = File(hearth, HearthFolder.BACKUPS)
    private fun artwork(hearth: File) = File(hearth, HearthFolder.artwork(APP))
    /** The newest first. */
    fun list(hearth: File): List<File> = backups(hearth).listFiles { f -> f.isFile && Regex(Regex.escape(PREFIX) + "\\d{8}-\\d{6}\\.json").matches(f.name) }.orEmpty().sortedByDescending { it.name }
    fun made(f: File): Date? = runCatching { SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).parse(f.name.removePrefix(PREFIX).removeSuffix(".json")) }.getOrNull()

    // ---- Writing

    /** [missing]: so many of the player's own pictures could not be copied. */
    class Written(@JvmField val file: File, @JvmField val missing: Int)

    /**
     * Reads and writes files: off the main thread. The pictures first, so a backup never names one that is not there. [changed]: only when something is not as in the
     * newest backup, else null. Pictures that are missing there are copied first, so one that still can't be copied is no change; what belongs only to this device, such as the day of the last backup, is not in it and so does not count.
     */
    @Synchronized fun write(c: Context, hearth: File, now: Date = Date(), changed: Boolean = false): Written? {
        val all = list(hearth)
        // the clock may have been wrong once: a backup from the future is the newest only when there is no other
        val newest = (all.firstOrNull { f -> made(f)?.let { it <= now } == true } ?: all.firstOrNull())?.let { runCatching { read(it) }.getOrNull() }
        val dir = backups(hearth)
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("No room or no access: ${dir.path}")
        val (o, missing) = content(c, artwork(hearth), newest)
        if (changed && newest != null && same(o, newest)) return null
        val file = File(dir, PREFIX + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now) + ".json")
        safely(file, o.toString(1).toByteArray())
        list(hearth).filter { it.name != file.name }.drop(KEEP - 1).forEach { it.delete() }   // never the one just written, whatever the clock says
        sweep(hearth)
        SkewerLook.prefs(c).edit().putLong("last_backup", now.time).apply()
        chosen(c, hearth)
        return Written(file, missing)
    }

    /** What a backup holds, and how many pictures could not be read or copied. [art]: where the pictures go. */
    private fun content(c: Context, art: File, newest: JSONObject?): Pair<JSONObject, Int> {
        val o = JSONObject().put("app", APP).put("format", FORMAT).put("version", dev.peanuts.app.BuildConfig.VERSION_NAME)
        o.put("settings", JSONObject().also { all -> STORES.keys.forEach { s -> all.put(s, settings(prefs(c, s).all, s)) } })
        val files = JSONObject()
        var missing = 0
        val pictures = JSONArray()
        fun picture(name: String, f: File) = try { pictures.put(JSONObject().put("path", name).put("file", keep(f, art))) } catch (e: IOException) { missing++ }
        for ((name, f) in walk(c.filesDir)) {
            if (f.length() > MOST) { if (PICTURE.matches(name)) missing++; continue }
            if (PICTURE.matches(name)) picture(name, f) else files.put(name, Base64.getEncoder().encodeToString(f.readBytes()))
        }
        for ((name, f) in chosen(c.filesDir)) picture(name, f)
        o.put("files", files).put("pictures", pictures).put("switches", SkewerSwitches.read(c, newest?.optJSONObject("switches")))
        return o to missing
    }

    private fun same(o: JSONObject, before: JSONObject): Boolean {
        val now = JSONObject(o.toString())
        return listOf("settings", "files", "pictures", "switches").all { now.opt(it)?.toString() == before.opt(it)?.toString() }
    }

    @Suppress("DEPRECATION") private fun prefs(c: Context, store: String): SharedPreferences = c.applicationContext.getSharedPreferences(store, Context.MODE_MULTI_PROCESS)   // the game's process writes some of them

    /** One settings file: each value with its kind, as Android tells a whole number from a long one. */
    internal fun settings(all: Map<String, *>, store: String): JSONObject {
        val o = JSONObject()
        for (k in all.keys.sorted()) {
            if (device(store, k)) continue
            when (val v = all[k]) {
                is Boolean -> o.put(k, JSONArray().put("b").put(v))
                is Int -> o.put(k, JSONArray().put("i").put(v))
                is Long -> o.put(k, JSONArray().put("l").put(v.toString()))
                is Float -> o.put(k, JSONArray().put("f").put(v.toString()))
                is String -> o.put(k, JSONArray().put("s").put(v))
                is Set<*> -> o.put(k, JSONArray().put("set").put(JSONArray().also { a -> v.map { it.toString() }.sorted().forEach { x -> a.put(x) } }))
            }
        }
        return o
    }

    /** The small files, by their names in the app's storage. */
    private fun walk(root: File): List<Pair<String, File>> =
        (listOf("peanuts-playtime.tsv", "peanuts-recent.json", "users", "mii", "amiibo", "cheats", "touch-skins", "touch-frames").flatMap { n -> File(root, n).walkTopDown().filter { it.isFile }.map { it.relativeTo(root).invariantSeparatorsPath to it } })
            .filter { mine(it.first) }.sortedBy { it.first }

    /** Covers and banners the player chose. One that came from a folder of pictures or from the game is found again by itself. */
    private fun chosen(root: File): List<Pair<String, File>> = File(root, PICTURES).listFiles { f -> f.isDirectory && Regex("[0-9A-F]{16}").matches(f.name) }.orEmpty().sortedBy { it.name }.flatMap { d ->
        fun own(what: String) = File(d, "$what.from").let { !it.isFile || it.readText().trim() == "own" }   // no note: from before there were notes, the player's
        listOfNotNull(
            File(d, WAITING).takeIf { it.isFile } ?: File(root, "icons/${d.name}.png").takeIf { it.isFile && File(d, "game-cover.png").isFile && own("cover") },
            File(d, "banner.jpg").takeIf { it.isFile && own("banner") },
        ).map { "games/${d.name}/" + (if (it.name == "banner.jpg") "banner.jpg" else "cover.png") to it }
    }

    /** Into [art] under a name made of what it shows, so the same picture lies there once. */
    private fun keep(f: File, art: File): String {
        val b = f.readBytes()
        val name = hash(b) + "." + f.extension.lowercase(Locale.ROOT)
        val to = File(art, name)
        if (!to.isFile || to.length() != b.size.toLong()) {
            if (!art.isDirectory && !art.mkdirs()) throw IOException("The pictures' folder can't be made")
            safely(to, b)
        }
        return name
    }
    private fun hash(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }.take(32)

    /** Takes away the pictures no backup names any more. While one backup can't be read, none goes. */
    private fun sweep(hearth: File) {
        val named = HashSet<String>()
        for (f in list(hearth)) { val o = runCatching { read(f) }.getOrNull() ?: return; val p = o.optJSONArray("pictures") ?: continue; for (i in 0 until p.length()) named += p.getJSONObject(i).getString("file") }
        artwork(hearth).listFiles { f -> f.isFile && NAME.matches(f.name) && f.name !in named }.orEmpty().forEach { it.delete() }
    }
    private val NAME = Regex("[0-9a-f]{32}\\.[a-z]{3,4}")

    /** A new file first, then its name: nothing half-written is ever read. */
    private fun safely(f: File, b: ByteArray) {
        f.parentFile?.mkdirs()
        val tmp = File(f.path + ".tmp")
        try {
            java.io.FileOutputStream(tmp).use { it.write(b); it.fd.sync() }
            if (!tmp.renameTo(f)) throw IOException("${f.name} can't be written")
        } finally { tmp.delete() }
    }

    // ---- Restoring

    /** The backup's text; an error when it is broken, not Skewer's, or from a Skewer that keeps more than this one knows. */
    fun read(f: File): JSONObject {
        val o = try { JSONObject(f.readText()) } catch (e: org.json.JSONException) { throw IOException("This backup is broken", e) }
        if (o.optString("app") != APP) throw IOException("This is not a backup of Skewer")
        if (o.optInt("format", 0) !in 1..FORMAT) throw IOException("This backup was made by a newer Skewer")
        return o
    }

    /**
     * Puts the backup's settings in place of the ones here. What belongs to this device stays, and a settings file the backup does not have stays as it is. The
     * pictures come first. Players, Miis and amiibo that are only here stay, and so does an amiibo a game has written to since. Returns how many of the player's pictures are not there any more. Off the main thread, and Skewer has to start anew afterwards.
     * [stay]: Skewer's own settings that stay as they are here ([SetupMarks]).
     */
    @Synchronized fun restore(c: Context, f: File, stay: Set<String> = emptySet()): Int {
        val o = read(f)
        val art = File(f.parentFile, HearthFolder.ARTWORK + "/" + APP)
        val root = c.filesDir
        var missing = 0
        val pictures = o.optJSONArray("pictures") ?: JSONArray()
        val files = o.optJSONObject("files") ?: JSONObject()
        // everything is read before anything is written: a broken backup changes nothing
        val from = ArrayList<Pair<String, ByteArray>>()
        for (n in files.keys()) if (mine(n)) from += n to try { Base64.getDecoder().decode(files.getString(n)) } catch (e: IllegalArgumentException) { throw IOException("This backup is broken", e) }
        for (i in 0 until pictures.length()) {
            val p = pictures.getJSONObject(i)
            val name = p.getString("path"); val file = p.getString("file")
            if (!mine(name) || !NAME.matches(file)) continue
            val b = File(art, file).takeIf { it.isFile }?.readBytes()?.takeIf { hash(it) == file.substringBefore('.') }
            if (b == null) missing++ else from += name to b
        }
        val stores = o.getJSONObject("settings")
        val read = STORES.keys.filter { stores.has(it) }.associateWith { values(stores.getJSONObject(it), it) }
        val switches = o.optJSONObject("switches")
        val newer = from.filter { (n, b) -> n.endsWith("/common.txt") && writes(File(root, n).takeIf { it.isFile }?.readText()) > writes(String(b)) }.map { it.first.substringBeforeLast('/') }.toMutableSet()
        // a figure no game had written to when it was backed up has no common.txt there
        for (n in from.mapNotNull { FIGURE.matchEntire(it.first)?.groupValues?.get(1) }.toSet()) if (from.none { it.first == "$n/common.txt" } && File(root, "$n/common.txt").isFile) newer += n
        for ((name, b) in from) when {
            CHOSEN.matches(name) -> game(root, name, b)
            name == MIIS -> miis(root, b)
            FIGURE.matchEntire(name)?.let { it.groupValues[1] in newer } == true -> Unit
            else -> safely(File(root, name), b)
        }
        for ((store, values) in read) put(prefs(c, store), store, values, if (store == "skewer") stay else emptySet())
        SkewerSwitches.write(c, switches)
        settle(c)
        return missing
    }

    /** How often games have written to an amiibo, from its common.txt (AmiiboStore). */
    private fun writes(common: String?): Int = common?.lines()?.firstOrNull { it.startsWith("writes=") }?.substring(7)?.trim()?.toIntOrNull() ?: 0

    /** The backup's Miis and the ones that are only here. There is room for a hundred: the ones that are only here go first, the backup still has the others. Peanuts makes the games' database from them. */
    private fun miis(root: File, b: ByteArray) {
        val here = MiiStore.load(root)
        val tmp = File(root, "mii/restore")
        try {
            safely(File(tmp, MIIS), b)
            val backup = MiiStore.load(tmp)
            val known = backup.map { MiiStore.hex(it.createId) }.toSet()
            val only = here.filter { MiiStore.hex(it.createId) !in known }
            MiiStore.save(root, backup.take(MiiStore.MAX_MIIS - only.size) + only)
        } finally { tmp.deleteRecursively() }
    }

    internal fun values(o: JSONObject, store: String): Map<String, Any> {
        val out = LinkedHashMap<String, Any>()
        for (k in o.keys()) {
            if (device(store, k)) continue
            val v = o.getJSONArray(k)
            when (v.getString(0)) {
                "b" -> out[k] = v.getBoolean(1)
                "i" -> out[k] = v.getInt(1)
                "l" -> out[k] = v.getString(1).toLong()
                "f" -> out[k] = v.getString(1).toFloat()
                "s" -> out[k] = v.getString(1)
                "set" -> out[k] = v.getJSONArray(1).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
            }
        }
        return out
    }

    private fun put(p: SharedPreferences, store: String, values: Map<String, Any>, stay: Set<String>) {
        val here = p.all
        val e = p.edit()
        for (k in here.keys) if (!device(store, k) && k !in values && k !in stay) e.remove(k)
        for ((k, x) in values) {
            if (k in stay) continue
            val v = if (store == "launcher" && k == "users") players(x.toString(), here[k]?.toString().orEmpty()) else x
            @Suppress("UNCHECKED_CAST")
            when (v) { is Boolean -> e.putBoolean(k, v); is Int -> e.putInt(k, v); is Long -> e.putLong(k, v); is Float -> e.putFloat(k, v); is String -> e.putString(k, v); is Set<*> -> e.putStringSet(k, v as Set<String>) }
        }
        if (!e.commit()) throw IOException("The settings can't be written")
    }

    /** The backup's players, then the ones that are only here: their saves are here too. At most eight, as on the console. */
    internal fun players(backup: String, here: String): String {
        val b = backup.lines().filter { it.isNotBlank() }
        val known = b.map { it.substringBefore('\t') }.toSet()
        return (b + here.lines().filter { it.isNotBlank() && it.substringBefore('\t') !in known }).take(8).joinToString("") { it + "\n" }
    }

    // ---- A game's own pictures, as GamePictures keeps them

    private const val PICTURES = "peanuts-pictures"
    private const val WAITING = "restored-cover.png"

    private fun game(root: File, name: String, b: ByteArray) {
        val (_, id, what) = name.split('/')
        val d = File(root, "$PICTURES/$id")
        if (what == "banner.jpg") { safely(File(d, what), b); safely(File(d, "banner.from"), "own".toByteArray()) } else safely(File(d, WAITING), b)
    }

    /** A cover waits until the game's own is here: that one is kept beside it, so "From the game" still brings it back. After a restore and at each start. */
    fun settle(c: Context) {
        val root = c.filesDir
        for (d in File(root, PICTURES).listFiles { f -> File(f, WAITING).isFile }.orEmpty()) runCatching {
            val shown = File(root, "icons/${d.name}.png")
            val own = File(d, "game-cover.png")
            if (!own.isFile) { if (!shown.isFile) return@runCatching; safely(own, shown.readBytes()) }
            safely(shown, File(d, WAITING).readBytes())
            safely(File(d, "cover.from"), "own".toByteArray())
            File(d, WAITING).delete()
        }
    }

    // ---- By itself

    @JvmStatic fun weekly(c: Context): Boolean = SkewerLook.prefs(c).getBoolean("weekly_backup", true)
    @JvmStatic fun weekly(c: Context, on: Boolean) { SkewerLook.prefs(c).edit().putBoolean("weekly_backup", on).apply() }
    fun due(c: Context, now: Long = System.currentTimeMillis()): Boolean = weekly(c) && now - SkewerLook.prefs(c).getLong("last_backup", 0) !in 0 until WEEK

    /** Before an update is installed: also while the weekly backup is off: null when a backup was made or nothing changed since the newest one; else why there is none, and the player is asked. Of several Hearth folders the player chooses one, never Skewer: nothing is written then. Off the main thread. */
    fun beforeUpdate(c: Context, there: List<File> = folders(c)): String? {
        val p = place(c, there)
        if (p.lost) return "The Hearth folder can't be found, so your settings were not backed up."
        if (p.folder == null && there.size > 1) return (if (there.size == 2) "Two" else "${there.size}") + " Hearth folders were found, and none is chosen yet. \u201CBack up now\u201D in Settings, System lets you choose one."
        val f = p.folder ?: return "There is no Hearth folder, so your settings were not backed up."
        return runCatching { write(c, f, changed = true) }.exceptionOrNull()?.let { android.util.Log.w("skewer", "backup before an update", it); "Your settings could not be backed up." }
    }

    /** The start of the app: covers that waited, and the backup of a new week. Only when something changed, and only with a Hearth folder that is there; nothing is made or asked for it. */
    @JvmStatic fun opened(c: Context, setupDone: Boolean) {
        val app = c.applicationContext
        Thread({
            runCatching { settle(app) }
            if (setupDone) runCatching { place(app).folder?.let { chosen(app, it); if (due(app)) write(app, it, changed = true) } }.onFailure { android.util.Log.w("skewer", "weekly backup", it) }
        }, "skewer-backup").start()
    }
}
