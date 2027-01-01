package com.digitalcookie.djdecks

import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** A song that can be picked: one of ours, or a file the person brought in. */
class Song(val title: String, val label: Int, val asset: String? = null, val bpm: Double = 0.0, val file: File? = null)

/** A song in memory: interleaved 16-bit stereo at the rate its file had. */
class Track(
    val title: String,
    val pcm: ShortArray,
    val rate: Int,
    val bpm: Double,
    /** Frame of the first beat. */
    val firstBeat: Double,
    /** How many beats must line up in a sync: a whole chord loop where we know it, else one beat. */
    val phrase: Int,
    val loops: Boolean,
    val label: Int,
) {
    val frames = pcm.size / 2
    val beatFrames = rate * 60.0 / bpm
    val framesPerBar = rate / BARS_PER_SECOND

    /** Loudness per short slice, 0..1, for the moving wave: low sounds and everything. */
    val low: FloatArray
    val full: FloatArray
    /** How strong the beat is on average, over the whole song. */
    val usual: Double

    init {
        val n = frames / framesPerBar + 1
        low = FloatArray(n)
        full = FloatArray(n)
        var bass = 0f
        val k = 2 * Math.PI.toFloat() * 150 / rate
        for (i in 0 until frames) {
            val x = (pcm[2 * i] + pcm[2 * i + 1]) / 65536f
            bass += k * (x - bass)
            val bar = i / framesPerBar
            if (abs(x) > full[bar]) full[bar] = abs(x)
            if (abs(bass) > low[bar]) low[bar] = abs(bass)
        }
        for (bars in listOf(low, full)) {
            val top = max(bars.max(), 1e-4f)
            for (i in bars.indices) bars[i] /= top
        }
        usual = max(low.average(), .05)
    }

    companion object { const val BARS_PER_SECOND = 100 }
}

/** Finds the tempo and the first beat of a song we know nothing about. */
object Beats {
    private const val HOP_RATE = 200

    fun find(pcm: ShortArray, rate: Int): Pair<Double, Double> {
        val hop = rate / HOP_RATE
        val n = pcm.size / 2 / hop
        if (n < HOP_RATE * 8) return 120.0 to 0.0
        val onsets = onsets(pcm, hop, n)
        val perSecond = rate.toDouble() / hop

        // Coarse: the lag between 75 and 150 BPM at which the hits repeat best, helped by its double.
        val lags = (perSecond * 60 / 150).toInt()..(perSecond * 60 / 75).toInt()
        var lag = lags.maxBy { repeat(onsets, it) + .5 * repeat(onsets, it * 2) + .25 * repeat(onsets, it * 4) }.toDouble()
        // Fine: look ever more beats ahead, close to where the last guess says the peak is.
        for (beats in intArrayOf(4, 16, 64)) {
            val around = (lag * beats).roundToInt()
            if (around * 2 > n) break
            val reach = max(2, beats / 8)
            lag = (around - reach..around + reach).maxBy { repeat(onsets, it) } / beats.toDouble()
        }
        val bpm = (perSecond * 60 / lag).let { if (abs(it - it.roundToInt()) < .12) it.roundToInt().toDouble() else it }

        val beat = perSecond * 60 / bpm
        val best = (0 until beat.toInt()).maxBy { offset ->
            var sum = 0.0
            var at = offset.toDouble()
            while (at < n) { sum += onsets[at.toInt()]; at += beat }
            sum
        }
        return bpm to best.toDouble() * hop
    }

    /** How much louder each slice is than the one before, low sounds counted double. */
    private fun onsets(pcm: ShortArray, hop: Int, n: Int): FloatArray {
        val out = FloatArray(n)
        var bass = 0f
        var before = 0f
        var bassBefore = 0f
        for (i in 0 until n) {
            var all = 0f
            var deep = 0f
            for (j in i * hop until (i + 1) * hop) {
                val x = (pcm[2 * j] + pcm[2 * j + 1]) / 65536f
                bass += .02f * (x - bass)
                all += abs(x)
                deep += abs(bass)
            }
            out[i] = max(0f, all - before) + 2 * max(0f, deep - bassBefore)
            before = all
            bassBefore = deep
        }
        return out
    }

    private fun repeat(x: FloatArray, lag: Int): Double {
        var sum = 0.0
        for (i in 0 until x.size - lag) sum += x[i] * x[i + lag]
        return sum / (x.size - lag)
    }
}
