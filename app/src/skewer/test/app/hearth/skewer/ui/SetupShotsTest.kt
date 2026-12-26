package app.hearth.skewer.ui

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SetupShotsTest : Shots() {
    companion object { fun facts(ready: Boolean) = SetupFacts(true, ready, false, false, null, if (ready) listOf("/storage/emulated/0/Games") else emptyList(), if (ready) 14 else 0, null, false, {}, {}, {}, {}, {}, null, {}, {}, "about 4 hours", {}) }
    @Test fun welcome() = shot("setup-1") { SetupScreen(facts(false), {}, 0) }
    @Test fun console() = shot("setup-2") { SetupScreen(facts(true), {}, 1) }
    @Test fun feel() = shot("setup-3") { SetupScreen(facts(true), {}, 2) }
    @Test fun hearth() = shot("setup-4") { SetupScreen(facts(true), {}, 3) }
    @Test fun saves() {
        val l = listOf("Today, 14:02", "Yesterday, 22:10", "Yesterday, 21:26", "Tuesday, 19:48").mapIndexed { i, t -> SaveFacts("$i", t, if (i == 3) "Your own backup" else "Kept when the game saved", java.io.File("none"), i == 2, i != 3) }
        shot("saves") { SavesScreen(l, {}, { null }, {}, {}) }
        shot("saves-light", app.hearth.skewer.firelight.FireMode.Light) { SavesScreen(l, {}, { null }, {}, {}) }
    }
    /** After Next the same button has the focus on the new page: the first press of the D-pad goes on from there, and the focus stays where it went. */
    @Test fun firstPress() {
        org.robolectric.shadows.ShadowChoreographer.setPaused(false); org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(20))   // as on a device: frame after frame
        Walk.keys(); activity.setContentView(android.widget.FrameLayout(activity))
        val l = Layer(activity, { "setup" }) { set -> SetupScreen(facts(true), set, 2) }
        l.attach(1); Walk.view = l.view; Walk.idle(1200)
        println("STATE SETUP first ${Focused.bounds} touch=${l.view.isInTouchMode} has=${l.view.hasFocus()}"); put("setup-before", l.view)
        fun key(c: Int) { l.key(android.view.KeyEvent(0, c)); Walk.idle(20); l.key(android.view.KeyEvent(1, c)); Walk.idle(60) }
        key(96); Walk.idle(200)
        val next = Focused.bounds!!
        org.junit.Assert.assertSame("the button is known under the new page's name", Focused.wanted, Focused.who)
        println("STATE SETUP next=$next touch=${l.view.isInTouchMode} has=${l.view.hasFocus()}")
        key(19); val up = Focused.bounds!!
        println("STATE SETUP up=$up same=${Focused.wanted === Focused.who} keys=${Focused.keys}"); put("setup-press", l.view); repeat(4) { key(19); println("STATE SETUP then ${Focused.bounds}") }
        org.junit.Assert.assertTrue("one press leaves Next: $next $up", up.bottom < next.top)
        Walk.idle(800)
        org.junit.Assert.assertEquals("and the focus stays there", up, Focused.bounds)
        Walk.view = null
    }
    @Test fun done() = shot("setup-5") { SetupScreen(facts(true), {}, 4) }
}
