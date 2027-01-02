package app.hearth.skewer

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.hearth.skewer.firelight.FireIconPack
import app.hearth.skewer.firelight.FireFlare
import app.hearth.skewer.firelight.FireLetters
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.FirePictureSpec
import app.hearth.skewer.firelight.FireSounds
import app.hearth.skewer.firelight.fireAccent
import app.hearth.skewer.firelight.fireModeOf
import app.hearth.skewer.firelight.firePal
import app.hearth.skewer.firelight.HearthFolder
import dev.peanuts.app.R
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Skewer's look: Dark, Light or AMOLED and an accent, followed from Hearth while it is installed (as Cauldron and Wildfire do) or
 * chosen here. Skewer's own screens read [pal]; Peanuts' screens read their 15 colours from the style [styleName], the same
 * palette written as resources (skewer_colors.xml).
 */
object SkewerLook {
    const val KEY = "firelight"
    /** Hearth's accents, by its names and in its order; the first is the default. */
    val ACCENTS = listOf(
        "Amber" to Color(0xFFFFB454), "Mint" to Color(0xFF7CE0C3), "Blue" to Color(0xFF6AA9FF), "Violet" to Color(0xFFA58BFF),
        "Pink" to Color(0xFFFF7EB6), "Red" to Color(0xFFFF6B6B), "Orange" to Color(0xFFFFA24D), "Yellow" to Color(0xFFF2D14B), "Lime" to Color(0xFFA6E05A),
        "Cyan" to Color(0xFF4DD6E8), "Grey" to Color(0xFFC8CDD6), "Flare" to FireFlare,   // with Flare the kit makes everything around the accent grey
    )
    val MODES = listOf("dark", "light", "amoled", "system")

