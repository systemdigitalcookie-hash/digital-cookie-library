package com.digitalcookie.djdecks

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The night club for the front screen, always wide. On the big screen at the back both songs go by; in front
 * of it a crowd dances to them, each in their own way. Now and then something happens, and whoever
 * sits there can poke the people and the stage. Lives on its own thread and only ever looks at the decks.
 */
class Club(private val board: Board, private val party: Party, private val people: Pixels, private val duck: Pixels, private val write: (String) -> Pixels) {
    private val kinds = people.h / TALL
    private val random = Random(11)
    private val sparks = Sparks(260)
    private var seenDrop = Long.MIN_VALUE / 2
    private var seenSlam = Long.MIN_VALUE / 2
    private var seenShout = 0L
    private var last = -1L
    private var now = 0L
    private var back = Pixels(1, 1)
    /** Which floor tile each pixel belongs to. */
    private var tile = ByteArray(0)
    private val titles = HashMap<String, Pixels>()
    private var spin = 0.0
    private var ballAt = Long.MIN_VALUE / 2
    private val thump = LongArray(2) { Long.MIN_VALUE / 2 }

    private class Guest(val row: Int, val home: Int, val foot: Int, val who: Int, val id: Int) {
        var reactAt = Long.MIN_VALUE / 2
        var react = 0
        // how it stands just now
        var x = home
        var up = 0
        var pose = 0
        var mirror = false
    }
    private var rows = emptyList<List<Guest>>()

    /** What happens from time to time. */
    private enum class Show(val millis: Long) { SURFER(11000), DUCK(12000), CIRCLE(13000), CONGA(14000), WAVE(5200), PHONES(10000), BEACH_BALL(14000), LASERS(7000), BALLOONS(9000) }
    private var show: Show? = null
    private var showAt = 0L
    private var showWay = 1
    private var showWho = 0
    private var nextShow = 0L
    private var bag = mutableListOf<Show>()

    private class Wave(val at: Long, val from: Float, val way: Int)
    private val waves = ArrayList<Wave>()
    private class Floating(var x: Float, var y: Float, var vx: Float, var vy: Float, val colour: Int, val r: Int)
    private val balloons = ArrayList<Floating>()
    private var beach: Floating? = null
    private val smoke = ArrayList<Floating>()
    private val emotes = ArrayList<Pair<Guest, Long>>()

    enum class Poke { DOWN, MOVE, UP }
    private class Touch(val what: Poke, val x: Float, val y: Float, val at: Long)
    private val touches = ConcurrentLinkedQueue<Touch>()
    private var downAt: Touch? = null

    /** A finger on the picture; may be called from any thread. */
    fun poke(what: Poke, x: Float, y: Float, at: Long) { touches += Touch(what, x, y, at) }

    fun draw(p: Pixels, millis: Long) {
        val dt = if (last < 0) 0f else ((millis - last) / 1000f).coerceIn(0f, .1f)
        last = millis
        now = millis
        val floor = p.h * 2 / 5
        if (back.w != p.w || back.h != p.h) { build(p.w, p.h, floor); seat(p.w, p.h, floor) }
        while (true) feel(touches.poll() ?: break, p.w, floor)
        plan(p.w, p.h)

        back.px.copyInto(p.px)
        floorLights(p, floor)
        screen(p, floor)
        for (side in 0..1) speaker(p, side, floor)
        ball(p, p.w / 2, 30, millis)
        if (party.lead != null) for (i in 0 until 6) {
            val x = p.w * (.05f + .18f * i)
            p.beam(x, sin(party.beat * PI / 8 + i * 1.9).toFloat() * .7f, .1f, Flair.LIGHTS[(i + (party.beat / 4).toInt()) % 4], (.1 + .1 * party.strength + .1 * party.pulse * party.strength).toFloat(), p.h)
        }
        if (show == Show.CIRCLE) spotlight(p)
        crowd(p, floor)
        if (show == Show.LASERS) lasers(p)
        fly(p, dt)

        val dark = if (party.hush) 170 else (120 * party.climb).toInt()
        if (dark > 0) p.tint(NIGHT, dark)
        if (show == Show.PHONES) phones(p)
        val after = millis - party.slammedAt
        if (after in 0..260) p.tint(Flair.FLASH, (100 * (1 - after / 260f)).toInt())
        if (party.slammedAt != seenSlam) { seenSlam = party.slammedAt; for (side in 0..1) puff(p.w, side, floor, 9) }
        if (party.droppedAt != seenDrop) { seenDrop = party.droppedAt; sparks.confetti(p.w, 200, Flair.LIGHTS, 110f) }
        party.shout?.let { if (it.at != seenShout) { seenShout = it.at; if (it.text == "LEGEND!") sparks.confetti(p.w, 200, Flair.LIGHTS, 110f) } }
        sparks.draw(p, dt, millis)
        for (d in 0..1) title(p, d)
    }

