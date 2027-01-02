package com.digitalcookie.djdecks

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** A few seconds of sound, stereo, to be played over the music. */
class Clip(val sound: FloatArray, val rate: Int) {
    val frames = sound.size / 2
    /** Loudness in [SLICES] slices, for its picture on the button. */
    val shape = FloatArray(SLICES) { s ->
        var top = 0f
        for (i in s * frames / SLICES until (s + 1) * frames / SLICES) top = max(top, abs(sound[2 * i]))
        top
    }

    companion object {
        const val SLICES = 24
        const val LONGEST = 5

        /** Makes a clip of a [voice] (one channel): without the quiet before and after, and as loud as the music. Null if nothing was said. */
        fun ofVoice(voice: FloatArray, rate: Int): Clip? {
            val top = voice.maxOfOrNull { abs(it) } ?: 0f
            if (top < .015f) return null
            val loud = max(.012f, top * .12f)
            val from = max(0, voice.indexOfFirst { abs(it) > loud } - rate / 100)
            val to = min(voice.size, voice.indexOfLast { abs(it) > loud } + rate / 8)
            if (to - from < rate / 20) return null
            val gain = min(14f, .85f / top)
            return Clip(FloatArray((to - from) * 2) { voice[from + it / 2] * gain }.also { soften(it, rate) }, rate)
        }

        /** Fades the very ends, so that they don't click. */
        fun soften(s: FloatArray, rate: Int) {
            val n = min(rate / 200, s.size / 4)
            for (i in 0 until n) for (side in 0..1) { s[2 * i + side] *= i / n.toFloat(); s[s.size - 2 * i - 2 + side] *= i / n.toFloat() }
        }
    }
}

/** The clip buttons: press one and it plays over whatever is on, falling in with the nearest quarter of a beat. */
class Clips {
    private class Player {
        @Volatile var clip: Clip? = null
        @Volatile var asked = false
        /** Where it is, in frames of the clip, or negative when still. */
        @Volatile var at = -1.0
    }
    private val players = List(COUNT) { Player() }
    /** What was last heard of a clip that was cut off, so that it can die away instead of clicking. */
    private val rest = FloatArray(2)
    private val last = FloatArray(2)

    operator fun get(i: Int) = players[i].clip
    operator fun set(i: Int, clip: Clip?) { players[i].run { asked = false; at = -1.0; this.clip = clip } }
    fun play(i: Int) { if (players[i].clip != null) players[i].asked = true }
    /** How far along it is, 0..1, or negative when still. */
    fun part(i: Int) = players[i].let { p -> p.clip?.let { if (p.asked) 0f else if (p.at < 0) -1f else (p.at / it.frames).toFloat() } ?: -1f }
    val sounding get() = players.any { it.at >= 0 }

    /** Set while a voice is recorded through the phone's own mic: the music steps back, as the mic hears it too. */
    @Volatile var hushMusic = false
    private var music = 1f

    // A bit of the song itself can be a clip too: the sound thread copies what it plays while this is on.
    @Volatile private var tape: FloatArray? = null
    @Volatile private var taped = 0
    @Volatile private var taping = false
    private var lastBeat = 0.0

    fun startTape(rate: Int) { taped = 0; taping = false; tape = FloatArray(rate * Clip.LONGEST * 2) }
    fun stopTape(rate: Int): Clip? {
        val t = tape ?: return null
        tape = null
        val n = taped
        return if (n < rate / 10) null else Clip(t.copyOf(n * 2).also { Clip.soften(it, rate) }, rate)
    }

    fun run(out: FloatArray, from: Int, to: Int, rate: Int, beat: Double?) {
        // both start on a quarter of a beat: this one if it has only just begun, else the next
        val now = (beat ?: 0.0) * 4
        val onGrid = beat == null || floor(now) != floor(lastBeat) || now - floor(now) < .3
        lastBeat = now

        val target = if (hushMusic) .22f else if (sounding) .78f else 1f
        val glide = 1 - exp(-1f / (.02f * rate))
        val t = tape
        if (t != null && !taping && onGrid) taping = true
        for (i in from until to) {
            music += (target - music) * glide
            for (side in 0..1) out[2 * i + side] *= music
            if (t != null && taping && taped * 2 < t.size) { t[2 * taped] = out[2 * i]; t[2 * taped + 1] = out[2 * i + 1]; taped++ }
        }

        for (p in players) {
            val clip = p.clip ?: continue
            if (p.asked && onGrid) {
                p.asked = false
                if (p.at >= 0) for (side in 0..1) rest[side] += last[side]
                p.at = 0.0
            }
            if (p.at < 0) continue
            val step = clip.rate.toDouble() / rate
            var at = p.at
            for (i in from until to) {
                val k = at.toInt()
                if (k + 1 >= clip.frames) { at = -1.0; break }
                val f = (at - k).toFloat()
                for (side in 0..1) {
                    val x = clip.sound[2 * k + side] * (1 - f) + clip.sound[2 * k + 2 + side] * f
                    last[side] = x
                    out[2 * i + side] += x
                }
                at += step
            }
            // it may have been asked for, or taken away, in the meantime
            if (p.clip === clip) p.at = at
        }
        if (abs(rest[0]) + abs(rest[1]) > 1e-5f) for (i in from until to) for (side in 0..1) { out[2 * i + side] += rest[side]; rest[side] *= .985f }
    }

    companion object { const val COUNT = 2 }
}
