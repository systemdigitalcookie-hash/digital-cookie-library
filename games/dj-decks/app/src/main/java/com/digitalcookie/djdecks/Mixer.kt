package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * One turntable. The screen sets the @Volatile controls; only the sound thread moves the needle.
 * Speed is a real quantity here: the motor pulls the record towards its speed, a hand pulls it to
 * where the finger is, and what is heard is simply the song read at that speed.
 */
class Deck {
    @Volatile var track: Track? = null
        private set
    @Volatile var playing = false
    /** Motor speed, 1 = as recorded. */
    @Volatile var pitch = 1.0
    @Volatile var volume = .8f
    /** 0 = no bass, .5 = as recorded, 1 = boosted. */
    @Volatile var bass = .5f
    /** Where the needle is, in frames of the track. */
    @Volatile var needle = 0.0
        private set
    /** Loudness just now, for the lights. */
    @Volatile var level = 0f
        private set

    /** The deck this one follows in speed and beat, if SYNC is on. */
    @Volatile var follows: Deck? = null

    @Volatile var held = false
        private set
    @Volatile private var hand = 0.0

    /** A move of the needle: the sound fades out for a moment, [move] happens, and it fades back in. */
    private class Jump(val move: () -> Unit)
    @Volatile private var jump: Jump? = null

    // Sound thread only.
    private var speed = 0.0
    /** Frames added to [hand] by the song starting over while it is held. */
    private var lap = 0.0
    private var fade = 1f
    private var gain = 0f
    private val shelf = Shelf()
    private val blockDc = FloatArray(4)

    fun load(next: Track) {
        jump = Jump {
            track = next
            needle = next.firstBeat
            speed = 0.0
            held = false
        }
        playing = false
    }

    /** Back to the first beat. */
    fun cue() { jump = Jump { needle = track?.firstBeat ?: 0.0 } }

    fun goTo(part: Double) { jump = Jump { track?.let { needle = part * it.frames } } }

    /** Puts a hand on the record. */
    fun grab() { hand = needle; held = true }

    /** Turns the held record by [frames] of the song. */
    fun turn(frames: Double) { hand += frames }

    fun letGo() { held = false }

    fun play() {
        if (follows?.playing == true) jump = Jump { needle += offBeat(phrase = true); speed = pitch }
        playing = true
    }

    /** Matches this deck's speed and beat to [other], and keeps them matched. */
    fun follow(other: Deck) {
        follows = other
        other.follows = null
        pitch = matchedPitch() ?: return
        if (playing && other.playing) jump = Jump { needle += offBeat(phrase = true) }
    }

    /** The speed at which this song has the other's tempo, or half or double that if it's nearer. */
    private fun matchedPitch(): Double? {
        val mine = track ?: return null
        val other = follows ?: return null
        val bpm = (other.track ?: return null).bpm * other.pitch
        return listOf(.5, 1.0, 2.0).map { bpm * it / mine.bpm }.minBy { abs(it - 1) }
    }

    /** How many frames this needle is behind the nearest place that lines up with the other deck. */
    private fun offBeat(phrase: Boolean): Double {
        val mine = track ?: return 0.0
        val other = follows ?: return 0.0
        val beats = if (phrase) minOf(mine.phrase, other.track?.phrase ?: 1) else 1
        val off = other.beat() - beat()
        return (off - (off / beats).roundToLong() * beats) * mine.beatFrames
    }

    /** The motor's speed now: the pitch, and when following, a touch more or less to stay on the beat. */
    private fun motor(t: Track): Double {
        if (!playing) return 0.0
        val other = follows ?: return pitch
        pitch = matchedPitch() ?: return pitch
        if (!other.playing || other.held || jump != null || abs(speed - pitch) > .03) return pitch
        val off = offBeat(phrase = false) / t.beatFrames
        if (abs(off) > .06) jump = Jump { needle += offBeat(phrase = false) }
        return pitch * (1 + (off * .5).coerceIn(-.02, .02))
    }

    /** The needle's place, counted in beats. */
    fun beat() = track?.let { (needle - it.firstBeat) / it.beatFrames } ?: 0.0

