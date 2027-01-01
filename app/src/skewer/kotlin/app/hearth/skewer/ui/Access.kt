package app.hearth.skewer.ui

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import app.hearth.skewer.SkewerLook

/** Settings, System, Access: what Android lets Skewer do. Skewer's own window says why first, then Android asks. */
object Access {
    enum class Kind(@JvmField val row: String, internal val why: String, internal val title: String, internal val text: String) {
        Files("Access to files", "To read your game folders", "Allow access to files?", "Skewer needs it to read your game folders and to keep your saves and builds where you want them. Android asks for it on its own page."),
        Alarms("Access to alarms", "Starts builds on time overnight", "Allow alarms?", "Overnight sets an alarm, so your builds start on time. Without it Android may stop the wait before the night. Android asks for it on its own page."),
        Notifications("Access to notifications", "Says when a build is done", "Allow notifications?", "They show how far a build is, and say when it is done while you do something else."),
    }

    @JvmStatic fun allowed(c: Context, k: Kind): Boolean = when (k) {
        Kind.Files -> Environment.isExternalStorageManager()
        Kind.Alarms -> dev.peanuts.build.BuildPipeline.exactAlarms(c)
        Kind.Notifications -> c.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true
    }

    private fun key(k: Kind) = when (k) { Kind.Files -> "asked_files"; Kind.Alarms -> "asked_alarms"; Kind.Notifications -> "asked_notifications" }
    private fun asked(c: Context, k: Kind) = SkewerLook.prefs(c).getBoolean(key(k), false)
    private fun asking(c: Context, k: Kind) = SkewerLook.prefs(c).edit().putBoolean(key(k), true).apply()

    /** Its row: what it is for, or after a no the way to change it, and how it stands. */
    @JvmStatic fun line(c: Context, k: Kind): String = allowed(c, k).let { on -> (if (!on && asked(c, k)) "Allow in Android settings" else k.why) + " \u00B7 " + if (on) "Allowed" else "Not allowed" }

    /** A press on the row. What is allowed opens Android's page for it, where it can be taken back. */
    @JvmStatic fun press(a: Activity, k: Kind) { if (allowed(a, k) || asked(a, k)) android(a, k) else window(a, k.title, k.text, "Continue", "Not now", false) { android(a, k) } }

    /** Before the first build: asked once, and only where a window of Skewer's can say why. */
    @JvmStatic fun beforeBuild(a: Activity) { val k = Kind.Notifications; if (!allowed(a, k) && !asked(a, k) && Popups.hosts(a)) window(a, k.title, k.text, "Continue", "Not now", false, { asking(a, k) }) { android(a, k) } }

    /** Files from the library's empty page and the setup, which say why themselves. */
    @JvmStatic fun files(a: Activity) = android(a, Kind.Files)

    private fun android(a: Activity, k: Kind) {
        val first = !asked(a, k)
        asking(a, k)
        val own = Uri.parse("package:" + a.packageName)
        when (k) {
            Kind.Files -> go(a, Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, own), Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            Kind.Alarms -> go(a, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, own), Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, own))
            Kind.Notifications ->
                if (Build.VERSION.SDK_INT >= 33 && a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED && (first || a.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) a.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), ASK)
                else go(a, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName), Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, own))
        }
    }
    private const val ASK = 7313

    private fun go(a: Activity, vararg pages: Intent) {
        for (i in pages) if (runCatching { a.startActivity(i) }.isSuccess) return
        SkewerMessage.show("Allow it in Android settings, Apps, Skewer", ok = null, ms = 5000)
    }
}
