package app.hearth.skewer.ui

import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import android.view.View
import app.hearth.skewer.firelight.FireMode
import android.widget.LinearLayout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class StartShotsTest : Shots() {
    private fun game(name: String = "Lanternfall") = Starting(name).apply { from(activity, Shots.picture(name), 0, null, false) }
    @Test fun starting() = shot("start-game") { StartingScreen(game().apply { skip = Runnable {}; count(1240, 2000) }) }
    @Test fun startLight() = shot("start-light", FireMode.Light) { StartingScreen(game("Dustline Rally: Championship Edition")) }
    /** On its way from the library: three moments. */
    @Test fun startMoves() = listOf(0.2f, 0.75f, 1.3f).forEachIndexed { i, t -> shot("start-move-${i + 1}") { StartingScreen(game("Bramble & Bone").apply { from(activity, Shots.picture("Bramble & Bone"), 1, floatArrayOf(282f, 287f, 204f, 18f, 1245f, 700f), false); at0 = t }) } }
    /** The handover from Hearth, moment by moment. At 0.29 Hearth's own picture, at 0.3 Skewer's drawing of it: they must be the same. */
    @Test fun hands() {
        fun start(name: String, t: Float, mode: String = "dark", accent: String = "#FFFFB454", w: Int = 1245, h: Int = 700, file: String = "hand") = shot(file + "-" + (t * 100).toInt(), w = w, h = h) {
            activity.intent = android.content.Intent().putExtra("title", name).putExtra("hearthMode", mode).putExtra("hearthAccentBase", accent).putExtra("skewer_handover_at", 1L)
            StartingScreen(Starting("Other name").apply { from(activity, Shots.picture("Lanternfall"), 0, null, false); at0 = t })
        }
        for (t in listOf(0.29f, 0.3f, 0.5f, 0.7f, 0.9f, 1.2f, 1.4f, 1.6f, 1.9f, 2.2f)) start("Moonlit Harbor", t)
        start("Dustline Rally: Championship Edition and the Long Road Home to the Sea", 0.29f, "light", "#FF4A6FA8", file = "hand-light"); start("Dustline Rally: Championship Edition and the Long Road Home to the Sea", 0.3f, "light", "#FF4A6FA8", file = "hand-light")
        start("Dustline Rally: Championship Edition and the Long Road Home to the Sea", 2.2f, "light", "#FF4A6FA8", file = "hand-light"); start("Moonlit Harbor", 60f, "amoled", "#FF7CE0C3", file = "hand-amoled")
        activity.intent = android.content.Intent()
    }
    /** A start from Roost, as the kit draws it: with cover and artwork, and with a line of Skewer's own and no picture. The fade is Roost's, Hearth's own start keeps Skewer's. */
    @Test fun roost() {
        val pic = Shots.picture("Lanternfall")!!
        fun start(name: String, title: String, mode: String, got: FromRoost, w: Int = 1245, h: Int = 700, more: Starting.() -> Unit = {}) = shot(name, w = w, h = h, look = { v ->
            assertTrue("${Room.texts(v)}", "STARTING" in Room.texts(v) && title in Room.texts(v)); assertTrue("no hints of Skewer's", Room.labels(v).none { it.contains(", ") })
        }) {
            activity.intent = android.content.Intent().putExtra("title", title).putExtra("hearthMode", mode).putExtra("hearthAccentBase", "#FFFFB454").putExtra("hearthStart", "roost").putExtra("skewer_handover_at", 1L).also { got.put(it) }
            StartingScreen(Starting("Other name").apply { from(activity, pic, 0, null, false); more(); assertEquals(250, fade(400)) })
        }
        val dark = app.hearth.skewer.firelight.firePal(FireMode.Dark, app.hearth.skewer.firelight.FireEmber)
        start("roost-card", "Lantern Valley", "dark", FromRoost(pic, app.hearth.skewer.firelight.fireGlow(pic, dark.isDark)))
        start("roost-note", "Dustline Rally: Championship Edition", "amoled", FromRoost(null, null)) { note = "Preparing the game for the first start" }
        start("roost-shaders", "Lantern Valley", "light", FromRoost(pic, null)) { count(1240, 2000) }
        // the line under the card only when it takes longer
        for ((t, says) in listOf(0.2f to false, 1.4f to false, 1.6f to true)) shot("roost-late", keep = false, look = { v -> assertEquals("at $t s", says, Room.texts(v).any { it.startsWith("Preparing shaders") }) }) {
            activity.intent = android.content.Intent().putExtra("title", "x").putExtra("hearthMode", "dark").putExtra("hearthStart", "roost").putExtra("skewer_handover_at", 1L)
            StartingScreen(Starting("x").apply { from(activity, pic, 0, null, false); count(0, 52); at0 = t })
        }
        activity.intent = android.content.Intent().putExtra("title", "x").putExtra("hearthMode", "dark"); assertEquals("Hearth's own start stays as it is", 400, Starting("x").apply { from(activity, pic, 0, null, false) }.fade(400))
        activity.intent = android.content.Intent()
    }
    @Test fun startUp() = shot("up-start", w = 616, h = 1245) { StartingScreen(game()) }
    @Test fun secondStart() { Starting.now = null; val s = SecondStart().apply { bind("Lanternfall", Shots.picture("Lanternfall")); line = "Starting the game" }; shot("second-start", w = 1240, h = 1080) { s.Screen() } }
    @Test fun first() = shot("start-first") { StartingScreen(Starting("Lanternfall").apply { from(activity, null, 0, null, false) }) }
    @Test fun stopped() = shot("start-stopped") { StartingScreen(Starting("Lanternfall").apply { buttons = listOf("Start again", "Share the log", "To the library").map { it to Runnable {} }; stopped = "It closed on its own. Skewer sends nothing by itself." }) }
    @Test fun paused() = shot("paused") { PausedScreen("Lanternfall", false, {}, {}) }
    @Test fun marks() {
        val v = object : View(activity) { override fun onDraw(c: android.graphics.Canvas) { c.drawColor(0xFF2A1710.toInt()); c.scale(4f, 4f); app.hearth.skewer.SkewerLook.mark(c, 255) } }
        print("mark", v, 432, 432)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class TourShotsTest : Shots() {
    private val none = Runnable {}
    @Test fun history() { fill(); shot("history") { HistoryScreen(HistoryFacts(listOf(Finished("1", "Today", "Lanternfall", "Ready, in about 17 min", "14:02", true, none, none), Finished("2", "Today", "Moth Parade", "Stopped, an update is missing", "11:40", false, none, none), Finished("3", "Tuesday", "Night Ferry", "Ready, in about 12 min", "19:48", true, none, none)), none)) {} } }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun historyUp() { fill(); shot("up-row-history", w = 616, h = 1245) { HistoryScreen(HistoryFacts(listOf(Finished("1", "Today", "Lanternfall", "Ready, in about 17 min", "14:02", true, none, none), Finished("2", "Today", "Moth Parade", "Stopped, an update is missing", "11:40", false, none, none), Finished("3", "Tuesday", "Night Ferry", "Ready, in about 12 min", "19:48", true, none, none)), none)) {} } }
    @Test fun stopped() { fill(); shot("build-stopped") { StoppedScreen(StoppedFacts("Moth Parade", "The update 1.1.0 is missing. This game needs it.", 0, listOf("Add the update\u2026" to none, "Try again" to none, "Share the log" to none), none, none, none, true, true, false, none, none)) {} } }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun stoppedUp() { fill(); shot("up-row-stopped", w = 616, h = 1245) { StoppedScreen(StoppedFacts("Moth Parade", "The update 1.1.0 is missing. This game needs it.", 0, listOf("Add the update\u2026" to none, "Try again" to none, "Share the log" to none), none, none, none, true, true, false, none, none)) {} } }
    private fun card(i: Int) { fill(); shot("tour-${i + 1}", before = { SkewerTour.at = i; SkewerTour.on = true }) { HomeScreen(home) {} }; SkewerTour.on = false }
    @Test fun one() = card(0)
    @Test fun tabs() = card(1)
    @Test fun game() = card(2)
    @Test fun queue() = card(3)
    @Test fun buttons() = card(4)

    /** "Each game is built once" outlines Builds in the bar, lit in its usual place, also when nothing waits; "Search and menu" the search and Start Menu. The focus stays on the card. */
    private fun step(name: String, i: Int, waits: Boolean, w: Int = 1245, h: Int = 700) {
        keysOnlyIf(w > h); fill(); if (w > h) app.hearth.skewer.SkewerLook.controller(activity, app.hearth.skewer.firelight.FireControllerMode.On.ordinal) else Hand.touched()
        if (!waits) Model.home(Shots.games().filter { it.kind != 2 }, false, true, listOf("/storage/games"), false, null)
        shot(name, w = w, h = h, before = { SkewerTour.at = i; SkewerTour.on = true }, look = { v ->
            val said = Room.labels(v)
            if (i == 3) { assertTrue("$name: $said", said.any { it.startsWith("Builds") }); assertTrue(tourSpots["builds"]!!.let { it.top > v.height * 0.8f && it.left < v.width / 4f }) }
            if (i == 4 && w > h) { assertTrue("$name: $said", "Start, Menu" in said && "Start, Skip tour" !in said); assertTrue("no menu button in the header", "Menu" !in said) }
            if (i == 4 && w <= h) assertTrue("$name: $said", "Menu" in said)
            buttons(name, v, touch = w <= h)
            if (w > h) assertTrue("the focus stays on the card", Focused.wanted != null && Focused.who === Focused.wanted)
        }) { HomeScreen(home) {} }
        SkewerTour.on = false
    }
    /** "Back" from the second card on, "Skip tour" only by touch, and "Next" at the right edge of the card. */
    private fun buttons(name: String, v: View, touch: Boolean) {
        val all = listOfNotNull("Back", if (touch) "Skip tour" else null, "Next").map { n -> Room.box(v, n) ?: throw AssertionError("$name: no \"$n\" in ${Room.texts(v)}") }
        if (!touch) assertTrue("$name: no \"Skip tour\" on the card", "Skip tour" !in Room.texts(v).filter { t -> Room.box(v, t)!!.bottom < v.height - 56 * 1.5f * app.hearth.skewer.SkewerScale.of(activity) })
        for ((x, y) in all.zipWithNext()) assertTrue("$name: in this order: $all", x.right < y.left && kotlin.math.abs(x.top - y.top) < 1.5f)
        val one = 1.5f * app.hearth.skewer.SkewerScale.of(activity)
        val left = Room.box(v, SkewerTour.steps(true, touch, touch, {}, {})[SkewerTour.at].title)!!.left   // the card's words begin 22 from its edge, and "Next" ends 22 from the other
        val wide = minOf(400f * one, v.width - 32 * one)
        assertEquals("$name: \"Next\" at the right edge", left + wide - 44 * one, all.last().right, 2f)
    }
    private fun keysOnlyIf(on: Boolean) { if (on) keysOnly() }
    @Test fun builds() = step("tour-builds", 3, false)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun buildsSquare() { step("tour-43-builds", 3, true, 960, 720); step("tour-43-builds-none", 3, false, 960, 720) }
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun buttonsSquare() = step("tour-43-menu", 4, true, 960, 720)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun buildsPhone() { step("up-tour-builds", 3, true, 616, 1245); step("up-tour-builds-none", 3, false, 616, 1245) }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun buttonsPhone() = step("up-tour-menu", 4, true, 616, 1245)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w640dp-h560dp-land-hdpi")
class SecondShotsTest : Shots() {
    private val none = Runnable {}
    @Test fun library() = shot("second-library", w = 960, h = 840) { SecondCardScreen(SecondCard("Lanternfall", "Ready", listOf("Played" to "31 h", "Last time" to "48 min", "Played last" to "Today", "Companion" to "1.3"), null, listOf("Play" to none, "Game page" to none)), picture("Lanternfall")) }
    @Test fun build() = shot("second-build", w = 960, h = 840) { SecondBuildScreen(SecondBuild("Saltmarsh", "Building, about 7 min left", "Shaders, 5,880 of 14,700", 62, listOf(1f, 1f, 0.4f), listOf("Pause" to none, "Stop" to none))) }
    private fun numbers(live: Boolean) = SecondNumbers().apply { name = "Night Ferry"; line = "Playing for 48 min"; chip = 58; set(60f, 56f, 16.7f); look(false, live)
        repeat(120) { t -> graph(FloatArray(20) { 16.7f + 2f * kotlin.math.sin(t / 4f) + if (t == 45 || t == 96) 11f else 0f }, true) } }
    private val still = object : SecondHost { override fun choose(what: Int) {}; override fun mode() = "Handheld"; override fun limit() = "60 fps"; override fun mods(): String? = null; override fun menu(tab: String) {}; override fun picture(done: java.util.function.Consumer<Boolean>) {}; override fun paused() = 0; override fun pause(on: Boolean) {}; override fun swap() = true }
    @Test fun game() = shot("second-game", w = 960, h = 840) { SecondGameScreen(numbers(false), still) }
    @Test fun gameBlack() = shot("second-game-black", w = 960, h = 840) { androidx.compose.runtime.CompositionLocalProvider(LocalFire provides app.hearth.skewer.SkewerLook.blackPal(activity)) { SecondGameScreen(numbers(false).apply { shift(8, 0) }, still) } }
    @Test fun was() = shot("second-game-live", w = 960, h = 840) {
        val n = SecondNumbers().apply { name = "Night Ferry"; line = "Playing for 48 min"; chip = 58; set(60f, 56f, 16.7f); look(false, true); graph(FloatArray(240) { 16.7f + 3f * kotlin.math.sin(it / 5f) + if (it == 90) 14f else 0f }, true) }
        SecondGameScreen(n, still)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class RowsShotsTest : Shots() {
    private fun rows(): List<PageItem> {
        val v = View(activity)
        fun row(t: String, l: String, f: PageItem.() -> Unit = {}) = PageItem(PageItem.ROW, t, l, v).apply { opens = true; help = "What $t does, in a sentence or two, so a player can choose without trying."; f() }
        return listOf(
            PageItem(PageItem.HEAD, "Picture", "", v), row("Console mode", "Docked"), row("Resolution scale", "1x"), row("Upscaler", "SGSR 1"), row("CRT filter", "Off"),
            PageItem(PageItem.HEAD, "Speed", "", v), row("Frame rate cap", "60 fps"), row("Full speed below 60 fps", "Games keep their speed when the rate is lower") { on = true; opens = false },
            PageItem(PageItem.SLIDER, "Sound volume", "", v).apply { at = 0.6f }, PageItem(PageItem.TEXT, "What is not set here follows each game.", "", v), PageItem(PageItem.BUTTON, "Reset to defaults", "", v),
        )
    }
    private val tabs = listOf("library" to "Library", "building" to "Building", "graphics" to "Graphics", "screens" to "Screens", "mods" to "Mods", "users" to "Players", "hearth" to "Hearth", "" to "", "look" to "Look and sound", "controls" to "Controls", "app" to "System")
    private fun page(kind: String, key: String, title: String, t: List<Pair<String, String>>) = RowsFacts(kind, key, title, "What games look like and how fast they run.", t, {}, {}, { rows() })
    /** While Skewer matches Hearth: Look, Accent and Sound volume are locked. And a new install starts without matching. */
    @Test fun matched() {
        val p = app.hearth.skewer.SkewerLook.prefs(activity)
        p.edit().clear().commit()
        org.junit.Assert.assertFalse(app.hearth.skewer.SkewerLook.followsHearth(activity)); org.junit.Assert.assertTrue(p.contains("follow_hearth"))
        p.edit().putBoolean("follow_hearth", true).putString("hearth_mode", "dark").putString("hearth_accent", "Amber").putInt("hearth_volume", 45).putInt("sound_volume", 80).commit()
        org.junit.Assert.assertEquals(45, app.hearth.skewer.SkewerLook.volume(activity))
        app.hearth.skewer.SkewerLook.keepVolume(activity, 70)
        org.junit.Assert.assertTrue(app.hearth.skewer.SkewerLook.followsHearth(activity)); org.junit.Assert.assertEquals(45, app.hearth.skewer.SkewerLook.volume(activity))
        val v = View(activity)
        fun row(t: String, l: String) = PageItem(PageItem.ROW, t, l, v).apply { opens = true }
        val l = listOf(PageItem(PageItem.HEAD, "Sound", "", v), row("Sound volume", "As in Hearth. 45%"), PageItem(PageItem.ROW, "Interface sounds", "", v).apply { on = true }, PageItem(PageItem.HEAD, "Look", "", v), row("Look", "As in Hearth. Dark"), row("Accent", "As in Hearth. Amber"))
        shot("rows-look-matched") { RowsPage(RowsFacts("settings", "look", "Look and sound", "Colors, animations, sounds and vibration.", tabs, {}, {}, { l })) {} }
        p.edit().clear().commit()
    }
    /** The accent as in Hearth: all colours on the page, and one locked block while Skewer matches Hearth. */
    @Test fun accents() {
        val v = View(activity); val p = app.hearth.skewer.SkewerLook.prefs(activity)
        fun row(t: String, l: String) = PageItem(PageItem.ROW, t, l, v).apply { opens = true }
        val l = listOf(PageItem(PageItem.HEAD, "Look", "", v), row("Look", "Dark"), row("Accent", "Blue"), PageItem(PageItem.ROW, "Animations", "", v).apply { on = true })
        p.edit().clear().putBoolean("follow_hearth", false).putString("accent", "Fire").commit()
        org.junit.Assert.assertEquals("Orange", app.hearth.skewer.SkewerLook.accentName(activity)); org.junit.Assert.assertEquals(12, app.hearth.skewer.SkewerLook.ACCENTS.size)
        p.edit().putString("accent", "Blue").commit(); jumpTo = "Accent"
        shot("rows-accent") { RowsPage(RowsFacts("settings", "look", "Look and sound", "", tabs, {}, {}, { l })) {} }
        p.edit().clear().putBoolean("follow_hearth", true).putString("hearth_mode", "dark").putString("hearth_accent", "Amber").commit(); jumpTo = "Accent"
        shot("rows-accent-locked") { RowsPage(RowsFacts("settings", "look", "Look and sound", "", tabs, {}, {}, { l.map { if (it.title == "Accent") row("Accent", "As in Hearth. Amber") else it } })) {} }
        p.edit().clear().commit()
    }
    @Test fun settings() = shot("rows-settings") { RowsPage(page("settings", "graphics", "Graphics", tabs)) {} }
    @Test fun light() = shot("rows-light", app.hearth.skewer.firelight.FireMode.Light) { RowsPage(page("settings", "look", "Look and sound", tabs)) {} }
    @Test fun area() { fill(); Model.game = GameShotsTest.facts("Lanternfall"); shot("rows-area") { RowsPage(page("area", "options", "Game options", listOf("graphics" to "Picture and speed", "mods" to "Mods and cheats", "options" to "Game options", "controls" to "Controls", "help" to "Help"))) {} } }
    @Test fun keys() = shot("game-keys") { KeySheet("Name your boat", "", "Lampli", 1, 12, {}, {}, {}) }
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun keysUp() = shot("up-row-keys", w = 616, h = 1245) { KeySheet("Name your boat", "", "Lampli", 1, 12, {}, {}, {}) }
    @Test fun chips() {
        val v = object : View(activity) { override fun onDraw(c: android.graphics.Canvas) { c.drawColor(0xFF24485A.toInt()); app.hearth.skewer.SkewerChips.draw(c, activity, 622f, 40f, 1.5f, 1180f, true, arrayOf("D-pad", "Move"), arrayOf("L1", "R1", "Next"), arrayOf("L2", "R2", "Size"), arrayOf("X", "Hide"), arrayOf("Y", "Tools"), arrayOf("Start", "Done")) } }
        print("chips", v, 1245, 160)
    }
    @Test fun licencesBack() = shot("licences-back") {   // the focus on the back button: the shown licence is only a quiet pill
        app.hearth.skewer.firelight.FireLicences(app.hearth.skewer.firelight.FireApp.Skewer, listOf("Peanuts Native" to "GPL-3.0", "Fraunces" to "OFL-1.1").map { app.hearth.skewer.firelight.FireLicence(it.first, it.second, "Its authors", "The text of the licence.") }, 0, LocalFire.current, animate = false, onBack = {}, backFocused = true, hints = listOf(app.hearth.skewer.firelight.FireHint("A", "Select"), app.hearth.skewer.firelight.FireHint("B", "Back")))
    }
    /** The popup while a kit file is read: the moving light of its line ends where the line ends. */
    @Test fun kitReading() {
        val at = activity.window.decorView
        val f = PopupFacts("Reading the file", listOf(PageItem(PageItem.TEXT, "Lanternfall-1.0.0.pnk", "", at), PageItem(PageItem.PROGRESS, "", "", at).also { it.at = -1f }), listOf(PopupButton("Cancel", false, true, false) {}), -1)
        Popups.open(Popup(activity, { f }, {}))
        // the light moves for ever: frames come only as time goes on, else the test never ends
        org.robolectric.shadows.ShadowChoreographer.setPaused(true); org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))
        try { shot("popup-reading") { androidx.compose.runtime.CompositionLocalProvider(LocalAnim provides true) { PopupHost(activity) {} } } }
        finally { org.robolectric.shadows.ShadowChoreographer.setPaused(false); org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(1)); Popups.open.clear() }
    }
    @Test fun text() = shot("text-entry") { TextEntry("Name of the backup", "Before the lighthouse", {}, {}, {}) }
    /** Several lines: long ones wrap, the caret moves with L2 and R2, Enter is a new line there and "Done" in a field of one line. */
    @Test fun textLines() {
        val some = "DM_ONE=1\nDM_TWO=2\nDM_THREE=3\nDM_FOUR=/storage/emulated/0/Skewer/fonts/a-long-name-that-needs-a-second-line.ttf\nDM_FIVE=5\nDM_SIX=6\nDM_SEVEN="
        var k = Keys(); var got = ""
        shot("text-lines") { TextEntry("Extra environment", some, { k = it }, { got = it }, {}, "DM_WATCH_STALL=25") }
        shot("text-lines-empty") { TextEntry("Extra environment", "", {}, {}, {}, "DM_WATCH_STALL=25") }
        shot("text-lines-typed", before = { GameKeys.letters!!("7"); GameKeys.enter!!(); GameKeys.letters!!("A"); k.l2!!(); k.l2!!(); GameKeys.letters!!("9"); k.start!!() }) { TextEntry("Extra environment", some, { k = it }, { got = it }, {}, "DM_WATCH_STALL=25") }
        org.junit.Assert.assertEquals(some + "79\nA", got)
        got = ""
        shot("text-one-line", before = { GameKeys.enter!!() }) { TextEntry("Name", "Before", { k = it }, { got = it }, {}) }
        org.junit.Assert.assertEquals("Before", got); org.junit.Assert.assertNull(k.l2)
    }
}
