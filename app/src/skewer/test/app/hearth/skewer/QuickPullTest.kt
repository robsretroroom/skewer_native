package app.hearth.skewer

import android.app.Activity
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The quick menu's handle, as the kit's fireQuickPull: past a third of the way or with a flick it closes, else it slides back; only by the edge, and a tap goes through. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-mdpi")
class QuickPullTest {
    @get:org.junit.Rule(order = -1) val quick = app.hearth.skewer.ui.QuickClock()
    @get:org.junit.Rule(order = -1) val fresh = app.hearth.skewer.ui.FreshFrames()
    private val a = Robolectric.buildActivity(Activity::class.java).setup().get()
    private var closed = 0; private var tapped = 0; private var inside = 0; private var said = ""
    private lateinit var sheet: View; private lateinit var pull: QuickPull

    private fun panel(upright: Boolean): FrameLayout {
        val p = object : FrameLayout(a) {
            override fun onInterceptTouchEvent(e: MotionEvent) = pull.intercept(e)
            override fun onTouchEvent(e: MotionEvent) = pull.touch(e)
        }
        p.addView(View(a).apply { setOnClickListener { tapped++ } }, FrameLayout.LayoutParams(-1, -1))
        sheet = View(a).apply { setOnClickListener { inside++ }; background = MenuSheet(a, upright) }
        p.addView(sheet, if (upright) FrameLayout.LayoutParams(-1, 500, android.view.Gravity.BOTTOM) else FrameLayout.LayoutParams(400, -1, android.view.Gravity.END))
        pull = QuickPull(p, sheet, upright) { closed++ }
        val w = if (upright) 400 else 800; val h = if (upright) 800 else 400
        p.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); p.layout(0, 0, w, h)
        a.setContentView(p, FrameLayout.LayoutParams(w, h)); shadowOf(android.os.Looper.getMainLooper()).idle()   // a click only comes in a window
        closed = 0; tapped = 0; inside = 0
        return p
    }
    /** From [x0],[y0] by [dx],[dy] in [ms], and up after a [rest] there. */
    private fun drag(p: FrameLayout, x0: Float, y0: Float, dx: Float, dy: Float, ms: Long = 600, rest: Long = 400) {
        val t0 = SystemClock.uptimeMillis(); val n = 20; val speed = android.view.VelocityTracker.obtain()
        fun send(what: Int, t: Long, f: Float) { MotionEvent.obtain(t0, t0 + t, what, x0 + dx * f, y0 + dy * f, 0).let { speed.addMovement(it); p.dispatchTouchEvent(it); it.recycle() } }
        send(MotionEvent.ACTION_DOWN, 0, 0f); for (i in 1..n) send(MotionEvent.ACTION_MOVE, ms * i / n, i / n.toFloat())
        for (i in 1..4) if (rest > 0) send(MotionEvent.ACTION_MOVE, ms + rest * i / 4, 1f)
        send(MotionEvent.ACTION_UP, ms + rest + 2, 1f); speed.computeCurrentVelocity(1000); said = "${speed.xVelocity} ${speed.yVelocity}, at ${sheet.translationX} ${sheet.translationY}, 600 dp are ${dev.peanuts.ingame.Look.dp(a, 600f)}"; shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms + rest + 600))   // the clock goes on past the last event
    }

    private fun pulls(upright: Boolean) {
        val p = panel(upright)
        val (x, y) = if (upright) 200f to 310f else 410f to 200f
        fun go(by: Float, ms: Long = 600, rest: Long = 400) = drag(p, x, y, if (upright) 0f else by, if (upright) by else 0f, ms, rest)
        val far = if (upright) 500f else 400f
        go(far * 0.28f); assertEquals("less than a third: it slides back", 0, closed); assertEquals(0f, if (upright) sheet.translationY else sheet.translationX, 0.5f); assertEquals(1f, p.getChildAt(0).alpha, 0.01f)
        go(far * 0.5f); assertEquals("past a third it closes", 1, closed)
        sheet.translationX = 0f; sheet.translationY = 0f
        go(far * 0.2f, 60, 0); assertEquals("a flick closes it: $said", 2, closed)
        sheet.translationX = 0f; sheet.translationY = 0f
        drag(p, if (upright) 200f else 620f, if (upright) 600f else 200f, if (upright) 0f else 150f, if (upright) 150f else 0f); assertEquals("not by the inside", 2, closed)
        assertEquals(0f, sheet.translationX + sheet.translationY, 0.1f)
        drag(p, x, y, if (upright) 150f else 0f, if (upright) 0f else 150f); assertEquals("not across", 2, closed); assertEquals(0f, sheet.translationX + sheet.translationY, 0.1f)
        inside = 0; tapped = 0
        drag(p, x, y, 0f, 0f, 60, 0); assertEquals("a tap goes through", 1, inside)
        drag(p, if (upright) 200f else 100f, if (upright) 100f else 200f, 0f, 0f, 60, 0); assertEquals("beside the menu too", 1, tapped); assertFalse(closed > 2); assertTrue(closed == 2)
    }
    @Test fun sideways() = pulls(false)
    @Test @Config(qualifiers = "w467dp-h830dp-port-mdpi") fun upright() = pulls(true)
}
