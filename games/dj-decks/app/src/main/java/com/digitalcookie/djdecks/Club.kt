package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The night club for the front screen, always wide: a crowd that dances to the song on the decks.
 * The harder the song goes and the better the moves, the wilder they get.
 */
class Club(private val board: Board, private val party: Party, dancers: Pixels, private val write: (String) -> Pixels) {
    private val people = dancers.h / TALL
    /** [how far back: 0 near to 2 far][person][pose], the far ones sunk into the dark. */
    private val crowd = List(3) { far -> List(people) { who -> List(POSES) { pose ->
        dancers.part(pose * WIDE, who * TALL, WIDE, TALL).also { p ->
            for (i in p.px.indices) if (p.px[i] < 0) p.px[i] = Pixels.mix(p.px[i], 0xFF35208C.toInt(), far * .2f)
        }
    } } }
    private val sparks = Sparks(220)
    private var seenDrop = Long.MIN_VALUE / 2
    private var seenShout = 0L
    private var last = -1L
    private var back = Pixels(1, 1)
    /** Which floor tile each pixel belongs to. */
    private var tile = ByteArray(0)
    private val titles = HashMap<String, Pixels>()

    fun draw(p: Pixels, millis: Long) {
        val dt = if (last < 0) 0f else ((millis - last) / 1000f).coerceIn(0f, .1f)
        last = millis
        val floor = p.h * 2 / 5
        if (back.w != p.w || back.h != p.h) build(p.w, p.h, floor)
        back.px.copyInto(p.px)
        floorLights(p, floor)
        wall(p, -1, floor)
        wall(p, 1, floor)
        ball(p, p.w / 8, 52, millis)
        ball(p, p.w * 7 / 8, 52, millis)
        if (party.lead != null) for (i in 0 until 6) {
            val x = p.w * (.05f + .18f * i)
            p.beam(x, sin(party.beat * PI / 8 + i * 1.9).toFloat() * .7f, .1f, Flair.LIGHTS[(i + (party.beat / 4).toInt()) % 4], (.1 + .1 * party.strength + .1 * party.pulse * party.strength).toFloat(), p.h)
        }
        dancers(p, floor, millis)

        val dark = if (party.hush) 170 else (120 * party.climb).toInt()
        if (dark > 0) p.tint(0xFF0E0828.toInt(), dark)
        val after = millis - party.slammedAt
        if (after in 0..260) p.tint(Flair.FLASH, (100 * (1 - after / 260f)).toInt())
        if (party.lamp > 0) p.tint(party.lampColour, (95 * party.lamp).toInt())
        if (party.droppedAt != seenDrop) { seenDrop = party.droppedAt; sparks.confetti(p.w, 200, Flair.LIGHTS, 110f) }
        party.shout?.let { if (it.at != seenShout) { seenShout = it.at; if (it.text == "LEGEND!" || it.text == "GOT IT!") sparks.confetti(p.w, 200, Flair.LIGHTS, 110f) } }
        sparks.draw(p, dt, millis)
        title(p, millis)
    }

    private fun build(w: Int, h: Int, floor: Int) {
        back = Pixels(w, h)
        tile = ByteArray(w * h)
        val night = intArrayOf(0xFF1B1246.toInt(), 0xFF2A1B5E.toInt(), 0xFF3A2580.toInt(), 0xFF5A2E9E.toInt(), 0xFF8A3CB0.toInt())
        for (y in 0 until floor) {
            val at = y.toFloat() / floor * (night.size - 1)
            val i = at.toInt()
            for (x in 0 until w) back.px[y * w + x] = night[if (at - i > DITHER[y % 4 * 4 + x % 4] / 16f) i + 1 else i]
        }
        // the floor: tiles that shrink towards the back
        for (y in floor until h) {
            val near = (y - floor + 80f) / 80f
            val row = (13 * (1 - 1 / near)).toInt()
            for (x in 0 until w) {
                val fx = (x - w / 2) / (near * 16f) + 100
                tile[y * w + x] = if (fx - fx.toInt() < 1.4f / (near * 16f)) -1 else ((row * 7 + fx.toInt() % 50 * 3) % 6).toByte()
            }
        }
    }

