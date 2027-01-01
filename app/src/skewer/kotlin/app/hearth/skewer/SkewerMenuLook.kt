package app.hearth.skewer

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.firelight.FirePal

/**
 * Firelight on Peanuts' in-game menus, which are plain views with fixed colours: [c] turns each of their colours into the look's own, and [icon] draws the
 * kit's line icons in place of the solid ones. [load] runs once at the start of a process (dev.peanuts.ui.Themes.start), before the menus' classes.
 */
object SkewerMenuLook {
    private val map = HashMap<Int, Int>()
    @JvmField var fill = 0; @JvmField var onFill = 0; @JvmField var onFillSub = 0; @JvmField var onFillAccent = 0
    @JvmField var line = 0; @JvmField var key = 0; @JvmField var onKey = 0; @JvmField var onAccent = 0; @JvmField var ring = 0; @JvmField var edge = 0
    @JvmField var chosen = 0; @JvmField var chosenLine = 0; @JvmField var knobOff = 0; @JvmField var solid = 0; @JvmField var danger = 0; @JvmField var dangerFocus = 0; @JvmField var onDanger = 0; @JvmField var scrim = 0x9E0E0603.toInt()

    private var neutral = false
    /** A warm colour of Skewer's own drawing: [warm] as it is on a dark look; with Flare, whose surfaces are grey, and on Light, where light words could not be read, [grey] from the palette. */
    @JvmStatic fun own(warm: Int, grey: Int): Int = if (neutral) grey else warm
    @JvmField var text = 0; @JvmField var coal = 0
    /** The accent for small words. */
    @JvmField var accentText = 0

    /** Peanuts' colour in the look; one it does not know stays (a picture's, a game's). */
    @JvmStatic fun c(old: Int): Int = map[old] ?: old

    @JvmStatic fun load(c: Context) {
        val p: FirePal = SkewerLook.palOf(c)
        val base = p.solid.copy(alpha = 1f)
        fun mix(over: Color, a: Float) = over.copy(alpha = a).compositeOver(base).toArgb()
        val sheet = when (p.mode) { FireMode.Amoled -> base; FireMode.Light -> p.tint(Color(0xF7FBF4EC)); else -> p.tint(Color(0xF71E0F09)) }.toArgb()
        val text = p.text.toArgb(); val sub = p.sub.toArgb(); val accent = p.accent.toArgb()
        SkewerLook.hudPal(c).let { h -> FireHud.SOLID = h.solid.copy(alpha = 1f).toArgb(); FireHud.LINE = h.line.toArgb(); FireHud.TEXT = h.text.toArgb(); FireHud.SUB = h.sub.toArgb(); FireHud.EMBER = h.accent.toArgb(); FireHud.COAL = h.coal.toArgb() }
        map.clear()
        neutral = p.neutral || p.mode == FireMode.Light; this.text = text; accentText = p.accentText.toArgb(); coal = p.coal.toArgb()
        fun put(to: Int, vararg from: Long) = from.forEach { map[it.toInt()] = to }
        put(sheet, 0xF5202124, 0xF0202124)
        put(base.toArgb(), 0xFF202124, 0xFF151618, 0xFF17181A, 0xFF1A1B1E)
        put(p.glass.compositeOver(base).toArgb(), 0xFF2D2E31, 0xFF3B3833)
        put(mix(p.text, 0.13f), 0xFF3A3B3E)
        put(mix(p.text, 0.07f), 0xFF1B1C1F)
        put(text, 0xFFE8EAED, 0xFFFFF1D2)
        put(sub, 0xFFB0B3B8, 0xFFBDC1C6, 0xFF8A8A8A, 0xFF9AA0A6, 0xFF8E9196, 0xFFAEB3BA, 0xFFD0D3D8, 0xFFCDB48C, 0xFFD9C8A6)
        put(p.sub.copy(alpha = 0.4f).toArgb(), 0x669AA0A6, 0x66B0B3B8)
        put(accent, 0xFFFFD54F, 0xAAFFD54F)
        put(p.accent.copy(alpha = 0.4f).toArgb(), 0x66FFD54F)
        put(p.accent.copy(alpha = 0.1f).toArgb(), 0x14FFD54F, 0x26FFD54F)
        put(mix(p.accent, 0.6f), 0xFF8C7634, 0xFFB79B45)
        put(mix(p.accent, 0.24f), 0xFF4A3920, 0xFF2E2717)
        put(p.onAccent.toArgb(), 0xFF2A1D0C)
        put(mix(p.text, 0.28f), 0xFF5F6368, 0xFF85888D)
        put(mix(p.text, 0.16f), 0xFF3F4145)
        put(p.line.compositeOver(base).toArgb(), 0xFF2A2B2E, 0xFF3F4044)
        put(if (p.isDark) 0xFFFF9670.toInt() else p.danger.toArgb(), 0xFFFF9670)
        put(mix(p.danger, 0.3f), 0xFF3D2016)
        fill = p.focusFill.toArgb(); onFill = p.onFocus.toArgb(); onFillSub = p.onFocusSub.toArgb(); onFillAccent = p.onFocusAccent.toArgb()
        line = p.line.toArgb(); key = p.hintKey.toArgb(); onKey = p.onHintKey.toArgb(); onAccent = p.onAccent.toArgb(); ring = p.ring.toArgb(); edge = p.innerRing.toArgb()
        chosen = p.accent.copy(alpha = 0.22f).toArgb(); chosenLine = p.accent.copy(alpha = 0.45f).toArgb(); knobOff = mix(p.text, 0.85f)
        solid = base.toArgb(); danger = p.danger.toArgb(); dangerFocus = p.dangerFocus.toArgb(); onDanger = p.onDanger.toArgb(); scrim = p.scrim.toArgb()
    }

