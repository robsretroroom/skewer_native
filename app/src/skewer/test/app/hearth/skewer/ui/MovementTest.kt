package app.hearth.skewer.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireControllerMode
import app.hearth.skewer.firelight.FireMotion
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the tests of the movement look at: a picture of this very moment, and what two of them have in common. */
abstract class Moves : Shots() {
    protected var w = 1245; protected var h = 700
    protected val one get() = 1.5f * app.hearth.skewer.SkewerScale.of(activity)
    protected fun pic(v: View): Bitmap = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }
    /** The next frames: what was pressed is there, and hardly anything has moved yet. */
    protected fun first(v: View) { repeat(2) { settle(8); pic(v) } }
    /** How many pixels of a hundred aren't the same between these heights. */
    protected fun off(a: Bitmap, b: Bitmap, top: Int = 0, bottom: Int = a.height): Float {
        var n = 0; var all = 0
        val p = IntArray(a.width); val q = IntArray(a.width)
        for (y in top until bottom step 3) { a.getPixels(p, 0, p.size, 0, y, p.size, 1); b.getPixels(q, 0, q.size, 0, y, q.size, 1); for (x in p.indices step 3) { all++; if (far(p[x], q[x], 16) || far(p[x], q[x], 8) || far(p[x], q[x], 0)) n++ } }
        return n * 100f / all
    }
    private fun far(p: Int, q: Int, at: Int) = kotlin.math.abs((p shr at and 255) - (q shr at and 255)) > 6
    /** Anything of what lies below Skewer's page (bright green here). */
    protected fun green(b: Bitmap): Int { var n = 0; for (y in 0 until b.height step 3) for (x in 0 until b.width step 3) b.getPixel(x, y).let { p -> if ((p shr 8 and 255) > 90 && (p shr 16 and 255) < 60 && (p and 255) < 60) n++ }; return n }
    protected val bar get() = h - (56 * one).toInt()
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class MovementTest : Moves() {
    private var keys = Keys()
    @Before fun pad() { keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal) }
    @After fun clean() { FireMotion.test = null; Popups.open.clear(); SkewerMessage.gone(); HomeState.options = null; HomeState.start = false; HomeState.search = false; SkewerLook.prefs(activity).edit().clear().commit() }

    /** Which page lies above which. */
    @Test fun theWayBack() {
        val t = Trail()
        assertTrue("nothing yet", t.to("").still); val home = t.to("home"); assertTrue("the app's first page doesn't move", home.still); assertEquals(0, home.depth)
        val game = t.to("game a"); assertTrue(game.depth > home.depth && !game.still); val part = t.to("rows area"); assertTrue(part.depth > game.depth); assertEquals("the same while it stays", part.depth, t.to("rows area").depth)
        assertEquals("gone back to", game.depth, t.to("game a").depth); val builds = t.to("builds"); assertTrue(builds.depth > game.depth); assertEquals("several closed at once", 0, t.to("home").depth)
        // the page of a part, opened right from the library: back leads to the game's page, which wasn't there before
        val right = t.to("rows area"); t.back(); val below = t.to("game a"); assertTrue("${right.depth} ${below.depth}", below.depth < right.depth && below.depth > 0); assertTrue("deeper again", t.to("rows area").depth > below.depth); assertEquals(0, t.to("home").depth)
        val setup = t.to("setup"); assertTrue("the setup keeps its own", setup.still); assertTrue(t.to("home").still); assertFalse(t.to("settings").still)
    }

    /** Forward from the right, back from the left, at the same depth only a fade; the bar stands still, and nothing of what lies below shows. Every shape. */
    private fun pages(form: String, w: Int, h: Int) {
        this.w = w; this.h = h; fill(); SkewerLook.view(activity, 1); var at by mutableStateOf("home"); var deep by mutableStateOf(0)
        shot("moving-pages-$form", w = w, h = h, keep = false, moves = true, look = { v ->
            val home = pic(v); assertEquals("no movement at the start", 0, green(home))
            fun go(to: String, depth: Int): Triple<Bitmap, Bitmap, Bitmap> {
                val before = pic(v); at = to; deep = depth; first(v); val a = pic(v); settle(56); val m = pic(v); settle(260); val e = pic(v)
                for ((n, b) in listOf("first" to a, "middle" to m, "end" to e)) { assertEquals("$form, $to, $n: nothing shows through", 0, green(b)); assertTrue("$form, $to, $n: the bar stands still: ${off(b, e, bar + 4)}", off(b, e, bar + 4) < 1.5f) }
                assertTrue("$form, $to: it moves: ${off(m, e, 0, bar)}, first ${off(a, e, 0, bar)}, before ${off(before, e, 0, bar)}", off(m, e, 0, bar) > 1f); assertTrue("first less than later", off(a, e, 0, bar) >= off(m, e, 0, bar) - 1f)
                return Triple(a, m, e)
            }
            // where the back button's or the first tab's left edge is: how far the page is from its place
            val (_, m1, game) = go("game", 1); Shots.bitmap("moving-page-$form", m1); assertTrue("from the right", shifted(m1, game) > 0)
            val (_, m2, back) = go("home", 0); assertTrue("from the left", shifted(m2, back) < 0); assertTrue("as it was: ${off(home, back)}", off(home, back) < 1f)
            val (_, m3, same) = go("other", 0); assertEquals("only a fade", 0, shifted(m3, same))
        }) { Box(Modifier.fillMaxSize().background(Color.Green)) { Pages(Spot(at, deep)) { when (at) { "home" -> HomeScreen(home) {}; "game" -> GameScreen(GameShotsTest.facts("Lanternfall")) {}; else -> GameScreen(GameShotsTest.facts("Night Ferry")) {} } } } }
    }
    /** By how many pixels [a] is drawn to the right of its place in [e]: the shift at which their edges agree best. */
    private fun shifted(a: Bitmap, e: Bitmap): Int {
        fun edges(b: Bitmap): Array<FloatArray> = Array((bar - 20) / 6) { r -> FloatArray(b.width - 1) { x -> val y = 10 + r * 6; (b.getPixel(x + 1, y) shr 8 and 255) - (b.getPixel(x, y) shr 8 and 255).toFloat() } }
        val p = edges(a); val q = edges(e)
        return (-36..36).maxBy { s -> var sum = 0.0; for (r in p.indices) for (x in 40 until p[r].size - 40) sum += p[r][x] * q[r][x - s]; sum - kotlin.math.abs(s) * 0.001 }
    }
    @Test fun wide() = pages("wide", 1245, 700)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classic() = pages("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() = pages("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sideways() = pages("low", 1170, 540)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun upright() = pages("up", 616, 1245)

    /** The Start menu and the menu on X: the focus, the hints and every button from the first picture on; in the middle it is smaller; closing it is gone at once, only its picture still goes. */
    @Test fun menus() {
        fill(); HomeState.at = "Copper Tides"
        shot("moving-menus", keep = false, moves = true, look = { v ->
            val page = pic(v); val hints = Room.labels(v).filter { ", " in it }.toSet()
            for (x in listOf(false, true)) {
                val press = { (if (x) keys.x else keys.start)!!.invoke() }; val open = { HomeState.options != null || HomeState.start }; val name = if (x) "X" else "Start"
                press(); first(v); assertTrue("$name: every hint is there at once", Room.labels(v).filter { ", " in it }.toSet().containsAll(hints)); val a = pic(v)
                settle(48); val m = pic(v); assertTrue("$name: the focus is in it", Room.texts(v).any { it == if (x) "Play" else "Settings" } && Focused.who === Focused.wanted); Shots.bitmap("moving-menu-${name.lowercase()}", m)
                settle(260); val e = pic(v); assertTrue("$name grows: ${off(a, e)} ${off(m, e)}", off(a, e) > off(m, e) && off(m, e) > 1f)
                // B: gone at once, as the focus and the buttons; its picture shrinks
                FireMotion.test = { r -> Bitmap.createBitmap(e, r.left.toInt().coerceAtLeast(0), r.top.toInt().coerceAtLeast(0), r.width.toInt().coerceAtMost(e.width - r.left.toInt()), r.height.toInt().coerceAtMost(e.height - r.top.toInt())).asImageBitmap() }
                keys.b!!.invoke(); assertFalse(open()); first(v); assertFalse("$name has gone for the reader", (if (x) "Mods and cheats" else "Look for new games") in Room.texts(v)); val g = pic(v); settle(260)
                assertTrue("$name: its picture still goes: ${off(g, page)}", off(g, page) > 1f); assertTrue("and is gone: ${off(pic(v), page)}", off(pic(v), page) < 1f); FireMotion.test = null
                // B in the middle, and three quick presses do what three slow ones do
                press(); settle(40); pic(v); keys.b!!.invoke(); assertFalse("$name, B in the middle", open()); settle(260); pic(v)
                repeat(3) { press(); settle(16); pic(v) }; assertTrue("$name, three presses", open()); settle(260); assertTrue("as opened slowly: ${off(pic(v), e)}", off(pic(v), e) < 1f); keys.b!!.invoke(); settle(260); pic(v)
            }
        }) { Box { HomeScreen(home) { keys = it } } }
    }

    /** A window grows a little, with its own hints from the first picture on; the page stays dimmed when one follows another; a message rises and fades. */
    @Test fun windowsAndMessages() {
        fill(); HomeState.at = "Copper Tides"; var pressed = ""
        fun ask(title: String) = window(activity, title, "It says something.", "Yes", "No", false) { pressed = title }
        shot("moving-windows", keep = false, moves = true, look = { v ->
            val page = pic(v); ask("One"); first(v); assertTrue("${Room.labels(v)}", Room.labels(v).containsAll(listOf("A, Select", "B, Back"))); val a = pic(v); settle(36); val m = pic(v); Shots.bitmap("moving-window", m); settle(260); val e = pic(v)
            assertTrue("${off(a, e)} ${off(m, e)}", off(a, e) > off(m, e) && off(m, e) > 1f)
            // one after another: in no picture the page is light again
            val corner = { b: Bitmap -> b.getPixel(b.width / 2, 24) shr 8 and 255 }; val dim = corner(e)
            Popups.closed(Popups.top(activity)!!); ask("Two"); repeat(6) { settle(16); assertTrue("dimmed all the time", kotlin.math.abs(corner(pic(v)) - dim) <= 3) }
            // a press in the middle counts, and B in the middle too
            Popups.back(Popups.top(activity)!!); ask("Three"); settle(30); pic(v); Popups.top(activity)!!.read.get().buttons.last().run.run(); assertEquals("Three", pressed); assertNull(Popups.top(activity))
            ask("Four"); settle(30); pic(v); Popups.back(Popups.top(activity)!!); assertNull(Popups.top(activity)); settle(260); assertTrue("the page: ${off(pic(v), page)}", off(pic(v), page) < 1f)
            SkewerMessage.show("Saved", 3000); first(v); val m1 = pic(v); settle(40); val m2 = pic(v); settle(400); val m3 = pic(v); val low = (bar - 80 * one).toInt()
            assertTrue("${off(m1, m3, low, bar)} ${off(m2, m3, low, bar)}", off(m1, m3, low, bar) > off(m2, m3, low, bar) && off(m2, m3, low, bar) > 0f); assertTrue("Saved" in Room.texts(v))
            SkewerMessage.gone(); settle(40); val g = pic(v); settle(260); assertTrue("it fades", off(g, page, low, bar) > 0f && off(pic(v), page, low, bar) < 0.5f)
        }) { Box { Covered(activity) { HomeScreen(home) { keys = it } }; PopupHost(activity) {}; SkewerMessage.Host(this) } }
    }

    /** Without animations the first picture is the last one. */
    @Test fun withoutAnimations() {
        fill(); HomeState.at = "Copper Tides"; var at by mutableStateOf("home")
        shot("moving-not", keep = false, look = { v ->
            fun same(what: String, go: () -> Unit) { go(); repeat(4) { settle(4); pic(v) }; val a = pic(v); settle(260); assertTrue("$what: ${off(a, pic(v))}", off(a, pic(v)) < 0.3f) }
            same("Start") { keys.start!!.invoke() }; same("closed") { keys.b!!.invoke() }; same("X") { keys.x!!.invoke() }; same("closed") { keys.b!!.invoke() }
            same("a window") { window(activity, "One", "It says something.", "Yes", "No", false) {} }; same("closed") { Popups.back(Popups.top(activity)!!) }
            same("a message") { SkewerMessage.show("Saved", 3000) }; same("gone") { SkewerMessage.gone() }; same("a page") { at = "game" }
        }) { Box { Covered(activity) { Pages(Spot(at, if (at == "home") 0 else 1)) { if (at == "home") HomeScreen(home) { keys = it } else GameScreen(GameShotsTest.facts("Lanternfall")) {} } }; PopupHost(activity) {}; SkewerMessage.Host(this) } }
    }
}