    /** Adds this deck to [out] (interleaved stereo floats at [outRate]), frames [from] until [to], at [fader] on the crossfader. */
    fun addTo(out: FloatArray, from: Int, to: Int, outRate: Int, fader: Float) {
        val t = track
        val dt = 1.0 / outRate
        val smooth = (1 - exp(-dt / .004)).toFloat()
        val target = volume * volume * fader * 1.25f
        shelf.set(if (bass <= .5f) -30 * (1 - 2 * bass.toDouble()).pow(1.5) else 9 * (2 * bass - 1.0), outRate)
        val motor = if (t == null) 0.0 else motor(t)
        var loudest = 0f
        for (i in from until to) {
            val waiting = jump
            fade += ((if (waiting == null) 1f else 0f) - fade) * smooth
            if (waiting != null && (fade < .01f || t == null)) {
                waiting.move()
                if (jump === waiting) jump = null
                if (track !== t) break
            }
            if (t == null) break

            val ratio = t.rate * dt
            if (held) {
                // A firmly damped spring from finger to record: no lag you can feel, no overshoot.
                val pull = (hand - lap - needle) / t.rate * HAND * HAND - 2 * HAND * speed
                speed += pull * dt
            } else {
                lap = 0.0
                speed += (motor - speed) * (1 - exp(-dt / if (playing) .05 else .13))
                if (abs(speed - motor) < 1e-5) speed = motor
            }
            var at = needle + speed * ratio
            if (t.loops) {
                if (at >= t.frames) { at -= t.frames; lap += t.frames }
                if (at < 0) { at += t.frames; lap -= t.frames }
            }
            else if (at >= t.frames) { at = t.frames.toDouble(); playing = false }
            else if (at < -t.rate) at = -t.rate.toDouble()
            needle = at

            gain += (target - gain) * smooth
            for (side in 0..1) {
                val raw = read(t, at, side)
                val y = raw - blockDc[side] + .9975f * blockDc[side + 2]
                blockDc[side] = raw
                blockDc[side + 2] = y
                val heard = shelf.run(y, side) * gain * fade
                out[2 * i + side] += heard
                if (abs(heard) > loudest) loudest = abs(heard)
            }
        }
        level = maxOf(loudest, level * .997f)
    }

    /** The song at a place between two samples, as a smooth curve through the four around it. */
    private fun read(t: Track, at: Double, side: Int): Float {
        val whole = floor(at)
        val f = (at - whole).toFloat()
        val i = whole.toInt()
        val a = sample(t, i - 1, side)
        val b = sample(t, i, side)
        val c = sample(t, i + 1, side)
        val d = sample(t, i + 2, side)
        return b + .5f * f * (c - a + f * (2 * a - 5 * b + 4 * c - d + f * (3 * (b - c) + d - a)))
    }

    private fun sample(t: Track, i: Int, side: Int): Float {
        val n = t.frames
        val j = if (i in 0 until n) i else if (t.loops) Math.floorMod(i, n) else return 0f
        return t.pcm[2 * j + side] / 32768f
    }

    private companion object { const val HAND = 170.0 }
}

/** Bass knob: a low shelf at 220 Hz (the standard Audio EQ Cookbook one). */
private class Shelf {
    private var db = Double.NaN
    private var b0 = 1f; private var b1 = 0f; private var b2 = 0f; private var a1 = 0f; private var a2 = 0f
    private val s1 = FloatArray(2)
    private val s2 = FloatArray(2)

    fun set(wanted: Double, rate: Int) {
        if (wanted == db) return
        // Glide, so that a quick turn of the knob doesn't crackle.
        db = if (db.isNaN() || abs(wanted - db) < .05) wanted else db + (wanted - db) * .25
        val a = 10.0.pow(db / 40)
        val w = 2 * PI * 220 / rate
        val alpha = sin(w) / 2 * sqrt(2.0)
        val c = cos(w)
        val r = 2 * sqrt(a) * alpha
        val a0 = (a + 1) + (a - 1) * c + r
        b0 = (a * ((a + 1) - (a - 1) * c + r) / a0).toFloat()
        b1 = (2 * a * ((a - 1) - (a + 1) * c) / a0).toFloat()
        b2 = (a * ((a + 1) - (a - 1) * c - r) / a0).toFloat()
        a1 = (-2 * ((a - 1) + (a + 1) * c) / a0).toFloat()
        a2 = (((a + 1) + (a - 1) * c - r) / a0).toFloat()
    }

    fun run(x: Float, side: Int): Float {
        val y = b0 * x + s1[side]
        s1[side] = b1 * x - a1 * y + s2[side]
        s2[side] = b2 * x - a2 * y
        return y
    }
}

/** Both decks and the crossfader. */
class Mixer {
    val decks = listOf(Deck(), Deck())
    /** 0 = only the left deck, 1 = only the right one. */
    @Volatile var crossfader = .5f

    fun render(out: FloatArray, frames: Int, rate: Int) {
        out.fill(0f, 0, frames * 2)
        val x = crossfader * PI.toFloat() / 2
        // In small steps, so that a deck that follows the other always sees where it is now.
        for (from in 0 until frames step 16) {
            val to = minOf(from + 16, frames)
            decks[0].addTo(out, from, to, rate, cos(x))
            decks[1].addTo(out, from, to, rate, sin(x))
        }
        for (i in 0 until frames * 2) out[i] = soft(out[i])
    }

    /** Leaves quiet sound alone and rounds off what would otherwise clip. */
    private fun soft(x: Float): Float {
        val a = abs(x)
        if (a <= .7f) return x
        return Math.copySign(.7f + .3f * (1 - exp(-(a - .7f) / .3f)), x)
    }
}