    /** Gives everyone a place. Neighbours are never alike. */
    private fun seat(w: Int, h: Int, floor: Int) {
        val first = floor + 62
        val n = max(3, (h - first) / 32 + 2)
        val pile = ArrayList<Int>()
        rows = List(n) { r ->
            val gap = 50 + r * 2
            List(w / gap + 2) { c ->
                if (pile.size < 4) pile += (0 until kinds).shuffled(random)
                val x = c * gap + (if (r % 2 == 0) 0 else gap / 2) - 8 + random.nextInt(-4, 5)
                Guest(r, x, first + r * (h + 10 - first) / (n - 1) + random.nextInt(-3, 4), pile.removeAt(0), random.nextInt(1000))
            }
        }
    }

    // ---- what the finger does

    private fun feel(t: Touch, w: Int, floor: Int) {
        when (t.what) {
            Poke.DOWN -> {
                downAt = t
                sparks.burst(t.x, t.y, 12, 70f, Flair.LIGHTS, 2, 40f, .5f)
                val ball = beach
                val balloon = balloons.firstOrNull { abs(it.x - t.x) < 20 && abs(it.y - t.y) < 24 }
                val guest = guestAt(t.x, t.y)
                when {
                    ball != null && abs(ball.x - t.x) < 30 && abs(ball.y - t.y) < 30 -> { ball.vy = -150f; ball.vx = (ball.x - t.x) * 5; sparks.burst(ball.x, ball.y, 16, 90f, Flair.LIGHTS) }
                    balloon != null -> { balloons -= balloon; sparks.burst(balloon.x, balloon.y, 30, 130f, intArrayOf(balloon.colour, -1), 3) }
                    guest != null -> {
                        react(guest, random.nextInt(4), t.at)
                        emotes += guest to t.at
                        for (g in rows.flatten()) if (g !== guest && abs(g.x - guest.x) < 62 && abs(g.row - guest.row) <= 1) react(g, 4, t.at + 90 + random.nextInt(120))
                    }
                    abs(t.x - w / 2) < 32 && t.y < 62 -> { ballAt = t.at; sparks.burst(w / 2f, 30f, 60, 190f, intArrayOf(-1, 0xFF8BEBFF.toInt(), 0xFFFFB0DC.toInt()), 3, 30f, 1.2f) }
                    t.x < SPEAKER + 14 || t.x > w - SPEAKER - 14 -> { val side = if (t.x < w / 2) 0 else 1; thump[side] = t.at; puff(w, side, floor, 12) }
                    else -> repeat(3) { sparks.burst(t.x, t.y, 24, 150f, Flair.LIGHTS, 3, 70f, 1.3f) }
                }
            }
            Poke.MOVE -> guestAt(t.x, t.y)?.let { if (t.at - it.reactAt > 600) react(it, 4, t.at) }
            Poke.UP -> downAt?.let { from ->
                downAt = null
                // a quick swipe runs on through the whole crowd
                if (abs(t.x - from.x) > 70 && t.at - from.at < 600) waves += Wave(t.at, from.x, if (t.x > from.x) 1 else -1)
            }
        }
    }

    private fun guestAt(x: Float, y: Float) = rows.asReversed().firstNotNullOfOrNull { row -> row.filter { abs(it.x - x) < 20 && y > it.foot - 86 && y < it.foot - 4 }.minByOrNull { abs(it.x - x) } }
    private fun react(g: Guest, how: Int, at: Long) { g.react = how; g.reactAt = at }

    private fun puff(w: Int, side: Int, floor: Int, count: Int) = repeat(count) {
        val way = if (side == 0) 1 else -1
        if (smoke.size < 60) smoke += Floating(if (side == 0) SPEAKER + 4f else w - SPEAKER - 4f, floor + 4f - random.nextInt(12), way * (40f + random.nextInt(130)), -14f - random.nextInt(40), now.toInt(), 5 + random.nextInt(6))
    }

    // ---- what happens by itself