/** A screen of Peanuts' with Skewer's over it, as the app has it: nothing of Peanuts' shows in any picture, a page in the host of the windows comes from the right and the one below from the left. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class OverPeanutsTest : Moves() {
    @After fun clean() { Popups.open.clear(); SkewerLook.prefs(activity).edit().clear().commit() }
    @Test fun nothingShowsThrough() {
        keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal); fill(); setStill()
        val frame = FrameLayout(activity); activity.setContentView(frame, FrameLayout.LayoutParams(w, h)); frame.addView(View(activity).apply { setBackgroundColor(0xFF00FF00.toInt()) })
        settle(50); val content = activity.findViewById<View>(android.R.id.content); w = content.width; h = content.height
        val l = Layer(activity, { "x" }, { Spot("x", 0) }, 1) { set -> GameScreen(GameShotsTest.facts("Lanternfall"), set) }
        l.attach(1); var least = 100f
        fun all(what: String, go: () -> Unit) {
            go(); val b = ArrayList<Bitmap>(); repeat(16) { settle(16); b += pic(content) }; settle(260); val end = pic(content)
            // before its first frame Compose has drawn nothing at all: that is no picture on a screen
            val drawn = b.dropWhile { l.view.childCount == 0 || off(it, end, bar + 4, h) > 50f }; assertTrue(what, drawn.isNotEmpty())
            drawn.forEachIndexed { i, x -> assertEquals("$what, picture $i: nothing of Peanuts' shows", 0, green(x)) }; least = minOf(least, off(drawn.first(), end, 0, bar))
            assertTrue("$what: it moved", drawn.any { off(it, end, 0, bar) > 1f })
        }
        all("its own screen") {}
        var p: Popup? = null
        all("a page over it") { p = Popup(activity, { PopupFacts("A page", listOf(PageItem(PageItem.ROW, "A row", "", View(activity))), emptyList(), -1) }) {}.also { it.page = { x, set -> RowsPage(RowsFacts("settings", "look", "Look and sound", "", listOf("look" to "Look and sound"), {}, {}, { x.read.get().items }), set) }; Popups.open(it) } }
        all("back from it") { Popups.closed(p!!) }
        all("back from another screen") { l.returned() }
        assertNotNull(Layers.of(activity))
    }
}