    private fun floorLights(p: Pixels, floor: Int) {
        val step = if (party.lead == null) 0 else Math.floorMod(floor(party.beat).toLong(), 600L).toInt()
        val light = (.25 + .5 * party.strength * (.4 + .6 * party.pulse)).toFloat()
        val colours = IntArray(6) { Pixels.mix(0xFF2A1B6E.toInt(), FLOOR[(it + step) % FLOOR.size], if ((it + step) % 2 == 0) light else light * .4f) }
        for (i in floor * p.w until p.px.size) { val t = tile[i].toInt(); p.px[i] = if (t < 0) 0xFF1B1246.toInt() else colours[t] }
    }

    /** One [side] of a wall of lamps that shows the song. The music runs outwards from the middle. */
    private fun wall(p: Pixels, side: Int, floor: Int) {
        val edge = p.w / 2
        val columns = (edge - 12) / 14
        val rows = (floor - TOP) / 12
        val wide = columns * 14 + 4
        p.fill(if (side < 0) edge - wide else edge, floor - rows * 12 - 4, wide, rows * 12 + 5, Pixels.INK)
        val deck = party.lead
        val track = deck?.track
        for (c in 0 until columns) {
            val high = if (track == null) 1 else {
                val bar = (deck.needle / track.framesPerBar).toInt() - c * 4
                val loud = track.full[Math.floorMod(bar, track.full.size)] * .6f + track.low[Math.floorMod(bar, track.low.size)] * .4f
                (loud * rows).roundToInt().coerceIn(1, rows)
            }.let { if (party.hush) 0 else if (party.climb > .02f) max(1, (rows * party.climb).roundToInt()) else it            }
            val x = if (side < 0) edge - 13 - c * 14 else edge + 1 + c * 14
            for (r in 0 until rows) {
                val colour = if (r >= high) 0xFF35268A.toInt() else if (r > rows * .7) -1 else if (party.fever) Fire.PINK[2 + r * 3 / rows] else Pixels.mix(0xFF2FA4F5.toInt(), 0xFFFF4FA8.toInt(), r / (rows * .7f))
                p.fill(x, floor - 11 - r * 12, 11, 9, colour)
            }
        }
    }

    private fun ball(p: Pixels, cx: Int, cy: Int, millis: Long) {
        p.fill(cx, 0, 2, cy, 0xFFB9A2FF.toInt())
        val r = 24
        p.disc(cx, cy, r + 1, Pixels.INK)
        val turn = millis / 1400.0
        for (dy in -r..r) {
            val half = sqrt((r * r - dy * dy).toDouble())
            val row = Math.floorDiv(dy + r, 7)
            for (dx in -half.toInt()..half.toInt()) {
                val a = asin((dx / (half + .5)).coerceIn(-1.0, 1.0)) + turn
                val col = floor(a / .42).toInt()
                val shine = Math.floorMod(col * 31 + row * 17, 7)
                p.dot(cx + dx, cy + dy, when { (dy + r) % 7 == 0 || a / .42 - col < .14 -> 0xFF5A4BB8.toInt(); shine == 0 -> -1; shine < 3 -> 0xFF8BEBFF.toInt(); shine < 5 -> 0xFFFFB0DC.toInt(); else -> 0xFFB9A2FF.toInt() })
            }
        }
        if (party.lead != null) for (i in 0 until 18) { // the spots it throws around
            val a = turn * .5 + i * 2.4
            val far = 40 + (i * 37) % 130
            p.fill(cx + (cos(a) * far).toInt(), cy + (sin(a) * far * .6).toInt(), 4, 3, if (i % 2 == 0) 0xFF9C86F2.toInt() else 0xFFE08FE0.toInt())
        }
    }

