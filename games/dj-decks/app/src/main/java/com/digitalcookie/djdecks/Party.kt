package com.digitalcookie.djdecks

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * The mood of the room, worked out from what the decks are doing. The DJ, the lights and the crowd all
 * take it from here. It only looks: nothing in it touches the sound.
 */
class Party(private val board: Board) {
    /** The louder playing deck, and where its beat is. */
    var lead: Deck? = null
        private set
    var beat = 0.0
        private set
    val part get() = beat - floor(beat)
    /** 1 on the beat, falling away after it; 0 with no music. */
    val pulse get() = if (lead == null) 0.0 else exp(-4 * part)
    /** How hard the song is going, 0..1, and whether it has gone quiet and dreamy. */
    var strength = 0.0
        private set
    var dreamy = false
        private set
    /** When the beat last came crashing back. */
    var droppedAt = Long.MIN_VALUE / 2
        private set
    /** When her eyes last flashed across the stage, and how she looked. */
    var cutAt = Long.MIN_VALUE / 2
        private set
    var cutEyes = Eyes.FOCUS
        private set
    /** The deck it was for, or -1 for both. */
    var cutDeck = -1
        private set
    /** FEVER: on once the moves are good enough, until they have been lacking for a while. */
    var fever = false
        private set
    /** How hot it looks, 0..1, gliding. */
    var heat = 0f
        private set
    /** How cool the last few moves were, 0..1. It sinks slowly by itself. */
    var hype = 0.0
        private set

    /** A short word of praise over the decks. */
    class Shout(val text: String, val at: Long, val deck: Int)
    var shout: Shout? = null
        private set

    private var last = -1L
    private var seenMoment = Long.MIN_VALUE
    private var bestWord = 0
    private var faderWas = .5f
    private var faderLeft = -1L
    private var faderFrom = 0
    private var feverAt = 0L
    private val turns = IntArray(2)
    private val way = IntArray(2)

    fun update(millis: Long) {
        val dt = if (last < 0) 0.0 else ((millis - last) / 1000.0).coerceIn(0.0, .1)
        last = millis
        val decks = board.mixer.decks
        lead = decks.filter { it.playing && it.track != null }.maxByOrNull { it.level }
        beat = lead?.beat() ?: 0.0

        // all measured against the song's own average, as some songs are made much louder than others
        val usual = lead?.track?.usual ?: 1.0
        val now = (lead?.punch(-.1, .5) ?: 0.0) / usual
        val before = (lead?.punch(-4.5, -.6) ?: 0.0) / usual
        strength += (min(1.0, now * .6) - strength) * min(1.0, dt * 3)
        dreamy = lead != null && lead!!.punch(-1.5, 1.5) < .55 * usual
        if (lead?.held == false && now > .85 && now > 1.6 * before && lead!!.seconds > 5 && millis - droppedAt > 8000) {
            droppedAt = millis
            say("BOOM!", millis, -1)
            cut(Eyes.STAR, millis)
            hype = min(1.0, hype + .2)
        }

        for (d in decks) if (d.held && lead != null) hype += dt * .4 * min(1.0, abs(d.speed) / 2)
        for (d in decks) if (d.pad.on && d.playing) hype += dt * (.06 + .12 * d.pad.y)
        slam(millis, decks.all { it.playing })
        if (board.momentAt != seenMoment) {
            seenMoment = board.momentAt
            moment(millis)
        }
        hype = (hype - dt * .035).coerceIn(0.0, 1.0)

        scratch(millis)
        val wasHot = fever
        fever = if (fever) hype > .3 else hype >= .7
        if (fever && !wasHot) { feverAt = millis; cut(Eyes.STAR, millis, big = true) }
        // a long streak is worth another look
        if (fever && millis - feverAt > 40_000) { feverAt = millis; cut(Eyes.WINK, millis); say("ON FIRE!", millis, -1) }
        heat += ((if (fever) 1f else max(0.0, (hype - .3) * .9).toFloat()) - heat) * min(1.0, dt * 2.5).toFloat()

        // Each step up earns a better word, once, until things have calmed down.
        val step = when { hype >= .95 -> 4; hype >= .7 -> 3; hype >= .45 -> 2; hype >= .22 -> 1; else -> 0 }
        if (step > bestWord) { if (step == 4) cut(Eyes.SMIRK, millis, big = true); bestWord = step; if (step >= 3 || millis - (shout?.at ?: 0) > 900) say(WORDS[step - 1], millis, -1) }
        if (hype < .1) bestWord = 0
        if (bestWord == 4 && hype < .6) bestWord = 2
    }

    /** Everything at once: for a first full mix. */
    fun celebrate(millis: Long) { droppedAt = millis; hype = 1.0; bestWord = 4; say("LEGEND!", millis, -1); cut(Eyes.STAR, millis, big = true) }

    private fun moment(millis: Long) {
        val onBeat = lead != null && (part < .14 || part > .86)
        val good = when (board.moment) {
            Board.Moment.CUE -> if (onBeat) { say("ON BEAT!", millis, board.momentDeck); .16 } else .05
            Board.Moment.LOOP -> { say("LOOP!", millis, board.momentDeck); .1 }
            Board.Moment.PLAY -> if (board.mixer.decks.all { it.playing }) { say("IN SYNC!", millis, board.momentDeck); cut(Eyes.WINK, millis, board.momentDeck); .15 } else 0.0
            else -> 0.0
        }
        hype += good
    }

