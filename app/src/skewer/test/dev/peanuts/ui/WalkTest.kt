package dev.peanuts.ui

import app.hearth.skewer.ui.SkewerTour as TheTour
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
    @get:org.junit.Rule(order = -1) val quick = app.hearth.skewer.ui.QuickClock()
    @get:org.junit.Rule(order = -1) val fresh = app.hearth.skewer.ui.FreshFrames()
    @org.junit.After fun still() { app.hearth.skewer.firelight.FireStill.test = null; app.hearth.skewer.firelight.FireAboutFit.cut = null }
    protected val pictures = HashSet<String>()
    protected val wrong = ArrayList<String>()
    protected open val small = false
    protected fun ready() {
        // every text of "About this setting" that the walk comes past has to fit its panel
        app.hearth.skewer.firelight.FireAboutFit.cut = { title, text -> val x = "About: \"$title\", ${text.length} letters, doesn\u2019t fit: $text"; synchronized(wrong) { if (x !in wrong) wrong += x } }
        app.hearth.skewer.firelight.FireStill.test = app.hearth.skewer.firelight.FireTestStill(null)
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
        Walk.fresh(); Walk.keys()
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
            val w = Walk("settings " + k, pictures, small); w.go(a, Regex("Light|Dark|AMOLED|Follow system|Show the tour|Run the setup again|Accent colour|Tour of Skewer|Setup again|Accent|Learn the confirm button")) { open() }; wrong += w.wrong
        } catch (t: Throwable) { failed(k, t) }
        tell()
    }
    protected fun page(n: String, i: Intent? = null) {
        try {
            val c = Robolectric.buildActivity(name(n) ?: return, i)
            if (n.endsWith(".MiiEditor")) (c.get().javaClass.getDeclaredField("rng").apply { isAccessible = true }.get(c.get()) as java.util.Random).setSeed(7)   // the same new Mii each time
            val a = c.setup().get()
            Walk.idle(1200)
            val w = Walk(n.substringAfterLast('.') + if (i?.hasExtra("companions") == true) " companions" else "", pictures, small); w.go(a); wrong += w.wrong
            a.finish(); Walk.idle(200)
        } catch (t: Throwable) { failed(n, t) }
    }
    protected fun tell() { for (x in wrong) println("STATE BAD " + x.replace("<", "(")); assertTrue(wrong.joinToString("\n"), wrong.isEmpty()) }
}

open class WalkSetupTest : WalkBase() {
    protected open val low = false
    protected open val pic = "walk-setup-"
    protected open fun controller() {}
    /** The first setup with a controller: after Next the button has the focus on the new page too, and one press of the D-pad leaves it; the focus stays where it went. */
    @Test fun walk() {
        ready(); controller()
        org.robolectric.RuntimeEnvironment.getApplication().getSharedPreferences("peanuts", 0).edit().putBoolean("setup_done", false).commit()
        val a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get()
        Walk.idle(1500)
        val l = app.hearth.skewer.ui.Layers.of(a)!!
        Walk.view = l.view
        fun key(c: Int, ms: Long = 60) { l.key(android.view.KeyEvent(0, c)); Walk.idle(20); l.key(android.view.KeyEvent(1, c)); Walk.idle(ms) }
        fun at() = app.hearth.skewer.ui.Focused.bounds
        assertTrue("the setup shows: ${l.place()}", l.place().startsWith("setup"))
        println("STATE SETUP 1 ${at()} has=${l.view.hasFocus()}")
        fun next(step: Int) { for (i in 0 until 8) key(20); if (step > 2 && at()!!.left < 440) key(22); key(96, 1200); println("STATE SETUP $step ${at()}") }
        fun who() = app.hearth.skewer.ui.Focused.let { "${at()} who=${System.identityHashCode(it.who)} wanted=${System.identityHashCode(it.wanted)}" }
        /** Down and up through a step: whatever gets the focus is in sight, and the button at the end stays above the bar. */
        fun through(step: Int) {
            for (k in List(9) { 20 } + List(9) { 19 }) { key(k, 300); val b = at()!!; assertTrue("step $step: in sight, $b of ${l.view.height}", b.height > 30 && b.top >= 0 && b.bottom <= l.view.height) }
        }
        /** Down from the step leads to the large buttons in the last line, from its left side and from its right, and up from them back to the step. */
        fun ends(step: Int) {
            for (side in listOf(21, 22)) {
                for (i in 0 until 9) key(19); key(side); for (i in 0 until 9) key(20, 120)
                val b = at()!!; assertTrue("step $step: down leads to the buttons, $b of ${l.view.height}", b.bottom > l.view.height * 0.95f && b.bottom <= l.view.height)
                key(19, 300); val up = at()!!; assertTrue("step $step: up leads back to the step, from $b to $up", up.bottom <= b.top + 1f)
                key(20, 300); assertTrue("step $step: and down to the buttons again, ${at()}", at()!!.bottom > l.view.height * 0.95f)
            }
        }
        if (low) through(1)
        ends(1)
        for (step in 2..5) {
            next(step)
            app.hearth.skewer.ui.Shots.put("$pic$step", l.view)
            if (low) { through(step); ends(step); continue }
            // the page knows its item has the focus: else it asks for it on and on and pulls it back from the next press
            assertTrue("step $step: the page knows what has the focus, ${who()}", app.hearth.skewer.ui.Focused.let { it.who === it.wanted })
            val first = at()!!
            key(20); val down = at()!!
            assertTrue("step $step: one press leaves it, $first to $down", down.top > first.top + 20)
            Walk.idle(1200)
            org.junit.Assert.assertEquals("step $step: the focus stays there", down, at())
            ends(step)
        }
    }
}

