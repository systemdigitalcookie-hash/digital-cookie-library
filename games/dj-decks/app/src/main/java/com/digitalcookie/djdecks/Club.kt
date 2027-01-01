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
 * The night club for the front screen, always wide: a crowd that dances to the song on the decks, and a bar
 * behind them where Gary and Norman get their drinks. The harder the song goes, the wilder they all get.
 */
class Club(private val board: Board, private val party: Party, dancers: Pixels, private val guests: Pixels, barkeeper: Pixels, private val write: (String) -> Pixels) {
    private val people = dancers.h / TALL
    /** [how far back: 0 near to 2 far][person][pose], the far ones sunk into the dark. */
    private val crowd = List(3) { far -> List(people) { who -> List(POSES) { pose ->
        dancers.part(pose * WIDE, who * TALL, WIDE, TALL).also { p ->
            for (i in p.px.indices) if (p.px[i] < 0) p.px[i] = Pixels.mix(p.px[i], 0xFF35208C.toInt(), far * .2f)
        }
    } } }
    private val keeper = List(POSES) { barkeeper.part(it * KEEPER, 0, KEEPER, barkeeper.h) }
    private val heads = List(2) { who -> List(7) { guests.part(it * HEAD, who * HEAD, HEAD, HEAD) } }
    private val bodies = List(2) { guests.part(HEAD * 7, it * HEAD, guests.w - HEAD * 7, 43) }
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
        val counter = p.h * 2 / 5
        val floor = counter + 28
        val cx = p.w / 2
        if (back.w != p.w || back.h != p.h) build(p.w, p.h, cx, counter, floor)
        back.px.copyInto(p.px)
        floorLights(p, floor)
        wall(p, cx - BAR - 14, -1, counter)
        wall(p, cx + BAR + 14, 1, counter)
        ball(p, p.w / 8, 52, millis)
        ball(p, p.w * 7 / 8, 52, millis)
        bar(p, cx, counter, millis)
        if (party.lead != null) for (i in 0 until 6) {
            val x = p.w * (.05f + .18f * i)
            p.beam(x, sin(party.beat * PI / 8 + i * 1.9).toFloat() * .7f, .1f, Flair.LIGHTS[(i + (party.beat / 4).toInt()) % 4], (.1 + .1 * party.strength + .1 * party.pulse * party.strength).toFloat(), p.h)
        }
        dancers(p, counter, millis)

