package dev.peanuts.app

import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Intent
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.ui.HomeScreen
import app.hearth.skewer.ui.Layer
import app.hearth.skewer.ui.Popups
import app.hearth.skewer.ui.Shots
import app.hearth.skewer.ui.Walk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Another game is started while one still runs: who runs, the question in the library and over the game, and what each answer does. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi", shadows = [NoNative::class])
class SwitchTest : Shots() {
    private val old = "0100ABCD00010000"; private val new = Game("0100EEEE00020000", "Ashen Crown", "/none", "/none")
    private fun runs(pid: Int?) {
        java.io.File(activity.filesDir, "skewer-running.txt").writeText(SkewerSwitch.write(4711, old, "Lanternfall"))
        shadowOf(activity.getSystemService(ActivityManager::class.java)).setProcesses(if (pid == null) emptyList() else listOf(ActivityManager.RunningAppProcessInfo("app.hearth.skewer:game", pid, arrayOf(activity.packageName))))
    }

    @Test fun who() {
        assertEquals("Lanternfall", SkewerSwitch.read(SkewerSwitch.write(7, old, "Lanternfall"))!!.name)
        assertNull(SkewerSwitch.read("")); assertNull(SkewerSwitch.read("x\n$old\nName"))
        runs(null); assertNull("its process is gone", SkewerSwitch.now(activity)); assertFalse(SkewerSwitch.asks(activity, new) { })
        runs(12); assertNull("that number is another game's", SkewerSwitch.now(activity))
        runs(4711); assertEquals(old, SkewerSwitch.now(activity)!!.id)
        assertFalse("the same game carries on", SkewerSwitch.asks(activity, Game(old, "Lanternfall", "/none", "/none")) { })
    }

    @Test fun library() {
        app.hearth.skewer.ui.setStill()
        SkewerLook.prefs(activity).edit().putBoolean("animations", false).commit()   // as every walk: the ember of the build breathes on and on, and this clock would never come to rest
        fill(); runs(4711); Walk.keys(); activity.setContentView(android.widget.FrameLayout(activity))
        val l = Layer(activity, { "home" }) { set -> HomeScreen(home, set) }
        l.attach(1); Walk.view = l.view; Walk.idle(600); l.view.requestFocusFromTouch(); Walk.idle(300)
        fun key(c: Int) { l.key(android.view.KeyEvent(0, c)); Walk.idle(20); l.key(android.view.KeyEvent(1, c)); Walk.idle(200) }
        var went = 0
        assertTrue(SkewerSwitch.asks(activity, new) { went++ }); Walk.idle(900)
        val p = Popups.top(activity)!!
        assertEquals("Lanternfall is still running", p.title); assertEquals("Cancel", p.first); assertEquals("Cancel", p.at)
        put("switch-library", l.view)
        key(97); assertNull("B leaves everything as it is", Popups.top(activity)); assertEquals(0, went)
        SkewerSwitch.asks(activity, new) { went++ }; Walk.idle(900); key(22); assertEquals("Start", Popups.top(activity)!!.at); key(96); Walk.idle(300)
        assertEquals("CLOSE is sent to the game", "app.hearth.skewer.CLOSE_GAME", shadowOf(activity.application).broadcastIntents.last().action)
        assertEquals("the new game waits for the old one", 0, went)
        runs(null); Walk.idle(300); assertEquals(1, went)
        Walk.view = null
    }

    /** What a start from Roost shows instead of the game is seen at once: the library, a message, a question. */
    @Test fun roost() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        fun said() = shadowOf(ctx).broadcastIntents.count { it.action == "app.hearth.roost.CARD_SHOWS" }
        val from = { Intent().putExtra("title", "Moonlit Harbor").putExtra("hearthMode", "dark").putExtra("hearthStart", "roost") }
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("0")
        val was = said()
        val a = Robolectric.buildActivity(FrontendLaunch::class.java, from().putExtra("game", "/none.nsp")).create().get(); settle(100)
        assertEquals("a start that cannot go on", was + 1, said()); assertTrue(a.isFinishing || org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog() != null)
        Robolectric.buildActivity(FrontendLaunch::class.java, from().apply { removeExtra("hearthStart") }.putExtra("game", "/none.nsp")).create(); settle(100)
        assertEquals("not for Hearth's own", was + 1, said())
        val g = Robolectric.buildActivity(GameActivity::class.java, Intent().putExtra("title_id", old).putExtra("name", "Lanternfall")).get()
        g.setTheme(R.style.Theme_Skewer_Game); dev.peanuts.ui.Themes.apply(g)
        val asked = from()
        assertTrue(SkewerSwitch.asked(g, Intent().putExtra("title_id", new.titleId).putExtra("name", "Moonlit Harbor").putExtra("skewer_ask", asked), { }, { })); settle()
        assertEquals("the question over the running game", was + 2, said()); assertTrue("and the start after it says nothing more", asked.getBooleanExtra("skewer_roost_said", false))
    }

    @Test fun hearth() {
        val a = Robolectric.buildActivity(GameActivity::class.java, Intent().putExtra("title_id", old).putExtra("name", "Lanternfall")).get()
        a.setTheme(R.style.Theme_Skewer_Game); dev.peanuts.ui.Themes.apply(a)
        val did = ArrayList<String>()
        val from = Intent().putExtra("title", "Moonlit Harbor").putExtra("hearthMode", "dark")
        assertFalse("not from Hearth", SkewerSwitch.asked(a, Intent().putExtra("title_id", new.titleId), { did += "hold" }, { did += "on" }))
        fun ask() = SkewerSwitch.asked(a, Intent().putExtra("title_id", new.titleId).putExtra("name", "Moonlit Harbor").putExtra("skewer_ask", from), { did += "hold" }, { did += "on" })
        assertTrue(ask()); settle()
        val d = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog()
        assertEquals(listOf("hold"), did)
        print("switch-hearth", d.window!!.decorView, 840, 330)
        d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick(); settle(100)
        assertEquals(listOf("hold", "on"), did); assertNull(shadowOf(a).nextStartedActivity)
        assertTrue(ask()); settle()
        org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        shadowOf(android.os.Looper.getMainLooper()).idle()
        val go = shadowOf(a).nextStartedActivity
        println("STATE GO $go ${go?.extras?.keySet()}"); assertEquals(FrontendLaunch::class.java.name, go.component!!.className); assertEquals("Moonlit Harbor", go.getStringExtra("title")); assertTrue(go.hasExtra("skewer_after"))
    }
}
