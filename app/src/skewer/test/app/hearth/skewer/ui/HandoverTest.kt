package app.hearth.skewer.ui

import android.content.Intent
import java.time.Duration
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The launcher's side of the handover: when the game is started, with what, and that the see-through screen always goes. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class HandoverTest {
    /** In place of Peanuts', which looks for a real game first. */
    class FrontendLaunch : android.app.Activity()
    private val hearth get() = Intent().putExtra("title", "Moonlit Harbor").putExtra("hearthMode", "dark").putExtra("hearthAccentBase", "#FFFFB454").putExtra("hearthVolume", "60")
    private fun pass(ms: Long) = repeat(20) { shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(ms / 20)) }
    private fun play(a: android.app.Activity) = Intent().setClassName(a, "dev.peanuts.app.GameActivity").putExtra("title_id", "0100000000010000").putExtra("name", "Other name")
    private fun started(a: android.app.Activity): Intent? { var i = shadowOf(a).nextStartedActivity; while (i != null && i.component?.className != "dev.peanuts.app.GameActivity") i = shadowOf(a).nextStartedActivity; return i }

    @Test fun goes() = try { all() } catch (e: Throwable) { println("STATE HANDOVER failed: $e at " + e.stackTrace.take(14).joinToString(" < ")); throw e }
    private fun all() {
        app.hearth.skewer.SkewerLook.prefs(Robolectric.buildActivity(android.app.Activity::class.java).get()).edit().putBoolean("animations", false).commit()   // else the picture asks for a frame every moment
        // covered by the game: gone
        val c = Robolectric.buildActivity(FrontendLaunch::class.java, hearth).setup()
        val a = c.get(); assertFalse("still there", a.isFinishing); started(a)
        assertTrue("from Hearth", Handover.open(a, Handover.sent(a, play(a)))); assertTrue(Handover.on(a))
        pass(600)
        val i = started(a); assertNotNull("the game was started", i); i!!
        assertEquals("Moonlit Harbor", i.getStringExtra("title")); assertEquals("dark", i.getStringExtra("hearthMode")); assertTrue(Handover.at(i) > 0)
        assertNull("once", started(a)); assertFalse(a.isFinishing)
        c.pause(); assertFalse("the game loads behind it", a.isFinishing)
        c.stop(); assertTrue("covered: gone", a.isFinishing)

        // the game went away before it showed
        val c2 = Robolectric.buildActivity(FrontendLaunch::class.java, hearth).setup(); val b = c2.get()
        assertTrue(Handover.open(b, play(b))); pass(600); c2.pause(); c2.resume(); assertTrue("back without a game: gone", b.isFinishing)

        // nothing ever opened
        val c3 = Robolectric.buildActivity(FrontendLaunch::class.java, hearth).setup(); val d = c3.get()
        assertTrue(Handover.open(d, play(d))); pass(600); assertFalse(d.isFinishing); pass(16_000); assertTrue("nothing opened: gone", d.isFinishing)

        // not from Hearth: Peanuts' own way
        val e = Robolectric.buildActivity(FrontendLaunch::class.java, Intent()).setup().get()
        assertFalse(Handover.open(e, play(e))); assertFalse(Handover.on(e)); assertNull(Handover.look(e.intent)); assertFalse(Handover.sent(e, play(e)).hasExtra("hearthMode"))
        println("STATE HANDOVER ok")
    }

    @Test fun sound() {
        val f = app.hearth.skewer.SkewerAnswer.make()
        assertEquals(0.42f, f.maxOf { kotlin.math.abs(it) }, 0.001f); assertTrue(f.size in 39_000..41_500)
    }

    @Test fun versions() {
        fun v(s: String) = Class.forName("dev.peanuts.app.UpdateCheck").getDeclaredMethod("tagVersion", String::class.java).apply { isAccessible = true }.invoke(null, s) as IntArray
        fun c(a: String, b: String) = Class.forName("dev.peanuts.app.UpdateCheck").getDeclaredMethod("compare", IntArray::class.java, IntArray::class.java).apply { isAccessible = true }.invoke(null, v(a), v(b)) as Int
        for ((a, b) in listOf("v0.2.3.11" to "v0.3.0-rc1", "v0.3.0-rc1" to "v0.3.0-rc2", "v0.3.0-rc9" to "v0.3.0-rc10", "v0.3.0-rc10" to "v0.3.0", "v0.3.0" to "v0.3.1-rc1")) assertTrue("$a below $b", c(a, b) < 0)
        assertEquals("build kits go by Peanuts", java.io.File("../VERSION").readText().trim(), dev.peanuts.app.BuildConfig.NX_KITS_APP)
        assertTrue(dev.peanuts.app.BuildConfig.VERSION_NAME.startsWith("0.3.0-rc"))
    }
}
