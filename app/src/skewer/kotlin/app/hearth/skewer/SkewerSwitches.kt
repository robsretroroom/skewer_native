package app.hearth.skewer

import android.content.Context
import dev.peanuts.app.SkewerPort
import dev.peanuts.mods.CheatSources
import dev.peanuts.mods.ModStore
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Which mods and cheat files are on, for the backup of the settings: Peanuts keeps that beside the mods and the cheat files, which are not in the backup themselves. A
 * mod's place in the order and the add-on it is for belong to it, and which cheats of a file stay with the version they were made for. (Which single cheats are on is
 * in Android's settings files, and so in the backup already.) Restoring changes what is installed here. The switches of what is not wait ([WAITING]) and are used once,
 * when a mod or a cheat file of the same name is installed; until then they are in every new backup too. What the backup doesn't know starts on, as always.
 */
internal object SkewerSwitches {
    private val ID = Regex("[0-9A-Fa-f]{16}")

    /** By title ID. [before]: the newest backup's, for a game that is on a card that is out now. */
    @Synchronized fun read(c: Context, before: JSONObject?): JSONObject {
        val out = java.util.TreeMap<String, JSONObject>()
        fun put(id: String, what: String, l: JSONArray) { if (l.length() > 0) out.getOrPut(id) { JSONObject() }.put(what, l) }
        val wait = waiting(c.filesDir)
        val mods = SkewerPort.mods(c)
        for (id in mods.keys + wait.keys().asSequence()) {
            val root = mods[id]
            val here = if (root == null) before?.optJSONObject(id)?.optJSONArray("mods").all().takeIf { id in mods }.orEmpty()
                else ModStore.list(root, id).map { m -> JSONObject().put("id", m.dir.name).put("on", m.enabled).also { o -> if (m.filesAddOn() > 0) o.put("add_on", m.filesAddOn()) } }
            put(id, "mods", JSONArray(with(here, wait.optJSONObject(id)?.optJSONArray("mods").all())))
        }
        val files = cheats(c).associateBy { it.name.uppercase(java.util.Locale.ROOT) }
        for (id in files.keys + wait.keys().asSequence()) {
            val here = files[id]?.let { CheatSources.list(it) }.orEmpty().map { s -> JSONObject().put("id", s.id).put("on", s.enabled).also { o -> s.ownOnly().takeIf { it.isNotEmpty() }?.let { o.put("own", JSONArray(it.sorted())) } } }
            put(id, "cheats", JSONArray(with(here, wait.optJSONObject(id)?.optJSONArray("cheats").all())))
        }
        return JSONObject().also { o -> out.forEach { (id, v) -> o.put(id, v) } }
    }

    @Synchronized fun write(c: Context, from: JSONObject?) {
        if (from == null) return
        val mods = SkewerPort.mods(c)
        val cheats = cheats(c).associateBy { it.name.uppercase(java.util.Locale.ROOT) }
        // first what waits: should the rest fail, nothing of the backup is lost
        val wait = JSONObject()
        for (id in from.keys()) {
            val g = from.getJSONObject(id); val left = JSONObject()
            fun keep(what: String, here: Set<String>) { val l = g.optJSONArray(what).all(); if (l.any { it.getString("id") !in here }) left.put(what, JSONArray(l.map { o -> JSONObject(o.toString()).also { if (o.getString("id") !in here) it.put(LEFT, true) } })) }
            keep("mods", mods[id]?.let { ModStore.list(it, id) }.orEmpty().map { it.dir.name }.toSet())
            keep("cheats", cheats[id]?.let { CheatSources.list(it) }.orEmpty().map { it.id }.toSet())
            if (left.length() > 0) wait.put(id, left)
        }
        save(c.filesDir, wait)
        for (id in from.keys()) {
            val g = from.getJSONObject(id)
            mods[id]?.let { root ->
                val l = g.optJSONArray("mods").all()
                for (m in ModStore.list(root, id)) {
                    val o = l.find { it.getString("id") == m.dir.name } ?: continue
                    if (m.enabled != o.getBoolean("on")) ModStore.setEnabled(root, id, m.dir.name, o.getBoolean("on"))
                    if (m.filesAddOn() != o.optInt("add_on", 0)) ModStore.setAddOn(root, id, m.dir.name, o.optInt("add_on", 0))
                }
                if (l.isNotEmpty()) ModStore.setOrder(root, id, l.map { it.getString("id") })
            }
            cheats[id]?.let { d ->
                val l = g.optJSONArray("cheats").all()
                for (s in CheatSources.list(d)) {
                    val o = l.find { it.getString("id") == s.id } ?: continue
                    if (s.enabled != o.getBoolean("on")) CheatSources.enabled(d, s.id, o.getBoolean("on"))
                    val own = own(o)
                    val here = s.ownOnly()
                    for (k in here - own) CheatSources.ownOnly(d, s.id, k, false)
                    for (k in own - here) CheatSources.ownOnly(d, s.id, k, true)
                }
            }
        }
    }