    private fun plan(w: Int, h: Int) {
        val quiet = party.lead == null
        if (nextShow == 0L || quiet) nextShow = now + 7000
        val s = show
        if (s != null && (now - showAt > s.millis || quiet)) { show = null; beach = null; nextShow = now + 6000 + random.nextLong(7000) }
        if (show == null && !quiet && now > nextShow && party.climb == 0f && !party.hush) {
            if (bag.isEmpty()) bag = Show.entries.shuffled(random).toMutableList()
            start(if (party.dreamy && Show.PHONES in bag) Show.PHONES else bag[0], w, h)
        }
        waves.removeAll { now - it.at > 4000 }
        emotes.removeAll { now - it.second > 1000 }
    }

    private fun start(s: Show, w: Int, h: Int) {
        bag -= s
        show = s
        showAt = now
        showWay = if (random.nextBoolean()) 1 else -1
        showWho = random.nextInt(kinds)
        when (s) {
            Show.WAVE -> { waves += Wave(now, if (showWay > 0) -60f else w + 60f, showWay); waves += Wave(now + 2600, if (showWay < 0) -60f else w + 60f, -showWay) }
            Show.BEACH_BALL -> beach = Floating(w / 2f, -20f, 50f * showWay, 20f, 0, 15)
            Show.BALLOONS -> repeat(16) { balloons += Floating(random.nextInt(20, w - 20).toFloat(), h + 20f + random.nextInt(170), random.nextInt(-6, 7).toFloat(), -46f - random.nextInt(24), BALLOONS[it % BALLOONS.size], 9 + it % 4) }
            else -> {}
        }
    }

    private val since get() = now - showAt
    /** 0 to 1 and back to 0 at the two ends of what is happening. */
    private fun ease(edge: Long) = show?.let { min(1f, min(since, it.millis - since).coerceAtLeast(0) / edge.toFloat()) } ?: 0f

    // ---- the people

    private fun crowd(p: Pixels, floor: Int) {
        val middle = rows[2][0].foot
        val carriedX = if (show == Show.SURFER || show == Show.DUCK) { val t = since.toFloat() / show!!.millis; if (showWay > 0) -90 + (p.w + 180) * t else p.w + 90 - (p.w + 180) * t } else null
        for ((r, row) in rows.withIndex()) {
            for (g in row) {
                stand(g, p.w / 2, middle, carriedX)
                blit(p, g.who, g.pose, g.mirror, g.x, g.foot - g.up, if (r == 0) 102 else if (r == 1) 51 else 0)
            }
            if (r != 2) continue
            if (show == Show.CIRCLE && ease(900) > .5f) star(p, p.w / 2, middle + 6)
            carriedX?.let { x ->
                val y = middle - 112 + (4 * sin(now / 170.0)).roundToInt()
                if (show == Show.DUCK) tilted(p, duck, x.roundToInt(), y + 6, .12 * sin(now / 260.0), showWay < 0)
                else lying(p, showWho, x.roundToInt(), y, showWay < 0)
            }
        }
        if (show == Show.CONGA) conga(p)
        for ((g, at) in emotes) {
            val age = (now - at) / 1000f
            if (age < 0) continue
            val rows = EMOTES[g.react % EMOTES.size]
            val c = EMOTE_INKS[g.react % EMOTES.size]
            val k = if (age < .12f) 1 else 2
            val x = g.x - 9 * k / 2
            val y = g.foot - g.up - 108 - (16 * age).toInt()
            for (grow in 1 downTo 0) for ((j, line) in rows.withIndex()) for ((i, ch) in line.withIndex()) if (ch == '#') p.fill(x + i * k - 2 * grow, y + j * k - 2 * grow, k + 4 * grow, k + 4 * grow, if (grow == 1) Pixels.INK else c)
        }
    }

