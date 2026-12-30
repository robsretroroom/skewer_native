package app.hearth.skewer.ui

import androidx.compose.foundation.layout.Box
import app.hearth.skewer.SkewerBackup
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.StorageVolumeBuilder

/** An update on a device with a Hearth folder on its own storage and one on the card, and none chosen: the window asks, and starts on what changes nothing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
open class UpdateAskTest : Shots() {
    protected open val w = 1245
    protected open val h = 700

    @Test fun asks() {
        keysOnly()
        app.hearth.skewer.SkewerLook.prefs(activity).edit().clear().commit()
        val roots = listOf("own", "card").map { File(activity.cacheDir, it).also { f -> f.deleteRecursively(); f.mkdirs() } }
        val storage = shadowOf(activity.getSystemService(android.os.storage.StorageManager::class.java))
        roots.forEachIndexed { i, r -> storage.addStorageVolume(StorageVolumeBuilder("v$i", r, "v$i", android.os.Process.myUserHandle(), "mounted").setIsPrimary(i == 0).build()) }
        roots.forEach { SkewerBackup.make(it) }
        assertEquals("two are there", 2, SkewerBackup.folders(activity).size)
        assertFalse("the update waits", SkewerUpdate.backedUp(activity))
        for (i in 0 until 60) { Thread.sleep(30); settle(16); if (Popups.top(activity) != null) break }
        val p = Popups.top(activity)!!
        shot("update-no-backup", w = w, h = h, keep = w == 1245, look = { v ->
            val all = Room.texts(v).joinToString("\n")
            for (x in listOf("Update without a backup?", "Two Hearth folders were found", "\u201CBack up now\u201D", "Update anyway")) assertTrue("$x in $all", x in all)
            assertEquals("the focus", "Not now", p.at); assertTrue("no button is squashed", Room.squashed(v).isEmpty()); assertTrue("nothing is cut", Room.cut(v).isEmpty())
            Focused.click!!.invoke(); settle(400)
        }) { Box { PopupHost(activity) {} } }
        assertNull("Not now closes it", Popups.top(activity)); Popups.open.clear()
        assertTrue("nothing was written", roots.all { SkewerBackup.list(File(it, "Hearth")).isEmpty() })
        assertFalse("and none was chosen", app.hearth.skewer.SkewerLook.prefs(activity).contains("backup_folder"))
    }
}

/** The same on a phone held upright. */
@Config(sdk = [34], qualifiers = "w360dp-h640dp-port-hdpi")
class UpdateAskUprightTest : UpdateAskTest() { override val w = 540; override val h = 960 }

/** The same with Android's largest usual letters. */
class UpdateAskLettersTest : UpdateAskTest() {
    override val w = 1244
    @org.junit.Before fun letters() = org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
    @org.junit.After fun usual() = org.robolectric.RuntimeEnvironment.setFontScale(1f)
}
