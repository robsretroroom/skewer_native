package app.hearth.skewer.ui

import android.app.Activity
import android.view.ViewGroup

/** What Skewer shows for one of Peanuts' deeper screens: its rows, read from the hidden page (dev.peanuts.ui.SkewerMirror). */
internal object DeepPages {
    @Suppress("DEPRECATION")
    fun facts(a: Activity, name: String, under: ViewGroup) = RowsFacts("page", name, "", if (name == "DriverActivity" && a.intent?.hasExtra("title_id") == true) a.intent.getStringExtra("game_name").orEmpty() else "", emptyList(), {}, { a.onBackPressed() }, { downloads(dev.peanuts.ui.SkewerBridge.page(under)) })
}