    /** Works out how one of them stands at this moment. */
    private fun stand(g: Guest, cx: Int, middle: Int, carriedX: Float?) {
        val scratch = board.mixer.decks.firstOrNull { it.held && it.track != null }
        val roll = board.mixer.decks.firstOrNull { it.pad.on && it.playing && it.pad.effect == Effect.MINI_LOOP }?.pad
        val together = party.lead?.loop != null
        val beat = party.beat - if (together || roll != null) 0.0 else g.id % 5 * .035
        val part = beat - floor(beat)
        val count = Math.floorMod(floor(beat).toLong(), 64L).toInt()
        var up = 0.0
        var x = g.home
        var step = 0
        val age = now - g.reactAt
        val wave = waves.maxOfOrNull { w -> if (now < w.at) 0f else 1 - min(1f, abs(g.home - (w.from + w.way * (now - w.at) * .36f)) / 46) } ?: 0f
        when {
            party.hush -> { step = 1; up = -30.0 } // down low, holding their breath
            party.climb > .02f -> { step = 1; up = -28.0 * party.climb; if (party.climb > .4f) x += (1.6 * sin(now / 24.0 + g.id)).roundToInt() }
            age in 0..1100 -> when (g.react) {
                0 -> { step = 5; up = 22 * abs(sin(age / 1100.0 * 2 * PI)) }
                1 -> { step = intArrayOf(0, 9, 11, M + 9)[(age / 90 % 4).toInt()]; up = 10 * sin(age / 1100.0 * PI) }
                2 -> { step = if (age / 160 % 2 == 0L) 6 else 4; up = 4 * abs(sin(age / 160.0)) }
                3 -> { step = if (age / 180 % 2 == 0L) 7 else M + 7; up = 6 * abs(sin(age / 180.0 * PI)) }
                else -> if (age < 420) { step = 5; up = 11 * sin(age / 420.0 * PI) } else step = 4
            }
            wave > 0 -> { step = 4; up = 16.0 * wave }
            party.lead == null -> step = when (now / 1100 % 11) { (g.id % 11).toLong() -> 2; (g.id % 7).toLong() -> M + 2; (g.id % 5 + 5).toLong() -> if (g.id % 3 == 0) 11 else 0; else -> 0 }
            scratch != null && abs(scratch.speed) > .4 -> { step = if (g.id % 3 == 0) 10 else 4; x += (3 * sin(now / 28.0 + g.id)).roundToInt(); up = 3.0 * (g.id % 3) }
            roll != null -> { val t = beat / roll.step.second; step = if (Math.floorMod(floor(t).toLong(), 2L) == 0L) 5 else 1; up = (4 + 8 * roll.y) * sin((t - floor(t)) * PI) }
            show == Show.PHONES -> { step = 4; x += (4 * sin(party.beat * PI / 4)).roundToInt() }
            carriedX != null && g.row in 1..2 && abs(g.home - carriedX) < 74 -> { step = 4; up = 2 + 2 * sin(now / 90.0 + g.id) }
            now - party.droppedAt < 5000 || party.hype > .7 -> { step = if (part < .6) (if (g.id % 4 == 0) 4 else 5) else 1; up = (12 + g.id % 6) * sin(min(1.0, part / .75) * PI) }
            party.dreamy -> step = if (count / 2 % 2 == 0) 2 else 3 // everyone sways one way, like a slow song
            together -> { step = intArrayOf(6, 1, M + 6, 1)[count % 4]; up = 4 * sin(part * PI) } // a loop: one dance for all
            show == Show.CIRCLE && g.row in 1..3 && abs(g.home - cx) < 190 -> { step = if (count % 2 == 0) 8 else 1; up = 3 * sin(part * PI) }
            else -> {
                // everyone has a few dances of their own, and the wilder ones wait for a stronger song
                val known = if (party.strength > .5 || party.hype > .35) DANCES.size else if (party.strength > .28) 8 else 5
                val dance = DANCES[Math.floorMod(g.id * 7 + count / 16 * (1 + g.id % 3), known)]
                step = dance[(count + g.id % 2) % dance.size]
                up = (2 + 6 * party.strength) * sin(min(1.0, part * 1.3) * PI)
                if (g.id % 6 == 0) x += (7 * sin(beat * PI / 2)).roundToInt() // some wander from side to side
            }
        }
        if (show == Show.CIRCLE) { // they make room
            val dy = (g.foot - middle) / 46f
            if (abs(dy) < 1) {
                val edge = 92 * sqrt(1 - dy * dy)
                val off = (g.home - cx).let { if (it == 0) 1 else it }
                if (abs(off) < edge + 60) x += ((sign(off.toFloat()) * (edge + abs(off) * 60 / (edge + 60)) - off) * ease(900)).roundToInt()
            }
        }
        g.x = x
        g.up = up.roundToInt()
        g.pose = step % M
        g.mirror = (step >= M) != (g.id % 2 == 1)
    }

