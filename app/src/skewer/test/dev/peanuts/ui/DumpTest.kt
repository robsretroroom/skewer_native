package dev.peanuts.ui

import android.app.Activity
import android.content.Intent
import android.view.ViewGroup
import app.hearth.skewer.ui.PageItem
import java.time.Duration
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Prints what Peanuts' own pages say (PAGE and ROW lines): the rows Skewer's words are laid over, so a row that is new or renamed after an update is seen at once. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class DumpTest {
    @get:org.junit.Rule(order = -1) val quick = app.hearth.skewer.ui.QuickClock()
    @get:org.junit.Rule(order = -1) val fresh = app.hearth.skewer.ui.FreshFrames()
    companion object { init { System.setProperty("robolectric.createActivityContexts", "true") } }
    @org.junit.Before fun storage() {
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("0")
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        runCatching { shadowOf(app.getSystemService(android.app.AppOpsManager::class.java)).setMode(92, android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_ALLOWED) }
        shadowOf(app).setComponentNameAndServiceForBindService(android.content.ComponentName("a", "b"), android.os.Binder())
        app.getSharedPreferences("peanuts", 0).edit().putBoolean("setup_done", true).putString("game_dir", "/storage/emulated/0/Games").commit()
    }
    private fun idle(ms: Long = 600) = shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    private fun say(page: String, l: List<PageItem>) = synchronized(System.out) {
        println("STATE PAGE $page ${l.size}")
        for (i in l) println("STATE ROW $page | ${listOf("HEAD", "ROW", "TEXT", "BUTTON", "SLIDER", "FIELD")[i.kind]} | ${i.title} | ${i.line} | ${i.on ?: ""} | ${if (i.opens) "opens" else ""} | ${i.view.javaClass.simpleName}")
    }
    private fun <T : Activity> page(name: String, c: Class<T>, i: Intent? = null) {
        try {
            val a = Robolectric.buildActivity(c, i).setup().get()
            idle(1500)
            say(name, SkewerMirror.read(a.findViewById<ViewGroup>(android.R.id.content), 0))
        } catch (t: Throwable) { println("STATE PAGE $name failed: " + generateSequence(t) { it.cause }.joinToString(" <- ") { it.toString().replace("\n", " ").take(200) + " at " + it.stackTrace.filter { x -> "peanuts" in x.className }.take(5) }) }
    }
    private fun named(n: String) = try { @Suppress("UNCHECKED_CAST") (Class.forName(n) as Class<Activity>) } catch (t: Throwable) { println("STATE PAGE $n missing $t"); null }

    @Test fun settings() {
        val c = named("dev.peanuts.app.MainActivity") ?: return
        try {
            val ctx = org.robolectric.RuntimeEnvironment.getApplication()
            ctx.getSharedPreferences("peanuts", 0).edit().putBoolean("setup_done", true).commit()
            val a = Robolectric.buildActivity(c).setup().get()
            idle()
            dev.peanuts.app.SkewerPort.settings(a)
            idle()
            for (k in listOf("library", "building", "graphics", "screens", "mods", "users", "hearth", "look", "controls", "app")) {
                SettingsPage.openKey(k); idle(900)
                app.hearth.skewer.ui.Model.rows?.let { say(k, it.read.get()) }
            }
        } catch (t: Throwable) { println("STATE PAGE settings failed: " + generateSequence(t) { it.cause }.joinToString(" <- ") { it.toString().replace("\n", " ").take(200) + " at " + it.stackTrace.filter { x -> "peanuts" in x.className }.take(8) }) }
    }
    @Test fun controllers() { named("dev.peanuts.controllers.ControllersActivity")?.let { page("controllers", it) } }
    @Test fun drivers() { page("drivers", DriverActivity::class.java) }
    @Test fun kits() { page("kits", KitsPage::class.java); page("companions", KitsPage::class.java, Intent().putExtra("companions", true)) }
    @Test fun clear() { page("clear", ClearDataPage::class.java) }
    @Test fun update() { page("update", UpdatePage::class.java) }
    @Test fun catalog() { page("catalog", GameCatalogPage::class.java) }
    @Test fun touch() { for (n in listOf("TouchPage", "TouchColors", "TouchSkins", "ReadinessActivity", "SelftestActivity")) named("dev.peanuts.app.$n")?.let { page(n, it) } }
    @Test fun people() { for (n in listOf("dev.peanuts.mii.MiiActivity", "dev.peanuts.mii.MiiEditor", "dev.peanuts.users.PictureActivity", "dev.peanuts.users.WhoPlaysActivity")) named(n)?.let { page(n.substringAfterLast('.'), it) } }
}
