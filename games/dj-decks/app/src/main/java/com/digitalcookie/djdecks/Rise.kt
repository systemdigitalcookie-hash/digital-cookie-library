package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

/**
 * The DROP button. While it is held the bass drains away, a wind and a tone climb, and a drum rolls
 * faster and faster. Letting go cuts to silence until the next beat, and there everything slams back.
 * The songs underneath play on untouched, so the mix comes back exactly where it would have been.
 */
class Rise {
    enum class Stage { REST, CLIMB, HUSH }

    /** Set by the screen. */
    @Volatile var held = false

    @Volatile var stage = Stage.REST
        private set
    /** How far it has climbed, 0..1. */
    @Volatile var height = 0f
        private set
    /** Drum hits so far, and how often it has dropped, for the screen to notice. */
    @Volatile var hits = 0
        private set
    @Volatile var drops = 0
        private set
    /** How high the last one dropped from. */
    @Volatile var power = 0f
        private set

    // Sound thread only.
    private var lastBeat = 0.0
    private var hush = 0.0
    private var wet = 0f          // how much of the songs goes through the filter
    private var open = 1f         // 0 while hushed
    private var wind = 0f
    private var g = 0f
    private var a1 = 0f
    private val song = FloatArray(4)
    private var windG = 0f
    private var windA = 0f
    private val air = FloatArray(4)
    private var phase = 0.0
    private var phase2 = 0.0
    private var drum = 0f
    private var drumPhase = 0.0
    private var boomAt = -1.0
    private var boom = 0f
    private var crash = 0f
    private val crashLow = FloatArray(2)
    private var seed = 1

    private fun noise(): Float { seed = seed * 1664525 + 1013904223; return seed / 2147483648f }

    /** Works on [out] from frame [from] until [to]. [beat] is where the leading song is, or null with no music. [bpm] is its tempo. */
    fun run(out: FloatArray, from: Int, to: Int, rate: Int, beat: Double?, bpm: Double) {
        if (stage == Stage.REST && !held && boom < 1e-4f && crash < 1e-4f && wet < 1e-3f && drum < 1e-3f && wind < 1e-4f && open > .999f) { lastBeat = beat ?: 0.0; return }
        val seconds = (to - from).toDouble() / rate
        val now = beat ?: (lastBeat + seconds * 2) // with no song it keeps a beat of its own
        // a jump of the needle is no beat
        val moved = (now - lastBeat).let { if (it < 0 || it > .5) 0.0 else it }

        if (stage == Stage.REST && held) { stage = Stage.CLIMB; height = 0f; song.fill(0f) }
        if (stage == Stage.CLIMB) {
            height = min(1f, height + (moved / BEATS).toFloat())
            val step = if (height < .3f) 1.0 else if (height < .55f) .5 else if (height < .8f) .25 else .125
            if (moved > 0 && floor(now / step) != floor(lastBeat / step)) { drum = .35f + .65f * height; drumPhase = 0.0; hits++ }
            if (!held) {
                // let go just after a beat still means that beat
                if (beat == null || now - floor(now) < LATE) drop() else { stage = Stage.HUSH; hush = 0.0 }
            }
        } else if (stage == Stage.HUSH) {
            hush += seconds
            if (beat == null || floor(now) != floor(lastBeat) || hush > 90 / max(60.0, bpm)) drop()
        }
        lastBeat = now

        val climbing = stage == Stage.CLIMB
        val quick = 1 - exp(-1f / (.002f * rate))
        val slow = 1 - exp(-1f / (.012f * rate))
        // the filter climbs from below hearing to where only the top of the song is left
        val hz = 25.0 * 70.0.pow(height.toDouble())
        g = tan(PI * min(hz, rate * .4) / rate).toFloat()
        a1 = 1 / (1 + g * (g + 1.1f))
        val windHz = 350.0 * 22.0.pow(height.toDouble())
        windG = tan(PI * min(windHz, rate * .4) / rate).toFloat()
        windA = 1 / (1 + windG * (windG + .7f))
        val tone = 130.0 * 2.0.pow(2.5 * height) / rate
        val windWanted = if (climbing) .05f + .3f * height * height else 0f
        val wetWanted = if (climbing) 1f else 0f
        val openWanted = if (stage == Stage.HUSH) 0f else 1f

        for (i in from until to) {
            wet += (wetWanted - wet) * slow
            open += (openWanted - open) * quick
            wind += (windWanted - wind) * (if (climbing) slow else quick)
            phase += tone; if (phase >= 1) phase -= 1.0
            phase2 += tone * 1.007; if (phase2 >= 1) phase2 -= 1.0
            val whistle = (sin(2 * PI * phase) + sin(2 * PI * phase2)).toFloat() * .22f * wind * height
            drum *= 1 - 22f / rate
            drumPhase += (170.0 + 190 * height) / rate
            val skin = (sin(2 * PI * drumPhase).toFloat() * .5f + noise() * .5f) * drum * drum * .34f
            var bang = 0f
            if (boom > 1e-4f) {
                // a deep note that falls from a punch to a rumble
                val t = boomAt / rate
                bang = (sin(2 * PI * (44 * t + 5.2 * (1 - exp(-t * 18))))).toFloat() * boom
                boomAt++
                boom *= 1 - 2.6f / rate
                crash *= 1 - 2.9f / rate
            }
            for (side in 0..1) {
                val k = 2 * i + side
                var x = out[k]
                if (wet > .001f) {
                    val v3 = x - song[side + 2]
                    val v1 = a1 * (song[side] + g * v3)
                    val v2 = song[side + 2] + g * v1
                    song[side] = 2 * v1 - song[side]
                    song[side + 2] = 2 * v2 - song[side + 2]
                    x += (x - 1.1f * v1 - v2 - x) * wet * min(1f, height * 12)
                    x *= 1 - .25f * wet * height
                }
                val n = noise()
                val v3 = n - air[side + 2]
                val v1 = windA * (air[side] + windG * v3)
                val v2 = air[side + 2] + windG * v1
                air[side] = 2 * v1 - air[side]
                air[side + 2] = 2 * v2 - air[side + 2]
                crashLow[side] += .5f * (n - crashLow[side])
                out[k] = (x + v1 * wind + whistle + skin) * open + bang + (n - crashLow[side]) * crash
            }
        }
    }

    private fun drop() {
        stage = Stage.REST
        power = height
        boom = .3f + .4f * height
        boomAt = 0.0
        crash = .06f + .13f * height
        // everything back at once, not faded in
        wet = 0f
        open = 1f
        wind = 0f
        height = 0f
        held = false
        drops++
    }

    private companion object {
        /** How many beats it takes to reach the top. */
        const val BEATS = 8.0
        /** How long after a beat letting go still counts as on it, in beats. */
        const val LATE = .16
    }
}