    /** The crossfader thrown from one side to the other is a move of its own. */
    private fun slam(millis: Long, both: Boolean) {
        val x = board.mixer.crossfader
        val side = if (x < .15f) -1 else if (x > .85f) 1 else 0
        val was = if (faderWas < .15f) -1 else if (faderWas > .85f) 1 else 0
        if (was != 0 && side == 0) { faderLeft = millis; faderFrom = was }
        if (side != 0 && was == 0 && side == -faderFrom && millis - faderLeft < 450 && both) {
            say("SWITCH!", millis, if (side < 0) 0 else 1)
            cut(Eyes.SMIRK, millis, if (side < 0) 0 else 1)
            hype += .14
        }
        faderWas = x
    }

    /** A scratch with a few quick turns back and forth is a good one. */
    private fun scratch(millis: Long) {
        for ((i, d) in board.mixer.decks.withIndex()) {
            if (d.held && d.track != null) {
                val now = if (d.speed > .6) 1 else if (d.speed < -.6) -1 else 0
                if (now != 0 && now != way[i]) { way[i] = now; turns[i]++ }
                if (turns[i] == 7 && lead != null) { turns[i]++; say("SCRATCH!", millis, i); cut(Eyes.FOCUS, millis, i); hype += .1 }
            } else { turns[i] = 0; way[i] = 0 }
        }
    }

    /** Her eyes flash by, but rarely enough to stay special. The [big] moments may come sooner. */
    private fun cut(eyes: Eyes, millis: Long, deck: Int = -1, big: Boolean = false) {
        if (millis - cutAt < if (big) 3000 else 6500) return
        cutAt = millis; cutEyes = eyes; cutDeck = deck
    }

    private fun say(text: String, millis: Long, deck: Int) { shout = Shout(text, millis, deck) }

    private companion object {
        val WORDS = listOf("NICE!", "COOL!", "FEVER!", "LEGEND!")
    }
}

/** Bits of light and paper that fly, fall and fade. */
class Sparks(private val most: Int) {
    private class Bit { var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var life = 0f; var span = 1f; var colour = 0; var size = 1; var falls = 0f; var flutter = false }
    private val bits = Array(most) { Bit() }
    private var next = 0
    private val random = Random(5)

    fun throwOne(x: Float, y: Float, vx: Float, vy: Float, span: Float, colour: Int, size: Int, falls: Float, flutter: Boolean = false) {
        val b = bits[next]
        next = (next + 1) % most
        b.x = x; b.y = y; b.vx = vx; b.vy = vy; b.life = span; b.span = span; b.colour = colour; b.size = size; b.falls = falls; b.flutter = flutter
    }

    /** A burst in all directions. */
    fun burst(x: Float, y: Float, count: Int, speed: Float, colours: IntArray, size: Int = 2, falls: Float = 90f, span: Float = .8f) = repeat(count) {
        val a = random.nextFloat() * 6.283f
        val v = speed * (.3f + .7f * random.nextFloat())
        throwOne(x, y, kotlin.math.cos(a) * v, kotlin.math.sin(a) * v, span * (.5f + .5f * random.nextFloat()), colours[random.nextInt(colours.size)], 1 + random.nextInt(size), falls)
    }

    /** Paper from above, all across [w]. */
    fun confetti(w: Int, count: Int, colours: IntArray, drop: Float) = repeat(count) {
        throwOne(random.nextFloat() * w, -random.nextFloat() * 40, (random.nextFloat() - .5f) * 30, drop * (.6f + .6f * random.nextFloat()), 3.2f, colours[random.nextInt(colours.size)], 3, 0f, true)
    }

    fun chance() = random.nextFloat()

    fun draw(p: Pixels, dt: Float, millis: Long) {
        for (b in bits) if (b.life > 0) {
            b.life -= dt
            b.vy += b.falls * dt
            b.x += b.vx * dt
            b.y += b.vy * dt
            val left = b.life / b.span
            val x = (b.x + if (b.flutter) 5 * kotlin.math.sin(b.y / 11 + b.size) else 0f).toInt()
            if (b.flutter) { if ((millis / 90 + b.colour) % 3 != 0L) p.fill(x, b.y.toInt(), 3, 2, b.colour) else p.fill(x + 1, b.y.toInt(), 1, 3, b.colour) }
            else p.fill(x, b.y.toInt(), max(1, (b.size * left * 1.4f).toInt()), max(1, (b.size * left * 1.4f).toInt()), if (left > .75f) -1 else b.colour)
        }
    }
}

/** Lays [part] of 256 of a colour over pixel [i]. */
fun Pixels.lay(i: Int, c: Int, part: Int) {
    val p = px[i]
    val keep = 256 - part
    px[i] = 0xFF000000.toInt() or (((p and 0xFF00FF) * keep + (c and 0xFF00FF) * part ushr 8) and 0xFF00FF) or (((p and 0xFF00) * keep + (c and 0xFF00) * part ushr 8) and 0xFF00)
}

/** A cone of light from ([x], [from]), leaning by [slope], laid thinly over what is there. */
fun Pixels.beam(x: Float, slope: Float, spread: Float, colour: Int, strength: Float, until: Int, from: Int = 0) {
    for (row in max(0, from) until min(until, h)) {
        val middle = x + slope * (row - from)
        val half = 2 + spread * (row - from)
        val light = (256 * strength * (1 - .75f * (row - from) / (until - from))).toInt()
        val start = max(0, (middle - half).toInt())
        val end = min(w - 1, (middle + half).toInt())
        val core = half * .45f
        for (col in start..end) lay(row * w + col, colour, if (abs(col - middle) < core) light else light * 55 / 100)
    }
}