    /** The one everybody makes room for. */
    private fun star(p: Pixels, x: Int, foot: Int) {
        val quarter = Math.floorMod(floor(party.beat * 2).toLong(), 32L).toInt()
        val step = SOLO[quarter % SOLO.size]
        val part = party.beat * 2 - floor(party.beat * 2)
        blit(p, showWho, step % M, step >= M, x + (18 * sin(party.beat * PI / 4)).roundToInt(), foot - (if (step % M == 5) 20 * sin(part * PI) else 5 * sin(part * PI)).roundToInt(), 0)
    }

    private fun spotlight(p: Pixels) {
        val k = ease(900)
        val cx = p.w / 2
        val cy = rows[2][0].foot
        p.beam(cx.toFloat(), 0f, .36f, 0xFFFFF3C0.toInt(), .34f * k, cy)
        for (y in -26..26) { val half = (88 * sqrt(1 - (y / 26.0).pow(2))).toInt(); for (x in cx - half..cx + half) if (x in 0 until p.w) { val i = (cy + y - 2) * p.w + x; p.px[i] = Pixels.mix(p.px[i], 0xFFFFE9A8.toInt(), .45f * k) } }
    }

    /** A line of them dances by along the front. */
    private fun conga(p: Pixels) {
        val n = 9
        val t = since.toFloat() / Show.CONGA.millis
        val head = -40 + (p.w + n * 46 + 80) * t
        for (i in n - 1 downTo 0) {
            val x = (head - i * 46).roundToInt().let { if (showWay > 0) it else p.w - it }
            val beat = party.beat + i * .04
            val step = intArrayOf(2, 3, 2, 7)[Math.floorMod(floor(beat).toLong(), 4L).toInt()]
            blit(p, (showWho + i * 3) % kinds, step, showWay < 0, x, p.h + 6 - (9 * abs(sin(beat * PI))).roundToInt(), 0)
        }
    }

    private fun phones(p: Pixels) {
        val k = ease(1500)
        p.tint(NIGHT, (110 * k).toInt())
        for (row in rows) for (g in row) if (g.id % 4 != 0) {
            val x = g.x + if (g.mirror) -20 else 20
            val y = g.foot - g.up - 72
            val lit = (now / 130 + g.id) % 9 != 0L && k > (g.id % 10) / 11f
            if (lit) { p.fill(x - 3, y, 7, 1, 0xFFB9A2FF.toInt()); p.fill(x, y - 3, 1, 7, 0xFFB9A2FF.toInt()); p.fill(x - 1, y - 1, 3, 3, -1) }
        }
    }

    private fun lasers(p: Pixels) {
        val k = ease(500)
        for (side in 0..1) for (i in 0..4) {
            val x0 = if (side == 0) SPEAKER / 2 else p.w - SPEAKER / 2
            val a = .25 + i * .2 + .22 * sin(party.beat * PI / 4 + i * .5)
            val long = p.w * .9f * k
            val x1 = x0 + ((if (side == 0) 1 else -1) * cos(a) * long).roundToInt()
            p.line(x0, 44, x1, 44 + (sin(a) * long).roundToInt(), LASERS[(i + side + (party.beat / 2).toInt()) % LASERS.size], if (party.pulse > .6) 2 else 1)
        }
    }

