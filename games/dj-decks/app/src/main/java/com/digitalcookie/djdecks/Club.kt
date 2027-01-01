package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The night club for whoever sits opposite: a crowd that dances to the song on the decks. The harder the
 * song goes and the better the moves, the wilder they get.
 */
class Club(private val board: Board, private val party: Party, private val dj: Dj, private val art: Art, dancers: Pixels, private val write: (String) -> Pixels) {
    private val people = dancers.h / TALL
    /** [how far back: 0 near to 2 far][person][pose], the far ones sunk into the dark. */
    private val crowd = List(3) { far -> List(people) { who -> List(POSES) { pose ->
        dancers.part(pose * WIDE, who * TALL, WIDE, TALL).also { p ->
            for (i in p.px.indices) if (p.px[i] < 0) p.px[i] = Pixels.mix(p.px[i], 0xFF35208C.toInt(), far * .27f)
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
        val floor = if (p.h > p.w) p.h * 45 / 100 else p.h * 62 / 100
        if (back.w != p.w || back.h != p.h) build(p.w, p.h, floor)
        back.px.copyInto(p.px)
        val cx = p.w / 2
        wall(p, cx, floor)
        ball(p, if (p.h > p.w) cx else p.w / 6, if (p.h > p.w) floor * 29 / 100 else floor / 2, millis)
        for (i in 0 until if (party.lead == null) 0 else 4) {
            val x = p.w * (.1f + .27f * i)
            p.beam(x, sin(party.beat * PI / 8 + i * 1.9).toFloat() * .6f, .1f, Flair.LIGHTS[(i + (party.beat / 4).toInt()) % 4], (.1 + .1 * party.strength + .1 * party.pulse * party.strength).toFloat(), min(p.h, floor + 160))
        }
        dj.show(p, cx - art.body.w / 2, floor - 222)
        floorLights(p, floor) // over her lower half, which the booth hides
        booth(p, cx, floor)
        dancers(p, floor, millis)

        if (party.droppedAt != seenDrop) { seenDrop = party.droppedAt; sparks.confetti(p.w, 160, Flair.LIGHTS, 170f) }
        party.shout?.let { if (it.at != seenShout) { seenShout = it.at; if (it.text == "LEGEND!" || it.text == "GOT IT!") sparks.confetti(p.w, 160, Flair.LIGHTS, 170f) } }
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
                val col = Math.floorMod(((x - w / 2) / (near * 16f) + 100).toInt(), 50)
                val fx = (x - w / 2) / (near * 16f) + 100
                val line = fx - fx.toInt() < 1.4f / (near * 16f)
                tile[y * w + x] = if (line) -1 else ((row * 7 + col * 3) % 6).toByte()
            }
        }
    }

    private fun floorLights(p: Pixels, floor: Int) {
        val step = if (party.lead == null) 0 else Math.floorMod(Math.floor(party.beat).toLong(), 600L).toInt()
        val light = (.25 + .5 * party.strength * (.4 + .6 * party.pulse)).toFloat()
        val colours = IntArray(6) { Pixels.mix(0xFF2A1B6E.toInt(), FLOOR[(it + step) % FLOOR.size], if ((it + step) % 2 == 0) light else light * .4f) }
        for (i in floor * p.w until p.px.size) { val t = tile[i].toInt(); p.px[i] = if (t < 0) 0xFF1B1246.toInt() else colours[t] }
    }

    /** A wall of lamps behind the DJ that shows the song. */
    private fun wall(p: Pixels, cx: Int, floor: Int) {
        val columns = min(27, (p.w - 24) / 15) or 1
        val rows = min(15, (floor - 60) / 13)
        val left = cx - columns * 15 / 2
        val deck = party.lead
        val track = deck?.track
        p.fill(left - 5, floor - 20 - rows * 13 - 5, columns * 15 + 7, rows * 13 + 30, Pixels.INK)
        for (c in 0 until columns) {
            val from = abs(c - columns / 2)
            val high = if (track == null) 1 else {
                val bar = (deck.needle / track.framesPerBar).toInt() - from * 4
                val loud = track.full[Math.floorMod(bar, track.full.size)] * .6f + track.low[Math.floorMod(bar, track.low.size)] * .4f
                (loud * rows * (1 - from * .02f)).roundToInt().coerceIn(1, rows)
            }
            for (r in 0 until rows) {
                val lit = r < high
                val colour = if (!lit) 0xFF35268A.toInt() else if (r > rows * .7) -1 else Pixels.mix(0xFF2FA4F5.toInt(), 0xFFFF4FA8.toInt(), r / (rows * .7f))
                p.fill(left + c * 15, floor - 20 - r * 13 - 11, 12, 10, colour)
            }
        }
    }

    private fun ball(p: Pixels, cx: Int, cy: Int, millis: Long) {
        p.fill(cx, 0, 2, cy, 0xFFB9A2FF.toInt())
        val r = 30
        p.disc(cx, cy, r + 1, Pixels.INK)
        val turn = millis / 1400.0
        for (dy in -r..r) {
            val half = kotlin.math.sqrt((r * r - dy * dy).toDouble())
            val row = Math.floorDiv(dy + r, 7)
            for (dx in -half.toInt()..half.toInt()) {
                val a = kotlin.math.asin((dx / (half + .5)).coerceIn(-1.0, 1.0)) + turn
                val col = Math.floor(a / .42).toInt()
                val gap = (dy + r) % 7 == 0 || a / .42 - col < .14
                val shine = Math.floorMod(col * 31 + row * 17, 7)
                p.dot(cx + dx, cy + dy, when { gap -> 0xFF5A4BB8.toInt(); shine == 0 -> -1; shine < 3 -> 0xFF8BEBFF.toInt(); shine < 5 -> 0xFFFFB0DC.toInt(); else -> 0xFFB9A2FF.toInt() })
            }
        }
        // the spots it throws on the walls
        if (party.lead != null) for (i in 0 until 26) {
            val a = turn * .5 + i * 2.4
            val far = 60 + (i * 37) % (p.w / 2)
            p.fill(cx + (cos(a) * far).toInt(), cy + (sin(a) * far * .6).toInt(), 4, 3, if (i % 2 == 0) 0xFF9C86F2.toInt() else 0xFFE08FE0.toInt())
        }
    }

    private fun booth(p: Pixels, cx: Int, floor: Int) {
        val w = min(p.w - 40, 300)
        val y = floor - 26
        p.panel(Box(cx - w / 2, y, w, 52), 0xFF35339F.toInt())
        p.fill(cx - w / 2 + 2, y + 2, w - 4, 4, 0xFF8F86FF.toInt())
        for (d in 0..1) { // her two records, seen from the front
            val x = cx + (if (d == 0) -1 else 1) * w / 3
            p.fill(x - 34, y - 5, 68, 6, Pixels.INK); p.fill(x - 32, y - 4, 64, 3, if (board.mixer.decks[d].playing) (if (d == 0) 0xFFFF7CC6.toInt() else 0xFF7CC8FF.toInt()) else 0xFF6A5FC9.toInt())
        }
        val lamps = w / 14
        for (i in 0 until lamps) {
            val on = party.lead != null && Math.floorMod(i - (party.beat * 2).toLong(), 4L) == 0L
            p.fill(cx - w / 2 + 8 + i * 14, y + 14, 8, 8, if (on) -1 else if (i % 2 == 0) 0xFFFF4FA8.toInt() else 0xFF2FA4F5.toInt())
            p.fill(cx - w / 2 + 8 + i * 14, y + 30, 8, 8, if (on) 0xFFFFE36E.toInt() else if (i % 2 == 0) 0xFF2FA4F5.toInt() else 0xFFFF4FA8.toInt())
        }
    }

    private fun dancers(p: Pixels, floor: Int, millis: Long) {
        val rows = max(3, (p.h - floor + 20) / 62)
        val scratch = board.mixer.decks.firstOrNull { it.held && it.track != null }
        val roll = board.mixer.decks.firstOrNull { it.pad.on && it.playing && it.pad.effect == Effect.MINI_LOOP }?.pad
        val wild = millis - party.droppedAt < 5000 || party.hype > .7
        val together = party.lead?.loop != null
        for (r in 0 until rows) {
            val foot = floor + 74 + r * (p.h - floor - 50) / (rows - 1)
            val far = if (r == 0) 2 else if (r < rows / 2) 1 else 0
            val gap = 50 + r * 10 / rows
            val n = p.w / gap + 2
            for (c in 0 until n) {
                val id = r * 13 + c * 7
                val x0 = c * gap - (if (r % 2 == 0) gap else gap / 2) + (id * 5) % 9
                val who = (id * 5 + r) % people
                var pose = 0
                var up = 0.0
                var x = x0
                val late = if (together || roll != null) 0.0 else (id % 5) * .035
                val beat = party.beat - late
                val part = beat - Math.floor(beat)
                val count = Math.floorMod(Math.floor(beat).toLong(), 64L).toInt()
                when {
                    party.lead == null -> { pose = if (millis / 900 % 9 == (id % 9).toLong()) 2 + id % 2 else 0 }
                    scratch != null && abs(scratch.speed) > .4 -> { pose = 4; x += (3 * sin(millis / 28.0 + id)).roundToInt(); up = 3.0 * (id % 3) }
                    roll != null -> { val t = beat / roll.step.second; val q = t - Math.floor(t); pose = if (Math.floorMod(Math.floor(t).toLong(), 2L) == 0L) 5 else 1; up = (4 + 8 * roll.y) * sin(q * PI) }
                    wild -> { pose = if (part < .6) 5 else 1; up = 15 * sin(min(1.0, part / .75) * PI) }
                    party.dreamy -> { pose = if (count / 2 % 2 == 0) 2 else 3 } // everyone sways one way, like a slow song
                    together -> { pose = intArrayOf(2, 1, 3, 1)[count % 4]; up = 4 * sin(part * PI) }
                    else -> {
                        val dance = DANCES[(id + count / 16) % (if (party.strength > .45 || party.hype > .35) DANCES.size else 3)]
                        pose = dance[count % 4]
                        up = (2 + 6 * party.strength) * sin(min(1.0, part * 1.3) * PI)
                    }
                }
                p.draw(crowd[far][who][pose], x, foot - TALL - up.roundToInt())
            }
        }
    }

    /** The song's name in neon, walking by when it is long. */
    private fun title(p: Pixels, millis: Long) {
        val name = party.lead?.track?.title ?: board.mixer.decks.firstNotNullOfOrNull { it.track?.title } ?: return
        if (titles.size > 40) titles.clear()
        val s = titles.getOrPut(name) { write(name) }
        val tall = p.h > p.w
        val k = if (tall) 4 else 3
        // across the top, or beside her when the picture is wide
        val left = if (tall) 0 else p.w * 2 / 3
        val room = p.w - left
        val wide = s.w * k
        val x = left + if (wide < room - 16) (room - wide) / 2 else room - ((millis / 14) % (wide + room)).toInt()
        val y = if (tall) 34 else 12 // clear of the camera and the clock
        fun each(draw: (Int, Int, Int) -> Unit) {
            for (row in 0 until s.h) for (col in 0 until s.w) if (s.px[row * s.w + col] < 0 && x + col * k - 2 >= left) draw(x + col * k, y + row * k, row)
        }
        each { a, b, _ -> p.fill(a - 2, b - 2, k + 4, k + 4, 0xFF8A1F6E.toInt()) }
        val beat = party.pulse > .5
        each { a, b, row -> p.fill(a, b, k, k, if (beat) -1 else if (row < s.h / 2) 0xFFFFD3EC.toInt() else 0xFFFF7CC6.toInt()) }
    }

    private companion object {
        const val WIDE = 56
        const val TALL = 94
        const val POSES = 6
        val FLOOR = intArrayOf(0xFFFF4FA8.toInt(), 0xFF2FA4F5.toInt(), 0xFF8A5CF0.toInt(), 0xFF35C9F5.toInt(), 0xFFFF7CC6.toInt(), 0xFF5A4BE0.toInt())
        /** Four beats each; the last two only come out when it's going well. */
        val DANCES = listOf(intArrayOf(1, 0, 1, 0), intArrayOf(2, 0, 3, 0), intArrayOf(2, 1, 3, 1), intArrayOf(4, 1, 4, 1), intArrayOf(5, 1, 2, 3))
        val DITHER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    }
}