/** Where the first step of the setup starts: on what comes next, never on what is done. One class for each start: Compose keeps the first one's main thread. */
abstract class SetupStart : WalkBase() {
    @Suppress("UNCHECKED_CAST") private val used get() = app.hearth.skewer.firelight.FireController::class.java.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(app.hearth.skewer.firelight.FireController) as androidx.compose.runtime.MutableState<Boolean>
    protected fun pad(on: Boolean) { used.value = on; Walk.idle(800) }
    /** [pad]: a controller is there from the start, as on a handheld. */
    protected fun start(restored: Boolean, pad: Boolean): Activity {
        ready()
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        ctx.getSharedPreferences("peanuts", 0).edit().putBoolean("setup_done", false).commit()
        val hearth = java.io.File(ctx.cacheDir, "Hearth"); val file = "skewer-backup-20261226-180400.json"
        java.io.File(hearth, "Backups").mkdirs(); java.io.File(hearth, "Backups/$file").writeText("{\"app\":\"skewer\",\"format\":1,\"settings\":{}}")
        SkewerLook.prefs(ctx).edit().putBoolean("setup_runs", true).putString("hearth_folder", hearth.path).apply { if (restored) putString("setup_restored", file) }.commit()
        app.hearth.skewer.firelight.FireController.start(ctx); used.value = pad
        app.hearth.skewer.ui.RowsState.focused = ""
        val a = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup().get()
        val l = app.hearth.skewer.ui.Layers.of(a)!!
        Walk.view = l.view; Walk.idle(1500)
        assertTrue("the setup shows: ${l.place()}", l.place().startsWith("setup"))
        return a
    }
    protected fun on(what: String) {
        val f = app.hearth.skewer.ui.Focused
        org.junit.Assert.assertEquals("${f.bounds}", what, app.hearth.skewer.ui.RowsState.focused)
        assertTrue("$what: the page knows what has the focus, ${f.who} wanted ${f.wanted}", f.who != null && f.who === f.wanted)
    }
    @org.junit.After fun gone() { used.value = false }
}
/** After a restore: "Confirm button" while it is not learned, then "Next". */
class SetupStartRestoredTest : SetupStart() { @Test fun start() { val a = start(restored = true, pad = true); on("Confirm button"); SkewerLook.setPrinted(a, "A"); Walk.idle(800); on("Next") } }
/** After a restore without a controller: "Next". One that is noticed later brings the question. */
class SetupStartTouchTest : SetupStart() { @Test fun start() { start(restored = true, pad = false); on("Next"); pad(true); on("Confirm button") } }
/** A backup that was found comes before the confirm button. */
class SetupStartFoundTest : SetupStart() { @Test fun start() { start(restored = false, pad = true); on("Restore a backup") } }

/** On a 4:3 screen the buttons stand in the last line, and the setup has no hints: the first press on a controller leaves Next where it is, with the focus. */
@Config(sdk = [34], qualifiers = "w640dp-h480dp-land-hdpi")
class SetupStartSquareTest : SetupStart() {
    @Test fun start() {
        SkewerLook.setPrinted(org.robolectric.RuntimeEnvironment.getApplication(), "A")
        val a = start(restored = true, pad = false); on("Next")
        val v = app.hearth.skewer.ui.Layers.of(a)!!.view; val hints = { app.hearth.skewer.ui.Room.labels(v).filter { ", " in it } }
        val was = app.hearth.skewer.ui.Focused.bounds!!; assertTrue("in the last line: $was of ${v.height}", was.bottom > v.height * 0.95f); assertTrue("no hints yet: ${hints()}", hints().isEmpty())
        app.hearth.skewer.ui.Shots.put("setup-43-touch", v)
        pad(true); on("Next"); org.junit.Assert.assertEquals("Next stays where it is", was, app.hearth.skewer.ui.Focused.bounds); assertTrue("still no hints: ${hints()}", hints().isEmpty())
        app.hearth.skewer.ui.Shots.put("setup-43-pad", v)
    }
}

