package dev.peanuts.overlay

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.util.Base64
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.hearth.skewer.FireHud
import app.hearth.skewer.SkewerSplashPicture
import app.hearth.skewer.SplashOwner
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.firelight.firePal
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws Skewer's splash, overlay and icon with the app's own code and prints them into the log (SHOT lines, a JPEG in base64), so they can be looked at. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SkewerShotsTest {
    @get:org.junit.Rule(order = -1) val quick = app.hearth.skewer.ui.QuickClock()
    @get:org.junit.Rule(order = -1) val fresh = app.hearth.skewer.ui.FreshFrames()
    private val activity: Activity by lazy { Robolectric.buildActivity(Activity::class.java).setup().get() }

    private fun shot(name: String, v: View, w: Int, h: Int) {
        v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
        v.layout(0, 0, w, h)
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(b))
        assertTrue("$name is empty", (0 until w step 7).any { x -> (0 until h step 7).any { y -> b.getPixel(x, y) != b.getPixel(0, 0) } })
        val o = ByteArrayOutputStream()
        b.compress(Bitmap.CompressFormat.JPEG, 82, o)
        Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP).chunked(3000).forEachIndexed { i, s -> println("SHOT $name $i $s") }
    }

    @Test fun splash() {
        var t by mutableFloatStateOf(0f)
        val owner = SplashOwner()
        val v = ComposeView(activity)
        v.setViewTreeLifecycleOwner(owner)
        v.setViewTreeSavedStateRegistryOwner(owner)
        v.setContent { SkewerSplashPicture(app.hearth.skewer.SkewerLook.pal, t, 2) }
        activity.setContentView(v, FrameLayout.LayoutParams(1245, 700))
        for (at in listOf(9f, 17f, 43.5f, 57.2f, 80f)) {
            t = at
            shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200))
            shot("splash-${at.toInt()}", v, 1245, 700)
        }
    }

    private fun line(vararg parts: Pair<String, Any?>): SpannableStringBuilder {
        val s = SpannableStringBuilder()
        for ((text, span) in parts) {
            val a = s.length
            s.append(text)
            if (span != null) s.setSpan(span, a, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return s
    }

    private fun block(text: CharSequence, radius: Float) = TextView(activity).apply {
        setText(text)
        textSize = 24f   // twice the size on the device (12 sp)
        setTextColor(FireHud.TEXT)
        setPadding(9, 3, 9, 3)
        background = PillBg(radius)
    }

    private fun frames(slow: Boolean) = FloatArray(48) { if (slow && it % 3 == 0) 30f else if (it == 20) 28f else 16.6f + (it % 3) * 0.2f }

    /** The overlay in the accent; its warnings are yellow and red with every one. */
    @Test fun overlay() {
        val p = app.hearth.skewer.SkewerLook.prefs(activity)
        for ((mode, accent) in listOf("dark" to "Amber", "dark" to "Mint", "light" to "Blue", "dark" to "Flare", "amoled" to "Red")) {
            p.edit().putBoolean("follow_hearth", false).putString("mode", mode).putString("accent", accent).commit()
            app.hearth.skewer.SkewerMenuLook.load(activity)
            org.junit.Assert.assertEquals("the accent", app.hearth.skewer.SkewerLook.hudPal(activity).accent.toArgb(), FireHud.EMBER)
            org.junit.Assert.assertEquals(listOf(FireHud.TEXT, 0xFFFFC107.toInt(), 0xFFF44336.toInt()), (0..2).map { FireHud.level(it) })
            assertTrue("dark over the game", Color.luminance(FireHud.SOLID) < 0.05f)
            draw(if (accent == "Amber") "" else "-" + accent.lowercase())
        }
        p.edit().clear().commit(); app.hearth.skewer.SkewerMenuLook.load(activity)
    }
    private fun draw(which: String) {
        val g = "\u2002"
        val good = FrameStats.placeholder(frames(false), 28, 20, 16.7f)
        val slow = FrameStats.placeholder(frames(true), 28, 20, 16.7f)
        fun temp(v: String) = arrayOf<Pair<String, Any?>>("$g" to null, "o" to IconSpan(IconSpan.TEMP, FireHud.SUB), " $v$g" to null)
        val box = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(36, 72, 90)); setPadding(30, 24, 30, 24) }
        val rows = listOf(
            line("60 fps" to ChipSpan(FireHud.TEXT, true)),
            line("60 fps" to ChipSpan(FireHud.TEXT, true), g to null, good to HistogramSpan(6, true), *temp("61°")),
            line("52 fps" to ChipSpan(FireHud.WARN, true), g to null, slow to HistogramSpan(6, true), *temp("66°")),
            line("31 fps" to ChipSpan(FireHud.HOT, true), g to null, slow to HistogramSpan(6, true), g to null, "92°" to HotSpan(IconSpan.TEMP), g to null),
            line("-- fps" to ChipSpan(FireHud.TEXT, false)),
        )
        for (r in rows) box.addView(block(r, -1f), LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = 18 })
        shot("overlay-pills$which", box, 800, 480)

        val em = 13f
        val t = SpannableStringBuilder()
        fun row(label: String, value: String, icon: Int, color: Int, lead: Float, first: Boolean, last: Boolean, big: Boolean = false) {
            if (t.isNotEmpty()) t.append('\n')
            val a = t.length
            t.append(label).append(' ').append(value)
            t.setSpan(RowSpan(label, value, icon, FireHud.SUB, color, big, em, lead, first, last), a, t.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        row("FPS", "60", IconSpan.EMBER, FireHud.TEXT, 0f, true, false, true)
        t.append('\n'); val a = t.length
        t.append(FrameStats.placeholder(frames(false), 0, 48, 16.7f))
        t.setSpan(HistogramSpan(em, RowSpan.PAD, 48, false, false), a, t.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        row("1% low", "54", -1, FireHud.WARN, 0f, false, false)
        row("Frame", "16.7 ms", -1, FireHud.TEXT, 0f, false, false)
        row("Temp", "92°", IconSpan.TEMP, FireHud.HOT, 0.6f, false, false)
        row("Power", "7.2 W", IconSpan.POWER, FireHud.TEXT, 0f, false, false)
        row("Battery", "31° 82%", IconSpan.BATTERY, FireHud.TEXT, 0f, false, false)
        row("", "Turnip 27.0.0", -1, FireHud.SUB, 0.6f, false, true)
        val tb = LinearLayout(activity).apply { setBackgroundColor(Color.rgb(36, 72, 90)); setPadding(30, 24, 30, 24) }
        tb.addView(block(t, 36f), LinearLayout.LayoutParams(-2, -2))
        shot("overlay-table$which", tb, 620, 560)
    }

    @Test fun icon() {
        val v = View(activity).apply { background = activity.getDrawable(dev.peanuts.app.R.mipmap.ic_launcher) }
        val box = FrameLayout(activity).apply { setBackgroundColor(Color.DKGRAY); addView(v, FrameLayout.LayoutParams(260, 260).apply { setMargins(20, 20, 20, 20) }) }
        shot("icon", box, 300, 300)
    }
}