    /** Smoke, balloons and the beach ball. */
    private fun fly(p: Pixels, dt: Float) {
        val each = smoke.iterator()
        while (each.hasNext()) {
            val s = each.next()
            val age = (now.toInt() - s.colour) / 1000f
            if (age > 2.6f) { each.remove(); continue }
            s.x += s.vx * dt; s.y += s.vy * dt; s.vx *= 1 - 1.3f * dt
            val r = s.r + (13 * age).toInt()
            val cx = s.x.toInt(); val cy = s.y.toInt()
            val thick = .5f * (1 - age / 2.6f)
            for (y in -r..r) for (x in -r..r) if (x * x + y * y < r * r && cx + x in 0 until p.w && cy + y in 0 until p.h) { val i = (cy + y) * p.w + cx + x; p.px[i] = Pixels.mix(p.px[i], 0xFFE8DCFF.toInt(), thick) }
        }
        balloons.removeAll { it.y < -30 }
        for (b in balloons) {
            b.x += (b.vx + 9 * sin(now / 500f + b.r * 2)) * dt; b.y += b.vy * dt
            val x = b.x.toInt(); val y = b.y.toInt()
            p.line(x, y + b.r, x + (3 * sin(now / 260.0)).toInt(), y + b.r + 15, 0xFFE8DCFF.toInt(), 1)
            p.disc(x, y, b.r + 1, Pixels.INK); p.disc(x, y, b.r, b.colour); p.fill(x - 2, y + b.r, 4, 3, b.colour)
            p.fill(x - b.r / 2, y - b.r / 2 - 1, 3, 3, -1)
        }
        beach?.let { b ->
            b.vy += 150 * dt; b.x += b.vx * dt; b.y += b.vy * dt
            val hands = rows[2][0].foot - 92f
            if (b.y > hands && b.vy > 0 && since < Show.BEACH_BALL.millis - 1600) {
                b.y = hands; b.vy = -118f - random.nextInt(34); b.vx = (b.vx + random.nextInt(-40, 41)).coerceIn(-90f, 90f)
                for (g in rows[2] + rows[3]) if (abs(g.x - b.x) < 30) react(g, 4, now)
            }
            if (b.x < 30 && b.vx < 0 || b.x > p.w - 30 && b.vx > 0) b.vx = -b.vx
            val turn = b.x / 24.0
            p.disc(b.x.toInt(), b.y.toInt(), b.r + 1, Pixels.INK)
            for (y in -b.r..b.r) for (x in -b.r..b.r) if (x * x + y * y <= b.r * b.r) {
                val a = Math.floorMod(floor((kotlin.math.atan2(y.toDouble(), x.toDouble()) + turn) / (PI / 3)).toInt(), 6)
                p.dot(b.x.toInt() + x, b.y.toInt() + y, if (x * x + y * y < 10 || a % 2 == 0) -1 else BALLOONS[a])
            }
        }
    }

    // ---- drawing people

    /** One of them in a [pose], standing at ([x], [foot]), sunk into the dark by [far] of 256. */
    private fun blit(p: Pixels, who: Int, pose: Int, mirror: Boolean, x: Int, foot: Int, far: Int) {
        val left = x - WIDE / 2
        val top = foot - FEET
        val keep = 256 - far
        for (y in max(0, -top) until min(TALL, p.h - top)) {
            val from = (who * TALL + y) * people.w + pose * WIDE
            val to = (top + y) * p.w + left
            for (i in max(0, -left) until min(WIDE, p.w - left)) {
                val c = people.px[from + if (mirror) WIDE - 1 - i else i]
                if (c < 0) p.px[to + i] = if (far == 0) c else -0x1000000 or
                    (((c and 0xFF00FF) * keep + 0x35008C * far ushr 8) and 0xFF00FF) or (((c and 0xFF00) * keep + 0x2000 * far ushr 8) and 0xFF00)
            }
        }
    }

    /** One of them on their back, carried by the others. */
    private fun lying(p: Pixels, who: Int, x: Int, y: Int, mirror: Boolean) {
        val pose = if (now / 300 % 2 == 0L) 4 else 5
        for (j in 0 until WIDE) for (i in 0 until TALL) {
            val c = people.px[(who * TALL + i) * people.w + pose * WIDE + j]
            if (c < 0) p.dot(x + if (mirror) i - TALL / 2 else TALL / 2 - i, y + j - WIDE / 2 + 14, c)
        }
    }

    private fun tilted(p: Pixels, s: Pixels, x: Int, y: Int, a: Double, mirror: Boolean) {
        val c = cos(a); val n = sin(a)
        for (dy in -s.h / 2 - 8..s.h / 2 + 8) for (dx in -s.w / 2 - 6..s.w / 2 + 6) {
            val u = (c * dx + n * dy + s.w / 2).toInt(); val v = (c * dy - n * dx + s.h / 2).toInt()
            if (u in 0 until s.w && v in 0 until s.h) s.px[v * s.w + if (mirror) s.w - 1 - u else u].let { if (it < 0) p.dot(x + dx, y + dy, it) }
        }
    }

    // ---- the stage

    /** How much of a deck can be heard, 0..1. */
    private fun heard(d: Int): Float {
        val deck = board.mixer.decks[d]
        if (!deck.playing || deck.track == null) return 0f
        val side = board.mixer.crossfader * PI / 2
        return min(1f, (deck.volume * deck.volume * (if (d == 0) cos(side) else sin(side)) * 2).toFloat())
    }

