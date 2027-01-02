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
    /** How far the DROP button has wound the room up, 0..1, and whether it holds its breath for the beat. */
    val climb get() = board.mixer.rise.height
    val hush get() = board.mixer.rise.stage == Rise.Stage.HUSH
    /** When the button last let everything loose, and from how high. */
    var slammedAt = Long.MIN_VALUE / 2
        private set
    /** When her eyes last flashed across the stage, and how she looked. */
    var cutAt = Long.MIN_VALUE / 2
        private set
    var cutEyes = Eyes.FOCUS
        private set
    /** The colour and strength, 0..1, of the room lights. Never more than three flashes a second. */
    val lampColour get() = LAMPS[Math.floorMod(floor(beat / lampBeats).toLong(), LAMPS.size.toLong()).toInt()]
    val lamp get() = if (!board.songs.lights || lead == null || hush) 0f
        else ((1 - (beat / lampBeats).let { it - floor(it) }) .let { it * it } * (.45 + .55 * strength)).toFloat()
    private val lampBeats get() = if ((lead?.bpm ?: 0.0) > 175) 2 else 1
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

    private var drops = 0
    private var hits = 0
    private var last = -1L
    private var seenMoment = Long.MIN_VALUE
    private var bestWord = 0
    private var faderWas = .5f
    private var faderLeft = -1L
    private var faderFrom = 0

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
        if (lead?.held == false && now > .85 && now > 1.6 * before && lead!!.seconds > 5 && millis - droppedAt > 8000 && climb == 0f && !hush) {
            droppedAt = millis
            say("DROP!", millis, -1)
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

        val rise = board.mixer.rise
        if (rise.hits != hits) { hits = rise.hits; board.feel(Board.Touch.TICK) }
        if (rise.drops != drops) {
            drops = rise.drops
            board.feel(Board.Touch.THUD)
            slammedAt = millis
            hype = min(1.0, hype + .06 + .36 * rise.power)
            if (rise.power > .2f) { droppedAt = millis; say("DROP!", millis, -1) }
            if (rise.power > .4f) cut(Eyes.FOCUS, millis)
        }
        val wasHot = fever
        fever = if (fever) hype > .3 else hype >= .7
        if (fever && !wasHot) cut(Eyes.STAR, millis)
        heat += ((if (fever) 1f else max(0.0, (hype - .3) * .9).toFloat()) - heat) * min(1.0, dt * 2.5).toFloat()

        // Each step up earns a better word, once, until things have calmed down.
        val step = when { hype >= .95 -> 4; hype >= .7 -> 3; hype >= .45 -> 2; hype >= .22 -> 1; else -> 0 }
        if (step > bestWord) { if (step == 4) cut(Eyes.SMIRK, millis); bestWord = step; if (millis - slammedAt > 900 || step >= 3) say(WORDS[step - 1], millis, -1) }
        if (hype < .1) bestWord = 0
        if (bestWord == 4 && hype < .6) bestWord = 2
    }

    private fun moment(millis: Long) {
        val onBeat = lead != null && (part < .14 || part > .86)
        val good = when (board.moment) {
            Board.Moment.CUE -> if (onBeat) { say("ON BEAT!", millis, board.momentDeck); .16 } else .05
            Board.Moment.LOOP -> { say("LOOP!", millis, board.momentDeck); .1 }
            Board.Moment.PLAY -> if (board.mixer.decks.all { it.playing }) { say("IN SYNC!", millis, board.momentDeck); .15 } else 0.0
            Board.Moment.KEPT -> { say("GOT IT!", millis, -1); 0.0 }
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
            hype += .14
        }
        faderWas = x
    }

    private fun cut(eyes: Eyes, millis: Long) { if (millis - cutAt > 4000) { cutAt = millis; cutEyes = eyes } }

    private fun say(text: String, millis: Long, deck: Int) { shout = Shout(text, millis, deck) }

    private companion object {
        val LAMPS = intArrayOf(0xFFFF7CC6.toInt(), 0xFF8BEBFF.toInt(), 0xFFB9A2FF.toInt())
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

/** A cone of light from ([x], 0), leaning by [slope], laid thinly over what is there. */
fun Pixels.beam(x: Float, slope: Float, spread: Float, colour: Int, strength: Float, until: Int) {
    for (row in 0 until min(until, h)) {
        val middle = x + slope * row
        val half = 2 + spread * row
        val light = strength * (1 - .75f * row / until)
        for (col in max(0, (middle - half).toInt())..min(w - 1, (middle + half).toInt())) {
            val edge = 1 - abs(col - middle) / half
            val i = row * w + col
            px[i] = Pixels.mix(px[i], colour, light * (if (edge > .55f) 1f else .55f))
        }
    }
}
