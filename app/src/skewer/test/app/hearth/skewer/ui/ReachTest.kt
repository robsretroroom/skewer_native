package app.hearth.skewer.ui

import android.view.View
import app.hearth.skewer.SkewerLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every action of the menus can be reached (the guide, "Menus"): an action may leave a menu only if it has another place in every form. The actions are those of
 * the menus of 0.3.0-rc14, by name. The way to each is walked as a player walks it: what can be pressed on the library, in its Start menu, in the menu of X or a
 * long press, and, where A or a row "Game page" leads there, on the game's page and in its own menu. That the rows of the settings are there, [ReachSettingsTest] looks at.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
abstract class ReachBase(private val w: Int, private val h: Int) : Shots() {
    private val did = ArrayList<String>()
    private val acts = object : GameActions {
        override fun page(area: String?) { did += "page $area" }
        override fun start() { did += "start" }
        override fun builds() { did += "builds" }
        override fun focused() {}
        override fun remove() { did += "remove" }
    }
    private val name = "Bramble & Bone"
    private val id = "0100000000000ABC"
    private var keys = Keys()
    private var built = 0
    private val upright get() = h > w

    private val areas = listOf("Mods and cheats", "Saves", "Picture and speed", "Game options", "Controls", "Companion", "amiibo", "Advanced", "Help")
    private fun actions(kind: Int, listed: Boolean): List<String> = when {
        kind == 0 -> listOf("Play", "Favorite") + areas + listOf("Build again", "Remove from list\u2026")
        kind == 1 -> listOf("Build", "Favorite", "Help") + if (upright) listOf("What goes into the build") else emptyList()
        kind == 2 && listed -> listOf("Show the build", "Favorite") + areas + "Remove from list\u2026"
        kind == 2 -> listOf("Show the build", "Favorite", "Help")
        else -> listOf("Favorite", "Help")
    }

    /** The tiles Peanuts' page has for such a game (SkewerBridge.game). */
    private fun facts(kind: Int, listed: Boolean): GameFacts {
        val all = listOf("graphics" to "Picture and speed", "mods" to "Mods and cheats", "companion" to "Companion", "saves" to "Saves", "options" to "Game options", "controls" to "Controls", "amiibo" to "amiibo", "build" to "Build", "files" to "Storage", "help" to "Help", "advanced" to "Advanced")
        val tiles = (if (kind == 0 || listed) all else all.filter { it.first in setOf("files", "help") || kind == 2 && it.first == "build" }).map { GameTile(it.first, it.second, "") }
        return GameFacts(id, name, listed, when (kind) { 0 -> "Play"; 1 -> "Build"; 2 -> "Show the build"; else -> null }, if (kind == 3) null else Runnable {}, null, "", false, null, null, null, null, tiles, {}, {})
    }

    /** The library's own activity, as in the app: the menu asks through it whether the game knows amiibo, and this one does. */
    @org.junit.Before fun library() {
        keysOnly()   // before the window is made
        dev.peanuts.amiibo.AmiiboStand.seen(activity.filesDir, id)
        SkewerPages::class.java.getDeclaredField("layer").apply { isAccessible = true }.set(null, Layer(activity, { "" }) {})
    }