/** The same on a 4:3 screen with a controller: there too the buttons stand in the last line, and down and up lead there and back. */
@Config(sdk = [34], qualifiers = "w640dp-h480dp-land-hdpi")
class WalkSetupSquareTest : WalkSetupTest() {
    override val pic = "walk-setup-43-"
    override fun controller() { SkewerLook.controller(org.robolectric.RuntimeEnvironment.getApplication(), app.hearth.skewer.firelight.FireControllerMode.On.ordinal) }
}

/** The same on a low screen with Android's largest usual letters. */
@Config(sdk = [34], qualifiers = "w740dp-h360dp-land-hdpi")
class WalkSetupLowTest : WalkSetupTest() {
    override val low = true
    override val pic = "walk-setup-low-"
    @org.junit.Before fun letters() = org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
    @org.junit.After fun usual() = org.robolectric.RuntimeEnvironment.setFontScale(1f)
}

class WalkLookTest : WalkBase() { @Test fun walk() = settings("hearth", "look", "library", "building") }
class WalkPlayTest : WalkBase() { @Test fun walk() = settings("graphics", "screens", "controls", "mods") }
/** A device with a second screen of its own: Settings has the rows for it. */
open class WalkTwoTest : WalkBase() { @Test fun walk() { ready(); runCatching { org.robolectric.shadows.ShadowDisplayManager.addDisplay("w640dp-h560dp-land-hdpi") }.onFailure { println("STATE NOSECOND $it") }
    // a screen built into the device: Android tells it by a type that is not in its public API
    runCatching { val dm = org.robolectric.RuntimeEnvironment.getApplication().getSystemService(android.hardware.display.DisplayManager::class.java); val g = Class.forName("android.hardware.display.DisplayManagerGlobal").getMethod("getInstance").invoke(null)
        for (d in dm.displays) if (d.displayId != 0) { val i = g.javaClass.getMethod("getDisplayInfo", Int::class.javaPrimitiveType).invoke(g, d.displayId); i.javaClass.getField("type").setInt(i, 1); println("STATE DISPLAY ${d.displayId} type " + d.javaClass.getMethod("getType").invoke(d)) } }.onFailure { println("STATE NOTYPE $it") }
    println("STATE SECOND " + dev.peanuts.companion.Companion.hasSecondDisplay(Robolectric.buildActivity(Activity::class.java).setup().get())); settings("screens") } }
class WalkAppTest : WalkBase() { @Test fun walk() = settings("users", "app") }
open class WalkDeepTest : WalkBase() {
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

/** The same pages on the smallest screen: every window opens there with its buttons in full height, and what stands beside the rows fits. */
private const val SMALL = "w740dp-h360dp-land-hdpi"
@Config(sdk = [34], qualifiers = SMALL) class SmallLookTest : WalkBase() { override val small = true; @Test fun walk() = settings("hearth", "look", "library", "building") }
@Config(sdk = [34], qualifiers = SMALL) class SmallPlayTest : WalkBase() { override val small = true; @Test fun walk() = settings("graphics", "controls", "mods") }
@Config(sdk = [34], qualifiers = SMALL) class SmallAppTest : WalkBase() { override val small = true; @Test fun walk() = settings("users", "app") }
@Config(sdk = [34], qualifiers = SMALL) class SmallTwoTest : WalkTwoTest() { override val small = true }
@Config(sdk = [34], qualifiers = SMALL) class SmallDeepTest : WalkDeepTest() { override val small = true }

/** Skewer is closed in the middle of the tour, while its process lives on (a build runs): the next start has no tour, and the player's own view. */
class WalkTourClosedTest : WalkBase() {
    @Test fun closed() {
        ready(); val app = org.robolectric.RuntimeEnvironment.getApplication(); SkewerLook.view(app, 2)
        val c = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup(); Walk.idle(600)
        TheTour.at = 2; TheTour.on = true; Walk.idle(300)
        c.get().finish(); c.pause().stop().destroy(); Walk.idle(200)
        assertTrue("the tour is over with it", !TheTour.on)
        val again = Robolectric.buildActivity(name("dev.peanuts.app.MainActivity")!!).setup(); Walk.idle(600)
        assertTrue("and doesn't come again", !TheTour.on); org.junit.Assert.assertEquals(2, SkewerLook.view(again.get()))
        again.get().finish(); again.pause().stop().destroy()
    }
}
