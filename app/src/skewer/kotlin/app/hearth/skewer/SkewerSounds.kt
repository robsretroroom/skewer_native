package app.hearth.skewer

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.hearth.skewer.firelight.FireSounds
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * The splash's sounds, made in code in the family's soft marimba (the same voice and room as FireSounds.kt, which has none for Skewer yet). The full
 * splash: Hearth's flame as the fire catches, a note for each of the three pieces, the last on a soft chord. The short one: the three notes, quiet.
 * They follow Skewer's sounds setting and volume.
 */
internal object SkewerSounds {
    private const val R = 44100
    private const val D3 = 146.83; private const val A3 = 220.0; private const val D4 = 293.66; private const val Fs4 = 369.99
    private const val A4 = 440.0; private const val D5 = 587.33; private const val Fs5 = 739.99
    private var track: AudioTrack? = null
    @Volatile private var turn = 0

    private class Note(val at: Double, val hz: Double, val ms: Int, val gain: Double, val decay: Double)

    fun full(): FloatArray {
        val pc = 52.0
        val n = listOf(D3 to 0.9, A3 to 0.8, D4 to 0.7, Fs4 to 0.45).map { (f, g) -> Note(4 * pc, f, 2600, g * 0.9, 1.6) } +
            Note(4 * pc + 180, A4, 2400, 0.315, 1.7) +
            listOf(33.0 to A4, 52.0 to D5, 74.0 to Fs5).map { (p, f) -> Note(p * pc, f, 1300, 0.5, 4.0) } +
            listOf(D3 to 0.55, A3 to 0.45, D4 to 0.4).map { (f, g) -> Note(74 * pc, f, 1500, g, 2.6) }
        return render(n, 5550, 0.6, 4400, 5200)
    }

    fun short(): FloatArray = render(listOf(525.0 to A4, 765.0 to D5, 1005.0 to Fs5).mapIndexed { i, (t, f) -> Note(t, f, 340, listOf(1.0, 0.95, 0.9)[i], 11.0) }, 1600, 0.28, 1350, 1600)

    private fun render(notes: List<Note>, ms: Int, peak: Double, fadeFrom: Int, fadeTo: Int): FloatArray {
        val y = DoubleArray(ms * R / 1000)
        for (n in notes) {
            val len = n.ms * R / 1000
            val x = DoubleArray(len)
            val att = R * 6 / 1000
            val end = R * 12 / 1000
            for (i in 0 until len) {
                val t = i.toDouble() / R
                val p = 2 * PI * n.hz * t
                var v = (sin(p) + 0.18 * sin(p * 3.93) * exp(-t * n.decay * 4) + 0.12 * sin(p * 0.5) * exp(-t * n.decay * 1.2)) * exp(-t * n.decay)
                if (i < att) { val q = sin(i.toDouble() / att * PI / 2); v *= q * q }
                if (i >= len - end) v *= (len - i).toDouble() / end
                x[i] = v
            }
            low(x, 3230.0); low(x, 4560.0)
            val s = (n.at * R / 1000).toInt()
            for (i in x.indices) if (s + i < y.size) y[s + i] += x[i] * n.gain
        }
        for ((d, g) in listOf(0.023 to 0.072, 0.041 to 0.048, 0.067 to 0.03)) {   // the small room every sound shares
            val k = (d * R).toInt()
            val echo = y.copyOf()
            low(echo, 1400.0)
            for (i in k until y.size) y[i] += echo[i - k] * g
        }
        val a = fadeFrom * R / 1000
        val b = minOf(fadeTo * R / 1000, y.size)
        for (i in a until y.size) y[i] *= if (i >= b) 0.0 else ((b - i).toDouble() / (b - a)).pow(1.5)
        var top = 0.0
        for (v in y) top = max(top, abs(v))
        return FloatArray(b) { (y[it] / top * peak).toFloat() }
    }

    private fun low(x: DoubleArray, hz: Double) {
        val a = exp(-2 * PI * hz / R)
        var s = 0.0
        for (i in x.indices) { s = (1 - a) * x[i] + a * s; x[i] = s }
    }

    /** Plays with the splash that starts now: made on a thread of its own, and begun where the picture is by then. */
    fun play(full: Boolean) {
        val vol = FireSounds.volume
        if (!FireSounds.enabled || vol <= 0f) return
        val mine = ++turn
        val from = android.os.SystemClock.elapsedRealtime()
        Thread({
            runCatching {
                val pcm = (if (full) full() else short()).let { f -> ShortArray(f.size) { (f[it] * 32767).toInt().toShort() } }
                val t = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(R).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
                t.write(pcm, 0, pcm.size)
                t.setVolume(vol)
                val late = ((android.os.SystemClock.elapsedRealtime() - from) * R / 1000).toInt()
                if (mine != turn || late >= pcm.size) { t.release(); return@runCatching }
                t.setPlaybackHeadPosition(late)
                synchronized(this) { track?.release(); track = t }
                t.play()
            }
        }, "skewer-splash").start()
    }

    /** The splash ended or was skipped. */
    fun stop() {
        turn++
        synchronized(this) { track?.runCatching { stop(); release() }; track = null }
    }
}