        if (party.droppedAt != seenDrop) { seenDrop = party.droppedAt; sparks.confetti(p.w, 200, Flair.LIGHTS, 110f) }
        party.shout?.let { if (it.at != seenShout) { seenShout = it.at; if (it.text == "LEGEND!" || it.text == "GOT IT!") sparks.confetti(p.w, 200, Flair.LIGHTS, 110f) } }
        sparks.draw(p, dt, millis)
        title(p, millis)
    }

    private fun build(w: Int, h: Int, cx: Int, counter: Int, floor: Int) {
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
        // the back of the bar: two lit shelves of bottles
        val b = Box(cx - BAR, TOP, BAR * 2, counter - TOP)
        back.fill(b.x - 3, b.y - 3, b.w + 6, b.h + 3, Pixels.INK)
        back.fill(b.x, b.y, b.w, b.h, 0xFF4A2F9E.toInt())
        for (shelf in 0..1) {
            val y = b.y + 27 + shelf * 29
            for (row in 0 until 25) for (x in b.x until b.right) if (row * 16 / 25 > DITHER[(y + row) % 4 * 4 + x % 4]) back.dot(x, y - 24 + row, 0xFF7A4BD0.toInt())
            var x = b.x + 4
            var i = shelf * 5
            while (x < b.right - 9) {
                if (shelf == 0 && x in cx + 66..cx + 112) { x = cx + 113; continue } // room for Norman's antennas
                val tall = 13 + (i * 7) % 8
                val wide = 6 + (i * 5) % 3
                val colour = BOTTLES[(i * 3) % BOTTLES.size]
                back.fill(x - 1, y - tall - 1, wide + 2, tall + 1, Pixels.INK)
                back.fill(x + wide / 2 - 2, y - tall - 6, 4, 6, Pixels.INK)
                back.fill(x, y - tall, wide, tall, colour)
                back.fill(x + wide / 2 - 1, y - tall - 5, 2, 6, colour)
                back.fill(x + 1, y - tall + 1, 1, tall - 2, Pixels.mix(colour, -1, .6f))
                back.fill(x, y - tall / 2, wide, 4, if (i % 2 == 0) 0xFFFFF0F8.toInt() else 0xFFFFE36E.toInt())
                x += wide + 4 + i % 2
                i++
            }
            back.fill(b.x, y, b.w, 1, -1)
            back.fill(b.x, y + 1, b.w, 2, 0xFFFF7CC6.toInt())
            back.fill(b.x, y + 3, b.w, 1, Pixels.INK)
        }
    }

    private fun floorLights(p: Pixels, floor: Int) {
        val step = if (party.lead == null) 0 else Math.floorMod(floor(party.beat).toLong(), 600L).toInt()
        val light = (.25 + .5 * party.strength * (.4 + .6 * party.pulse)).toFloat()
        val colours = IntArray(6) { Pixels.mix(0xFF2A1B6E.toInt(), FLOOR[(it + step) % FLOOR.size], if ((it + step) % 2 == 0) light else light * .4f) }
        for (i in floor * p.w until p.px.size) { val t = tile[i].toInt(); p.px[i] = if (t < 0) 0xFF1B1246.toInt() else colours[t] }
    }

    /** A wall of lamps that shows the song, from the bar at [edge] out to one [side]. The music runs outwards. */
    private fun wall(p: Pixels, edge: Int, side: Int, counter: Int) {
        val room = if (side < 0) edge else p.w - edge
        val columns = (room - 8) / 14
        val rows = (counter + 20 - TOP) / 12
        if (columns < 1) return
        val wide = columns * 14 + 4
        p.fill(if (side < 0) edge - wide else edge, counter + 24 - rows * 12 - 4, wide, rows * 12 + 4, Pixels.INK)
        val deck = party.lead
        val track = deck?.track
        for (c in 0 until columns) {
            val high = if (track == null) 1 else {
                val bar = (deck.needle / track.framesPerBar).toInt() - c * 4
                val loud = track.full[Math.floorMod(bar, track.full.size)] * .6f + track.low[Math.floorMod(bar, track.low.size)] * .4f
                (loud * rows).roundToInt().coerceIn(1, rows)
            }
            val x = if (side < 0) edge - 15 - c * 14 else edge + 4 + c * 14
            for (r in 0 until rows) {
                val colour = if (r >= high) 0xFF35268A.toInt() else if (r > rows * .7) -1 else Pixels.mix(0xFF2FA4F5.toInt(), 0xFFFF4FA8.toInt(), r / (rows * .7f))
                p.fill(x, counter + 12 - r * 12, 11, 9, colour)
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

    /**
     * Gary on the left, Norman on the right, and the barkeeper in the middle. Every sixteen beats she
     * shakes a drink and slides it to the next of them, who then empties it in three goes.
     */
    private fun bar(p: Pixels, cx: Int, counter: Int, millis: Long) {
        val on = party.lead != null
        val round = if (on) Math.floorMod(floor(party.beat / 16).toLong(), 2L).toInt() else 0
        val beat = if (on) party.beat - floor(party.beat / 16) * 16 else 15.0
        val dropped = millis - party.droppedAt < 4000
        val count = if (on) Math.floorMod(floor(party.beat).toLong(), 64L).toInt() else 0
        val half = if (party.part < .5) 0 else 1
        val served = IntArray(2)

        for (who in 0..1) {
            val x = cx + (if (who == 0) -92 else 92)
            // beats since this one's drink arrived, 0..32
            val since = if (!on) 20.0 else (if (who == round) beat - 11 else beat + 5).let { if (it < 0) it + 32 else it }
            val sip = on && SIPS.any { since > it && since < it + 1.6 }
            served[who] = if (on && who == round && beat in 9.0..11.0) -1 else if (sip) 1 else 0
            val full = if (!on) .6f else 1f - .31f * SIPS.count { since > it + .8 }
            val nod = if (on) (3 * abs(sin(party.beat * PI))).roundToInt() else if (millis / 1100 % 2 == 0L) 1 else 0
            val face = when {
                dropped -> 5
                sip -> 2
                on && who == round && beat in 7.5..11.5 -> 6 // watching it come
                party.strength > .6 || party.hype > .5 -> 3 + half
                on -> if (count / 8 % 2 == 0) 1 else if (count % 8 == 7) 2 else 0
                else -> if ((millis / 160 + who * 9) % 26 == 0L) 2 else 0
            }
            val sway = if (on) (2 * sin(party.beat * PI / 2 + who * PI)).roundToInt() else 0
            p.draw(bodies[who], x - bodies[who].w / 2, counter + 2 - 41)
            p.draw(heads[who][face], x - HEAD / 2 + sway, counter + 2 - 84 + nod)
            if (sip) drink(p, x + (if (who == 0) 15 else -15), counter - 20 + nod, who, full)
            else if (served[who] == 0) served[who] = 2 + (full * 100).toInt()
        }

        val pose = when {
            !on -> 0
            dropped -> 5
            beat < 8 -> if (half == 0) 1 else 2
            beat < 9 -> 3 + round
            else -> 0
        }
        p.draw(keeper[pose], cx - KEEPER / 2, counter - 102 - if (on && pose == 0) (2 * abs(sin(party.beat * PI))).roundToInt() else 0)

        // the counter, and what stands on it
        val left = cx - BAR - 12
        p.fill(left - 1, counter - 1, BAR * 2 + 26, 34, Pixels.INK)
        p.fill(left, counter, BAR * 2 + 24, 2, 0xFFFFD3EC.toInt())
        p.fill(left, counter + 2, BAR * 2 + 24, 4, 0xFFFF7CC6.toInt())
        p.fill(left + 4, counter + 7, BAR * 2 + 16, 25, 0xFF35339F.toInt())
        for (i in 0 until (BAR * 2 + 16) / 12) {
            val lit = on && Math.floorMod(i - (party.beat * 2).toLong(), 4L) == 0L
            p.fill(left + 7 + i * 12, counter + 11, 7, 5, if (lit) -1 else if (i % 2 == 0) 0xFFFF4FA8.toInt() else 0xFF2FA4F5.toInt())
        }
        for (who in 0..1) if (served[who] >= 2) drink(p, cx + (if (who == 0) -58 else 58), counter + 4, who, (served[who] - 2) / 100f)
        if (on && beat in 9.0..11.0) {
            val t = (beat - 9) / 2
            val slide = 1 - (1 - t) * (1 - t) // quick at first, then it runs out
            val side = if (round == 0) -1 else 1
            drink(p, cx + side * (30 + 28 * slide).roundToInt(), counter + 4, round, 1f)
        }
    }

    /** Something golden and short for Gary, something blue with a straw for Norman. [y] is the bottom of the glass. */
    private fun drink(p: Pixels, x: Int, y: Int, who: Int, full: Float) {
        val tall = if (who == 0) 12 else 16
        val wide = if (who == 0) 11 else 9
        val colour = if (who == 0) 0xFFFFB04A.toInt() else 0xFF35E0F5.toInt()
        if (who == 1) { p.line(x, y - 6, x + 5, y - tall - 7, Pixels.INK, 3); p.line(x + 1, y - 6, x + 5, y - tall - 6, 0xFFFF7CC6.toInt(), 1) }
        p.fill(x - wide / 2 - 1, y - tall - 1, wide + 2, tall + 2, Pixels.INK)
        p.fill(x - wide / 2, y - tall, wide, tall, 0xFF8F86E8.toInt())
        val level = ((tall - 2) * full.coerceIn(0f, 1f)).roundToInt()
        p.fill(x - wide / 2 + 1, y - 1 - level, wide - 2, level, colour)
        if (level > 1) p.fill(x - wide / 2 + 1, y - 1 - level, wide - 2, 1, -1)
        p.fill(x - wide / 2, y - tall, 1, tall, 0xFFE4E0FF.toInt())
    }

    private fun dancers(p: Pixels, counter: Int, millis: Long) {
        val first = counter + 86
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

    /** The song's name in neon over the bar, walking by when it is long. */
    private fun title(p: Pixels, millis: Long) {
        val name = party.lead?.track?.title ?: board.mixer.decks.firstNotNullOfOrNull { it.track?.title } ?: return
        if (titles.size > 40) titles.clear()
        val s = titles.getOrPut(name) { write(name) }
        val k = 3
        val room = BAR * 2 + 20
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
        const val HEAD = 56
        const val KEEPER = 84
        /** Half the width of the bar, and where its shelves begin. */
        const val BAR = 136
        const val TOP = 36
        /** When a guest drinks, in beats after being served. */
        val SIPS = doubleArrayOf(3.0, 11.0, 19.0)
        val BOTTLES = intArrayOf(0xFFFF7CC6.toInt(), 0xFF35C9F5.toInt(), 0xFFFFB04A.toInt(), 0xFF6FE0B0.toInt(), 0xFFB9A2FF.toInt(), 0xFFFF5F8F.toInt(), 0xFF8BEBFF.toInt())
        val FLOOR = intArrayOf(0xFFFF4FA8.toInt(), 0xFF2FA4F5.toInt(), 0xFF8A5CF0.toInt(), 0xFF35C9F5.toInt(), 0xFFFF7CC6.toInt(), 0xFF5A4BE0.toInt())
        /** Four beats each; the last two only come out when it's going well. */
        val DANCES = listOf(intArrayOf(1, 0, 1, 0), intArrayOf(2, 0, 3, 0), intArrayOf(2, 1, 3, 1), intArrayOf(4, 1, 4, 1), intArrayOf(5, 1, 2, 3))
        val DITHER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    }
}
