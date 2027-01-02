package app.hearth.skewer.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.asImageBitmap
import app.hearth.skewer.SkewerBackup
import app.hearth.skewer.SkewerLook
import app.hearth.skewer.firelight.FireControllerMode
import app.hearth.skewer.firelight.FireMode
import app.hearth.skewer.firelight.FireShareApp
import app.hearth.skewer.firelight.FireShareWords
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The window of "Share" for logs and reports: which apps are in it and in which order, what the chosen one gets, and the way with the focus in every shape. Invented apps only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class SharingTest : Shots() {
    @Before fun pad() { keysOnly(); SkewerLook.controller(activity, FireControllerMode.On.ordinal); SkewerShare.lastFile(activity).delete() }
    @After fun clean() { RuntimeEnvironment.setFontScale(1f); Popups.open.clear(); SkewerMessage.gone(); SkewerLook.prefs(activity).edit().clear().commit() }
    private val names = listOf("Messages", "Post", "Bluetooth", "Nearby", "Save to cloud", "Letters", "Folder sync", "Signals", "Notes", "Photos", "Mail", "Keep it")
    private val uri = Uri.parse("content://app.hearth.skewer.logs/run.log")
    private val log get() = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).also { it.clipData = android.content.ClipData.newRawUri("run.log", uri) }

    /** An app that takes texts. */
    private fun install(name: String, pack: String, open: Boolean = true, needs: String? = null, type: String = "text/plain", action: String = Intent.ACTION_SEND) {
        val at = ComponentName(pack, "$pack.Take")
        val pm = shadowOf((activity as Context).packageManager)
        pm.addActivityIfNotPresent(at).apply { exported = open; permission = needs; nonLocalizedLabel = name }
        pm.addIntentFilterForActivity(at, IntentFilter(action, type).apply { addCategory(Intent.CATEGORY_DEFAULT) })
    }
    private fun labels(send: Intent = log) = SkewerShare.apps(activity, send).map { it.name }

    @Test fun whichAndInWhichOrder() {
        assertEquals("none", emptyList<String>(), labels())
        for ((i, n) in listOf("otter", "Birch", "Elm", "\u00c4sche").withIndex()) install(n, "com.example.a$i")
        install("Closed", "com.example.closed", open = false); install("Needs more", "com.example.needs", needs = "com.example.NO"); install("Pictures only", "com.example.pictures", type = "image/png")
        install("Skewer", activity.packageName)
        assertEquals("by their names, without Skewer, and none that can't be opened", listOf("\u00c4sche", "Birch", "Elm", "otter"), labels())
        SkewerShare.lastFile(activity).writeText("com.example.a2/com.example.a2.Take"); assertEquals("the one used last first", listOf("Elm", "\u00c4sche", "Birch", "otter"), labels())
        SkewerShare.lastFile(activity).writeText("com.gone/com.gone.Take"); assertEquals("it is gone", 4, labels().size)
        install("Several", "com.example.several", action = Intent.ACTION_SEND_MULTIPLE); assertEquals("for two files at once", listOf("Several"), labels(Intent(Intent.ACTION_SEND_MULTIPLE).setType("text/plain")))
    }

    private fun sharing(apps: List<SkewerShare.App>, name: String = "run-2026-12-31-2314.log") = SkewerShare.Sharing(activity, log, name, "Log \u00B7 312 KB", "Share run.log", apps)

    /** The app gets what Android's popup would have sent, and may read exactly the file in it; one that is gone by now gives a message. */
    @Test fun whatItGets() {
        install("Birch", "com.example.birch"); shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true)
        SkewerShare.choose(sharing(SkewerShare.apps(activity, log)), 0)
        val got = shadowOf(activity).nextStartedActivity
        assertEquals(ComponentName("com.example.birch", "com.example.birch.Take"), got.component); assertEquals(uri, got.getParcelableExtra(Intent.EXTRA_STREAM)); assertEquals(1, got.clipData!!.itemCount); assertEquals(uri, got.clipData!!.getItemAt(0).uri)
        assertEquals("only to read", Intent.FLAG_GRANT_READ_URI_PERMISSION, got.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION))
        assertEquals("com.example.birch/com.example.birch.Take", SkewerShare.lastFile(activity).readText())
        // "used last" is no setting: neither in the settings nor in a backup
        assertFalse("${SkewerLook.prefs(activity).all.keys}", SkewerLook.prefs(activity).all.values.any { "birch" in "$it" })
        val card = File(activity.cacheDir, "card/Hearth").apply { mkdirs() }; assertFalse("birch" in SkewerBackup.write(activity, card)!!.file.readText())
        SkewerShare.choose(sharing(listOf(SkewerShare.App("Gone", ComponentName("com.gone", "com.gone.Take")))), 0)
        assertNull("nothing was opened", shadowOf(activity).nextStartedActivity); assertEquals("and it isn't the one used last", "com.example.birch/com.example.birch.Take", SkewerShare.lastFile(activity).readText())
        // the last tile is Android's own popup, with the same file
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(false); SkewerShare.choose(sharing(emptyList()), 0)
        val popup = shadowOf(activity).nextStartedActivity; assertEquals(Intent.ACTION_CHOOSER, popup.action); assertEquals(uri, popup.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!.getParcelableExtra(Intent.EXTRA_STREAM))
    }

    /** No app at all: what was said before, and no window. */
    @Test fun noApp() {
        var said = 0; var opened = 0
        SkewerShare.find(activity, log, "run.log", "Log", "Share", { said++ }) { opened++ }
        repeat(50) { Thread.sleep(5); settle(8) }; assertEquals(1 to 0, said to opened)
        install("Birch", "com.example.birch"); SkewerShare.find(activity, log, "run.log", "Log", "Share", { said++ }) { opened++ }
        repeat(50) { Thread.sleep(5); settle(8) }; assertEquals(1 to 1, said to opened)
    }

    private fun icon(i: Int): Bitmap = Bitmap.createBitmap(66, 66, Bitmap.Config.ARGB_8888).also { b ->
        val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = listOf(0xFF2E7D32, 0xFFC62828, 0xFF1565C0, 0xFFEF6C00, 0xFF6A1B9A)[i % 5].toInt(); val c = Canvas(b)
        if (i % 2 == 0) c.drawCircle(33f, 33f, 30f, p) else c.drawRoundRect(4f, 4f, 62f, 62f, 12f, 12f, p); p.color = -1; c.drawCircle(33f, 33f, 9f, p)
    }
    private fun many(n: Int, first: String? = null) = (0 until n).map { i -> SkewerShare.App(if (i == 0 && first != null) first else names[i % names.size] + if (i >= names.size) " ${i / names.size + 1}" else "", ComponentName("com.example.x$i", "com.example.x$i.Take")) }

    private fun window(name: String, n: Int, w: Int, h: Int, mode: FireMode = FireMode.Dark, keep: Boolean = true, file: String = "run-2026-12-31-2314.log", first: String? = null, back: View.() -> Unit = {}) {
        fill(); at(); val s = sharing(many(n, first), file); s.apps.forEachIndexed { i, x -> s.tiles[i] = FireShareApp(x.name, icon(i).asImageBitmap()) }
        fun frames(v: View) = repeat(3) { settle(120); v.draw(Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))) }
        shot("share-$name", mode, w, h, keep = keep, before = { SkewerShare.show(s); settle(600) }, look = { v ->
            val p = Popups.top(activity)!!; val all = s.tiles.map { it.name }; assertEquals("$name: the first one has the focus", all[0], p.at)
            assertEquals(FireShareWords.ANDROID, all.last()); assertTrue("${Room.labels(v)}", Room.labels(v).containsAll(listOf("A, Select", "B, Back")))
            assertEquals("$name: nothing is squashed", emptyList<String>(), Room.squashed(v))
            fun go(what: Int): String { v.dispatchKeyEvent(android.view.KeyEvent(0, what)); v.dispatchKeyEvent(android.view.KeyEvent(1, what)); frames(v); return p.at!! }
            // how many stand in a row: right until it goes no further
            var cols = 1; while (cols < 9 && go(22) == all.getOrNull(cols)) cols++
            assertEquals("$name: the end of the row", all[minOf(cols, all.size) - 1], p.at)
            while (p.at != all[0]) go(21)
            // down to the last row and up again, every tile with the focus is in sight
            var i = 0
            while (i / cols < (all.size - 1) / cols) { i = minOf(i + cols, all.size - 1); assertEquals("$name: down", all[i], go(20)); val b = Focused.bounds!!; assertTrue("$name: $b in sight", b.top > 0 && b.bottom < v.height - 56 * 1.5f * app.hearth.skewer.SkewerScale.of(activity)) }
            assertEquals("$name: no further", all[i], go(20)); if (i % cols < cols - 1 && i < all.size - 1) go(22)
            while (i >= cols) { val was = all.indexOf(p.at); i = was - cols; assertEquals("$name: up", all[i], go(19)) }
            v.back()
            Popups.back(p); frames(v); assertNull("B closes it", Popups.top(activity)); assertEquals("the focus is where it was", "Copper Tides", HomeState.at)
        }) { Box { Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) {} } }
    }
    private fun shape(form: String, w: Int, h: Int) {
        for (n in listOf(0, 1, 12, 40)) { window("$form-$n", n, w, h, keep = n == 12) }
        window("$form-long", 12, w, h, file = "run-of-a-game-with-a-very-long-name-that-nobody-reads-any-more-2026-12-31-231407.log", first = "An app whose name goes on and on and on")
        RuntimeEnvironment.setFontScale(1.3f); window("$form-large", 12, w, h)
    }
    private fun at() { HomeState.at = "Copper Tides" }
    @Test fun wide() { shape("wide", 1245, 700); RuntimeEnvironment.setFontScale(1f); window("light", 12, 1245, 700, FireMode.Light); window("amoled", 12, 1245, 700, FireMode.Amoled) }
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun classic() = shape("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun square() = shape("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun sideways() = shape("low", 1170, 540)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun upright() = shape("up", 616, 1245)

    /** With "See-through menus" it is glass as every list to choose from; from a window with buttons, and on AMOLED, it is solid. */
    @Test fun glassOrSolid() {
        fun seen(on: Boolean, mode: FireMode, behind: Boolean): Bitmap {
            fill(); at(); solid(); SkewerLook.prefs(activity).edit().putBoolean("see_through", on).commit(); var b: Bitmap? = null
            shot("share-glass-${mode.name.lowercase()}", mode, keep = on && !behind && mode == FireMode.Dark, before = {
                glass(); if (behind) Popups.open(Popup(activity, { PopupFacts("A window", listOf(PageItem(PageItem.TEXT, "It says something.", "", View(activity))), listOf(PopupButton("Done", true, true, false) {}), -1) }) {}); SkewerShare.show(sharing(many(6))); settle(600)
            }, look = { v -> b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) } }) { Box { Covered(activity) { HomeScreen(home) {} }; PopupHost(activity) {} } }
            Popups.open.clear(); return b!!
        }
        assertFalse("glass", seen(true, FireMode.Dark, false).sameAs(seen(false, FireMode.Dark, false)))
        assertTrue("solid from a window", seen(true, FireMode.Dark, true).sameAs(seen(false, FireMode.Dark, true))); assertTrue("solid on AMOLED", seen(true, FireMode.Amoled, false).sameAs(seen(false, FireMode.Amoled, false)))
    }

    /** "Print" once, whatever print services there are, with the kit's printer: the one used last, else Android's, else the first. A printer's app with a name of its own stays. */
    @Test fun printOnce() {
        fun service(pack: String) { val at = ComponentName(pack, "$pack.Service"); shadowOf((activity as Context).packageManager).run { addServiceIfNotPresent(at); addIntentFilterForService(at, IntentFilter(app.hearth.skewer.firelight.FirePrint.SERVICE)) } }
        fun prints() = SkewerShare.apps(activity, log).filter { it.print }.map { it.at.packageName }
        install("Birch", "com.example.birch"); assertEquals("none", emptyList<String>(), prints()); service("com.android.bips"); install("Print", "com.android.bips"); assertEquals("one", listOf("com.android.bips"), prints())
        for (x in listOf("com.example.printa", "com.example.printb")) { service(x); install("Print", x) }; service("com.example.ink"); install("Ink and paper", "com.example.ink")
        assertEquals("of three Android's", listOf("com.android.bips"), prints()); assertEquals(listOf("Birch", "Ink and paper", "Print"), labels())
        SkewerShare.lastFile(activity).writeText("com.example.printb/com.example.printb.Take"); assertEquals("the one used last", listOf("com.example.printb"), prints()); assertEquals("Print", labels()[0])
        assertEquals(app.hearth.skewer.firelight.FireShareSign.Print, sharing(SkewerShare.apps(activity, log)).tiles[0].sign); assertEquals(app.hearth.skewer.firelight.FireShareSign.Android, sharing(emptyList()).tiles.last().sign)
    }

    /** Hearth's icon pack: only while Skewer matches Hearth; one that is gone, or none, leaves every app its own icon. It is in no backup. */
    @Test fun iconPack() {
        val p = SkewerLook.prefs(activity); assertEquals("", SkewerLook.iconPack(activity)); assertNull(SkewerShare.pack(activity))
        p.edit().putBoolean("follow_hearth", true).putString("hearth_icon_pack", "com.example.pack").commit(); assertEquals("com.example.pack", SkewerLook.iconPack(activity)); assertNull("it isn't there", SkewerShare.pack(activity))
        install("Birch", "com.example.birch"); SkewerShare.icon(activity, SkewerShare.apps(activity, log)[0], SkewerShare.pack(activity))   // its own, and no crash
        val card = File(activity.cacheDir, "card/Hearth").apply { mkdirs() }; val text = SkewerBackup.write(activity, card)!!.file.readText(); assertFalse("icon_pack" in text || "com.example.pack" in text)
        p.edit().putBoolean("follow_hearth", false).commit(); assertEquals("matching switched off", "", SkewerLook.iconPack(activity))
    }

    /** Over a running game: our own window, and every button is its own; B, Back and a tap beside it close only it; where it can't open, Android's popup does. */
    @Test fun overAGame() {
        fun open(s: SkewerShare.Sharing = sharing(many(7))): android.app.Dialog? { org.robolectric.shadows.ShadowDialog.reset(); SkewerShare.above(s, true); settle(600); return org.robolectric.shadows.ShadowDialog.getLatestDialog() }
        fun frames(v: View) = repeat(3) { v.measure(View.MeasureSpec.makeMeasureSpec(1245, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY)); v.layout(0, 0, 1245, 700); v.draw(Canvas(Bitmap.createBitmap(1245, 700, Bitmap.Config.ARGB_8888))); settle(200) }
        fun press(d: android.app.Dialog, code: Int): Boolean { val a = d.dispatchKeyEvent(android.view.KeyEvent(0, code)); d.dispatchKeyEvent(android.view.KeyEvent(1, code)); return a }
        val cb = dev.peanuts.ingame.Pop.keys.apply(-1)
        for (how in listOf("B", "Back")) {
            val d = open()!!; frames(d.window!!.decorView); assertTrue("$how: it shows", d.isShowing)
            for (k in listOf(android.view.KeyEvent.KEYCODE_BUTTON_X, android.view.KeyEvent.KEYCODE_BUTTON_Y, android.view.KeyEvent.KEYCODE_BUTTON_START, android.view.KeyEvent.KEYCODE_BUTTON_L1, android.view.KeyEvent.KEYCODE_BUTTON_R2)) assertTrue("the window keeps $k", press(d, k))
            assertTrue("and stays", d.isShowing); press(d, if (how == "B") cb[1] else android.view.KeyEvent.KEYCODE_BACK); settle(200); assertFalse("$how closes it", d.isShowing); assertNull("nothing was opened", shadowOf(activity).nextStartedActivity)
        }
        // a screen that can't be used any more
        val dead = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).get()
        val s = SkewerShare.Sharing(dead, log, "run.log", "Log", "Share run.log", many(3)); org.robolectric.shadows.ShadowDialog.reset(); SkewerShare.above(s, true); settle(200)
        val popup = shadowOf(dead).nextStartedActivity; assertTrue("${popup?.action}, ${org.robolectric.shadows.ShadowDialog.getLatestDialog()?.isShowing}", popup?.action == Intent.ACTION_CHOOSER || org.robolectric.shadows.ShadowDialog.getLatestDialog()?.isShowing == true)
    }
    private fun overGame(form: String, w: Int, h: Int) { for (large in listOf(false, true)) { RuntimeEnvironment.setFontScale(if (large) 1.3f else 1f); val s = sharing(many(7)); s.apps.forEachIndexed { i, x -> s.tiles[i] = FireShareApp(x.name, icon(i).asImageBitmap()) }
        shot("share-game-$form${if (large) "-large" else ""}", w = w, h = h, look = { v -> assertTrue(Room.labels(v).containsAll(listOf("A, Select", "B, Back"))) }) { Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF24485A))) { androidx.compose.runtime.CompositionLocalProvider(app.hearth.skewer.firelight.LocalFireBand provides true) { SkewerShare.Card(s, null, {}, {}) {} } } } } }
    @Test fun gameWide() = overGame("wide", 1245, 700)
    @Test @Config(qualifiers = "w640dp-h480dp-land-hdpi") fun gameClassic() = overGame("43", 960, 720)
    @Test @Config(qualifiers = "w480dp-h480dp-notlong-port-hdpi") fun gameSquare() = overGame("square", 720, 720)
    @Test @Config(qualifiers = "w780dp-h360dp-land-hdpi") fun gameSideways() = overGame("low", 1170, 540)
    @Test @Config(qualifiers = "w411dp-h830dp-port-hdpi") fun gameUpright() = overGame("up", 616, 1245)

    /** From the screen of a game that stopped: the same window, solid. */
    @Test fun overAStoppedGame() {
        val s = sharing(many(7)); var keys: Keys? = null; var picked = -1; var left = 0
        shot("share-stopped", look = { v -> Focused.click!!.invoke(); settle(200); assertEquals(0, picked); keys!!.b!!.invoke(); assertEquals(1, left) }) { SkewerShare.Card(s, null, { keys = it }, { left++ }) { picked = it } }
    }
}
