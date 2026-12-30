package app.hearth.skewer.ui

import android.app.Activity
import android.content.ContentResolver
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import app.hearth.skewer.firelight.FireGameCardSpec
import app.hearth.skewer.firelight.FirePal
import app.hearth.skewer.firelight.fireGlow
import java.io.ByteArrayOutputStream
import java.util.WeakHashMap

/**
 * The pictures of a start from Roost: the game's cover, and the glow of its artwork (else of the cover) behind the card. They are read once, small and in the
 * background, in the launcher's process, where Hearth's right to read them counts; the game's process gets the small pictures with its start, so its very first
 * picture has them too. One that cannot be read is left out.
 */
internal class FromRoost(val cover: Bitmap?, val glow: Bitmap?) {
    fun put(play: Intent) { pack(cover, false)?.let { play.putExtra(COVER, it) }; pack(glow, true)?.let { play.putExtra(GLOW, it) } }

    companion object {
        private const val COVER = "skewer_roost_cover"
        private const val GLOW = "skewer_roost_glow"
        /** A start never waits longer for its pictures (ms). */
        private const val WAIT = 700L
        /** Larger than any cover; what is longer is not read to its end. */
        private const val MOST = 24 shl 20
        /** How large a picture may be on its way to the game's process: an Intent carries about a megabyte in all. */
        private const val PACKED = 300_000
        private const val ART = 512

        /** What came with the game's own start: small, so it is there for the first picture. Null when the start is not Roost's. */
        fun given(i: Intent?): FromRoost? = if (!Handover.roost(i)) null else FromRoost(unpack(i, COVER), unpack(i, GLOW))

        private class Read { var done: FromRoost? = null; var then: ((FromRoost) -> Unit)? = null }
        private val reads = WeakHashMap<Activity, Read>()

        /** Reads them, once for this screen; [then] gets them on the main thread, at the latest after [WAIT] and then without. */
        fun read(a: Activity, then: ((FromRoost) -> Unit)? = null) {
            val main = Handler(Looper.getMainLooper())
            var r = reads[a]
            if (r == null) {
                r = Read().also { reads[a] = it }
                val it = r
                val pal = Handover.look(a.intent)!!.pal
                val cover = Handover.address(a.intent, true); val art = Handover.address(a.intent, false)
                val d = a.resources.displayMetrics
                val high = (FireGameCardSpec.COVER_HEIGHT.value * FireGameCardSpec.STARTING_SCALE * d.density * app.hearth.skewer.SkewerScale.of(d.widthPixels / d.density, d.heightPixels / d.density)).toInt()
                val files = a.contentResolver
                Thread({ val got = load(files, cover, art, high, pal); main.post { it.done = got; it.then?.let { go -> it.then = null; go(got) } } }, "skewer-roost").start()
            }
            if (then == null) return
            val now = r
            now.done?.let { then(it); return }
            now.then = then
            main.postDelayed({ now.then?.let { go -> now.then = null; go(FromRoost(null, null)) } }, WAIT)
        }

        internal fun load(files: ContentResolver, cover: Uri?, art: Uri?, high: Int, pal: FirePal): FromRoost {
            val c = picture(files, cover, high)
            val g = (picture(files, art, ART) ?: c)?.let { runCatching { fireGlow(it, pal.isDark) }.getOrNull() }
            return FromRoost(c, g)
        }

        /** The picture at an address, about as large as it is needed ([least]: its shorter side never gets smaller); null when it cannot be read, for whatever reason. */
        private fun picture(files: ContentResolver, from: Uri?, least: Int): Bitmap? = if (from == null) null else try {
            val all = files.openInputStream(from)?.use { s ->
                val out = ByteArrayOutputStream(); val part = ByteArray(64 shl 10)
                while (true) { val n = s.read(part); if (n < 0) break; if (out.size() + n > MOST) return@use null; out.write(part, 0, n) }
                out.toByteArray()
            }
            if (all == null) null else {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(all, 0, all.size, o)
                var step = 1
                while (minOf(o.outWidth, o.outHeight) / (step * 2) >= least.coerceAtLeast(1)) step *= 2
                if (o.outWidth <= 0 || o.outWidth.toLong() / step * (o.outHeight / step) > 16_000_000) null
                else BitmapFactory.decodeByteArray(all, 0, all.size, BitmapFactory.Options().apply { inSampleSize = step })
            }
        } catch (e: Exception) { android.util.Log.w("skewer", "a picture of the start cannot be read: " + e.javaClass.simpleName); null } catch (e: OutOfMemoryError) { null }

        private fun pack(b: Bitmap?, whole: Boolean): ByteArray? {
            if (b == null) return null
            for (q in intArrayOf(95, 80, 50)) {
                val out = ByteArrayOutputStream()
                b.compress(if (whole) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.WEBP_LOSSY, q, out)
                if (out.size() in 1..PACKED) return out.toByteArray()
            }
            return null
        }
        private fun unpack(i: Intent?, key: String): Bitmap? = runCatching { i?.getByteArrayExtra(key)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } }.getOrNull()
    }
}
