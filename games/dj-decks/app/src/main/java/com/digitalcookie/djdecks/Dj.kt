package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** Names as in tools/make_dj.py, in the same order. */
enum class Eyes { OPEN, HALF, CLOSED, HAPPY, WINK, STAR, WIDE, FOCUS, SAD, SQUEEZE, LEFT, RIGHT }
enum class Mouth { SMILE, LAUGH, SING, OH, CAT, LINE, POUT }
enum class Sign { HEART, SPARKLE, BANG, WHAT, DROP, Z }
enum class Arm { NONE, EAR, UP, WAVE }

/** One moment of the DJ: what her face, arms and body do. Distances are in stage pixels. */
class Look(
    val eyes: Eyes,
    val mouth: Mouth,
    val arm: Arm = Arm.EAR,
    val leftArm: Boolean = false,
    /** How far her head dips, leans and moves sideways, and how high her arms are lifted. */
    val dip: Double = 0.0,
    val lean: Double = 0.0,
    val side: Double = 0.0,
    val lift: Double = 0.0,
    val leftLift: Double = lift,
    val sign: Sign? = null,
)

/** The DJ herself: [look] decides how she feels about what the decks are doing, [draw] puts her on the stage. */
class Dj(private val board: Board, private val art: Art) {
    private var touchedAt = -1L
    private var heldAt = -1L
    private var before: Look? = null
    private var changedAt = 0L

    fun look(millis: Long): Look {
        val decks = board.mixer.decks
        if (touchedAt < 0 || board.touched) touchedAt = millis
        val on = decks.filter { it.playing && it.track != null }
        val lead = on.maxByOrNull { it.level }
        val beat = lead?.beat() ?: 0.0
        val part = beat - floor(beat)
        val count = Math.floorMod(floor(beat).toLong(), 32L).toInt()
        val pulse = if (lead == null) 0.0 else exp(-4 * part)
        val sway = if (lead == null) 0.0 else sin(beat * PI / 2)

        val scratched = decks.firstOrNull { it.held && it.track != null }
        if (scratched == null) heldAt = -1 else if (heldAt < 0) heldAt = millis
        if (scratched != null) {
            val pushed = scratched.speed.coerceIn(-6.0, 6.0)
            return when {
                millis - heldAt < 320 -> Look(Eyes.WIDE, Mouth.OH, Arm.NONE, dip = -4.0, sign = Sign.BANG)
                abs(pushed) > 3 -> Look(Eyes.SQUEEZE, Mouth.LAUGH, Arm.NONE, lean = pushed * 2.4, side = 2 * sin(millis / 22.0), sign = Sign.DROP)
                else -> Look(Eyes.HAPPY, Mouth.LAUGH, Arm.NONE, lean = pushed * 3, sign = Sign.SPARKLE)
            }
        }

        val pad = decks.firstOrNull { it.pad.on }?.pad
        if (pad != null) return when (pad.effect) {
            Effect.ECHO -> Look(Eyes.CLOSED, if (pad.y > .6f) Mouth.SING else Mouth.LINE, dip = 3 * pulse, lean = 11 * sin(millis / 420.0), sign = Sign.HEART)
            Effect.MINI_LOOP -> {
                // the shorter the loop, the faster she bounces
                val bounce = (beat / pad.step.second).let { it - floor(it) }.let { exp(-3 * it) }
                Look(Eyes.STAR, Mouth.LAUGH, Arm.UP, true, dip = 5 * bounce, lift = 12 * bounce * (.4 + pad.y * .6), leftLift = 12 * (1 - bounce) * (.4 + pad.y * .6), sign = Sign.SPARKLE)
            }
            Effect.FILTER -> Look(Eyes.FOCUS, if (pad.y > .7f) Mouth.POUT else Mouth.LINE, dip = 4.0 * (.5 - pad.x) + 2 * pulse, lean = 22.0 * (pad.x - .5), sign = Sign.DROP)
        }

        val since = millis - board.momentAt
        if (since in 0..1500) {
            val hop = -7 * sin((since / 260.0).coerceAtMost(1.0) * PI)
            when (board.moment) {
                Board.Moment.PLAY -> return Look(Eyes.WINK, Mouth.CAT, Arm.WAVE, dip = hop, lean = 9.0, sign = Sign.HEART)
                Board.Moment.STOP -> if (on.isEmpty()) return Look(Eyes.SAD, Mouth.POUT, Arm.NONE, dip = 5.0, lean = -7.0, sign = Sign.DROP)
                Board.Moment.CUE -> if (since < 700) return Look(Eyes.HAPPY, Mouth.SING, Arm.UP, dip = hop, lift = -hop, sign = Sign.BANG)
                Board.Moment.SPOT -> return Look(Eyes.WINK, Mouth.SMILE, dip = hop, lean = -7.0, sign = Sign.SPARKLE)
                Board.Moment.LOOP -> return Look(Eyes.STAR, Mouth.LAUGH, Arm.UP, dip = hop, lift = 8 * pulse, lean = 6 * sway, sign = Sign.SPARKLE)
                Board.Moment.RECORD -> return Look(Eyes.WIDE, Mouth.SMILE, Arm.WAVE, dip = hop, sign = Sign.BANG)
                Board.Moment.KEPT -> return Look(Eyes.HAPPY, Mouth.LAUGH, Arm.WAVE, true, dip = hop, lift = -hop, sign = Sign.HEART)
                Board.Moment.LOAD -> return Look(if (since / 500 % 2 == 0L) Eyes.LEFT else Eyes.RIGHT, Mouth.OH, dip = hop / 2, lean = 6.0, sign = Sign.WHAT)
                Board.Moment.MATCH -> return Look(Eyes.FOCUS, Mouth.CAT, Arm.WAVE, dip = hop, sign = Sign.SPARKLE)
            }
        }

        val blink = millis % 4100
        val open = if (blink < 50 || blink in 130..180) Eyes.HALF else if (blink < 130) Eyes.CLOSED else Eyes.OPEN
        val sing = if (part < .4) Mouth.SING else Mouth.SMILE
        return when {
            on.size == 2 -> when (count / 8) { // a party: four dances of eight beats
                0 -> Look(open, sing, Arm.UP, true, 6 * pulse, 6 * sway, 3 * sway, if (count % 2 == 0) 12 * pulse else 0.0, if (count % 2 == 1) 12 * pulse else 0.0)
                1 -> Look(Eyes.HAPPY, Mouth.LAUGH, Arm.UP, true, 7 * pulse, 14 * sway, 5 * sway, 12 * pulse)
                2 -> Look(open, sing, Arm.EAR, true, 6 * pulse, 9 * sway, 0.0, 0.0, 12 * pulse)
                else -> Look(Eyes.STAR, Mouth.LAUGH, Arm.UP, true, 7 * pulse, 0.0, 6 * sway, 13 * pulse, sign = Sign.SPARKLE)
            }
            lead != null -> when (count / 8) {
                0 -> Look(open, sing, dip = 5 * pulse, lean = 4 * sway)
                1 -> Look(open, Mouth.CAT, Arm.NONE, dip = 5 * pulse, lean = 9 * sway, side = 3 * sway)
                2 -> Look(Eyes.CLOSED, Mouth.LINE, dip = 5 * pulse, lean = 7 * sway)
                else -> Look(open, sing, Arm.UP, dip = 5 * pulse, lean = 4 * sway, lift = 10 * pulse)
            }
            millis - touchedAt > 40_000 -> Look(Eyes.CLOSED, Mouth.LINE, Arm.NONE, dip = 9 + 2.5 * sin(millis / 900.0), lean = 12.0, sign = Sign.Z)
            millis - touchedAt > 25_000 -> Look(Eyes.HALF, Mouth.LINE, Arm.NONE, dip = 4 + 3 * sin(millis / 900.0), lean = 5.0)
            else -> Look(when (millis / 1300 % 6) { 2L -> Eyes.LEFT; 4L -> Eyes.RIGHT; else -> open }, Mouth.SMILE, Arm.NONE, dip = 1.5 * sin(millis / 700.0))
        }
    }

