package dev.peanuts.ui

import android.view.View
import android.widget.FrameLayout
import app.hearth.skewer.ui.*
import dev.peanuts.update.Offer
import dev.peanuts.update.Updates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A download looks the same everywhere: Skewer's own update from Peanuts' real page, a kit, a driver, and what is no download. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class DownloadsTest : Shots() {
    private fun put(name: String, v: Any?) = Updates::class.java.getDeclaredField(name).apply { isAccessible = true }.set(null, v)
    private fun set(phase: Updates.Phase, done: Long) {
        put("offer", Offer("v0.3.0", "0.3.0", "New things", "Skewer.apk", "https://github.com/x", 62_000_000, "", "GitHub", null, false) { true })
        put("phase", phase); put("done", done); put("total", 62_000_000L)
    }
    private fun x(k: Int, t: String, l: String = "", f: PageItem.() -> Unit = {}) = PageItem(k, t, l, View(activity)).apply(f)

    private fun about() = arrayOf(x(PageItem.HEAD, "About"), x(PageItem.ROW, "About Skewer", "Version 0.3.0") { opens = true }, x(PageItem.ROW, "Source code", "github.com/robsretroroom/skewer_native") { opens = true })

    /** A kit asks for a version of Peanuts Native, so the one named as this app's is Peanuts' too; Skewer's own stands with Skewer's name. */
    @Test fun versions() {
        val peanuts = java.io.File("../VERSION").readText().trim()
        assertEquals(" This app is built on Peanuts Native $peanuts and does not have: movies.", KitFile.builtOn(listOf("movies")))
        assertEquals("skewer-" + dev.peanuts.app.BuildConfig.VERSION_NAME, dev.peanuts.app.BuildConfig.NX_PEANUTS_ID.removeSuffix("-dev"))
    }

    /** Settings, System: one row looks, says what there is and shows the download; its dialog starts on Update. */
    @Test fun update() {
        fun row(t: String, line: String = "", f: PageItem.() -> Unit = {}) = x(PageItem.ROW, t, line) { opens = true; f() }
        val l = listOf(x(PageItem.HEAD, "Updates"), row("Check for updates"), row("Check automatically") { on = true; opens = false }, row("Beta updates") { on = false; opens = false }, row("Changelog", "What is new in 0.3.0"),
            x(PageItem.HEAD, "Help"), row("Tour of Skewer"), row("Setup again"), row("Readiness check"), row("Answers", "Short ones, by topic"), *about())
        val tabs = listOf("look" to "Look and sound", "controls" to "Controls", "app" to "System")
        fun page(name: String) = shot(name) { RowsPage(RowsFacts("settings", "app", "System", "", tabs, {}, {}, { l })) {} }
        set(Updates.Phase.NONE, 0); put("offer", null)
        page("update-none")
        set(Updates.Phase.FOUND, 0)
        assertEquals("Version 0.3.0 is available", SkewerUpdate.now(activity).title)
        page("update-found")
        shot("update-dialog") { app.hearth.skewer.ui.Ground { UpdateCard(Popup(activity, { PopupFacts("", emptyList(), emptyList(), -1) }) {}, SkewerUpdate.now(activity), "New things\n\n- The first one.\n- The second one.\n- The third one.\n- One more.", {}, {}, {}) } }
        set(Updates.Phase.RUNNING, 32_240_000)
        assertEquals(0.52f, SkewerUpdate.now(activity).download!!.progress!!, 0.001f)
        page("update-runs")
        set(Updates.Phase.PAUSED, 32_240_000)
        org.junit.Assert.assertTrue(SkewerUpdate.now(activity).paused)
        set(Updates.Phase.NONE, 0); put("offer", null)
    }

    /** While it loads a press on the row only says so: no window, and no second download. */
    @Test fun pressWhileItLoads() {
        set(Updates.Phase.RUNNING, 32_240_000); app.hearth.skewer.ui.SkewerMessage.gone()
        val job = Updates::class.java.getDeclaredField("job").apply { isAccessible = true }; val was = job.get(null)
        repeat(3) { SkewerUpdate.press(activity); settle(200) }
        assertEquals("Still downloading, 52%", app.hearth.skewer.ui.SkewerMessage.says)
        assertEquals("it goes on", Updates.Phase.RUNNING, Updates.phase()); org.junit.Assert.assertSame("the same download", was, job.get(null)); org.junit.Assert.assertFalse((was as java.util.concurrent.atomic.AtomicBoolean).get())
        org.junit.Assert.assertNull("no window", app.hearth.skewer.ui.Popups.top(activity))
        app.hearth.skewer.ui.SkewerMessage.gone(); set(Updates.Phase.NONE, 0); put("offer", null)
    }

    /** Android first wants "Install apps" allowed: once it is, the update goes on by itself, in the running app and after Android ended it. */
    @Test fun goesOn() {
        val asked = ArrayList<String>(); val p = app.hearth.skewer.SkewerLook.prefs(activity); val before = Updates.before
        val front = Updates::class.java.getDeclaredField("FRONT").apply { isAccessible = true }.get(null) as android.app.Application.ActivityLifecycleCallbacks
        val may = org.robolectric.Shadows.shadowOf(activity.packageManager)
        try {
            Updates.before = java.util.function.Predicate { asked += "install"; false }
            set(Updates.Phase.FAILED, 62_000_000); put("failedIn", Updates.Phase.INSTALLING); put("problem", dev.peanuts.update.Problem(dev.peanuts.update.Problem.Why.NOT_ALLOWED, ""))
            val went = Updates::class.java.getDeclaredField("askedPermission").apply { isAccessible = true }; went.set(null, true)
            may.setCanRequestPackageInstalls(false); front.onActivityResumed(activity); assertEquals("not allowed yet", emptyList<String>(), asked)
            may.setCanRequestPackageInstalls(true); went.set(null, true); front.onActivityResumed(activity); assertEquals("allowed: it goes on", listOf("install"), asked)
            // after Android ended the app: the start looks again, also when it looked today, and what is downloaded is installed
            asked.clear(); p.edit().clear().putLong("update_looked", System.currentTimeMillis()).commit(); set(Updates.Phase.NONE, 0)
            org.junit.Assert.assertFalse("nothing waits", SkewerUpdate.start(activity)); Updates.before = java.util.function.Predicate { asked += "install"; false }
            p.edit().putLong("update_waits", System.currentTimeMillis()).commit(); org.junit.Assert.assertTrue("the update waits", SkewerUpdate.start(activity))
            set(Updates.Phase.READY, 62_000_000); SkewerUpdate.ready(activity); assertEquals(listOf("install"), asked)
            SkewerUpdate.ready(activity); assertEquals("once", listOf("install"), asked)
        } finally { Updates.before = before; p.edit().clear().commit(); set(Updates.Phase.NONE, 0); put("offer", null); put("failedIn", Updates.Phase.NONE); put("problem", null) }
    }

    @Test fun others() {
        val kit = downloads(listOf(x(PageItem.TEXT, "Echo Harbor, build kit 1.3"), x(PageItem.TEXT, "Downloading, 2 MB of 5 MB"), x(PageItem.PROGRESS, "") { at = 0.4f })).single()
        assertEquals("Echo Harbor, build kit 1.3", kit.title); assertEquals("Downloading, 2 MB of 5 MB", kit.line)
        val many = listOf(x(PageItem.TEXT, "3 of 12 kits"), x(PageItem.PROGRESS, "") { at = 0.25f })
        assertEquals("kits that are counted stay as they are", many.map { it.title }, downloads(many).map { it.title })
        val v = View(activity)
        val l = listOf(PageItem(PageItem.ROW, "1.3", "Downloading, 2 MB of 5 MB", v).apply { loads = 0.4f }, PageItem(PageItem.ROW, "1.4", "Downloading", v).apply { loads = -1f }, PageItem(PageItem.ROW, "1.2", "From 12 December", v).apply { value = "Get" }, kit)
        shot("downloads-rows") { DeepPage(RowsFacts("popup", app.hearth.skewer.ui.VERSIONS, app.hearth.skewer.ui.VERSIONS, "", emptyList(), {}, {}, { l }), {}) }
    }
}
