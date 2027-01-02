package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Names as in tools/make_dj.py, in the same order. */
enum class Eyes { OPEN, HALF, CLOSED, HAPPY, WINK, STAR, WIDE, FOCUS, SAD, SQUEEZE, LEFT, RIGHT, HEART, DIZZY, SMIRK }
enum class Mouth { SMILE, LAUGH, SING, OH, CAT, LINE, POUT, SHOUT, GRIN, TONGUE, WAVY, YAWN }
enum class Sign { HEART, SPARKLE, BANG, WHAT, DROP, Z }

/** One moment of the DJ: her face, and how her head, hair and shoulders are held. Distances are in stage pixels. */
class Look(
    val eyes: Eyes,
    val mouth: Mouth,
    /** Head down, head tipped sideways, head turned (-1 left to 1 right) and raised or lowered (-1 up to 1 down). */
    val dip: Double = 0.0,
    val lean: Double = 0.0,
    val turn: Double = 0.0,
    val nod: Double = 0.0,
    /** Shoulders up, and the whole body to one side. */
    val shrug: Double = 0.0,
    val sway: Double = 0.0,
    /** The loose hairs on top: -1 drooping, 1 standing up. */
    val hairs: Double = 0.0,
    val blush: Boolean = false,
    /** One mitt resting on the headphones. */
    val hand: Boolean = false,
    val sign: Sign? = null,
)

/** The DJ herself: [look] decides how she feels about what the decks are doing, [draw] moves her there and puts her on the stage. */
class Dj(private val board: Board, private val party: Party, private val art: Art) {
    private var touchedAt = -1L
    private var heldAt = -1L
    private var wild = 0.0
    private var lastAt = -1L

    /** A value that glides to where it is wanted; with [bounce] it overshoots and settles, like hair. */
    private class Glide(val pace: Double, val bounce: Double = 1.0) {
        var at = 0.0
        private var speed = 0.0
        fun to(goal: Double, dt: Double): Double {
            var left = dt
            while (left > 0) {
                val step = min(left, .004)
                speed += ((goal - at) * pace * pace - 2 * bounce * pace * speed) * step
                at += speed * step
                left -= step
            }
            return at
        }
    }
    private val dip = Glide(34.0)
    private val lean = Glide(16.0, .8)
    private val turn = Glide(14.0)
    private val nod = Glide(14.0)
    private val shrug = Glide(26.0)
    private val sway = Glide(13.0)
    private val swing = Glide(11.0, .28)
    private val hairs = Glide(20.0, .22)