    /** Draws her with the corner of her picture at ([x], [y]). [glow] is the light on the headphones. */
    fun draw(s: Pixels, x: Int, y: Int, millis: Long, glow: Int) {
        val now = look(millis)
        val was = before
        if (was == null || was.eyes != now.eyes && now.eyes != Eyes.HALF && was.eyes != Eyes.HALF && now.eyes != Eyes.CLOSED && was.eyes != Eyes.CLOSED || was.arm != now.arm) changedAt = millis
        before = now
        // a little squash whenever she changes her pose, so it doesn't just switch
        val dip = now.dip + if (millis - changedAt < 90) 4 else 0
        val lean = now.lean.toFloat()
        val hx = x + now.side.roundToInt()
        val hy = y + dip.roundToInt()
        fun head(p: Pixels) = s.drawLeaning(p, hx, hy, lean, NECK, RING, glow)

        s.drawLeaning(art.back, x + (now.side * .5).roundToInt(), y + (dip * .6).roundToInt(), lean * .7f, NECK)
        s.draw(art.body, x, y + (dip * .35).roundToInt())
        head(art.face)
        face(s, art.eyes[now.eyes.ordinal], EYES_AT, hx, hy, lean)
        head(art.glasses)
        face(s, art.mouths[now.mouth.ordinal], MOUTH_AT, hx, hy, lean)
        head(art.hair)
        when (now.arm) {
            Arm.NONE -> {}
            Arm.EAR -> head(art.armEar)
            Arm.UP -> s.draw(art.armUp, x, y + 4 - now.lift.roundToInt())
            Arm.WAVE -> s.drawLeaning(art.armWave, x - 2, y + 4 - now.lift.roundToInt(), (4 * sin(millis / 95.0)).toFloat(), 250)
        }
        if (now.leftArm) s.draw(art.leftArmUp, x, y + 4 - now.leftLift.roundToInt())
        now.sign?.let { sign ->
            val p = art.signs[sign.ordinal]
            if (sign == Sign.Z) for (i in 0..2) {
                val t = (millis / 2600.0 + i / 3.0) % 1
                s.draw(p, hx + 196 + (26 * t + 6 * sin(t * 7)).roundToInt(), hy + 66 - (74 * t).roundToInt())
            } else {
                val hover = (3 * sin(millis / 130.0)).roundToInt()
                s.draw(p, hx + 214 + (lean * .8f).roundToInt(), hy + 30 + hover)
                if (sign == Sign.HEART || sign == Sign.SPARKLE) s.draw(p, hx + 12 + (lean * .8f).roundToInt(), hy + 44 - hover)
            }
        }
    }

    /** A cut-out of the face leans with the rows of the head it belongs to. */
    private fun face(s: Pixels, p: Pixels, at: Pair<Int, Int>, hx: Int, hy: Int, lean: Float) =
        s.drawLeaning(p, hx + at.first, hy + at.second, lean * (NECK - at.second) / NECK, NECK - at.second)

    companion object {
        /** The row her head turns about, and where the cut-outs belong. */
        private const val NECK = 190
        private val EYES_AT = 68 to 92
        private val MOUTH_AT = 104 to 152
        /** The light on the headphones, as drawn. */
        const val RING = 0xFF9FF2FF.toInt()
    }
}
