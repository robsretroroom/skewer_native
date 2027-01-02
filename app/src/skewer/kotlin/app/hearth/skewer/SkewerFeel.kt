package app.hearth.skewer

import android.app.Application
import android.content.Context
import android.content.SharedPreferences

/**
 * Interface sounds, Animations and Vibration: the same three in Skewer's settings and under "Feel" in the menu over a game. The game runs in a process of its own,
 * and Android keeps a settings file whole in each process, so each side writes only its own file and the newer choice counts.
 */
object SkewerFeel {
    const val SOUNDS = "sounds"
    const val ANIMATIONS = "animations"
    const val VIBRATION = "vibration"
    /** The menu's rows: key, name, what the foot says. */
    @JvmField val ROWS = arrayOf(
        arrayOf(SOUNDS, "Interface sounds", "Small sounds for the controller. The same setting as in the app."),
        arrayOf(ANIMATIONS, "Animations", "Moving focus and menus. The same setting as in the app."),
        arrayOf(VIBRATION, "Vibration", "In the menus, not in games. The same setting as in the app."),
    )

    private fun game() = Application.getProcessName().endsWith(":game")
    private fun file(c: Context, game: Boolean): SharedPreferences = if (!game) SkewerLook.prefs(c) else (c.applicationContext ?: c).getSharedPreferences("skewer_game", Context.MODE_PRIVATE)

    @JvmStatic fun on(c: Context, key: String): Boolean = newer(file(c, false), file(c, true), key) { before(c, key) }

    /** The choice made last; [before] when there is none. */
    internal fun newer(app: SharedPreferences, game: SharedPreferences, key: String, before: () -> Boolean): Boolean {
        val late = game.contains(key) && game.getLong(key + AT, 0) >= app.getLong(key + AT, 0)
        return if (late) game.getBoolean(key, true) else if (app.contains(key)) app.getBoolean(key, true) else before()
    }

    /** Up to 0.3.0-rc5 Vibration was Peanuts' own "Haptics". */
    private fun before(c: Context, key: String): Boolean = key != VIBRATION || !c.getSharedPreferences("peanuts", Context.MODE_PRIVATE).getBoolean("haptics_off", false)

    @JvmStatic fun set(c: Context, key: String, on: Boolean) {
        file(c, game()).edit().putBoolean(key, on).putLong(key + AT, System.currentTimeMillis()).commit()
        SkewerLook.changed(c)
    }

    /** What the other process wrote since: when a menu opens, when the library comes back. */
    @Suppress("DEPRECATION")
    @JvmStatic fun read(c: Context) {
        val was = ROWS.map { on(c, it[0]) }
        (c.applicationContext ?: c).getSharedPreferences(if (game()) "skewer" else "skewer_game", Context.MODE_MULTI_PROCESS)
        if (ROWS.map { on(c, it[0]) } != was) SkewerLook.changed(c) else SkewerLook.loudness(c)
    }

    private const val AT = "_at"
}
