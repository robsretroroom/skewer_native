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
 * in Android's settings files, and so in the backup already.) Restoring changes only what is installed here; what is installed later starts on, as always.
 */
internal object SkewerSwitches {
    private val ID = Regex("[0-9A-Fa-f]{16}")

    /** By title ID. [before]: the newest backup's, for a game that is on a card that is out now. */
    fun read(c: Context, before: JSONObject?): JSONObject {
        val out = java.util.TreeMap<String, JSONObject>()
        fun put(id: String, what: String, l: JSONArray) { if (l.length() > 0) out.getOrPut(id) { JSONObject() }.put(what, l) }
        for ((id, root) in SkewerPort.mods(c)) {
            if (root == null) { before?.optJSONObject(id)?.optJSONArray("mods")?.let { put(id, "mods", it) }; continue }
            put(id, "mods", JSONArray().also { l -> for (m in ModStore.list(root, id)) l.put(JSONObject().put("id", m.dir.name).put("on", m.enabled).also { o -> if (m.filesAddOn() > 0) o.put("add_on", m.filesAddOn()) }) })
        }
        for (d in cheats(c)) put(d.name.uppercase(java.util.Locale.ROOT), "cheats", JSONArray().also { l -> for (s in CheatSources.list(d)) l.put(JSONObject().put("id", s.id).put("on", s.enabled).also { o -> s.ownOnly().takeIf { it.isNotEmpty() }?.let { o.put("own", JSONArray(it.sorted())) } }) })
        return JSONObject().also { o -> out.forEach { (id, v) -> o.put(id, v) } }
    }

    fun write(c: Context, from: JSONObject?) {
        if (from == null) return
        val mods = SkewerPort.mods(c)
        val cheats = cheats(c).associateBy { it.name.uppercase(java.util.Locale.ROOT) }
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
                    val own = o.optJSONArray("own").let { a -> if (a == null) emptySet() else (0 until a.length()).map { a.getString(it) }.toSet() }
                    val here = s.ownOnly()
                    for (k in here - own) CheatSources.ownOnly(d, s.id, k, false)
                    for (k in own - here) CheatSources.ownOnly(d, s.id, k, true)
                }
            }
        }
    }

    private fun cheats(c: Context): List<File> = File(c.filesDir, "cheats").listFiles { f -> f.isDirectory && ID.matches(f.name) }.orEmpty().sortedBy { it.name }
    private fun JSONArray?.all(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
}
