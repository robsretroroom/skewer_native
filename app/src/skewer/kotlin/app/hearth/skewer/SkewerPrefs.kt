package app.hearth.skewer

import android.app.Application
import android.content.SharedPreferences
import java.util.concurrent.ConcurrentHashMap

/**
 * The file "skewer" in a process that isn't the app's own: a running game's (":game") and the readiness check's (":readiness"). Android keeps a settings file whole in each process, so whoever
 * writes it puts back everything as it was when that process read it, over what the app changed since. Here it is only read: what such a process learns (Hearth's answer) or notes stays in its own
 * memory, lies over what the file says, and goes with it. The app itself asks Hearth again when it starts.
 */
internal class SkewerPrefs(private val file: () -> SharedPreferences) : SharedPreferences {
    /** What this process knows better than the file; [GONE] for a key it took away. */
    private val own = ConcurrentHashMap<String, Any>()
    private val GONE = Any()

    @Suppress("UNCHECKED_CAST")
    private fun <T> get(key: String, read: SharedPreferences.() -> T, none: T): T = when (val v = own[key]) { null -> file().read(); GONE -> none; else -> v as T }

    override fun getAll(): Map<String, *> = HashMap<String, Any?>(file().all).also { m -> own.forEach { (k, v) -> if (v === GONE) m.remove(k) else m[k] = v } }
    override fun contains(key: String): Boolean = own[key]?.let { it !== GONE } ?: file().contains(key)
    override fun getString(key: String, d: String?): String? = get(key, { getString(key, d) }, d)
    override fun getStringSet(key: String, d: Set<String>?): Set<String>? = get(key, { getStringSet(key, d) }, d)
    override fun getInt(key: String, d: Int): Int = get(key, { getInt(key, d) }, d)
    override fun getLong(key: String, d: Long): Long = get(key, { getLong(key, d) }, d)
    override fun getFloat(key: String, d: Float): Float = get(key, { getFloat(key, d) }, d)
    override fun getBoolean(key: String, d: Boolean): Boolean = get(key, { getBoolean(key, d) }, d)
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = file().registerOnSharedPreferenceChangeListener(l)
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = file().unregisterOnSharedPreferenceChangeListener(l)

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val new = LinkedHashMap<String, Any>()
        private var clear = false
        private fun put(k: String, v: Any?) = apply { new[k] = v ?: GONE }
        override fun putString(k: String, v: String?) = put(k, v)
        override fun putStringSet(k: String, v: Set<String>?) = put(k, v?.toSet())
        override fun putInt(k: String, v: Int) = put(k, v)
        override fun putLong(k: String, v: Long) = put(k, v)
        override fun putFloat(k: String, v: Float) = put(k, v)
        override fun putBoolean(k: String, v: Boolean) = put(k, v)
        override fun remove(k: String) = put(k, null)
        override fun clear() = apply { clear = true }
        override fun commit(): Boolean { if (clear) file().all.keys.forEach { own[it] = GONE }; own.putAll(new); return true }
        override fun apply() { commit() }
    }

    companion object {
        /** Whether this is the app's own process, the only one that writes the file. */
        fun app(): Boolean = Application.getProcessName()?.contains(':') != true
    }
}
