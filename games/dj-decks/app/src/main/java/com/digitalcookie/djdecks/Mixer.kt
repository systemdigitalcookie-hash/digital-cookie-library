package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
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

    /** The stretch of song going round, in frames, or null. */
    class Loop(val start: Double, val end: Double)
    @Volatile var loop: Loop? = null
        private set
    /** Length of the next loop, in beats. */
    @Volatile var loopBeats = 4
        private set
    /** The remembered spot, in frames, or negative. */
    @Volatile var spot = -1.0
        private set

    val pad = Pad()

    /** How fast the record turns just now: 1 as recorded, negative backwards. */
    @Volatile var speed = 0.0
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
    /** Frames added to [hand] by the song starting over while it is held. */
    private var lap = 0.0
    private var fade = 1f
    private var gain = 0f
    private val shelf = Shelf()
    private val blockDc = FloatArray(4)
    private val padSound = PadSound(pad)
    private val heard = FloatArray(2)

    /** The song that is on, or that is about to be. */
    @Volatile var wanted: Track? = null
        private set
    /** Put on to play at once, in the blink before it does. */
    @Volatile private var due = false
    val running get() = playing || due
    /** Seconds until the song is over. */
    val left get() = track?.let { (it.frames - needle) / it.rate } ?: 0.0
    /** Set by the sound thread when the song has played to its end. */
    @Volatile var ended = false
    /** Whether a song made to go round stops at its end all the same, because another one is waiting. */
    @Volatile var once = false

    /**
     * Puts on another song. With [start] it plays at once, in time with [beside] if there is one, else at its own speed.
     * A [still] one waits at its own speed.
     */
    fun load(next: Track, start: Boolean = false, beside: Deck? = null, still: Boolean = false) {
        wanted = next
        ended = false
        due = start
        playing = false
        jump = Jump {
            put(next)
            if (beside != null) {
                beside.follows = null
                follows = beside
                matchedPitch()?.let { pitch = it }
                needle += offBeat(phrase = true)
            } else if (start || still) { follows = null; pitch = 1.0 }
            if (start) { speed = pitch; playing = true }
            due = false
        }
    }

    /** Puts on a song just so: at this place, this fast, playing or not. */
    fun place(next: Track, at: Double, play: Boolean, pitch: Double, spot: Double = -1.0, beats: Int = 4, beside: Deck? = null) {
        wanted = next
        ended = false
        due = play
        playing = false
        jump = Jump {
            put(next)
            needle = at
            this.pitch = pitch
            this.spot = spot
            loopBeats = beats
            follows = beside
            if (play) { speed = pitch; playing = true }
            due = false
        }
    }

    /** Moves the needle on by [frames] without touching anything else. */
    fun nudge(frames: Double) { jump = Jump { needle += frames } }

    private fun put(next: Track) {
        track = next
        needle = next.firstBeat
        loop = null
        spot = -1.0
        speed = 0.0
        held = false
    }

    /** Starts [next] right now, from where it waits if it is on already. Only for the sound thread, and only on a deck at rest. */
    fun begin(next: Track) {
        if (track !== next || left <= 0) { put(next); follows = null; pitch = 1.0 }
        wanted = next
        jump = null
        due = false
        speed = pitch
        playing = true
    }

    /** Remembers this spot the first time; after that, plays from it. */
    fun cue() {
        val t = track ?: return
        if (spot < 0) { spot = needle.coerceIn(0.0, t.frames - 1.0); return }
        val started = !playing
        jump = Jump {
            needle = spot
            loop = null
            if (started) speed = pitch
        }
        playing = true
    }

    fun forgetSpot() { spot = -1.0 }

    /** Moves to a place in the song, 0..1. A loop that is on comes along. */
    fun goTo(part: Double) {
        jump = Jump { track?.let { needle = part * it.frames; if (loop != null) loopHere() } }
    }

    /** Starts looping from the beat we are on, or stops. */
    fun toggleLoop() { if (loop != null) loop = null else loopHere() }

    fun resizeLoop(longer: Boolean) {
        loopBeats = (if (longer) loopBeats * 2 else loopBeats / 2).coerceIn(1, 32)
        val t = track ?: return
        loop?.let { loop = fit(t, it.start) }
    }

    private fun loopHere() {
        val t = track ?: return
        // pressed a touch early still means the coming beat
        loop = fit(t, t.firstBeat + max(0.0, floor(beat() + .15)) * t.beatFrames)
    }

    private fun fit(t: Track, start: Double): Loop? {
        val length = loopBeats * t.beatFrames
        if (length >= t.frames) return null
        return min(start, t.frames - length).let { Loop(it, it + length) }
    }

    /** Puts a hand on the record. */
    fun grab() { hand = needle; held = true }

    /** Turns the held record by [frames] of the song. */
    fun turn(frames: Double) { hand += frames }

    fun letGo() {
        // dragged out of the loop: take the loop along
        loop?.let { if (needle < it.start - 1 || needle > it.end) loopHere() }
        held = false
    }

    /** Plays at [bpm], whatever the song's own tempo. */
    fun setBpm(bpm: Double) { track?.let { follows = null; pitch = (bpm / it.bpm).coerceIn(.6, 1.6) } }

    /** How strong the beat is, 0..1, on average from [from] to [to] seconds away from the needle. */
    fun punch(from: Double, to: Double): Double {
        val t = track ?: return 0.0
        val first = ((needle / t.rate + from) * Track.BARS_PER_SECOND).toInt()
        val last = ((needle / t.rate + to) * Track.BARS_PER_SECOND).toInt()
        var sum = 0.0
        for (i in first until last) sum += if (t.loops) t.low[Math.floorMod(i, t.low.size)] else t.low.getOrElse(i) { 0f }
        return sum / max(1, last - first)
    }

    val bpm get() = track?.let { it.bpm * pitch } ?: 0.0
    /** How far into the song the needle is. */
    val seconds get() = track?.let { needle / it.rate } ?: 0.0

    fun play() {
        val over = left <= 0 // played out: from the top again
        if (follows?.playing == true) jump = Jump { if (over) needle = track?.firstBeat ?: 0.0; needle += offBeat(phrase = true); speed = pitch }
        else if (over) jump = Jump { needle = track?.firstBeat ?: 0.0 }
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
        if (t != null) padSound.prepare(outRate, t.beatFrames / t.rate / max(pitch, .1) * outRate, beat().let { it - floor(it) })
        val fadeIn = (t?.rate ?: 0) * .004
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
            if (t.loops && !(once && playing && !held && loop == null)) {
                if (at >= t.frames) { at -= t.frames; lap += t.frames }
                if (at < 0) { at += t.frames; lap -= t.frames }
            }
            else if (at >= t.frames) { at = t.frames.toDouble(); if (playing && !held) { playing = false; ended = true } }
            else if (at < -t.rate) at = -t.rate.toDouble()
            val round = loop
            val length = if (round == null) 0.0 else round.end - round.start
            if (round != null && !held) while (at >= round.end) at -= length
            needle = at
            // The last moment of a loop melts into the moment before its start, so it goes round without a click.
            val melt = if (round == null || held) 0f else ((at - round.end + fadeIn) / fadeIn).toFloat().coerceIn(0f, 1f)

            gain += (target - gain) * smooth
            for (side in 0..1) {
                var raw = read(t, at, side)
                if (melt > 0) raw += (read(t, at - length, side) - raw) * melt
                val y = raw - blockDc[side] + .9975f * blockDc[side + 2]
                blockDc[side] = raw
                blockDc[side + 2] = y
                heard[side] = shelf.run(y, side) * fade
            }
            padSound.before(heard)
            heard[0] *= gain
            heard[1] *= gain
            padSound.after(heard)
            out[2 * i] += heard[0]
            out[2 * i + 1] += heard[1]
            loudest = max(loudest, max(abs(heard[0]), abs(heard[1])))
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
    /** AUTO BPM: a deck that starts while the other plays takes over its tempo and beat. */
    @Volatile var auto = true
    val clips = Clips()

    /** The song to go on with when the music runs out, and the deck it waits on, if any. */
    class Next(val track: Track, val deck: Deck?)
    @Volatile var next: Next? = null
    /** The last one that started by itself, and where. */
    @Volatile var begun: Next? = null
        private set
    @Volatile var begunOn: Deck? = null
        private set
    /** The music ran out with nothing waiting, and nobody has started anything since. */
    @Volatile var ranOut = false
    @Volatile private var go = false

    /** Starts the waiting song now. */
    fun startNext() { go = true }

    /** Sound thread: goes on with the next song the moment the last one is over. Without [over] it starts on any deck at rest. */
    private fun goOn(over: Deck?) {
        val n = next
        if (n == null) { if (over != null) ranOut = true; return }
        val there = n.deck?.takeIf { !it.held && it.track === n.track }
        val deck = there ?: over ?: decks.firstOrNull { !it.held && it.left <= 0 } ?: return
        next = null
        go = false
        deck.begin(n.track)
        reach(deck)
        begunOn = deck
        begun = n
    }

    /** Makes sure that the one deck left playing can be heard. */
    private fun reach(d: Deck) {
        val x = crossfader * PI.toFloat() / 2
        if ((if (d === decks[0]) cos(x) else sin(x)) < .35f) crossfader = .5f
        if (d.volume < .3f) d.volume = .8f
    }

    /** Puts a song on by hand: it plays as soon as it is there. */
    fun loadAndPlay(deck: Deck, track: Track) {
        val other = decks[1 - decks.indexOf(deck)]
        deck.load(track, start = true, beside = other.takeIf { auto && it.playing })
        if (!other.playing) reach(deck)
    }

    /** The deck that sets the tempo. */
    val leader get() = decks.firstOrNull { it.playing && it.follows == null } ?: decks.firstOrNull { it.playing }
        ?: decks.firstOrNull { it.track != null && it.follows == null } ?: decks[0]

    fun start(deck: Deck) {
        val other = decks[1 - decks.indexOf(deck)]
        if (auto && other.playing && other.follows !== deck) deck.follow(other)
        deck.play()
    }

    /** Steps the tempo of whatever plays to the next whole number. */
    fun stepBpm(up: Boolean) {
        val lead = leader
        if (lead.track != null) lead.setBpm(if (up) floor(lead.bpm + 1.001) else ceil(lead.bpm - 1.001))
    }

    /** Stops time for everything that sounds, while the mic listens. Both decks go on afterwards exactly as they were. */
    @Volatile var frozen = false
    private var thaw = 1f

    fun render(out: FloatArray, frames: Int, rate: Int) {
        out.fill(0f, 0, frames * 2)
        if (frozen && thaw < .001f) { thaw = 0f; return }
        sound(out, frames, rate)
        val glide = 1 - exp(-1f / (.003f * rate))
        if (frozen || thaw < 1f) for (i in 0 until frames) {
            thaw += ((if (frozen) 0f else 1f) - thaw) * glide
            if (!frozen && thaw > .9995f) thaw = 1f
            out[2 * i] *= thaw
            out[2 * i + 1] *= thaw
        }
    }

    private fun sound(out: FloatArray, frames: Int, rate: Int) {
        val x = crossfader * PI.toFloat() / 2
        // In small steps, so that a deck that follows the other always sees where it is now.
        for (from in 0 until frames step 16) {
            val to = minOf(from + 16, frames)
            for ((i, d) in decks.withIndex()) d.once = next != null && !decks[1 - i].playing
            decks[0].addTo(out, from, to, rate, cos(x))
            decks[1].addTo(out, from, to, rate, sin(x))
            for ((i, d) in decks.withIndex()) if (d.ended) {
                d.ended = false
                val other = decks[1 - i]
                if (other.playing) reach(other) else goOn(d)
            }
            if (decks[0].playing || decks[1].playing) { ranOut = false; go = false } else if (go) goOn(null)
            val lead = leader.takeIf { it.playing && it.track != null }
            clips.run(out, from, to, rate, lead?.beat())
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
