package dev.peanuts.ui

import android.app.Activity
import android.content.Intent
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.ui.Model
import app.hearth.skewer.ui.SkewerPages
import app.hearth.skewer.ui.Walk
import app.hearth.skewer.ui.setStill
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The controller's way through Peanuts' pages in Skewer's drawing, one test a class: Compose keeps to the first test's main thread. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
abstract class WalkBase {
    companion object { init { System.setProperty("robolectric.createActivityContexts", "true") } }
    protected val pictures = HashSet<String>()
    protected val wrong = ArrayList<String>()
    protected fun ready() {
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("0")
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        runCatching { shadowOf(app.getSystemService(android.app.AppOpsManager::class.java)).setMode(92, android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_ALLOWED) }
        shadowOf(app).setComponentNameAndServiceForBindService(android.content.ComponentName("a", "b"), android.os.Binder())
        app.getSharedPreferences("peanuts", 0).edit().putBoolean("setup_done", true).putString("game_dir", "/storage/emulated/0/Games").commit()
        // GitHub was asked today and there is nothing newer: else the start asks it, and the picture of System depends on when it answers
        SkewerLook.prefs(app).edit().putBoolean("animations", false).putLong("update_looked", System.currentTimeMillis()).commit()
        org.robolectric.shadows.ShadowChoreographer.setPaused(false); org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(20))   // as on a device: a frame, then a layout
        SkewerPages.app(app)
        setStill()
        Walk.keys()
    }
    protected fun name(n: String) = try { @Suppress("UNCHECKED_CAST") (Class.forName(n) as Class<Activity>) } catch (t: Throwable) { println("STATE PAGE $n missing"); null }
    protected fun failed(what: String, t: Throwable) = println("STATE FAILED $what: " + generateSequence(t) { it.cause }.joinToString(" <- ") { it.toString().replace("\n", " ").replace("<", "(").take(200) + " at " + it.stackTrace.filter { x -> "peanuts" in x.className || "skewer" in x.className }.take(6) })
    protected fun settings(vararg keys: String) {
        ready()
        val a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get()
        Walk.idle(600)
        for (k in keys) try {
            val open = { if (Model.page != "rows" || Model.rows?.key != k) { dev.peanuts.app.SkewerPort.settings(a); Walk.idle(300); SettingsPage.openKey(k); Walk.idle(900) } }
            open()
            val w = Walk("settings " + k, pictures); w.go(a, Regex("Light|Dark|AMOLED|Follow system|Show the tour|Run the setup again|Accent colour|Tour of Skewer|Setup again|Accent")) { open() }; wrong += w.wrong
        } catch (t: Throwable) { failed(k, t) }
        tell()
    }
    protected fun page(n: String, i: Intent? = null) {
        try {
            val c = Robolectric.buildActivity(name(n) ?: return, i)
            if (n.endsWith(".MiiEditor")) (c.get().javaClass.getDeclaredField("rng").apply { isAccessible = true }.get(c.get()) as java.util.Random).setSeed(7)   // the same new Mii each time
            val a = c.setup().get()
            Walk.idle(1200)
            val w = Walk(n.substringAfterLast('.') + if (i?.hasExtra("companions") == true) " companions" else "", pictures); w.go(a); wrong += w.wrong
            a.finish(); Walk.idle(200)
        } catch (t: Throwable) { failed(n, t) }
    }
    protected fun tell() { for (x in wrong) println("STATE BAD " + x.replace("<", "(")); assertTrue(wrong.joinToString("\n"), wrong.isEmpty()) }
}