    // ---- What waits until it is installed

    /** The backup's lists of the games something is missing of, in the backup's order; what is not installed yet has [LEFT]. Belongs to this device; a backup has it as its own switches. */
    private const val WAITING = "skewer-switches.json"
    private const val LEFT = "left"

    private fun waiting(files: File): JSONObject = runCatching { JSONObject(File(files, WAITING).readText()) }.getOrDefault(JSONObject())
    private fun save(files: File, o: JSONObject) {
        val f = File(files, WAITING)
        if (o.length() == 0) { f.delete(); return }
        val tmp = File(files, "$WAITING.tmp")
        tmp.writeText(o.toString())
        if (!tmp.renameTo(f)) throw java.io.IOException("$WAITING can't be written")
    }

    /** [here] and what still waits, each at its place in the backup: behind the nearest one before it that is there. */
    private fun with(here: List<JSONObject>, all: List<JSONObject>): List<JSONObject> {
        val out = here.toMutableList()
        for (o in all) if (o.optBoolean(LEFT) && out.none { it.getString("id") == o.getString("id") }) out.add(place(out.map { it.getString("id") }, all, o.getString("id")), JSONObject(o.toString()).also { it.remove(LEFT) })
        return out
    }
    private fun place(there: List<String>, all: List<JSONObject>, id: String): Int {
        val names = all.map { it.getString("id") }; val at = names.indexOf(id)
        names.take(at).asReversed().firstOrNull { it in there }?.let { return there.indexOf(it) + 1 }
        return names.drop(at + 1).firstOrNull { it in there }?.let { there.indexOf(it) } ?: there.size
    }

    /** Takes [name] off the list; null when nothing waits for it. With it the whole list it is from. */
    private fun take(files: File, id: String, what: String, name: String): Pair<JSONObject, List<JSONObject>>? {
        val wait = waiting(files)
        val g = wait.optJSONObject(id) ?: return null
        val all = g.optJSONArray(what).all()
        val o = all.firstOrNull { it.optBoolean(LEFT) && it.getString("id") == name } ?: return null
        o.remove(LEFT)
        if (all.none { it.optBoolean(LEFT) }) g.remove(what)
        if (g.length() == 0) wait.remove(id)
        save(files, wait)
        return o to all
    }

    /** Each start of the app, in every process: Peanuts' installers tell when a mod or a cheat file is there. */
    fun listen(c: Context) {
        val files = c.filesDir
        ModStore.installed = ModStore.Installed { root, id, name -> runCatching { mod(files, root, id.uppercase(java.util.Locale.ROOT), name) }.onFailure { android.util.Log.w("skewer", "the switch of a mod", it) } }
        CheatSources.added = java.util.function.BiConsumer { g, name -> runCatching { cheat(files, g, name) }.onFailure { android.util.Log.w("skewer", "the switch of a cheat file", it) } }
    }

    @Synchronized private fun mod(files: File, root: File, id: String, name: String) {
        val (o, all) = take(files, id, "mods", name) ?: return
        ModStore.setEnabled(root, id, name, o.getBoolean("on"))
        if (o.optInt("add_on", 0) > 0) ModStore.setAddOn(root, id, name, o.optInt("add_on", 0))
        val there = ModStore.list(root, id).map { it.dir.name }.filter { it != name }
        ModStore.setOrder(root, id, there.toMutableList().also { it.add(place(there, all, name), name) })
    }

    @Synchronized private fun cheat(files: File, game: File, name: String) {
        val (o, _) = take(files, game.name.uppercase(java.util.Locale.ROOT), "cheats", name) ?: return
        if (!o.getBoolean("on")) CheatSources.enabled(game, name, false)
        for (k in own(o)) CheatSources.ownOnly(game, name, k, true)
    }

    private fun own(o: JSONObject): Set<String> = o.optJSONArray("own").let { a -> if (a == null) emptySet() else (0 until a.length()).map { a.getString(it) }.toSet() }
    private fun cheats(c: Context): List<File> = File(c.filesDir, "cheats").listFiles { f -> f.isDirectory && ID.matches(f.name) }.orEmpty().sortedBy { it.name }
    private fun JSONArray?.all(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
}
