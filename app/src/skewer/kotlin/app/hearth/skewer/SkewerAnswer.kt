package app.hearth.skewer

import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Skewer's answer to Hearth's Launch: a small wooden knock as the skewer lands, then a soft sizzle (Paul's choice "B", 26.12.2026).
 * Start it at 1.45 s of the handover. Mono, 44.1 kHz, 0.9 s, -1 to 1; the peak (0.42) is measured: a touch softer than Launch.
 * The volume on top is hearthVolume / 100.
 */
internal object SkewerAnswer {
    private const val R = 44100
    private class Crack(val at: Int, val hz: Double, val gain: Double)

    /** How the hiss swells and dies: one value every 30 ms. */
    private val SWELL = doubleArrayOf(0.01, -0.25, -0.38, -0.15, -0.28, 0.53, 0.4, -0.16, -0.19, 0.36, 0.18, 0.26, 0.09, -0.02, 0.21, -0.05, 0.06, -0.23, -0.01, 0.17, -0.37, 0.15, 0.04, -0.04, 0.36, 0.37)
    /** The small crackles in it: ms, pitch, loudness. */
    private val CRACKS = listOf(
        Crack(29, 1332.0, 0.252), Crack(36, 2061.0, 0.273), Crack(48, 1573.0, 0.277), Crack(55, 1934.0, 0.158),
        Crack(65, 1782.0, 0.107), Crack(73, 1161.0, 0.223), Crack(84, 2091.0, 0.145), Crack(90, 1084.0, 0.303),
        Crack(99, 1764.0, 0.257), Crack(110, 1149.0, 0.275), Crack(113, 1015.0, 0.182), Crack(115, 1626.0, 0.197),
        Crack(118, 1160.0, 0.172), Crack(137, 1592.0, 0.206), Crack(140, 1794.0, 0.171), Crack(141, 1636.0, 0.085),
        Crack(167, 1223.0, 0.238), Crack(175, 1725.0, 0.237), Crack(180, 904.0, 0.201), Crack(180, 1392.0, 0.125),
        Crack(204, 1496.0, 0.085), Crack(267, 1616.0, 0.064), Crack(402, 1783.0, 0.105), Crack(577, 1237.0, 0.046),
        Crack(582, 1966.0, 0.028), Crack(615, 1882.0, 0.042),
    )

    fun make(): FloatArray {
        // the sizzle: soft noise between 1.1 and 5.2 kHz, always the same
        val n = R * 750 / 1000
        val random = Random(7)
        val h = DoubleArray(n) { random.nextGaussian() }
        band(h, 0.059648843512109376, 0.11929768702421875, 0.059648843512109376, -1.2038732605196427, 0.5251199363808311)
        band(h, 1.0, -2.0, 1.0, -1.807005581031728, 0.8357841532965541)
        low(h, 4600.0)
        var top = top(h)
        for (i in 0 until n) {
            val t = i.toDouble() / R
            val k = min((t / 0.03).toInt(), SWELL.size - 2)
            val swell = SWELL[k] + (SWELL[k + 1] - SWELL[k]) * (t / 0.03 - k)
            h[i] = h[i] / top * min(1.0, t / 0.03).pow(1.5) * exp(-t * 5.2) * (1 + 0.45 * swell)
        }
        for (c in CRACKS) {
            val x = tick(c.hz, 7, 520.0)
            val s = c.at * R / 1000
            for (i in x.indices) if (s + i < n) h[s + i] += x[i] * c.gain
        }
        for (i in 0 until 400) h[n - 1 - i] *= i / 399.0
        top = top(h)

        // the knock: a tick and a short falling pop
        val knock = DoubleArray(R * 80 / 1000 + 10)
        tick(500.0, 30, 120.0).forEachIndexed { i, v -> knock[i] += v }
        pop().forEachIndexed { i, v -> knock[i] += 0.7 * v }
        low(knock, 2900.0); low(knock, 2900.0 * 1.3)
        val hard = top(knock)

        // together, the sizzle 15 ms later, in the small room every sound shares
        val late = 15 * R / 1000
        val z = DoubleArray(late + n + (0.15 * R).toInt())
        for (i in knock.indices) z[i] += knock[i] / hard
        for (i in 0 until n) z[late + i] += h[i] / top * 0.75
        for ((d, g) in listOf(0.019 to 0.06, 0.033 to 0.042, 0.051 to 0.024)) {
            val k = (d * R).toInt()
            val echo = z.copyOf(z.size - k)
            low(echo, 1500.0)
            for (i in echo.indices) z[i + k] += echo[i] * g
        }
        val peak = top(z)
        return FloatArray(z.size) { (z[it] / peak * 0.42).toFloat() }
    }

    private fun env(n: Int, att: Double, dec: Double): DoubleArray {
        val k = max(1, (att * R).toInt())
        return DoubleArray(n) { i ->
            var e = exp(-i.toDouble() / R * dec)
            if (i < k) { val q = sin((if (k > 1) i.toDouble() / (k - 1) else 0.0) * PI / 2); e *= q * q }
            e
        }
    }

    private fun tick(f: Double, ms: Int, dec: Double): DoubleArray {
        val n = R * ms / 1000
        val e = env(n, 0.0008, dec)
        var p = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / R
            p += 2 * PI * f * (1 + 0.5 * exp(-t * 900)) / R
            (sin(p) + 0.3 * sin(1.5 * p) * exp(-t * 400)) * e[i]
        }
    }

    private fun pop(): DoubleArray {
        val n = R * 80 / 1000
        val e = env(n, 0.0015, 46.0)
        var p = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / R
            p += 2 * PI * (300 + 120 * exp(-t / 0.012 * 3)) / R
            (sin(p) + 0.15 * sin(2 * p) * exp(-t * 92) + 0.3 * sin(0.5 * p)) * e[i]
        }
    }

    private fun band(x: DoubleArray, b0: Double, b1: Double, b2: Double, a1: Double, a2: Double) {
        var z1 = 0.0
        var z2 = 0.0
        for (i in x.indices) {
            val v = x[i]
            val y = b0 * v + z1
            z1 = b1 * v - a1 * y + z2
            z2 = b2 * v - a2 * y
            x[i] = y
        }
    }

    private fun low(x: DoubleArray, hz: Double) {
        val a = exp(-2 * PI * hz / R)
        var s = 0.0
        for (i in x.indices) { s = (1 - a) * x[i] + a * s; x[i] = s }
    }

    private fun top(x: DoubleArray): Double { var m = 0.0; for (v in x) m = max(m, abs(v)); return m }
}