    fun look(millis: Long, dt: Double): Look {
        val decks = board.mixer.decks
        if (touchedAt < 0 || board.touched) touchedAt = millis
        val on = decks.filter { it.playing && it.track != null }
        val lead = party.lead
        val beat = party.beat
        val part = party.part
        val count = Math.floorMod(floor(beat).toLong(), 32L).toInt()
        val pulse = party.pulse
        val wave = if (lead == null) 0.0 else sin(beat * PI / 2)
        val half = if (lead == null) 0.0 else sin(beat * PI / 4)

        // The teacher: she talks, looks where you should, and is glad with you.
        board.school?.takeIf { it.running || it.state == School.State.OFFER }?.let { s ->
            val since = millis - s.praisedAt
            if (since in 0..1100) return Look(if (since < 600) Eyes.STAR else Eyes.HAPPY, Mouth.LAUGH, -9 * sin((since / 280.0).coerceAtMost(1.0) * PI), 6.0, shrug = 5.0, hairs = 1.0, blush = true, sign = Sign.HEART)
            if (s.state == School.State.OFFER) return Look(if (millis % 3900 < 130) Eyes.CLOSED else Eyes.OPEN, Mouth.CAT, 2 + 2 * sin(millis / 400.0), 7.0, hairs = .5, blush = true)
            val talk = millis - s.saidAt
            if (talk < s.words.length * 45L) {
                val way = s.pointers.firstOrNull()?.let { (kind, deck) -> board.layout.box(kind, deck).cx.toDouble() / board.layout.w - .5 } ?: 0.0
                return Look(if (talk < 700 || abs(way) < .1) Eyes.OPEN else if (way < 0) Eyes.LEFT else Eyes.RIGHT, if (talk / 120 % 3 == 0L) Mouth.SMILE else if (talk / 120 % 3 == 1L) Mouth.SING else Mouth.OH, 2 * pulse + 2, 4 * sin(talk / 300.0), way, hairs = .3)
            }
        }

        // Scratching: surprise, then fun, then too much fun.
        val held = decks.firstOrNull { it.held && it.track != null }
        if (held == null) heldAt = -1 else if (heldAt < 0) heldAt = millis
        wild = if (held != null && abs(held.speed) > 2.5) min(wild + dt, 2.5) else (wild - dt * .8).coerceAtLeast(0.0)
        if (held != null) {
            val push = held.speed.coerceIn(-5.0, 5.0)
            val side = if (held === decks[0]) -.7 else .7
            return when {
                millis - heldAt < 300 -> Look(Eyes.WIDE, Mouth.OH, dip = -5.0, turn = side, shrug = 5.0, hairs = 1.0, sign = Sign.BANG)
                wild > 1.3 -> Look(Eyes.DIZZY, Mouth.WAVY, dip = 3 * sin(millis / 130.0), lean = 14 * sin(millis / 210.0), hairs = -.8, sign = Sign.DROP)
                abs(push) > 2.5 -> Look(Eyes.SQUEEZE, Mouth.SHOUT, lean = push * 3, turn = push / 5, shrug = 4.0, sway = push, hairs = 1.0, blush = true)
                abs(push) > .2 -> Look(Eyes.HAPPY, Mouth.LAUGH, lean = push * 4, turn = side, sway = push * 1.5, hairs = .6, blush = true)
                else -> Look(if (side < 0) Eyes.LEFT else Eyes.RIGHT, Mouth.TONGUE, dip = 3.0, lean = side * 8, turn = side, nod = 1.0)
            }
        }
        if (wild > 1.0) return Look(Eyes.DIZZY, Mouth.WAVY, dip = 4.0, lean = 9 * sin(millis / 260.0), hairs = -1.0)

        val pad = decks.firstOrNull { it.pad.on }?.pad
        if (pad != null) return when (pad.effect) {
            Effect.ECHO -> // lost in it, one mitt on the headphones
                Look(Eyes.CLOSED, if (pad.y > .65f) Mouth.SING else Mouth.LINE, dip = 3 + 3 * pulse, lean = 9 * sin(millis / 620.0), sway = 5 * sin(millis / 620.0), nod = -.5, blush = true, hand = true, sign = Sign.HEART)
            Effect.MINI_LOOP -> { // the shorter the loop, the faster she shakes
                val t = beat / pad.step.second
                val bounce = exp(-3 * (t - floor(t)))
                val way = if (Math.floorMod(floor(t).toLong(), 2L) == 0L) 1 else -1
                Look(Eyes.STAR, if (pad.y > .5f) Mouth.SHOUT else Mouth.LAUGH, dip = 7 * bounce, lean = 5.0 * way, turn = .3 * way, shrug = 7 * bounce, hairs = 1.0, blush = true, sign = Sign.SPARKLE)
            }
            Effect.FILTER -> Look(if (pad.y > .7f) Eyes.SQUEEZE else Eyes.FOCUS, if (pad.y > .7f) Mouth.WAVY else Mouth.LINE,
                dip = 8 * (.5 - pad.x) + 2 * pulse, lean = 20 * (pad.x - .5), turn = 1.6 * (pad.x - .5), nod = 1.6 * (.5 - pad.x), hairs = 2.0 * pad.x - 1, sign = Sign.DROP)
        }

        val since = millis - board.momentAt
        if (since in 0..1500) {
            val hop = -9 * sin((since / 280.0).coerceAtMost(1.0) * PI)
            when (board.moment) {
                Board.Moment.PLAY -> return Look(Eyes.WINK, Mouth.TONGUE, hop, 11.0, .3, hairs = 1.0, shrug = -hop / 2, blush = true, sign = Sign.HEART)
                Board.Moment.STOP -> if (on.isEmpty()) return Look(Eyes.SAD, Mouth.POUT, 7.0, -8.0, nod = .8, shrug = -3.0, hairs = -1.0, sign = Sign.DROP)
                Board.Moment.CUE -> if (since < 700) return Look(Eyes.HAPPY, Mouth.SHOUT, hop, hairs = 1.0, shrug = -hop, sign = Sign.BANG)
                Board.Moment.SPOT -> return Look(Eyes.SMIRK, Mouth.GRIN, hop, -10.0, -.4, hairs = .5, sign = Sign.SPARKLE)
                Board.Moment.LOOP -> return Look(Eyes.STAR, Mouth.LAUGH, hop + 4 * pulse, 8 * wave, shrug = 5 * pulse, hairs = 1.0, sign = Sign.SPARKLE)
                Board.Moment.LOAD -> return if (since < 1000) Look(if (since < 500) Eyes.LEFT else Eyes.RIGHT, Mouth.OH, lean = 9.0, turn = if (since < 500) -.8 else .8, hairs = .4, sign = Sign.WHAT)
                    else Look(Eyes.HAPPY, Mouth.CAT, hop, 5.0, hairs = .6)
                Board.Moment.MATCH -> return Look(Eyes.SMIRK, Mouth.CAT, hop, 9.0, .4, nod = -.4, hairs = .5, sign = Sign.SPARKLE)
            }
        }

        val blink = millis % 3900
        val open = if (blink < 50 || blink in 130..180) Eyes.HALF else if (blink < 130) Eyes.CLOSED else Eyes.OPEN
        val sing = if (part < .45) Mouth.SING else Mouth.SMILE

        // While a knob or slider is being moved she watches the finger.
        board.gaze?.let { (x, y) ->
            return Look(if (x < .35) Eyes.LEFT else if (x > .65) Eyes.RIGHT else open, if (lead == null) Mouth.OH else Mouth.CAT,
                2 + 4 * pulse, (x - .5) * 12, (x - .5) * 2, (y * 1.6 - .6).coerceIn(-1.0, 1.0), hairs = .2)
        }

        if (lead != null) {
            // She hears the song breathe: quiet stretches make her dreamy, and the beat coming back blows her away.
            if (millis - party.droppedAt < 1700) return Look(Eyes.STAR, Mouth.SHOUT, 11 * pulse - 2, 9 * wave, shrug = 9 * pulse, sway = 6 * wave, hairs = 1.0, blush = true, sign = Sign.SPARKLE)
            if (party.dreamy) return Look(if (count / 8 % 2 == 0) Eyes.CLOSED else Eyes.HALF, if (count % 8 < 4) Mouth.SING else Mouth.LINE,
                2.0, 9 * half, .5 * half, -.7, sway = 7 * half, hairs = .2, blush = true, hand = count / 8 == 3)
        }
        return when {
            on.size == 2 -> when (count / 8) { // both songs: a party in four parts
                0 -> Look(open, sing, 9 * pulse, 7 * wave, .5 * half, .6 * pulse, 5 * pulse, 4 * wave, .4)
                1 -> Look(Eyes.HAPPY, Mouth.LAUGH, 6 * pulse, 16 * wave, .5 * wave, 0.0, 6 * pulse, 9 * wave, .7, true)
                2 -> Look(if (count % 4 < 2) Eyes.SMIRK else Eyes.WINK, Mouth.GRIN, 7 * pulse, -9 * half, .9 * wave, .3, 8 * pulse, hairs = .5)
                else -> Look(Eyes.SQUEEZE, Mouth.SHOUT, 13 * pulse - 2, 5 * wave, 0.0, 1.4 * pulse - .5, 7 * pulse, hairs = 1.0, blush = true)
            }
            lead != null -> when (count / 8) {
                0 -> Look(open, sing, 6 * pulse, 5 * wave, .3 * half, .4 * pulse, 2 * pulse)
                1 -> Look(open, Mouth.CAT, 5 * pulse, 12 * wave, .6 * wave, 0.0, 3 * pulse, 6 * wave, .3)
                2 -> Look(Eyes.CLOSED, if (count % 4 == 3) Mouth.SING else Mouth.LINE, 6 * pulse, 8 * half, .4 * half, -.3, 2 * pulse, 5 * half, blush = true)
                else -> Look(if (count == 31) Eyes.WINK else Eyes.HAPPY, if (count == 31) Mouth.TONGUE else sing, 7 * pulse, 6 * wave, 0.0, .5 * pulse, 6 * pulse, hairs = .6)
            }
            millis - touchedAt > 45_000 -> Look(Eyes.CLOSED, Mouth.LINE, 11 + 3 * sin(millis / 1000.0), 15.0, .3, .9, hairs = -1.0, sign = Sign.Z)
            millis - touchedAt > 30_000 -> Look(Eyes.HALF, Mouth.LINE, if (millis % 4000 < 300) 9.0 else 5 + 4 * sin(millis / 1000.0), 6.0, 0.0, .6, hairs = -.7)
            else -> when ((millis / 2300 % 9).toInt()) { // waiting for you, never twice the same
                1 -> Look(Eyes.LEFT, Mouth.SMILE, lean = -6.0, turn = -1.0, hairs = .2)
                2 -> Look(Eyes.RIGHT, Mouth.SMILE, lean = 6.0, turn = 1.0, hairs = .2)
                3 -> Look(Eyes.CLOSED, Mouth.CAT, 2 * sin(millis / 200.0), 9 * sin(millis / 380.0), sway = 4 * sin(millis / 380.0), blush = true)
                5 -> Look(Eyes.HAPPY, Mouth.LAUGH, -2.0, 11.0, .2, blush = true, sign = Sign.HEART)
                6 -> Look(Eyes.HALF, Mouth.YAWN, -4.0, -6.0, nod = -1.0, shrug = 5.0, hairs = -.5)
                7 -> Look(open, Mouth.OH, 0.0, 14.0, .5, hairs = .8, sign = Sign.WHAT)
                8 -> Look(Eyes.SMIRK, Mouth.GRIN, 2.0, -8.0, -.3)
                else -> Look(open, Mouth.SMILE, 2 * sin(millis / 600.0), 3 * sin(millis / 1100.0))
            }
        }
    }