    /** Skewer's settings. Only the app's own process writes them; another one (a running game, the readiness check) reads them and keeps what it learns to itself ([SkewerPrefs]). */
    @JvmStatic fun prefs(c: Context): SharedPreferences {
        val app = c.applicationContext ?: c
        if (SkewerPrefs.app()) return file(app)
        return beside ?: SkewerPrefs { file(app) }.also { beside = it }
    }
    private fun file(app: Context): SharedPreferences = app.getSharedPreferences("skewer", Context.MODE_PRIVATE)
    @Volatile private var beside: SkewerPrefs? = null
    /** For the tests: another process. */
    internal fun anew() { beside = null }
    private fun nightNow(c: Context) = (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /** Match Hearth: off at first on a new install. Whoever had Skewer before this and never chose keeps it on, as it was then; [settle] writes that down once. */
    @JvmStatic fun followsHearth(c: Context): Boolean { settle(c); return prefs(c).getBoolean("follow_hearth", false) }
    private fun settle(c: Context) {
        if (prefs(c).contains("follow_hearth")) return
        val updated = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).run { lastUpdateTime > firstInstallTime } }.getOrDefault(false)
        prefs(c).edit().putBoolean("follow_hearth", updated).commit()
    }
    /** Whether Hearth answered the last time it was asked. */
    @JvmStatic fun hearthThere(c: Context) = prefs(c).contains("hearth_mode")
    private fun follows(c: Context) = followsHearth(c) && hearthThere(c)

    @JvmStatic fun modeName(c: Context): String = prefs(c).run { if (follows(c)) getString("hearth_mode", null) else getString("mode", null) } ?: "dark"
    @JvmStatic fun accentName(c: Context): String = prefs(c).run { if (follows(c)) getString("hearth_accent", null) else getString("accent", null) }.let { if (it == "Fire") "Orange" else it } ?: "Amber"   // Skewer's own orange was in the list up to 0.3.0-rc1
    fun mode(c: Context): FireMode = fireModeOf(modeName(c), if (follows(c)) prefs(c).getBoolean("hearth_dark", true) else nightNow(c))
    private fun accentIndex(c: Context): Int = ACCENTS.indexOfFirst { it.first == accentName(c) }.coerceAtLeast(0)
    /** The chosen accent as the list has it: not yet darker for Light. */
    fun accentColor(c: Context): Color = ACCENTS[accentIndex(c)].second

    @JvmStatic fun volume(c: Context): Int = prefs(c).run { if (follows(c)) getInt("hearth_volume", 60) else getInt("sound_volume", 60) }
    @JvmStatic fun sounds(c: Context): Boolean = SkewerFeel.on(c, SkewerFeel.SOUNDS)
    @JvmStatic fun animations(c: Context): Boolean = SkewerFeel.on(c, SkewerFeel.ANIMATIONS) && android.animation.ValueAnimator.areAnimatorsEnabled()
    @JvmStatic fun gamePageFirst(c: Context): Boolean = prefs(c).getBoolean("game_page_first", true)

    // ---- The controller in Skewer's own menus ----

    /** Which button confirms in all of Skewer's own menus, also over a game: false A, true B. What a game gets is the layout of each controller. */
    @JvmStatic fun confirmB(c: Context): Boolean = prefs(c).run { if (hearthButtons(c) && contains("hearth_confirm")) getString("hearth_confirm", null) == "right" else getBoolean("confirm_b", false) }
    @JvmStatic fun hearthButtons(c: Context): Boolean = hearthThere(c) && prefs(c).getBoolean("hearth_buttons", false)
    /** The keys that confirm and lead back. */
    @JvmStatic fun buttons(c: Context): IntArray = if (confirmB(c)) intArrayOf(android.view.KeyEvent.KEYCODE_BUTTON_B, android.view.KeyEvent.KEYCODE_BUTTON_A) else intArrayOf(android.view.KeyEvent.KEYCODE_BUTTON_A, android.view.KeyEvent.KEYCODE_BUTTON_B)
    /** The letter of the button that confirms, or of the one that leads back. */
    @JvmStatic fun letter(c: Context, confirms: Boolean): String = letters(c).let { if (confirms) it.confirm else it.back }
    /** The print of the buttons: Hearth's while its button layout is used and it says it, else the player's own answer; without one, what Android reports. */
    @JvmStatic fun letters(c: Context): FireLetters {
        val b = confirmB(c)
        return if (hearthLetter(c)) FireLetters.from(b, prefs(c).getString("hearth_letter", "A")!!) else FireLetters(b, prefs(c).getBoolean("print_swapped", false))
    }
    /** The key of a hint as it is printed: A stands for the button that confirms, B for the one that leads back. */
    @JvmStatic fun printed(c: Context, key: String): String = letters(c).let { if (key == "A") it.confirm else if (key == "B") it.back else it.printed(key) }
    /** Whether Hearth's button layout is used and Hearth knows the letter on that button (its column confirmLetter). */
    @JvmStatic fun hearthLetter(c: Context): Boolean = hearthConfirms(c) && hearthButtons(c) && prefs(c).contains("hearth_letter")
    /** Whether Hearth says which button confirms. */
    @JvmStatic fun hearthConfirms(c: Context): Boolean = hearthThere(c) && prefs(c).contains("hearth_confirm")
    /** Whether the letter was answered, here or in Hearth. */
    @JvmStatic fun letterKnown(c: Context): Boolean = hearthLetter(c) || prefs(c).contains("print_swapped")
    /** The player's answer: this letter is on the button that confirms. */
    fun setPrinted(c: Context, letter: String) = set(c) { putBoolean("print_swapped", FireLetters.from(confirmB(c), letter).swapped) }
    /**
     * Where the button that confirms sits on this device, "right" or "bottom", null before the answer. Kept for the key that confirmed then, so a later change of the button layout
     * leaves every button where it is: what is kept is whether Android's A sits at the right.
     */
    @JvmStatic fun place(c: Context): String? = prefs(c).run { if (!contains("a_right")) null else if (getBoolean("a_right", false) != confirmB(c)) "right" else "bottom" }
    fun setPlace(c: Context, place: String) = set(c) { putBoolean("a_right", (place == "right") != confirmB(c)) }
    /** The places of the four buttons from that answer, as Peanuts writes them (PadSetup.defaultParts); "" without one. */
    @JvmStatic fun places(c: Context): String = prefs(c).run { if (!contains("a_right")) "" else if (getBoolean("a_right", false)) "BUTTON_A=east,BUTTON_B=south,BUTTON_X=north,BUTTON_Y=west" else "BUTTON_A=south,BUTTON_B=east,BUTTON_X=west,BUTTON_Y=north" }
    /** A press as the menus take it: with "B confirms" A and B change places. */
    @JvmStatic fun own(c: Context, e: android.view.KeyEvent): android.view.KeyEvent {
        val to = when (e.keyCode) { android.view.KeyEvent.KEYCODE_BUTTON_A -> android.view.KeyEvent.KEYCODE_BUTTON_B; android.view.KeyEvent.KEYCODE_BUTTON_B -> android.view.KeyEvent.KEYCODE_BUTTON_A; else -> return e }
        return if (!confirmB(c)) e else android.view.KeyEvent(e.downTime, e.eventTime, e.action, to, e.repeatCount, e.metaState, e.deviceId, e.scanCode, e.flags, e.source)
    }
    /** Up to 0.3.0-rc3 the menus over a game followed the game's own A and B. Whoever had Skewer then is told once, when the quick menu opens; a new install is not. The words, or null. */
    @JvmStatic fun buttonsNote(c: Context): String? {
        settleButtons(c)
        if (!prefs(c).getBoolean("buttons_note", false)) return null
        // said over a game, whose process never writes the settings: that it was said stands in a file of its own
        val told = java.io.File(c.applicationContext.filesDir, "skewer-buttons-told")
        if (told.exists()) return null
        runCatching { told.createNewFile() }
        return letter(c, true) + " confirms here now too"
    }
    @JvmStatic fun settleButtons(c: Context) {
        if (prefs(c).contains("buttons_note")) return
        val updated = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).run { lastUpdateTime > firstInstallTime } }.getOrDefault(false)
        prefs(c).edit().putBoolean("buttons_note", updated).commit()
    }
    /** Settings, Controls, "Controller": whether button hints or touch buttons show on a narrow screen. */
    @JvmStatic fun controller(c: Context): app.hearth.skewer.firelight.FireControllerMode = app.hearth.skewer.firelight.FireControllerMode.entries.let { it[prefs(c).getInt("controller", 0).coerceIn(it.indices)] }

    @JvmStatic fun controller(c: Context, v: Int) = set(c) { putInt("controller", v) }

    /** The library's view: 0 grid, 1 list, 2 Showcase; and its order: 0 last played, 1 A to Z, 2 recently added, 3 play time. */
    @JvmStatic fun view(c: Context): Int = prefs(c).getInt("view", 0).coerceIn(0, 2)
    @JvmStatic fun view(c: Context, v: Int) = set(c) { putInt("view", v) }
    @JvmStatic fun sort(c: Context): Int = prefs(c).getInt("sort", 1).coerceIn(0, 3)
    @JvmStatic fun sort(c: Context, v: Int) = set(c) { putInt("sort", v) }

    /** See-through menus (the kit's LocalFireSeeThrough): off at first. Hearth's while Skewer matches it and it says so; Skewer's own choice stays and counts again afterwards. */
    @JvmStatic fun seeThrough(c: Context): Boolean = prefs(c).run { if (hearthSees(c)) getBoolean("hearth_see_through", false) else getBoolean("see_through", false) }
    /** The package of the icon pack Hearth uses, while Skewer matches it; empty without one. Only the window for "Share" asks. */
    fun iconPack(c: Context): String = if (follows(c)) prefs(c).getString("hearth_icon_pack", "").orEmpty() else ""
    @JvmStatic fun hearthSees(c: Context): Boolean = follows(c) && prefs(c).contains("hearth_see_through")
    /** Over a game the quick menu alone is glass, and never on AMOLED ([SkewerMenuLook]). */
    @JvmStatic fun quickGlass(c: Context): Boolean = seeThrough(c) && mode(c) != FireMode.Amoled

    /** What Skewer's own screens draw with: read again by [changed]. */
    var pal: FirePal by mutableStateOf(firePal(FireMode.Dark, Color(0xFFFFB454)))
        private set
    /** Counts up with every change, for screens that hold more than the palette. */
    var version by mutableStateOf(0)
        private set

    @JvmStatic fun palOf(c: Context): FirePal {
        val m = mode(c)
        // from Skewer's own list, also when only its name came from Hearth: darkened here, once. A colour that comes along with a start never is (FromHearth)
        return firePal(m, fireAccent(m, accentColor(c)))
    }

    /** The second screen's page in a game on pure black, whatever the look is. */
    @JvmStatic fun secondBlack(c: Context): Boolean = prefs(c).getBoolean("second_black", false)
    /** The frame rate overlay stands over the game: dark with the Light look too, black with AMOLED. */
    fun hudPal(c: Context): FirePal = firePal(if (mode(c) == FireMode.Amoled) FireMode.Amoled else FireMode.Dark, ACCENTS[accentIndex(c)].second)
    fun blackPal(c: Context): FirePal = firePal(FireMode.Amoled, ACCENTS[accentIndex(c)].second)

    /** The first time in a process, and after every choice or answer from Hearth. */
    @JvmStatic fun changed(c: Context) {
        SkewerMotion.start(c)
        pal = palOf(c)
        startScreen(c)
        SkewerMenuLook.load(c)
        version++
        loudness(c)
    }
    /** Whether and how loud: read again with every menu that opens over a game, as the app may have changed it since. */
    fun loudness(c: Context) { FireSounds.enabled = sounds(c); FireSounds.volume = volume(c) / 100f }

    /** Android's own start screen in the look chosen here, without a logo. Android keeps it for the next start of this app; only an activity can tell it. */
    private var startIs = 0
    private fun startScreen(c: Context) {
        val a = c as? android.app.Activity ?: return
        val t = if (modeName(c) == "system") R.style.Theme_Skewer_Start_System else when (mode(c)) { FireMode.Light -> R.style.Theme_Skewer_Start_Light; FireMode.Amoled -> R.style.Theme_Skewer_Start_Amoled; else -> R.style.Theme_Skewer }
        if (t != startIs) { startIs = t; runCatching { a.splashScreen.setSplashScreenTheme(t) } }
    }

    fun set(c: Context, what: SharedPreferences.Editor.() -> Unit) {
        val was = styleName(c)
        prefs(c).edit().apply(what).commit()
        changed(c)
        if (was != styleName(c)) onStyle?.run()
    }

    // the same for Peanuts' settings rows (SkewerBridge.rows)
    @JvmStatic fun put(c: Context, key: String, on: Boolean) = if (key == SkewerFeel.SOUNDS || key == SkewerFeel.ANIMATIONS) SkewerFeel.set(c, key, on) else set(c) { putBoolean(key, on) }
    /** An own look chosen while Skewer follows Hearth ends the following. */
    @JvmStatic fun choose(c: Context, key: String, value: String) = set(c) { putString(key, value); if (follows(c)) keepHearths(c, this, key); putBoolean("follow_hearth", false) }
    /** Skewer's own volume; while it follows Hearth the row is locked, and this changes nothing else. */
    @JvmStatic fun keepVolume(c: Context, v: Int) = set(c) { putInt("sound_volume", v) }
    /** The volume while the window for it is open: the next sound has it. */
    @JvmStatic fun loud(v: Int) { FireSounds.volume = v / 100f }

    /** Background blur, 0 to 30: the picture behind Showcase and the upright game page. Hearth's while Skewer matches it and it says one. */
    @JvmStatic fun blur(c: Context): Int = prefs(c).run { if (hearthBlurs(c)) getInt("hearth_blur", FirePictureSpec.BLUR) else getInt("background_blur", FirePictureSpec.BLUR) }.coerceIn(0, FirePictureSpec.BLUR_MAX)
    @JvmStatic fun blur(c: Context, v: Int) = set(c) { putInt("background_blur", v.coerceIn(0, FirePictureSpec.BLUR_MAX)) }
    @JvmStatic fun hearthBlurs(c: Context): Boolean = follows(c) && prefs(c).contains("hearth_blur")
    /**
     * The chime, in place of the sound of the press that led to it, never both: only while one of Skewer's own screens is in front, never over a running game (its process
     * is named :game) or another app.
     */
    @JvmStatic fun chime() {
        if (android.app.Application.getProcessName().endsWith(":game")) return
        val now = android.app.ActivityManager.RunningAppProcessInfo().also { android.app.ActivityManager.getMyMemoryState(it) }
        if (now.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) {
            for (s in PRESSES) FireSounds.stop(s)
            FireSounds.play(app.hearth.skewer.firelight.FireSound.Notify)
        }
    }
    private val PRESSES = listOf(app.hearth.skewer.firelight.FireSound.Select, app.hearth.skewer.firelight.FireSound.Back, app.hearth.skewer.firelight.FireSound.Open, app.hearth.skewer.firelight.FireSound.Close, app.hearth.skewer.firelight.FireSound.ToggleOn, app.hearth.skewer.firelight.FireSound.ToggleOff)
    /** Something was found, is finished or didn't work: the chime, also where a window opens with it, which then has no sound of its own. */
    fun news() { chime(); app.hearth.skewer.ui.Focused.pressed = android.os.SystemClock.uptimeMillis() }
    @JvmStatic fun sound(s: app.hearth.skewer.firelight.FireSound) = FireSounds.play(s)
    /** One of Peanuts' feedback words (UiTones) in Firelight's sounds; it skips the same sound in quick succession. */
    @JvmStatic fun word(name: String) {
        if (MenuSounds.say(name)) return   // over a game
        val s = when (name) {
            "MOVE" -> app.hearth.skewer.firelight.FireSound.Move
            "EDGE" -> app.hearth.skewer.firelight.FireSound.Edge
            "TAB" -> app.hearth.skewer.firelight.FireSound.Tab
            "BACK", "CLOSE" -> app.hearth.skewer.firelight.FireSound.Back
            "DONE", "REJECT" -> { chime(); return }
            else -> app.hearth.skewer.firelight.FireSound.Select
        }
        FireSounds.play(s)
    }
    /** What was Hearth's becomes Skewer's own, all but the one just chosen. */
    private fun keepHearths(c: Context, e: SharedPreferences.Editor, but: String) {
        if (but != "mode") e.putString("mode", modeName(c))
        if (but != "accent") e.putString("accent", accentName(c))
        if (but != "sound_volume") e.putInt("sound_volume", volume(c))
    }

    /** Peanuts' pages hold their colours in their views: the activity in front draws them again. */
    @JvmStatic var onStyle: Runnable? = null

    // ---- Peanuts' pages (Themes, ThemeParts, Backdrop, PadFocus) ----

    @JvmStatic fun styleName(c: Context): String =
        "PeanutsColors.Fire" + (when (mode(c)) { FireMode.Light -> "Light"; FireMode.Amoled -> "Amoled"; else -> "Dark" }) + ACCENTS[accentIndex(c)].first
    @JvmStatic fun light(c: Context): Boolean = mode(c) == FireMode.Light

    private var serif: Typeface? = null
    /** Fraunces for titles and headings. */
    @JvmStatic fun serif(c: Context): Typeface = serif ?: runCatching { c.resources.getFont(R.font.skewer_fraunces_semibold) }.getOrDefault(Typeface.SERIF).also { serif = it }

    @JvmStatic fun path(d: String): android.graphics.Path = androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toPath().asAndroidPath()
    /** Whether Skewer's logo stands where Peanuts drew its peanut (PeanutArt). */
    @JvmField var MARK = true
    @JvmStatic fun mark(c: Canvas, alpha: Int) = SkewerMark.draw(c, pal.mark.toArgb(), pal.markDim.toArgb(), alpha)

    private val fill = Paint()
    private var glowFor = ""
    /** The background of every page: the palette's ground and the warm light from below. */
    @JvmStatic fun paint(canvas: Canvas, c: Context, x: Float, y: Float, w: Float, h: Float) {
        val p = palOf(c)
        canvas.drawColor(p.bg.toArgb())
        if (p.warmth <= 0f || w <= 0f || h <= 0f) return
        val key = "${styleName(c)} $x $y $w $h"
        if (key != glowFor) {
            glowFor = key
            val one = p.lightNear.copy(alpha = p.warmth).toArgb()
            val two = p.lightFar.copy(alpha = p.warmth * 0.33f).toArgb()
            fill.shader = RadialGradient(x + w / 2f, y + h * 1.1f, maxOf(w, h) * 0.8f, intArrayOf(one, two, 0), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(x, y, x + w, y + h, fill)
    }

    // ---- Hearth ----

    private const val HEARTH = "app.hearth.home"
    private val uri: Uri = Uri.parse("content://$HEARTH.theme/current")
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var observer: ContentObserver? = null

    /** Asks Hearth for its look on another thread; the last answer is kept, so nothing here ever waits for Hearth. */
    @JvmStatic fun askHearth(c: Context) {
        val app = c.applicationContext
        val dark = nightNow(c)
        io.execute {
            val cancel = CancellationSignal()
            val stop = Runnable { cancel.cancel() }
            main.postDelayed(stop, 3000)
            val got = runCatching {
                app.contentResolver.query(uri.buildUpon().appendQueryParameter("dark", if (dark) "1" else "0").build(), null, null, null, null, cancel)?.use { q ->
                    fun text(n: String) = q.getColumnIndex(n).takeIf { it >= 0 }?.let { q.getString(it) }
                    if (!q.moveToFirst() || (text("format")?.toIntOrNull() ?: 0) < 1) null
                    else listOf(text("mode").orEmpty(), text("accentName").orEmpty(), text("isDark").orEmpty(), text("soundVolume").orEmpty(), text("accentBase") ?: text("accent").orEmpty(), text("romRoot").orEmpty(), text("confirm").orEmpty(), text("confirmLetter").orEmpty(), text(HearthFolder.COLUMN_FOLDER).orEmpty(), text("backgroundBlur").orEmpty(), text("seeThrough").orEmpty(), text(FireIconPack.COLUMN).orEmpty())
                }
            }.getOrNull()
            main.removeCallbacks(stop)
            val there = got != null || runCatching { app.packageManager.getPackageInfo(HEARTH, 0) }.isSuccess
            main.post {
                if (got != null) {
                    // [set] writes only in the app's own process; a running game uses the answer and keeps it to itself
                    val accent = ACCENTS.find { it.first == got[1] }?.first ?: nearest(got[4])
                    set(app) {
                        putString("hearth_mode", got[0]); putString("hearth_accent", accent); putBoolean("hearth_dark", got[2] == "1")
                        putString("hearth_roms", got[5]); putString("hearth_folder", got[8])
                        if (got[6].isEmpty()) remove("hearth_confirm") else putString("hearth_confirm", got[6])
                        if (got[7] == "A" || got[7] == "B") putString("hearth_letter", got[7]) else remove("hearth_letter")
                        got[9].toIntOrNull().let { if (it == null) remove("hearth_blur") else putInt("hearth_blur", it.coerceIn(0, FirePictureSpec.BLUR_MAX)) }   // an older Hearth says none
                        when (got[10]) { "1" -> putBoolean("hearth_see_through", true); "0" -> putBoolean("hearth_see_through", false); else -> remove("hearth_see_through") }   // an older Hearth says none
                        if (got[11].isBlank()) remove("hearth_icon_pack") else putString("hearth_icon_pack", got[11])   // none in use, or an older Hearth
                        putInt("hearth_volume", (got[3].toIntOrNull() ?: 60).coerceIn(0, 100))
                    }
                    if (observer == null) runCatching {
                        val o = object : ContentObserver(main) { override fun onChange(selfChange: Boolean) = askHearth(app) }
                        app.contentResolver.registerContentObserver(uri, true, o)
                        observer = o
                    }
                } else if (!there && hearthThere(app)) set(app) { remove("hearth_mode"); remove("hearth_accent"); remove("hearth_dark"); remove("hearth_volume"); remove("hearth_blur"); remove("hearth_see_through"); remove("hearth_icon_pack"); remove("hearth_confirm"); remove("hearth_letter") }
            }
        }
    }

    private fun nearest(hex: String): String {
        val c = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull() ?: return "Amber"
        return ACCENTS.minByOrNull { (_, a) -> abs(a.red - c.red) + abs(a.green - c.green) + abs(a.blue - c.blue) }!!.first
    }
}
