package app.hearth.skewer.ui

import android.app.Activity
import android.view.KeyEvent
import java.time.Duration
import org.robolectric.Shadows.shadowOf

/**
 * Goes through a page of Skewer's as a player with a controller does: down to its end, A on every row. Each popup that opens must have the focus on the
 * right button within a moment, keep it inside, give it back to its row, and show every button in its full height; and the text beside the rows has to fit. [small]: on the smallest
 * screen, where only that is looked at and no picture is kept. What went wrong comes back as a list; every popup is printed (STATE POPUP).
 */
class Walk(private val page: String, private val pictures: MutableSet<String>, private val small: Boolean = false) {
    val wrong = ArrayList<String>()
    companion object {
        /** The view whose frames are drawn: Compose lays out as it draws, and no window draws here. */
        var view: android.view.View? = null
        private val paper = android.graphics.Canvas(android.graphics.Bitmap.createBitmap(1245, 700, android.graphics.Bitmap.Config.ARGB_8888))
        /** The layout in the middle of a frame, after what moves and before what looks at the result, as Android does it: without it a list that jumps to the focus jumps twice as far. */
        private var asked = false
        private var drawn = false
        private val layout = Runnable { asked = false; drawn = true; view?.takeIf { v -> v.isAttachedToWindow && v.width > 0 }?.let { v -> runCatching { v.draw(paper) } } }
        private fun ask() { if (!asked) { asked = true; android.view.Choreographer::class.java.getMethod("postCallback", Int::class.javaPrimitiveType, Runnable::class.java, Any::class.java).invoke(android.view.Choreographer.getInstance(), 3, layout, null) } }
        fun fresh() { asked = false; drawn = false }
        fun idle(ms: Long) = repeat((ms / 20).toInt().coerceAtLeast(1)) {
            ask()
            val apply = { androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }
            apply(); if (!drawn) view?.takeIf { v -> v.isAttachedToWindow && v.width > 0 }?.let { v -> runCatching { v.draw(paper) } }; apply()   // once for each step is enough, and twice takes too long
            drawn = false
            shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(20)); Thread.sleep(8)
        }
        fun slug(s: String) = s.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(28)
        fun keys() { Class.forName("org.robolectric.shadows.ShadowWindowManagerGlobal").getDeclaredMethod("setInTouchMode", Boolean::class.javaPrimitiveType).apply { isAccessible = true }.invoke(null, false) }
    }

    /** Two windows with nearly the same name each have a picture of their own: what Android is asked for, and what the night's builds need. */
    private fun named(title: String) = "pop-" + if (title == "Allow alarms?") "allow-alarms-access" else slug(title)
    private fun Layer.send(code: Int) { key(KeyEvent(KeyEvent.ACTION_DOWN, code)); idle(20); key(KeyEvent(KeyEvent.ACTION_UP, code)); idle(80) }
    /** Pages with the names of real games, or with what a server says today: walked through like the others, but no picture of them is kept. */
    private val unseen = Regex("(page|end)-(gamecatalogpage|kitspage-companions|readinessactivity).*|end-(driveractivity|settings-about)|pop-mod-kits|pop-make-a-hearth-folder|pop-what-changed|page-driveractivity-.*")
    private fun picture(name: String, l: Layer) { if (!small && !unseen.matches(name) && pictures.add(name)) runCatching { Shots.put(name, l.view) }.onFailure { println("STATE NOPIC $name $it") } }

    private val dumped = HashSet<String>()
    /** Peanuts' own rows of a page or a popup, as Skewer reads them. */
    private fun say(name: String, l: List<PageItem>) { if (!small && dumped.add(name)) for (i in l) println("STATE ROW $name | ${listOf("HEAD", "ROW", "TEXT", "BUTTON", "SLIDER", "FIELD", "PROGRESS", "PICTURE").getOrElse(i.kind) { "?" }} | ${i.title.replace("<", "(").take(160)} | ${i.line.replace("<", "(").take(120)} | on=${i.on} lit=${i.lit} picked=${i.picked} pic=${i.picture != null} ${i.view.javaClass.simpleName}") }
    private fun dump(name: String, a: Activity) { (a.findViewById<android.view.ViewGroup>(android.R.id.content)?.getChildAt(0) as? android.view.ViewGroup)?.let { if (a.javaClass.simpleName != "MainActivity") say(name, dev.peanuts.ui.SkewerBridge.page(it)) } }

    /** [again]: opens the page anew when a press led away from it. */
    fun go(a: Activity, skip: Regex? = null, again: () -> Unit = {}) {
        val l = Layers.of(a) ?: run { wrong += "$page: no screen of Skewer's"; return }
        view = l.view
        SkewerMessage.gone(); idle(400)
        val here = l.place()
        picture("page-" + slug(page), l)
        Popups.top(a)?.let { p ->   // a page that is only a question
            println("STATE POPUP $page | | ${p.title} | wants ${p.first} | has ${p.at} | ${if (p.at == p.first) "ok" else "WRONG"}")
            if (p.at != p.first) wrong += "$page: the popup ${p.title} wants the focus on ${p.first}, it is on ${p.at}"
            wrong += Room.squashed(l.view).map { "$page: $it" }; picture(named(p.title), l); return
        }
        RowsState.focused = ""; RowsState.fade = { null }
        dump(page, a)
        var stops = 0
        var last: Any? = null
        // to the top first
        run { var up = 0; repeat(60) { val was = Focused.last; l.send(KeyEvent.KEYCODE_DPAD_UP); if (Focused.last === was) up++ else up = 0; if (up > 1) return@run } }
        l.send(KeyEvent.KEYCODE_DPAD_DOWN)
        while (stops < 70 && Focused.last !== last) {
            last = Focused.last
            stops++
            val opener = Focused.last
            val title = RowsState.focused
            println("STATE STOP $page | $title")
            if (skip == null || !skip.containsMatchIn(title)) {
                // the row with the focus stands clear of the list's soft fade once the list has come to rest
                var waits = 0
                while (RowsState.fade() != null && waits++ < 30) idle(40)
                RowsState.fade()?.let { wrong += "$page, $title: the row with the focus stands in the fade: $it" }
                if (!RowsState.inSight()) println("STATE SIGHT $page | $title | ${RowsState.where()}")
                Room.about(l.view)?.let { wrong += "$page, $title: beside it $it" }
                SkewerMessage.gone(); l.send(KeyEvent.KEYCODE_BUTTON_A)
                idle(500)
                var deep = 0
                while (Popups.top(a) != null && deep < 4) {
                    val p = Popups.top(a)!!
                    if (p.at == null) { println("STATE LATE $title | touch ${l.view.isInTouchMode} focus ${l.view.hasFocus()} of ${a.window.decorView.findFocus()?.javaClass?.simpleName} window ${l.view.hasWindowFocus()}"); idle(1500); println("STATE LATER $title | ${p.at}") }
                    val ok = p.first == null || p.at != null && p.at == p.first
                    println("STATE POPUP $page | $title | ${p.title} | wants ${p.first} | has ${p.at} | ${if (ok) "ok" else "WRONG"}")
                    if (!ok) wrong += "$page, $title: the popup ${p.title} wants the focus on ${p.first}, it is on ${p.at}"
                    picture(named(p.title.ifEmpty { title }), l)
                    p.read.get().let { f -> say("pop " + p.title, f.items); println("STATE BUTTONS ${p.title} | " + f.buttons.joinToString { it.label }) }
                    wrong += Room.squashed(l.view).map { "$page, $title: $it" }
                    if (!small) repeat(3) { l.send(KeyEvent.KEYCODE_DPAD_UP) }; if (!small) repeat(12) { l.send(KeyEvent.KEYCODE_DPAD_DOWN) }
                    // Peanuts' own window stays unseen under the popup: with the focus it would swallow every button
                    org.robolectric.shadows.ShadowDialog.getShownDialogs().filter { it.isShowing && it.window?.attributes?.alpha == 0f }.forEach { d ->
                        if (d.window!!.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE == 0) wrong += "$page, $title: the unseen window of ${p.title} can take the focus"
                    }
                    if (Popups.top(a) === p && Focused.last === opener) wrong += "$page, $title: the focus left the popup ${p.title}"
                    l.send(KeyEvent.KEYCODE_BACK)
                    idle(400)
                    if (Popups.top(a) === p) { l.send(KeyEvent.KEYCODE_BUTTON_B); idle(400) }
                    if (Popups.top(a) === p) { println("STATE STAYS $page | $title | ${p.title}"); Popups.closed(p); idle(300) }
                    else if (Popups.top(a) == null && l.place() == here && Focused.last !== opener && RowsState.focused != title) wrong += "$page, $title: after ${p.title} the focus is on ${RowsState.focused}"
                    deep++
                }
                if (l.place() != here || !l.shows) { println("STATE WENT $page | $title | ${l.place()}"); if (l.shows) picture("page-" + slug(page + " " + title), l); 
                    if (l.shows) { l.send(KeyEvent.KEYCODE_BUTTON_B); idle(700) }   // back as the player goes back: to the same row
                    if (l.place() == here) { if (!RowsState.held || RowsState.focused != title) wrong += "$page, $title: back from its page the focus is on ${RowsState.focused}, shown ${RowsState.held}" }
                    else {
                        println("STATE BACKTO ${l.place()} from $title")
                        again(); idle(700); if (l.place() != here) return }
                }
                if (GameKeys.letters != null) { picture("type-" + slug(title), l); l.send(KeyEvent.KEYCODE_BUTTON_B); idle(300) }
            }
            last = Focused.last
            l.send(KeyEvent.KEYCODE_DPAD_DOWN)
        }
        idle(400)
        picture("end-" + slug(page), l)
        dump("$page end", a)
        println("STATE WALKED $page | $stops stops | last ${RowsState.focused}")
        if (stops <= 1) println("STATE SHORT $page")
    }
}
