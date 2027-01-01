package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.tan

/** What the square pad does. Sideways picks one of [steps] (lengths in beats); up is always more. */
enum class Effect(val title: String, val steps: List<Pair<String, Double>>) {
    ECHO("ECHO", listOf("1/4" to .25, "1/2" to .5, "3/4" to .75, "1" to 1.0)),
    MINI_LOOP("MINI LOOP", listOf("1" to 1.0, "1/2" to .5, "1/4" to .25, "1/8" to .125, "1/16" to .0625)),
    FILTER("FILTER", listOf("LOW" to 0.0, "HIGH" to 1.0)),
}

/** The square pad of one deck. The screen sets it, the sound thread reads it. */
class Pad {
    @Volatile var effect = Effect.ECHO
    @Volatile var on = false
    /** 0..1 from left to right. */
    @Volatile var x = .5f
    /** 0..1 from bottom to top. */
    @Volatile var y = .5f

    val step get() = effect.steps[(x * effect.steps.size).toInt().coerceIn(effect.steps.indices)]
}

/**
 * The sound of the pad: mini loop and filter sit before the volume fader, the echo after it, so an echo
 * rings on when the fader goes down or the finger lifts.
 */
class PadSound(private val pad: Pad) {
    private var rate = 0
    private var past = FloatArray(0)      // the last stretch of sound, for a loop to start from
    private var pastAt = 0
    private var slice = FloatArray(0)     // the beat being looped
    private var sliceBeat = 0
    private var sliceAt = 0
    private var looping = false
    private var loopMix = 0f
    private val loopLow = FloatArray(2)

    private var echo = FloatArray(0)
    private var echoAt = 0
    private var delay = 0f
    private var send = 0f
    private var feedback = .4f
    private val echoLow = FloatArray(2)
    private var quiet = 0

    private var filterMix = 0f
    private var cutoff = .5f
    private val band = FloatArray(4)

    // Worked out once per short step.
    private var beat = 0f
    private var loopLength = 1
    private var loopTarget = 0f
    private var thin = 0f
    private var delayTarget = 0f
    private var sendTarget = 0f
    private var g = 0f
    private var k = 1f
    private var a1 = 0f
    private var high = false
    private var filterTarget = 0f
    private var smooth = 0f
    private var glide = 0f

    /** Called every few samples: [beatFrames] is one beat in output samples, [beatPart] how far into it we are. */
    fun prepare(outRate: Int, beatFrames: Double, beatPart: Double) {
        if (outRate != rate) {
            rate = outRate
            val room = (outRate * 2.2).toInt()
            past = FloatArray(room * 2)
            slice = FloatArray(room * 2)
            echo = FloatArray(room * 2)
            smooth = 1 - exp(-1f / (.003f * rate))
            glide = 1 - exp(-1f / (.05f * rate))
        }
        val room = echo.size / 2
        beat = min(beatFrames.toFloat(), room - 4f)
        val loop = pad.on && pad.effect == Effect.MINI_LOOP
        if (loop && !looping) startLoop(beatPart)
        looping = loop
        loopTarget = if (loop) min(1f, .35f + pad.y * 1.1f) else 0f
        thin = max(0f, (pad.y - .6f) / .4f)
        if (loop) loopLength = max(64, (sliceBeat * pad.step.second).toInt())

        val echoing = pad.on && pad.effect == Effect.ECHO
        sendTarget = if (echoing) .35f + .65f * pad.y else 0f
        if (echoing) {
            val next = min(beat * pad.step.second.toFloat(), room - 4f)
            if (send < .01f && quiet > rate) delay = next
            delayTarget = next
            feedback = .3f + .55f * pad.y
        } else feedback = min(feedback, .6f)

        val filtering = pad.on && pad.effect == Effect.FILTER
        filterTarget = if (filtering) 1f else 0f
        if (filtering) {
            if (filterMix < .01f) cutoff = pad.x
            cutoff += (pad.x - cutoff) * .05f
            high = cutoff > .5f
            val hz = if (high) 30.0 * 250.0.pow((cutoff - .5) * 2) else 160.0 * 110.0.pow(cutoff * 2.0)
            g = tan(PI * min(hz, rate * .42) / rate).toFloat()
            k = 1.4f - 1.2f * pad.y
            a1 = 1 / (1 + g * (g + k))
        }
    }

    /** The loop is the beat we are in: what has been heard of it so far, and the rest as it comes. */
    private fun startLoop(part: Double) {
        sliceBeat = max(64, beat.toInt())
        sliceAt = (part * sliceBeat).toInt().coerceIn(0, sliceBeat - 1)
        val room = past.size / 2
        for (i in 0 until sliceAt) {
            val from = Math.floorMod(pastAt - sliceAt + i, room)
            slice[2 * i] = past[2 * from]
            slice[2 * i + 1] = past[2 * from + 1]
        }
    }

    /** Before the fader. Changes [s], one stereo sample, in place. */
    fun before(s: FloatArray) {
        past[2 * pastAt] = s[0]
        past[2 * pastAt + 1] = s[1]
        if (++pastAt == past.size / 2) pastAt = 0

        loopMix += (loopTarget - loopMix) * smooth
        if (loopMix > .001f) {
            if (sliceAt < sliceBeat) { slice[2 * sliceAt] = s[0]; slice[2 * sliceAt + 1] = s[1] }
            val i = sliceAt % loopLength
            val edge = min(1f, min(i, loopLength - i) / 72f) // no click where the loop meets itself
            for (side in 0..1) {
                val x = slice[2 * i + side] * edge
                loopLow[side] += .09f * (x - loopLow[side])
                s[side] = s[side] * (1 - loopMix) + (x - thin * loopLow[side]) * loopMix
            }
            sliceAt++
            if (sliceAt >= sliceBeat * 64) sliceAt = sliceBeat
        }

        filterMix += (filterTarget - filterMix) * smooth
        if (filterMix > .001f) for (side in 0..1) {
            val v3 = s[side] - band[side + 2]
            val v1 = a1 * (band[side] + g * v3)
            val v2 = band[side + 2] + g * v1
            band[side] = 2 * v1 - band[side]
            band[side + 2] = 2 * v2 - band[side + 2]
            val y = if (high) s[side] - k * v1 - v2 else v2
            s[side] += (y * .9f - s[side]) * filterMix
        } else band.fill(0f)
    }

    /** After the fader. */
    fun after(s: FloatArray) {
        send += (sendTarget - send) * smooth
        if (send < .0005f && quiet > rate * 2) return
        delay += (delayTarget - delay) * glide // a changed time slides like tape
        val room = echo.size / 2
        val back = delay.toInt()
        val f = delay - back
        val a = Math.floorMod(echoAt - back, room)
        val b = if (a == 0) room - 1 else a - 1
        val left = echo[2 * a] * (1 - f) + echo[2 * b] * f
        val right = echo[2 * a + 1] * (1 - f) + echo[2 * b + 1] * f
        echoLow[0] += .35f * (left - echoLow[0])
        echoLow[1] += .35f * (right - echoLow[1])
        // each repeat is softer, darker, and on the other side
        echo[2 * echoAt] = s[0] * send + echoLow[1] * feedback
        echo[2 * echoAt + 1] = s[1] * send + echoLow[0] * feedback
        if (++echoAt == room) echoAt = 0
        s[0] += left * .8f
        s[1] += right * .8f
        quiet = if (abs(left) + abs(right) > 1e-4f || send > .0005f) 0 else quiet + 1
    }
}