    private fun paths(name: String): List<String>? = when (name) {
        "game" -> FireIcons.play
        "activity" -> FireIcons.activity
        "controller", "buttons" -> FireIcons.pad
        "gauge", "bolt" -> listOf("M4 17a9 9 0 1 1 16 0", "M12 14l4-5")
        "display" -> FireIcons.display
        "cheats" -> listOf("M5 19L15 9", "M17 3v4M15 5h4M20 10v3M18.5 11.500h3M10 3v3M8.500 4.500h3")
        "mods" -> FireIcons.layers
        "settings" -> FireIcons.sliders
        "players" -> listOf("M9 5a3.500 3.500 0 1 0 0 7a3.500 3.500 0 1 0 0-7", "M3 20c0-7 12-7 12 0", "M16 5.500a3.200 3.200 0 0 1 0 6M17.500 14.500c2.500.8 3.500 2.700 3.500 5.500")
        "amiibo" -> listOf("M12 4a3 3 0 1 0 0 6a3 3 0 1 0 0-6", "M8 18c0-10 8-10 8 0", "M5 18h14v2H5z")
        "peanut" -> listOf("M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16", "M12 8v4l3 2")
        "back" -> FireIcons.back
        "close" -> FireIcons.close
        "play" -> FireIcons.play
        "pause" -> listOf("M8 5v14M16 5v14")
        "stop" -> FireIcons.stop
        "save-up", "save_up" -> listOf("M5 4h11l3 3v13H5z", "M8 4v5h7V4M8 20v-6h8v6")
        "log" -> FireIcons.page
        "panel" -> FireIcons.quickMenu
        "history" -> FireIcons.restart
        "camera" -> FireIcons.camera
        "search" -> FireIcons.search
        "library" -> FireIcons.library
        else -> null
    }

    /** The kit's line icon for one of the menus' names, 24 dp; null when it has none. */
    @JvmStatic fun icon(c: Context, name: String, color: Int): Drawable? = paths(name)?.let { p -> Lines(p.map { PathParser().parsePathString(it).toPath().asAndroidPath() }, color, c.resources.displayMetrics.density, filled = name == "stop") }

    private class Lines(private val paths: List<Path>, color: Int, private val dp: Float, filled: Boolean = false) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = if (filled) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE; strokeWidth = 2f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        private val own = color ushr 24
        override fun getIntrinsicWidth() = (24 * dp).toInt()
        override fun getIntrinsicHeight() = (24 * dp).toInt()
        override fun draw(canvas: Canvas) {
            val b = bounds
            val k = minOf(b.width(), b.height()) / 24f * 0.88f
            canvas.save()
            canvas.translate(b.exactCenterX() - 12 * k, b.exactCenterY() - 12 * k)
            canvas.scale(k, k)
            paths.forEach { canvas.drawPath(it, paint) }
            canvas.restore()
        }
        override fun setAlpha(alpha: Int) { paint.alpha = own * alpha / 255; invalidateSelf() }
        override fun setColorFilter(f: ColorFilter?) { paint.colorFilter = f; invalidateSelf() }
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}