    private var now = Look(Eyes.OPEN, Mouth.SMILE)
    private var at = 0L
    private var bodyLean = 0.0
    private var up = 0
    private var tip = 0.0
    private var facing = 0.0
    private var raise = 0.0
    private var down = 0
    private var flow = 0.0
    private var loose = 0.0

    /** Moves her on to [millis]. Once per moment, however many screens show her. */
    fun move(millis: Long) {
        val dt = if (lastAt < 0) 0.0 else ((millis - lastAt) / 1000.0).coerceIn(0.0, .1)
        lastAt = millis
        at = millis
        now = look(millis, dt)
        bodyLean = sway.to(now.sway, dt)
        up = shrug.to(now.shrug, dt).roundToInt()
        tip = lean.to(now.lean, dt)
        facing = turn.to(now.turn, dt)
        raise = nod.to(now.nod, dt)
        down = dip.to(now.dip, dt).roundToInt()
        flow = swing.to(tip * 1.3 + bodyLean * 1.5 - facing * 7, dt) - tip - bodyLean
        loose = hairs.to(now.hairs + facing * .3, dt)
    }

    /** Puts her on [s] with the corner of her picture at ([x], [y]). The lights on her headphones follow the music. */
    fun show(s: Pixels, x: Int, y: Int) {
        val millis = at
        val glow = party.lead?.let { Pixels.mix(RING, -1, it.level.coerceIn(0f, 1f)) } ?: RING
        // Her body leans from the hips, the head from the neck, and the head's rows follow both.
        fun bodyAt(row: Int) = (bodyLean * (HEIGHT - row) / HEIGHT).roundToInt()
        val neck = bodyLean * (HEIGHT - NECK) / HEIGHT
        fun headAt(row: Int) = (neck + tip * (NECK - row) / NECK).roundToInt()
        val hx = x
        val hy = y + down
        // Turning her head slides the near parts of it further than the far ones.
        fun part(p: Pixels, atX: Int, atY: Int, depth: Double, lift: Double = depth) {
            val dx = (facing * depth).roundToInt()
            val dy = (raise * lift * .8).roundToInt()
            s.drawBent(p, hx + atX + dx, hy + atY + dy, RING, glow) { row -> headAt(row + atY) }
        }

        s.drawBent(art.back, hx - (facing * 3).roundToInt(), y + (down * .7).roundToInt()) { row ->
            val hang = ((row - 110) / 90.0).coerceIn(0.0, 1.0)
            headAt(row) + (flow * hang * hang).roundToInt()
        }
        s.drawBent(art.body, x, y + (down * .25).roundToInt() - up) { row -> bodyAt(row) }
        part(art.face, 0, 0, 1.0)
        if (now.blush) part(art.blush, 0, 0, 3.0)
        part(art.eyes[now.eyes.ordinal], 68, 92, 4.0)
        part(art.mouths[now.mouth.ordinal], 104, 150, 4.5)
        part(art.hair, 0, 0, 1.6)
        // the loose hairs stand up or droop over the band
        s.drawBent(art.antenna, hx + (facing * 1.6).roundToInt(), hy + (raise * 1.3).roundToInt() + if (loose < 0) (-loose * 7).roundToInt() else 0) { row ->
            headAt(row) + (((26 - row).coerceAtLeast(0) / 26.0) * (-loose * 13 + 5 * sin(millis / 300.0))).roundToInt()
        }
        if (now.hand) part(art.armEar, 0, 0, 0.0)

        now.sign?.let { sign ->
            val p = art.signs[sign.ordinal]
            if (sign == Sign.Z) for (i in 0..2) {
                val t = (millis / 2600.0 + i / 3.0) % 1
                s.draw(p, hx + 196 + (26 * t + 6 * sin(t * 7)).roundToInt(), hy + 66 - (74 * t).roundToInt())
            } else {
                val hover = (3 * sin(millis / 130.0)).roundToInt()
                s.draw(p, hx + 214 + headAt(40), hy + 30 + hover)
                if (sign == Sign.HEART || sign == Sign.SPARKLE) s.draw(p, hx + 12 + headAt(50), hy + 44 - hover)
            }
        }
    }

    private companion object {
        /** The row her head turns about, and the height of her picture. */
        private const val NECK = 190
        private const val HEIGHT = 272
        /** The light on the headphones, as drawn. */
        const val RING = 0xFF9FF2FF.toInt()
    }
}
