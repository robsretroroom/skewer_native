package dev.peanuts.ui

import android.view.View
import android.widget.FrameLayout
import app.hearth.skewer.ui.DeepPage
import app.hearth.skewer.ui.PageItem
import app.hearth.skewer.ui.RowsFacts
import app.hearth.skewer.ui.Shots
import app.hearth.skewer.ui.downloads
import dev.peanuts.update.Offer
import dev.peanuts.update.Updates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A download looks the same everywhere: Skewer's own update from Peanuts' real page, a kit, a driver, and what is no download. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class DownloadsTest : Shots() {
    private fun put(name: String, v: Any?) = Updates::class.java.getDeclaredField(name).apply { isAccessible = true }.set(null, v)
    private fun set(phase: Updates.Phase, done: Long) {
        put("offer", Offer("v0.3.0", "0.3.0", "New things", "Skewer.apk", "https://github.com/x", 62_000_000, "", "GitHub", null, false) { true })
        put("phase", phase); put("done", done); put("total", 62_000_000L)
    }
    private fun items(): List<PageItem> {
        val f = UpdatePage::class.java.getDeclaredField("source").apply { isAccessible = true }
        f.set(null, java.lang.reflect.Proxy.newProxyInstance(f.type.classLoader, arrayOf(f.type)) { _, m, _ -> if (m.returnType == java.lang.Boolean.TYPE) false else null })
        val a = Robolectric.buildActivity(UpdatePage::class.java).setup().get(); settle()
        val under = a.findViewById<FrameLayout>(android.R.id.content).getChildAt(0) as android.view.ViewGroup
        return SkewerBridge.page(under).also { l -> l.forEach { println("STATE UPDATE ${it.kind} '${it.title}' '${it.line}' ${it.at}") } }
    }
    private fun x(k: Int, t: String, l: String = "", f: PageItem.() -> Unit = {}) = PageItem(k, t, l, View(activity)).apply(f)

    @Test fun update() {
        set(Updates.Phase.RUNNING, 32_240_000)
        val l = downloads(items())
        val p = l.single { it.kind == PageItem.PROGRESS }
        assertEquals("Version 0.3.0 is available", p.title); assertEquals("Downloading from GitHub", p.line); assertEquals(0.52f, p.at, 0.001f)
        assertTrue(l.none { Regex("[0-9]+ ?%.*").matches(it.title) || it.title.startsWith("Downloading ") })
        shot("page-update-runs") { DeepPage(RowsFacts("page", "UpdatePage", "", "", emptyList(), {}, {}, { l }), {}) }
        set(Updates.Phase.PAUSED, 32_240_000)
        assertEquals("Paused", downloads(items()).single { it.kind == PageItem.PROGRESS }.line)
        set(Updates.Phase.NONE, 0); put("offer", null)
    }

    @Test fun others() {
        val kit = downloads(listOf(x(PageItem.TEXT, "Echo Harbor, build kit 1.3"), x(PageItem.TEXT, "Downloading, 2 MB of 5 MB"), x(PageItem.PROGRESS, "") { at = 0.4f })).single()
        assertEquals("Echo Harbor, build kit 1.3", kit.title); assertEquals("Downloading, 2 MB of 5 MB", kit.line)
        val many = listOf(x(PageItem.TEXT, "3 of 12 kits"), x(PageItem.PROGRESS, "") { at = 0.25f })
        assertEquals("kits that are counted stay as they are", many.map { it.title }, downloads(many).map { it.title })
        val v = View(activity)
        val l = listOf(PageItem(PageItem.ROW, "1.3", "Downloading, 2 MB of 5 MB", v).apply { loads = 0.4f }, PageItem(PageItem.ROW, "1.4", "Downloading", v).apply { loads = -1f }, PageItem(PageItem.ROW, "1.2", "From 12 December", v).apply { value = "Get" }, kit)
        shot("downloads-rows") { DeepPage(RowsFacts("popup", app.hearth.skewer.ui.VERSIONS, app.hearth.skewer.ui.VERSIONS, "", emptyList(), {}, {}, { l }), {}) }
    }
}