    private fun dancers(p: Pixels, floor: Int, millis: Long) {
        val first = floor + 60
        val rows = max(3, (p.h - first) / 32 + 2)
        val scratch = board.mixer.decks.firstOrNull { it.held && it.track != null }
        val roll = board.mixer.decks.firstOrNull { it.pad.on && it.playing && it.pad.effect == Effect.MINI_LOOP }?.pad
        val wild = millis - party.droppedAt < 5000 || party.hype > .7
        val together = party.lead?.loop != null
        for (r in 0 until rows) {
            val foot = first + r * (p.h + 14 - first) / (rows - 1)
            val far = if (r == 0) 2 else if (r == 1) 1 else 0
            val gap = 50 + r * 2
            val n = p.w / gap + 2
            for (c in 0 until n) {
                val id = r * 13 + c * 7
                val who = (id * 5 + r) % people
                var pose = 0
                var up = 0.0
                var x = c * gap - (if (r % 2 == 0) gap else gap / 2) + (id * 5) % 9
                val late = if (together || roll != null) 0.0 else (id % 5) * .035
                val beat = party.beat - late
                val part = beat - floor(beat)
                val count = Math.floorMod(floor(beat).toLong(), 64L).toInt()
                when {
                    party.hush -> { pose = 1; up = -30.0 } // down low, holding their breath
                    party.climb > .02f -> { pose = 1; up = -28.0 * party.climb; if (party.climb > .4f) x += (1.6 * sin(millis / 24.0 + id)).roundToInt() }
                    party.lead == null -> { pose = if (millis / 900 % 9 == (id % 9).toLong()) 2 + id % 2 else 0 }
                    scratch != null && abs(scratch.speed) > .4 -> { pose = 4; x += (3 * sin(millis / 28.0 + id)).roundToInt(); up = 3.0 * (id % 3) }
                    roll != null -> { val t = beat / roll.step.second; val q = t - floor(t); pose = if (Math.floorMod(floor(t).toLong(), 2L) == 0L) 5 else 1; up = (4 + 8 * roll.y) * sin(q * PI) }
                    wild -> { pose = if (part < .6) 5 else 1; up = 15 * sin(min(1.0, part / .75) * PI) }
                    party.dreamy -> { pose = if (count / 2 % 2 == 0) 2 else 3 } // everyone sways one way, like a slow song
                    together -> { pose = intArrayOf(2, 1, 3, 1)[count % 4]; up = 4 * sin(part * PI) }
                    else -> {
                        val dance = DANCES[(id + count / 16) % (if (party.strength > .45 || party.hype > .35) DANCES.size else 3)]
                        pose = dance[(count + id % 2) % 4]
                        up = (2 + 6 * party.strength) * sin(min(1.0, part * 1.3) * PI)
                    }
                }
                p.draw(crowd[far][who][pose], x, foot - TALL - up.roundToInt())
            }
        }
    }

    /** The song's name in neon over the crowd, walking by when it is long. */
    private fun title(p: Pixels, millis: Long) {
        val name = party.lead?.track?.title ?: board.mixer.decks.firstNotNullOfOrNull { it.track?.title } ?: return
        if (titles.size > 40) titles.clear()
        val s = titles.getOrPut(name) { write(name) }
        val k = 3
        val room = 292
        val left = (p.w - room) / 2
        val wide = s.w * k
        val x = left + if (wide < room) (room - wide) / 2 else room - ((millis / 14) % (wide + room)).toInt()
        fun each(draw: (Int, Int, Int) -> Unit) {
            for (row in 0 until s.h) for (col in 0 until s.w) if (s.px[row * s.w + col] < 0 && x + col * k >= left && x + col * k < left + room) draw(x + col * k, 5 + row * k, row)
        }
        each { a, b, _ -> p.fill(a - 2, b - 2, k + 4, k + 4, 0xFF8A1F6E.toInt()) }
        val bright = party.pulse > .5
        each { a, b, row -> p.fill(a, b, k, k, if (bright) -1 else if (row < s.h / 2) 0xFFFFD3EC.toInt() else 0xFFFF7CC6.toInt()) }
    }

    private companion object {
        const val WIDE = 56
        const val TALL = 94
        const val POSES = 6
        /** Where the wall of lamps begins. */
        const val TOP = 34
        val FLOOR = intArrayOf(0xFFFF4FA8.toInt(), 0xFF2FA4F5.toInt(), 0xFF8A5CF0.toInt(), 0xFF35C9F5.toInt(), 0xFFFF7CC6.toInt(), 0xFF5A4BE0.toInt())
        /** Four beats each; the last two only come out when it's going well. */
        val DANCES = listOf(intArrayOf(1, 0, 1, 0), intArrayOf(2, 0, 3, 0), intArrayOf(2, 1, 3, 1), intArrayOf(4, 1, 4, 1), intArrayOf(5, 1, 2, 3))
        val DITHER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    }
}