    private fun frame(v: View) { repeat(3) { settle(200); v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888))) }; settle(300) }
    private fun tap(v: View, what: String, ms: Long = 60) = Room.tap(v, what) { settle(ms) }.also { frame(v) }

    /** One case: [kind] and [listed] of the game, [view] of the library, [first]: "Open game page first", [at]: where the focus is. */
    private fun reach(case: String, pad: Boolean, kind: Int, listed: Boolean, view: Int = 0, first: Boolean = true, at: String = id, search: Boolean = false): List<String> {
        val who = "$case, ${if (pad) "controller" else "touch"}, $w x $h"
        val found = LinkedHashSet<String>()
        fill(); view(view); SkewerLook.prefs(activity).edit().putBoolean("game_page_first", first).commit()
        Model.home(games().map { g -> if (g.name != name) (if (g.kind == 2) HomeGame(g.id, g.name, "Ready", 0, -1, false, 0, 0, null, true, acts) else g) else HomeGame(id, g.name, "", kind, if (kind == 2) 40 else -1, false, if (at == "continue") System.currentTimeMillis() else 0, 0, null, listed, acts) }, false, true, listOf("/storage/games"), false, null)
        Model.icons[id] = picture(name); Model.details[id] = Model.details.getValue(name)
        HomeState.at = at
        if (search) { HomeState.words = "bram"; HomeState.search = true }
        if (pad) Hand.pressed(android.view.KeyEvent(0, android.view.KeyEvent.KEYCODE_BUTTON_A)) else Hand.touched()
        FireUsed.set(pad)
        did.clear()
        var page = false
        shot("reach", w = w, h = h, keep = false, look = { v ->
            found += Room.pressable(v)
            if (search && pad) { keys.r1!!.invoke(); frame(v) }
            // X, or a finger that stays; in Showcase the button for it
            if (pad) { keys.x!!.invoke(); frame(v) } else if (view == 2 && tap(v, "Options")) Unit else assertTrue("$who: a long press", tap(v, if (at == "continue") (if (Room.texts(v).contains("CONTINUE")) "CONTINUE" else "Continue") else name, 800))
            val menu = Room.pressable(v)
            assertTrue("$who: the menu shows: $menu", "Favorite" in menu && menu.any { kind == 3 || it.startsWith("Remove from") || it == "Help" || it == "Show the build" || it == "Build" || it == "Game page" })
            found += menu
            if ("Game page" in menu) { assertTrue(Room.press(v, "Game page")); frame(v); assertEquals("$who: Game page", listOf("page null"), did); page = true }
            else {
                keys.b!!.invoke(); frame(v)
                // a finger takes the hint "Open" in Showcase, or, where no hints show (a narrow screen), the cover itself
                if (pad) Focused.click!!.invoke() else assertTrue("$who: opening it", if (view == 2) tap(v, if (upright) "Play" else "Open") || tap(v, name) else tap(v, if (at == "continue") "Play" else name))
                frame(v)
                page = "page null" in did
            }
        }) { HomeScreen(home) { keys = it } }
        HomeState.search = false; HomeState.options = null
        if (page) {
            var x: (() -> Unit)? = null
            shot("reach", w = w, h = h, keep = false, look = { v ->
                found += Room.pressable(v)
                if (pad) x?.invoke() else if ("Options" in Room.labels(v)) tap(v, "Options")
                frame(v); found += Room.pressable(v)
            }) { GameScreen(facts(kind, listed)) { x = it.x } }
        }
        val gone = actions(kind, listed).filter { it !in found }
        println("STATE REACH $who | page $page | gone $gone")
        return gone.map { "$who: $it" }
    }

    private fun game(pad: Boolean) {
        val gone = reach("ready", pad, 0, true) + reach("ready, in the list", pad, 0, true, 1) + reach("ready, Showcase", pad, 0, true, 2) +
            reach("ready, no page first", pad, 0, true, first = false) + reach("ready, Showcase, no page first", pad, 0, true, 2, false) +
            reach("Continue", pad, 0, true, at = "continue") + reach("Continue, no page first", pad, 0, true, first = false, at = "continue") +
            reach("building", pad, 2, true) + reach("building for the first time", pad, 2, false) + reach("building, no page first", pad, 2, true, first = false) + reach("building, Showcase", pad, 2, true, 2) +
            reach("not built", pad, 1, false) + reach("not supported", pad, 3, false) +
            reach("search", pad, 0, true, search = true) + reach("search, no page first", pad, 0, true, first = false, search = true) + reach("search, building", pad, 2, true, search = true)
        assertEquals("every action of a game can be reached", emptyList<String>(), gone)
    }

    private fun library(pad: Boolean) {
        val gone = ArrayList<String>()
        for (view in 0..2) {
            val found = LinkedHashSet<String>()
            for (tab in listOf("all", "build")) {
                fill(); view(view); HomeState.tab = tab
                if (pad) Hand.pressed(android.view.KeyEvent(0, android.view.KeyEvent.KEYCODE_BUTTON_A)) else Hand.touched()
                FireUsed.set(pad)
                shot("reach", w = w, h = h, keep = false, look = { v ->
                    found += Room.pressable(v)
                    // the row at the bottom takes a finger itself: only a tap shows that it does
                    if ("Builds" !in found && !pad) Room.called(v, "Builds")?.let { b -> built = 0; Room.finger(v, b.centerX(), b.centerY()) { settle(60) }; frame(v); if (built == 1) found += "Builds" }
                    if (pad) { keys.start!!.invoke(); frame(v) } else assertTrue("Menu", tap(v, "Menu"))
                    assertTrue("the Start menu shows", HomeState.start); found += Room.pressable(v)
                }) { HomeScreen(object : HomeActions by home { override fun builds() { built++ } }) { keys = it } }
                HomeState.start = false
            }
            val all = found.map { if (it.startsWith("Build all")) "Build all" else it }.toSet()
            for (x in listOf("Settings", "View", "Sort by", "Builds", "Build all", "Look for new games")) if (x !in all) gone += "view $view, ${if (pad) "controller" else "touch"}, $w x $h: $x"
            // their rows stand in Settings (ReachSettingsTest)
            for (x in listOf("Game folder", "Theme", "Interface sounds")) if (x !in all && "Settings" !in all) gone += "view $view: $x"
        }
        assertEquals("every action of the library can be reached", emptyList<String>(), gone)
    }
    @org.junit.After fun off() { FireUsed.set(false); SkewerLook.prefs(activity).edit().clear().commit(); HomeState.tab = "all"
        SkewerPages::class.java.getDeclaredField("layer").apply { isAccessible = true }.set(null, null) }
    @Test fun gameWithAController() = game(true)
    @Test fun gameByTouch() = game(false)
    @Test fun libraryWithAController() = library(true)
    @Test fun libraryByTouch() = library(false)
}

/** Whether a controller is in use, as the kit remembers it. */
internal object FireUsed {
    @Suppress("UNCHECKED_CAST")
    private val used by lazy { app.hearth.skewer.firelight.FireController::class.java.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(app.hearth.skewer.firelight.FireController) as androidx.compose.runtime.MutableState<Boolean> }
    fun set(on: Boolean) { used.value = on }
}

class ReachWideTest : ReachBase(1245, 700)
@Config(qualifiers = "w640dp-h480dp-land-hdpi") class ReachClassicTest : ReachBase(960, 720)
@Config(qualifiers = "w411dp-h830dp-port-hdpi") class ReachUprightTest : ReachBase(616, 1245)