class WalkSetupTest : WalkBase() {
    /** The first setup with a controller: after Next the button has the focus on the new page too, and one press of the D-pad leaves it; the focus stays where it went. */
    @Test fun walk() {
        ready()
        org.robolectric.RuntimeEnvironment.getApplication().getSharedPreferences("peanuts", 0).edit().putBoolean("setup_done", false).commit()
        val a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get()
        Walk.idle(1500)
        val l = app.hearth.skewer.ui.Layers.of(a)!!
        Walk.view = l.view
        fun key(c: Int, ms: Long = 60) { l.key(android.view.KeyEvent(0, c)); Walk.idle(20); l.key(android.view.KeyEvent(1, c)); Walk.idle(ms) }
        fun at() = app.hearth.skewer.ui.Focused.bounds
        assertTrue("the setup shows: ${l.place()}", l.place().startsWith("setup"))
        println("STATE SETUP 1 ${at()} has=${l.view.hasFocus()}")
        key(96, 1500); println("STATE SETUP 2 ${at()}")
        for (i in 0 until 4) key(20); println("STATE SETUP 2 low ${at()}")
        fun who() = app.hearth.skewer.ui.Focused.let { "${at()} who=${System.identityHashCode(it.who)} wanted=${System.identityHashCode(it.wanted)}" }
        key(96, 1200); println("STATE SETUP 3 ${at()}")   // the folders start on a card, the saves folder
        app.hearth.skewer.ui.Shots.put("walk-setup-3", l.view)
        for (i in 0 until 3) key(20)
        for (step in 4..5) {
            key(96, 160)
            // the button keeps the focus under the new page's requester: else the page asks for it on and on and pulls it back from the next press
            assertTrue("step $step: the page knows its button has the focus, ${who()}", app.hearth.skewer.ui.Focused.let { it.who === it.wanted })
            val next = at()!!
            key(19); val up = at()!!
            app.hearth.skewer.ui.Shots.put("walk-setup-$step", l.view)
            assertTrue("step $step: one press leaves the button, $next to $up", up.top < next.top - 20)
            Walk.idle(1200)
            org.junit.Assert.assertEquals("step $step: the focus stays there", up, at())
            for (i in 0 until 3) key(20)
        }
    }
}

class WalkLookTest : WalkBase() { @Test fun walk() = settings("hearth", "look", "library", "building") }
class WalkPlayTest : WalkBase() { @Test fun walk() = settings("graphics", "screens", "controls", "mods") }
/** A device with a second screen of its own: Settings has the rows for it. */
class WalkTwoTest : WalkBase() { @Test fun walk() { ready(); runCatching { org.robolectric.shadows.ShadowDisplayManager.addDisplay("w640dp-h560dp-land-hdpi") }.onFailure { println("STATE NOSECOND $it") }
    // a screen built into the device: Android tells it by a type that is not in its public API
    runCatching { val dm = org.robolectric.RuntimeEnvironment.getApplication().getSystemService(android.hardware.display.DisplayManager::class.java); val g = Class.forName("android.hardware.display.DisplayManagerGlobal").getMethod("getInstance").invoke(null)
        for (d in dm.displays) if (d.displayId != 0) { val i = g.javaClass.getMethod("getDisplayInfo", Int::class.javaPrimitiveType).invoke(g, d.displayId); i.javaClass.getField("type").setInt(i, 1); println("STATE DISPLAY ${d.displayId} type " + d.javaClass.getMethod("getType").invoke(d)) } }.onFailure { println("STATE NOTYPE $it") }
    println("STATE SECOND " + dev.peanuts.companion.Companion.hasSecondDisplay(Robolectric.buildActivity(Activity::class.java).setup().get())); settings("screens") } }
class WalkAppTest : WalkBase() { @Test fun walk() = settings("users", "app", "about") }
class WalkDeepTest : WalkBase() {
    @Test fun walk() {
        ready()
        page("dev.peanuts.controllers.ControllersActivity"); page("dev.peanuts.ui.DriverActivity"); page("dev.peanuts.ui.KitsPage"); page("dev.peanuts.ui.KitsPage", Intent().putExtra("companions", true))
        page("dev.peanuts.ui.ClearDataPage")
        GameCatalog.all(org.robolectric.RuntimeEnvironment.getApplication()).firstOrNull()?.let { page("dev.peanuts.ui.GameCatalogPage", Intent().putExtra("title_id", it.titleId).putExtra("id", it.titleId)) }
        page("dev.peanuts.mii.MiiActivity"); page("dev.peanuts.mii.MiiEditor"); page("dev.peanuts.users.PictureActivity")
        page("dev.peanuts.app.ReadinessActivity");   // sharing a mod needs one, and the pages with the on-screen controls' preview open only on a device
        tell()
    }
}