    /** The big screen: both songs go by as on the decks, the left one on top. What can't be heard is dim. */
    private fun screen(p: Pixels, floor: Int) {
        val left = SPEAKER + 10
        val wide = p.w - 2 * left
        val top = 36
        val tall = floor - 8 - top
        p.fill(left - 4, top - 4, wide + 8, tall + 8, Pixels.INK)
        p.fill(left - 2, top - 2, wide + 4, tall + 4, 0xFF241A4D.toInt())
        val middle = top + tall * 9 / 20
        val columns = wide / 3
        val climb = party.climb
        for (d in 0..1) {
            val deck = board.mixer.decks[d]
            val track = deck.track ?: continue
            val loud = heard(d)
            val perColumn = track.rate * deck.pitch / 22.0
            val loop = deck.loop
            val most = if (d == 0) middle - top - 1 else top + tall - middle - 2
            var before = Math.floor(deck.beat() + (-columns / 2 - 1) * perColumn / track.beatFrames)
            for (i in 0 until columns) {
                val frame = deck.needle + (i - columns / 2) * perColumn
                var bar = Math.floor(frame / track.framesPerBar).toInt()
                if (track.loops) bar = Math.floorMod(bar, track.full.size)
                val beat = Math.floor((frame - track.firstBeat) / track.beatFrames)
                val onBeat = beat != before
                before = beat
                if (bar !in track.full.indices) continue
                val last = min(track.full.size - 1, bar + 4)
                var low = 0f; var full = 0f
                for (b in bar..last) { low = max(low, track.low[b]); full = max(full, track.full[b]) }
                if (climb > 0) low *= 1 - climb // the bass drains out of it too
                val inLoop = loop != null && frame >= loop.start && frame < loop.end
                fun block(h: Float, c: Int) { val n = (h * most).toInt().coerceAtLeast(1); p.fill(left + i * 3, if (d == 0) middle - n else middle + 1, 2, n, Pixels.mix(DIM, c, .22f + .78f * loud)) }
                block(full * .8f, if (inLoop) 0xFF8F86FF.toInt() else DEEP[d])
                block(low * low * .95f, if (party.fever) Fire.PINK[3 + d] else if (onBeat || i == columns / 2) -1 else BRIGHT[d])
            }
        }
        p.fill(left + columns / 2 * 3, top - 2, 2, tall + 4, -1)
        for (i in 0..2) p.fill(left + columns / 2 * 3 - 2 + i, top - 2 + i, 6 - 2 * i, 1, -1)
    }

    /** A tower of speakers. The cones jump with the bass, and for a finger. */
    private fun speaker(p: Pixels, side: Int, floor: Int) {
        val x = if (side == 0) 4 else p.w - 4 - SPEAKER + 4
        val w = SPEAKER - 4
        val kick = max((party.pulse * party.strength).toFloat(), 1 - (now - thump[side]) / 350f).coerceIn(0f, 1f)
        for (i in 0..1) {
            val y = 40 + i * (floor - 26) / 2
            val h = (floor - 26) / 2 - 1
            p.panel(Box(x, y, w, h), 0xFF35339F.toInt())
            p.fill(x + 1, y + 1, w - 2, 2, 0xFF6A5FC9.toInt())
            val r = h / 2 - 5 + (3 * kick).roundToInt()
            p.disc(x + w / 2, y + h / 2 + 1, r + 1, Pixels.INK)
            p.disc(x + w / 2, y + h / 2 + 1, r, if (kick > .5f) BRIGHT[side] else DEEP[side])
            p.disc(x + w / 2, y + h / 2 + 1, r - 4, 0xFF241A4D.toInt())
            p.disc(x + w / 2, y + h / 2 + 1, 4 + (2 * kick).roundToInt(), if (kick > .5f) -1 else BRIGHT[side])
        }
    }

