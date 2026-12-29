package app.hearth.skewer

import android.content.Context

/** What the setup that runs now remembers beyond a restart, as after restoring a backup. All of it goes when the setup ends or starts anew. */
object SetupMarks {
    const val MATCH = "follow_hearth"
    const val LAYOUT = "hearth_buttons"
    const val CONFIRM = "confirm_b"

    /** The settings chosen by hand in this setup. A backup restored in it leaves them as they are; about one that was never touched the backup decides. */
    fun chosen(c: Context): Set<String> = SkewerLook.prefs(c).getStringSet("setup_chosen", null).orEmpty().toSet()
    fun choose(c: Context, vararg keys: String) { SkewerLook.prefs(c).edit().putStringSet("setup_chosen", chosen(c) + keys).commit() }

    /** The file name of the backup this setup restored. */
    fun restored(c: Context): String? = SkewerLook.prefs(c).getString("setup_restored", null)
    /** A backup was restored, and Skewer starts anew. [again]: 0 the first setup, 1 run again from Settings, 2 from the empty library. */
    fun restored(c: Context, name: String, again: Int) { SkewerLook.prefs(c).edit().putString("setup_restored", name).putInt("setup_again", again).commit() }
    /** Which setup goes on after that start, once. */
    @JvmStatic fun again(c: Context): Int = SkewerLook.prefs(c).run { getInt("setup_again", 0).also { if (it != 0) edit().remove("setup_again").commit() } }

    @JvmStatic fun end(c: Context) { SkewerLook.prefs(c).edit().remove("setup_chosen").remove("setup_restored").remove("setup_again").commit() }
}
