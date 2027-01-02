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
abstract class HandoverBase {
    // without QuickClock: with it the second test here waits for ever for what the first one's threads still have to bring, and four tests are quick anyway
    /** In place of Peanuts', which looks for a real game first. */
    class FrontendLaunch : android.app.Activity()
    private val hearth get() = Intent().putExtra("title", "Moonlit Harbor").putExtra("hearthMode", "dark").putExtra("hearthAccentBase", "#FFFFB454").putExtra("hearthVolume", "60")
    private fun pass(ms: Long) = repeat(20) { shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(ms / 20)) }
    private fun play(a: android.app.Activity) = Intent().setClassName(a, "dev.peanuts.app.GameActivity").putExtra("title_id", "0100000000010000").putExtra("name", "Other name")
    private fun started(a: android.app.Activity): Intent? { var i = shadowOf(a).nextStartedActivity; while (i != null && i.component?.className != "dev.peanuts.app.GameActivity") i = shadowOf(a).nextStartedActivity; return i }

    protected fun goes() = try { all() } catch (e: Throwable) { println("STATE HANDOVER failed: $e at " + e.stackTrace.take(14).joinToString(" < ")); throw e }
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

    /** Roost hears it once, from the game's own screen once the card is drawn there, or when the start fails; never for a start from Hearth or from the library. */
    protected fun told() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        app.hearth.skewer.SkewerLook.prefs(ctx).edit().putBoolean("animations", false).commit()
        fun said() = shadowOf(ctx).broadcastIntents.filter { it.action == "app.hearth.roost.CARD_SHOWS" }
        var before = 0
        fun new(): Int { val n = said().size; return (n - before).also { before = n } }
        new()
        val from = hearth.putExtra("hearthStart", "roost")
        val a = Robolectric.buildActivity(FrontendLaunch::class.java, Intent(from)).setup().get(); started(a)
        assertTrue(Handover.open(a, Handover.sent(a, play(a))))
        var i: Intent? = null
        for (k in 0 until 60) { Thread.sleep(30); pass(20); i = started(a); if (i != null) break }
        pass(3000); assertEquals("not from the launcher's screen", 0, new())
        fun screen(start: Intent, more: Starting.() -> Unit = {}): Pair<android.app.Activity, Starting> {
            val g = Robolectric.buildActivity(GameScreen::class.java, start).setup().get()
            val s = Starting("Lanternfall").apply { from(g, null, 0, null, false); more() }
            g.setContentView(s.view(g)); return g to s
        }
        // Android never says that its change of the windows is over: 600 ms after the card is there at the latest, and not before
        val (g, s) = screen(i!!); pass(400); assertEquals("Android's change may still run", 0, new()); pass(600); assertEquals("from the game's screen", 1, new())
        val b = said().last(); assertEquals("app.hearth.roost", b.`package`); assertTrue("with nothing in it", b.extras == null || b.extras!!.isEmpty); assertNull(b.data)
        assertTrue("in the foreground", b.flags and Intent.FLAG_RECEIVER_FOREGROUND != 0)
        s.stopped = "It closed on its own."; pass(600); Handover.shows(g, g.intent); g.setContentView(Starting("Lanternfall").apply { from(g, null, 0, null, false) }.view(g)); pass(1000); assertEquals("once for each start", 0, new())
        screen(Handover.sent(a, play(a))) { stopped = "It closed on its own." }; pass(600); assertEquals("a start that failed before the card was drawn", 1, new())
        a.intent.let { x -> Handover.shows(a, x); assertEquals("a start that failed on the way", 1, new()); val late = Handover.sent(a, play(a)); screen(late); pass(1000); assertEquals("said already", 0, new()) }
        for (other in listOf(hearth, Intent(), Intent().putExtra("hearthStart", "roost"))) { val (o, x) = screen(Intent(other).putExtra("title_id", "0100000000010000").putExtra("skewer_handover_at", 1L)); pass(1000); x.stopped = "It closed."; pass(300); Handover.shows(o, o.intent) }
        assertEquals("not for Hearth or the library", 0, new())
    }

    /** Roost's card goes when Android's own change of the windows is over, and never later than the game shows. */
    protected fun settled() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        app.hearth.skewer.SkewerLook.prefs(ctx).edit().putBoolean("animations", false).commit()
        fun said() = shadowOf(ctx).broadcastIntents.count { it.action == "app.hearth.roost.CARD_SHOWS" }
        fun screen(early: Boolean = false): Pair<android.app.Activity, Starting> {
            val g = Robolectric.buildActivity(GameScreen::class.java, Intent(hearth).putExtra("hearthStart", "roost").putExtra("skewer_handover_at", 1L)).setup().get()
            if (early) Handover.entered(g)
            val s = Starting("Lanternfall").apply { from(g, null, 0, null, false) }
            g.setContentView(s.view(g)); return g to s
        }
        var before = said()
        val (g, _) = screen(); pass(300); assertEquals("the change runs", before, said())
        Handover.entered(g); assertEquals("it is over", before + 1, said()); pass(1000); assertEquals("once", before + 1, said())
        before = said(); val (_, s) = screen(); pass(300); assertEquals(before, said())
        assertEquals(app.hearth.skewer.firelight.FireGameCardSpec.FADE_MS, s.fade(500)); assertEquals("before the card fades", before + 1, said())
        before = said(); screen(early = true); pass(300); assertEquals("it was over before the card came", before + 1, said())
    }
    class GameScreen : android.app.Activity()

    /** Hearth starts a game for Roost: its card comes up with the pictures, the game gets them with its start, and no sound is made. */
    protected fun roost() {
        app.hearth.skewer.SkewerLook.prefs(Robolectric.buildActivity(android.app.Activity::class.java).get()).edit().putBoolean("animations", false).commit()
        fun png(w: Int, h: Int, color: Int) = java.io.ByteArrayOutputStream().also { o -> android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(color) }.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o) }.toByteArray()
        val cover = android.net.Uri.parse("content://app.hearth.home.art/cover"); val art = android.net.Uri.parse("content://app.hearth.home.art/art"); val gone = android.net.Uri.parse("content://app.hearth.home.art/gone")
        val pal = Handover.look(hearth)!!.pal
        val files = org.robolectric.RuntimeEnvironment.getApplication().contentResolver
        fun ready() { shadowOf(files).registerInputStreamSupplier(cover) { png(600, 900, 0xFF884422.toInt()).inputStream() }; shadowOf(files).registerInputStreamSupplier(art) { png(1920, 1080, 0xFF224488.toInt()).inputStream() }; shadowOf(files).registerInputStreamSupplier(gone) { throw SecurityException("not for you") } }
        ready()
        fun blue(r: FromRoost) = r.glow!!.getPixel(32, 18).let { android.graphics.Color.blue(it) > android.graphics.Color.red(it) }
        FromRoost.load(files, cover, art, 300, pal).let { assertEquals("read small", 300, it.cover!!.width); assertTrue("the glow is the artwork's", blue(it)) }
        FromRoost.load(files, cover, null, 300, pal).let { assertNotNull(it.cover); assertFalse("the glow is the cover's", blue(it)) }
        FromRoost.load(files, null, null, 300, pal).let { assertNull(it.cover); assertNull(it.glow) }
        FromRoost.load(files, gone, gone, 300, pal).let { assertNull(it.cover); assertNull(it.glow) }
        val from = hearth.putExtra("hearthStart", "roost")
        assertEquals(cover, Handover.address(Intent(from).putExtra("hearthCover", cover), true)); assertEquals("also as text", art, Handover.address(Intent(from).putExtra("hearthArt", art.toString()), false))
        for (bad in listOf("file:///data/x.png", "https://example.org/x.png", "/sdcard/x.png", "content:", "")) assertNull(bad, Handover.address(Intent(from).putExtra("hearthCover", bad), true))
        assertTrue(Handover.roost(from)); assertFalse("Hearth's own start", Handover.roost(hearth)); assertFalse("not from Hearth", Handover.roost(Intent().putExtra("hearthStart", "roost")))

        val c = Robolectric.buildActivity(FrontendLaunch::class.java, Intent(from).putExtra("hearthCover", cover).putExtra("hearthArt", art)).setup(); val a = c.get(); started(a)
        assertTrue(Handover.open(a, Handover.sent(a, play(a))))
        var i: Intent? = null
        for (k in 0 until 60) { Thread.sleep(30); pass(20); i = started(a); if (i != null) break }
        assertNotNull("the game was started", i); assertEquals("roost", i!!.getStringExtra("hearthStart")); assertTrue(Handover.at(i) > 0)
        val got = FromRoost.given(i)!!; assertNotNull("the game has the cover at once", got.cover); assertTrue(blue(got)); assertNull("not of a normal start", FromRoost.given(hearth))
        c.pause(); c.stop(); assertTrue("covered: gone", a.isFinishing)
        // nothing can be read: the game starts all the same
        val d = Robolectric.buildActivity(FrontendLaunch::class.java, Intent(from).putExtra("hearthCover", gone)).setup().get(); started(d)
        assertTrue(Handover.open(d, Handover.sent(d, play(d)))); i = null
        for (k in 0 until 60) { Thread.sleep(30); pass(20); i = started(d); if (i != null) break }
        assertNotNull("started without a picture", i); assertNull(FromRoost.given(i)!!.cover)
    }

    protected fun sound() {
        val f = app.hearth.skewer.SkewerAnswer.make()
        assertEquals(0.42f, f.maxOf { kotlin.math.abs(it) }, 0.001f); assertTrue(f.size in 39_000..41_500)
    }

    protected fun versions() {
        fun v(s: String) = Class.forName("dev.peanuts.app.UpdateCheck").getDeclaredMethod("tagVersion", String::class.java).apply { isAccessible = true }.invoke(null, s) as IntArray
        fun c(a: String, b: String) = Class.forName("dev.peanuts.app.UpdateCheck").getDeclaredMethod("compare", IntArray::class.java, IntArray::class.java).apply { isAccessible = true }.invoke(null, v(a), v(b)) as Int
        for ((a, b) in listOf("v0.2.3.11" to "v0.3.0-rc1", "v0.3.0-rc1" to "v0.3.0-rc2", "v0.3.0-rc9" to "v0.3.0-rc10", "v0.3.0-rc10" to "v0.3.0", "v0.3.0" to "v0.3.1-rc1")) assertTrue("$a below $b", c(a, b) < 0)
        assertEquals("build kits go by Peanuts", java.io.File("../VERSION").readText().trim(), dev.peanuts.app.BuildConfig.NX_KITS_APP)
        assertTrue(dev.peanuts.app.BuildConfig.VERSION_NAME.startsWith("0.3.0-rc"))
    }
}
// One class for each start with a picture: Compose keeps the first test's main thread, and a frame that still waits as a test ends never comes, so the next one in the same class stands still
class HandoverTest : HandoverBase() { @Test fun start() = goes(); @Test fun sounds() = sound(); @Test fun numbers() = versions() }
class HandoverToldTest : HandoverBase() { @Test fun tells() = told() }
class HandoverSettledTest : HandoverBase() { @Test fun settles() = settled() }
class HandoverRoostTest : HandoverBase() { @Test fun fromRoost() = roost() }