    /** The name of each song over its half of the screen, lit as far as it can be heard, with a little meter. */
    private fun title(p: Pixels, d: Int) {
        val deck = board.mixer.decks[d]
        val name = deck.track?.title ?: return
        if (titles.size > 40) titles.clear()
        val s = titles.getOrPut(name) { write(name) }
        val loud = heard(d)
        val c = Pixels.mix(0xFF6A5FC9.toInt(), if (party.pulse > .6 && loud > .3f) -1 else BRIGHT[d], .25f + .75f * loud)
        val glow = Pixels.mix(0xFF1B1246.toInt(), if (d == 0) 0xFF8A1F6E.toInt() else 0xFF1F4FA8.toInt(), loud)
        for (i in 0..3) { // the meter, on the outside
            val lit = deck.level * loud > i * .2f + .04f
            val x = if (d == 0) 8 + i * 6 else p.w - 12 - i * 6
            p.fill(x - 1, 23 - i * 4, 6, 7 + i * 4, Pixels.INK)
            p.fill(x, 24 - i * 4, 4, 5 + i * 4, if (lit) BRIGHT[d] else 0xFF35339F.toInt())
        }
        val k = 2
        val room = p.w / 2 - 36 - 44
        val from = if (d == 0) 36 else p.w / 2 + 44
        val wide = s.w * k
        val x = if (wide <= room) (if (d == 0) from else from + room - wide) else from + room - ((now / 16) % (wide + room)).toInt()
        fun each(draw: (Int, Int) -> Unit) { for (row in 0 until s.h) for (col in 0 until s.w) if (s.px[row * s.w + col] < 0 && x + col * k >= from && x + col * k < from + room) draw(x + col * k, 9 + row * k) }
        each { a, b -> p.fill(a - 2, b - 2, k + 4, k + 4, glow) }
        each { a, b -> p.fill(a, b, k, k, c) }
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

    private fun ball(p: Pixels, cx: Int, cy: Int, millis: Long) {
        // a tap sends it spinning
        spin += .012 + .35 * max(0.0, 1 - (millis - ballAt) / 2500.0)
        p.fill(cx, 0, 2, cy, 0xFFB9A2FF.toInt())
        val r = 20
        p.disc(cx, cy, r + 1, Pixels.INK)
        val turn = spin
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

    private companion object {
        const val WIDE = 64
        const val TALL = 104
        /** The row their feet stand on. */
        const val FEET = 99
        const val SPEAKER = 52
        const val NIGHT = 0xFF0E0828.toInt()
        const val DIM = 0xFF3A2F78.toInt()
        /** Added to a pose to have it the other way round. */
        const val M = 100
        val BRIGHT = intArrayOf(0xFFFF8FCB.toInt(), 0xFF7CE4FF.toInt())
        val DEEP = intArrayOf(0xFFD63A92.toInt(), 0xFF2A7FE0.toInt())
        val BALLOONS = intArrayOf(0xFFFF5FB4.toInt(), 0xFF35C9F5.toInt(), 0xFFFFE36E.toInt(), 0xFFB9A2FF.toInt(), 0xFF6FE0B0.toInt(), 0xFFFF7A5C.toInt())
        val LASERS = intArrayOf(0xFF7CFFB8.toInt(), 0xFFFF7CC6.toInt(), 0xFF8BEBFF.toInt())
        val FLOOR = intArrayOf(0xFFFF4FA8.toInt(), 0xFF2FA4F5.toInt(), 0xFF8A5CF0.toInt(), 0xFF35C9F5.toInt(), 0xFFFF7CC6.toInt(), 0xFF5A4BE0.toInt())
        /** A beat to a step: bounce, sway, side to side, clap, two-step, then point, kick and spin, and for a strong song pump, leap, bang and twirl. */
        val DANCES = listOf(
            intArrayOf(1, 0, 1, 0), intArrayOf(2, 0, 3, 0), intArrayOf(2, 1, 3, 1), intArrayOf(0, 8, 1, 8), intArrayOf(2, 2, 3, 3),
            intArrayOf(6, 0, M + 6, 0), intArrayOf(7, 1, M + 7, 1), intArrayOf(0, 9, 11, M + 9),
            intArrayOf(4, 1, 4, 1), intArrayOf(5, 1, 5, 1), intArrayOf(10, 0, 10, 0), intArrayOf(9, 1, M + 9, 1), intArrayOf(6, 7, M + 6, M + 7), intArrayOf(8, 4, 8, 5),
        )
        /** Half a beat to a step, for the one in the circle. */
        val SOLO = intArrayOf(9, 11, M + 9, 0, 6, 1, M + 6, 1, 7, M + 7, 7, M + 7, 5, 1, 5, 1, 10, 0, 10, 4)
        val EMOTES = listOf(
            listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."),
            listOf("...#...", "...#...", "#######", ".#####.", ".##.##.", "##...##"),
            listOf("..#####", "..#...#", "..#...#", "..#...#", "###.###", "###.###"),
            listOf("..###..", "..###..", "..###..", "...#...", ".......", "...#..."),
        )
        val EMOTE_INKS = intArrayOf(0xFFFF5FB4.toInt(), 0xFFFFE36E.toInt(), 0xFF8BEBFF.toInt(), -1)
        val DITHER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    }
}
