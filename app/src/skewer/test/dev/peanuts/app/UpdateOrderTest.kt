package dev.peanuts.app

import dev.peanuts.PeanutsPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The highest version counts, whatever GitHub's order: releases of one day are listed by their name, so rc9 stands before rc10. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class UpdateOrderTest {
    private fun release(tag: String, pre: Boolean = true, apk: Boolean = true) = """{"tag_name":"$tag","draft":false,"prerelease":$pre,"published_at":"2026-12-29T20:00:00Z","body":"","assets":[""" +
        (if (apk) """{"name":"Skewer-${tag.drop(1)}.apk","size":151331116,"digest":null,"browser_download_url":"https://github.com/robsretroroom/skewer_native/releases/download/$tag/Skewer-${tag.drop(1)}.apk"}""" else """{"name":"notes.txt","size":3,"digest":null,"browser_download_url":"https://github.com/robsretroroom/skewer_native/releases/download/$tag/notes.txt"}""") + "]}"
    private fun found(have: String, beta: Boolean, vararg l: String) = UpdateCheck.pick(UpdateCheck.parse(l.joinToString(",", "[", "]"), UpdateCheck.SOURCES[0]), UpdateCheck.appVersion(have), beta)?.tag()
    private val day = arrayOf(release("v0.3.0-rc9"), release("v0.3.0-rc8"), release("v0.3.0-rc7"), release("v0.3.0-rc10"))

    @Test fun order() {
        assertEquals("rc9 finds rc10", "v0.3.0-rc10", found("0.3.0-rc9", true, *day)); assertEquals("v0.3.0-rc10", found("0.3.0-rc7", true, *day))
        assertNull("nothing is newer", found("0.3.0-rc10", true, *day)); assertNull("an older one is never offered", found("0.3.1", true, *day, release("v0.3.0", false)))
        for (beta in listOf(true, false)) assertEquals("a test version finds the full one", "v0.3.0", found("0.3.0-rc10", beta, *day, release("v0.3.0", false)))
        assertEquals("full versions only", "v0.3.0", found("0.3.0-rc9", false, release("v0.3.1-rc1"), *day, release("v0.3.0", false)))
        assertEquals("one without an APK is passed over", "v0.3.0-rc10", found("0.3.0-rc9", true, release("v0.3.0-rc11", apk = false), *day)); assertNull(found("0.3.0-rc10", true, release("v0.3.0-rc11", apk = false), *day))
    }

    /** "Include pre-releases" is on at first in a test version; once the player has set it, that counts. */
    @Test fun preReleases() {
        val c = RuntimeEnvironment.getApplication(); val p = c.getSharedPreferences("peanuts", 0); p.edit().clear().commit()
        assertEquals("-rc" in BuildConfig.VERSION_NAME, PeanutsPrefs.betaUpdates(c)); assertFalse("asking stores nothing", p.contains("beta_updates"))
        for (on in listOf(false, true)) { PeanutsPrefs.betaUpdates(c, on); assertEquals(on, PeanutsPrefs.betaUpdates(c)) }
        val test = PeanutsPrefs::class.java.getDeclaredMethod("testVersion", String::class.java).apply { isAccessible = true }
        for (v in listOf("0.3.0-rc10", "1.2.3-rc1")) assertTrue(v, test.invoke(null, v) as Boolean); for (v in listOf("0.3.0", "0.2.3.11", null)) assertFalse("$v", test.invoke(null, v) as Boolean)
    }
}
