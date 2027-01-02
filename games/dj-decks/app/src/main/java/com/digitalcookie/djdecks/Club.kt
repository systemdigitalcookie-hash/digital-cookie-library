package com.digitalcookie.djdecks

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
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
 * sits there can play with the people and the stage. Lives on its own thread and only ever looks at the decks.
 */
class Club(private val board: Board, private val party: Party, private val load: (String) -> Pixels, private val write: (String) -> Pixels) {
    /** One picture of a dancer, without the empty room round it. */
    private class Frame(val x: Int, val y: Int, val w: Int, val h: Int, val px: IntArray)
    private val people by lazy { List(KINDS) { frames(load("dancers/$it")) } }
    private val duck by lazy { load("duck") }
    private val random = Random(11)
    private val sparks = Sparks(420)
    private var seenDrop = Long.MIN_VALUE / 2
    private var seenCut = Long.MIN_VALUE / 2
    private var seenShout = 0L
    private var last = -1L
    private var now = 0L
    private var back = Pixels(1, 1)
    /** Which floor tile each pixel belongs to. */
    private var tile = ByteArray(0)
    private var floor = 0
    private val titles = HashMap<String, Pixels>()
    private val thump = LongArray(2) { Long.MIN_VALUE / 2 }
    /** The ball: how far it has turned, and how fast, in radians a second. */
    private var spin = 0.0
    private var spinning = .4

    private class Guest(val row: Int, val home: Int, val stand: Int, val who: Int, val id: Int) {
        var reactAt = Long.MIN_VALUE / 2
        var react = 0
        /** How far it has wandered from its place, and what it looks like just now. */
        var ox = 0f
        var oy = 0f
        var x = home
        var foot = stand
        var up = 0
        var pose = 0
        var mirror = false
        var was = 0
        var wasMirror = false
        var turnedAt = 0L
        // thrown in the air
        var flying = false
        var z = 0f
        var vz = 0f
        var vx = 0f
        var spin = 0f
        var angle = 0f
    }
    private var guests = emptyList<Guest>()
    private val order = ArrayList<Guest>()

    /** What happens from time to time. */
    private enum class Show(val millis: Long) { SURFER(11000), DUCK(12000), CIRCLE(13000), CONGA(14000), WAVE(5200), PHONES(10000), BEACH_BALL(14000), LASERS(7000), BALLOONS(9000) }
    private var show: Show? = null
    private var showAt = 0L
    private var showWay = 1
    private var showWho = 0
    private var nextShow = 0L
    private var bag = mutableListOf<Show>()
    private var quackAt = Long.MIN_VALUE / 2

    /** Room in the crowd for one of them to show off. */
    private class Ring(val x: Float, val foot: Float, val at: Long, val star: Guest)
    private var ring: Ring? = null

    private class Wave(val at: Long, val from: Float, val way: Int)
    private val waves = ArrayList<Wave>()
    private class Floating(var x: Float, var y: Float, var vx: Float, var vy: Float, val colour: Int, val r: Int)
    private val balloons = ArrayList<Floating>()
    private var beach: Floating? = null
    private val smoke = ArrayList<Floating>()
    private class Emote(val guest: Guest, val at: Long, val what: Int)
    private val emotes = ArrayList<Emote>()
    private class Glow(val x: Float, val y: Float, val at: Long, val colour: Int)
    private val glows = ArrayList<Glow>()
    /** Faces across the big screen. */
    private var facesAt = Long.MIN_VALUE / 2
    private var faces = emptyList<Pixels>()

    enum class Poke { DOWN, MOVE, UP, CANCEL }
    private class Touch(val what: Poke, val finger: Int, val x: Float, val y: Float, val at: Long)
    private val touches = ConcurrentLinkedQueue<Touch>()
    private class Finger(val x0: Float, val y0: Float, val at: Long) {
        var x = x0
        var y = y0
        var still = true
        var calls = false      // held long enough to call people over
        var ball = false
        var wall = false
        var guest: Guest? = null
        val path = ArrayList<Touch>()
    }
    private val fingers = HashMap<Int, Finger>()

    /** A finger on the picture; may be called from any thread. */
    fun poke(what: Poke, finger: Int, x: Float, y: Float, at: Long) { touches += Touch(what, finger, x, y, at) }

    fun draw(p: Pixels, millis: Long) {
        val dt = if (last < 0) 0f else ((millis - last) / 1000f).coerceIn(0f, .1f)
        last = millis
        now = millis
        if (back.w != p.w || back.h != p.h) { floor = p.h * 42 / 100; build(p.w, p.h); seat(p.w, p.h) }
        while (true) feel(touches.poll() ?: break, p.w)
        plan(p.w, p.h, dt)

        back.px.copyInto(p.px)
        floorLights(p)
        screen(p)
        for (side in 0..1) speaker(p, side)
        lights(p)
        ball(p)
        ring?.let { spotlight(p, it) }
        crowd(p, dt)
        if (show == Show.LASERS) lasers(p)
        fly(p, dt)

        if (show == Show.PHONES) phones(p)
        if (party.droppedAt != seenDrop) { seenDrop = party.droppedAt; sparks.confetti(p.w, 260, Flair.LIGHTS, 160f); for (side in 0..1) puff(p.w, side, 9) }
        if (party.cutAt != seenCut) { seenCut = party.cutAt; if (millis - seenCut < 500) closeUp(List(3) { random.nextInt(KINDS) }) }
        party.shout?.let { if (it.at != seenShout) { seenShout = it.at; if (it.text == "LEGEND!") sparks.confetti(p.w, 260, Flair.LIGHTS, 160f) } }
        sparks.draw(p, dt, millis)
    }

    private fun frames(s: Pixels) = List(s.w / WIDE) { n ->
        var left = WIDE; var right = -1; var top = TALL; var bottom = -1
        for (y in 0 until TALL) for (x in 0 until WIDE) if (s.px[y * s.w + n * WIDE + x] < 0) { left = min(left, x); right = max(right, x); top = min(top, y); bottom = max(bottom, y) }
        val w = max(0, right - left + 1); val h = max(0, bottom - top + 1)
        Frame(left, top, w, h, IntArray(w * h) { s.px[(top + it / w) * s.w + n * WIDE + left + it % w] })
    }

    /** Gives everyone a place. Neighbours are never alike. */
    private fun seat(w: Int, h: Int) {
        val first = floor + 74
        val n = max(3, (h - first) / 58 + 1)
        val pile = ArrayList<Int>()
        val seated = ArrayList<Guest>()
        for (r in 0 until n) {
            val gap = 78 + r * 4
            for (c in 0 until w / gap + 2) {
                if (pile.size < 12) pile += (0 until KINDS).shuffled(random)
                val x = c * gap + (if (r % 2 == 0) 0 else gap / 2) - 10 + random.nextInt(-12, 13)
                val who = pile.firstOrNull { k -> seated.none { it.who == k && abs(it.home - x) < 330 } } ?: pile[0]
                pile.remove(who)
                seated += Guest(r, x, first + r * (h + 6 - first) / (n - 1) + random.nextInt(-11, 12), who, random.nextInt(1000))
            }
        }
        guests = seated
        order.clear(); order += guests
    }

    // ---- what the fingers do

    private fun feel(t: Touch, w: Int) {
        when (t.what) {
            Poke.DOWN -> {
                val f = Finger(t.x, t.y, t.at)
                fingers[t.finger] = f
                sparks.burst(t.x, t.y, 12, 100f, Flair.LIGHTS, 3, 60f, .5f)
                val ball = beach
                val balloon = balloons.firstOrNull { abs(it.x - t.x) < 28 && abs(it.y - t.y) < 34 }
                val guest = guestAt(t.x, t.y)
                val carried = carriedX(w)
                when {
                    ball != null && abs(ball.x - t.x) < 42 && abs(ball.y - t.y) < 42 -> { ball.vy = -225f; ball.vx = (ball.x - t.x) * 7; sparks.burst(ball.x, ball.y, 16, 130f, Flair.LIGHTS, 3) }
                    balloon != null -> { balloons -= balloon; sparks.burst(balloon.x, balloon.y, 34, 190f, intArrayOf(balloon.colour, -1), 4) }
                    show == Show.DUCK && carried != null && abs(carried - t.x) < 80 && abs(carryLine() - 40 - t.y) < 70 -> quackAt = t.at
                    abs(t.x - w / 2) < 46 && t.y < BALL + 50 -> { f.ball = true; spinning += 2.5 * sign(spinning); sparks.burst(w / 2f, BALL.toFloat(), 30, 230f, intArrayOf(-1, 0xFF8BEBFF.toInt(), 0xFFFFB0DC.toInt()), 3, 40f, 1f) }
                    guest != null -> {
                        f.guest = guest
                        react(guest, random.nextInt(4), t.at)
                        emotes += Emote(guest, t.at, guest.react)
                        for (g in guests) if (g !== guest && abs(g.x - guest.x) < 96 && abs(g.foot - guest.foot) < 80) react(g, 4, t.at + 90 + random.nextInt(120))
                    }
                    t.x < SPEAKER + 14 || t.x > w - SPEAKER - 14 -> { val side = if (t.x < w / 2) 0 else 1; thump[side] = t.at; puff(w, side, 12) }
                    else -> { f.wall = t.y < floor; repeat(3) { sparks.burst(t.x, t.y, 24, 220f, Flair.LIGHTS, 4, 100f, 1.3f) } }
                }
            }
            Poke.MOVE -> fingers[t.finger]?.let { f ->
                val dx = t.x - f.x
                f.x = t.x; f.y = t.y
                f.path += t
                if (f.path.size > 90) f.path.removeAt(0)
                if (hypot(t.x - f.x0, t.y - f.y0) > 16 && !f.calls) f.still = false
                when {
                    f.ball -> { // rolled by hand, and let go with the same speed
                        val before = f.path.getOrNull(f.path.size - 2)
                        spin += dx / 30
                        if (before != null && t.at > before.at) spinning = (spinning * .5 + dx / 30.0 * 1000 / (t.at - before.at) * .5).coerceIn(-40.0, 40.0)
                    }
                    f.wall -> glows += Glow(t.x, t.y, t.at, Flair.LIGHTS[(f.path.size / 6) % 4])
                    f.calls -> {}
                    else -> {
                        guestAt(t.x, t.y)?.let { if (t.at - it.reactAt > 600) react(it, 4, t.at) }
                        circled(f)?.let { (x, y) -> f.path.clear(); openRing(x, y + 74, t.at) }
                    }
                }
            }
            Poke.UP -> fingers.remove(t.finger)?.let { f ->
                val recent = f.path.lastOrNull { f.path.last().at - it.at > 50 } ?: f.path.firstOrNull()
                val pace = if (recent != null && t.at > recent.at) 1000f / (t.at - recent.at) else 0f
                val vx = if (recent == null) 0f else (t.x - recent.x) * pace
                val vy = if (recent == null) 0f else (t.y - recent.y) * pace
                val guest = f.guest
                when {
                    f.ball || f.wall -> {}
                    f.calls -> for (g in guests) if (hypot(g.x - f.x, (g.foot - 74 - f.y) * 2) < 190) { // off they go again
                        react(g, 0, t.at + random.nextInt(150))
                        if (g.id % 3 == 0) emotes += Emote(g, t.at, 0)
                    }
                    guest != null && !guest.flying && vy < -520 && -vy > abs(vx) && f.y0 - t.y > 24 -> toss(guest, -vy, vx, t.at)
                    // a quick swipe runs on through the whole crowd
                    abs(t.x - f.x0) > 100 && abs(t.x - f.x0) > abs(t.y - f.y0) && t.at - f.at < 600 -> waves += Wave(t.at, f.x0, if (t.x > f.x0) 1 else -1)
                }
            }
            Poke.CANCEL -> fingers.clear()
        }
    }

    /** The middle of a circle that the finger has just drawn, if it has. */
    private fun circled(f: Finger): Pair<Float, Float>? {
        val p = f.path
        if (p.size < 10) return null
        val left = p.minOf { it.x }; val right = p.maxOf { it.x }; val top = p.minOf { it.y }; val bottom = p.maxOf { it.y }
        if (right - left < 90 || bottom - top < 60) return null
        val x = (left + right) / 2; val y = (top + bottom) / 2
        var turned = 0.0
        for (i in 1 until p.size) {
            val a = atan2(p[i].y - y, p[i].x - x) - atan2(p[i - 1].y - y, p[i - 1].x - x)
            turned += if (a > PI) a - 2 * PI else if (a < -PI) a + 2 * PI else a.toDouble()
        }
        return if (abs(turned) > 5.4) x to y else null
    }

    private fun openRing(x: Float, foot: Float, at: Long) {
        val y = foot.coerceIn(guests.minOf { it.stand } + 30f, guests.maxOf { it.stand } - 30f)
        val star = guests.filter { !it.flying }.minByOrNull { hypot(it.x - x, (it.foot - y) * 2) } ?: return
        ring = Ring(x, y, at, star)
        sparks.burst(x, y - 60, 50, 260f, Flair.LIGHTS, 4, 80f, 1.1f)
    }

    private fun toss(g: Guest, speed: Float, across: Float, at: Long) {
        g.flying = true
        g.z = 1f
        g.vz = (speed * .5f).coerceIn(380f, 640f)
        g.vx = (across * .25f).coerceIn(-120f, 120f)
        g.angle = 0f
        g.spin = (if (across < 0) -1 else 1) * 2 * PI.toFloat() * (if (g.vz > 520) 2 else 1) / (2 * g.vz / FALL)
        puffAt(g.x.toFloat(), g.foot - 6f, 5)
        if (at - facesAt > 5000) closeUp(listOf(g.who))
        for (o in guests) if (o !== g && abs(o.x - g.x) < 130 && abs(o.foot - g.foot) < 120) react(o, 5, at + random.nextInt(160))
    }

    private fun guestAt(x: Float, y: Float) = order.lastOrNull { !it.flying && abs(it.x - x) < 27 && y > it.foot - 124 && y < it.foot - 4 }
    private fun react(g: Guest, how: Int, at: Long) { if (!g.flying) { g.react = how; g.reactAt = at } }

    private fun puff(w: Int, side: Int, count: Int) = repeat(count) {
        val way = if (side == 0) 1 else -1
        if (smoke.size < 50) smoke += Floating(if (side == 0) SPEAKER + 6f else w - SPEAKER - 6f, floor + 4f - random.nextInt(18), way * (60f + random.nextInt(190)), -20f - random.nextInt(60), now.toInt(), 8 + random.nextInt(8))
    }
    private fun puffAt(x: Float, y: Float, count: Int) = repeat(count) {
        if (smoke.size < 50) smoke += Floating(x, y, random.nextInt(-90, 91).toFloat(), -random.nextInt(20).toFloat(), now.toInt() - 1200, 3 + random.nextInt(4))
    }

    private fun closeUp(who: List<Int>) {
        facesAt = now
        faces = who.map { n -> // the eyes and the smile of a happy one, large
            val f = people[n][2 * 5 + 1]
            val s = Pixels(50, 39)
            val from = 40 - TALLER[n] // just above the eyes
            for (y in 0 until s.h) for (x in 0 until s.w) { val u = x + 23 - f.x; val v = y + from - f.y; if (u in 0 until f.w && v in 0 until f.h) s.px[y * s.w + x] = f.px[v * f.w + u].let { if (it < 0) it or -0x1000000 else 0 } }
            s.grown(3)
        }
    }

    // ---- what happens by itself

    private fun plan(w: Int, h: Int, dt: Float) {
        val quiet = party.lead == null
        if (nextShow == 0L || quiet) nextShow = now + 7000
        val s = show
        if (s != null && (now - showAt > s.millis || quiet)) { show = null; beach = null; nextShow = now + 6000 + random.nextLong(7000) }
        if (show == null && ring == null && !quiet && now > nextShow) {
            if (bag.isEmpty()) bag = Show.entries.shuffled(random).toMutableList()
            start(if (party.dreamy && Show.PHONES in bag) Show.PHONES else bag[0], w, h)
        }
        ring?.let { if (now - it.at > RING) ring = null }
        waves.removeAll { now - it.at > 4000 }
        emotes.removeAll { now - it.at > 1000 }
        glows.removeAll { now - it.at > 1100 }
        if (fingers.values.none { it.ball }) { spin += spinning * dt; spinning += ((if (spinning < 0) -.4 else .4) - spinning) * (1 - exp(-.7 * dt)) }
        if (fingers.size == 1) fingers.values.first().let { f ->
            if (f.still && !f.calls && !f.ball && !f.wall && now - f.at > 420 && f.y > floor - 20) f.calls = true
            if (f.calls && random.nextFloat() < dt * 5) guests.filter { hypot(it.x - f.x, (it.foot - 74 - f.y) * 2) < 150 }.randomOrNull(random)?.let { emotes += Emote(it, now, random.nextInt(3)) }
        }
        for (g in guests) if (g.flying) {
            g.vz -= FALL * dt
            g.z += g.vz * dt
            g.ox += g.vx * dt
            g.angle += g.spin * dt
            if (g.z <= 0) { g.flying = false; g.z = 0f; react(g, 6, now); emotes += Emote(g, now, 1); puffAt(g.x.toFloat(), g.foot - 4f, 6) }
        }
    }

    private fun start(s: Show, w: Int, h: Int) {
        bag -= s
        show = s
        showAt = now
        showWay = if (random.nextBoolean()) 1 else -1
        showWho = random.nextInt(KINDS)
        when (s) {
            Show.WAVE -> { waves += Wave(now, if (showWay > 0) -90f else w + 90f, showWay); waves += Wave(now + 2600, if (showWay < 0) -90f else w + 90f, -showWay) }
            Show.BEACH_BALL -> beach = Floating(w / 2f, -30f, 75f * showWay, 30f, 0, 23)
            Show.BALLOONS -> repeat(18) { balloons += Floating(random.nextInt(30, w - 30).toFloat(), h + 30f + random.nextInt(260), random.nextInt(-9, 10).toFloat(), -70f - random.nextInt(36), BALLOONS[it % BALLOONS.size], 13 + it % 6) }
            Show.CIRCLE -> openRing(w * (.35f + .3f * random.nextFloat()), guests.first { it.row == 1 }.stand + 26f, now)
            else -> {}
        }
    }

    private val since get() = now - showAt
    /** 0 to 1 and back to 0 at the two ends of what is happening. */
    private fun ease(edge: Long) = show?.let { min(1f, min(since, it.millis - since).coerceAtLeast(0) / edge.toFloat()) } ?: 0f

    /** Where the duck or the surfer is, and how high the hands are that carry it. */
    private fun carriedX(w: Int): Float? = if (show == Show.SURFER || show == Show.DUCK) { val t = since.toFloat() / show!!.millis; if (showWay > 0) -130 + (w + 260) * t else w + 130 - (w + 260) * t } else null
    private fun carryLine() = guests.first { it.row == 1 }.stand - 138

    // ---- the people

    private fun crowd(p: Pixels, dt: Float) {
        val carried = carriedX(p.w)
        val glide = 1 - exp(-6f * dt)
        for (g in guests) stand(g, carried, glide)
        order.sortBy { it.foot }
        for (g in order) shadow(p, g.x, g.foot - 7, if (g.flying) 12 else 24)
        val deepest = guests.minOf { it.stand } - 10
        var carriedYet = carried == null
        val line = guests.first { it.row == 1 }.stand + 24
        for (g in order) {
            if (!carriedYet && g.foot > line) { carriedYet = true; carry(p, carried!!) }
            if (g.flying) continue
            val far = (70 - (g.foot - deepest) * 70 / 130).coerceIn(0, 70)
            blit(p, g.who, frame(g), g.mirrorNow(), g.x, g.foot - g.up, far)
        }
        if (show == Show.CONGA) conga(p)
        for (g in guests) if (g.flying) turned(p, people[g.who][2 * 14 + 1], g.x, (g.foot - 74 - g.z).roundToInt(), g.angle.toDouble(), false)
        for (e in emotes) {
            val age = (now - e.at) / 1000f
            if (age < 0) continue
            val i = e.what % EMOTES.size
            val sign = if (age < .1f) SMALL[i] else LARGE[i]
            val g = e.guest
            outlined(p, sign, g.x - sign.w / 2 + (3 * sin(age * 7)).roundToInt(), g.foot - g.up - 138 - (26 * age).toInt() - sign.h / 2, EMOTE_INKS[i])
        }
    }

    private fun Guest.mirrorNow() = if (now - turnedAt < STEP) wasMirror else mirror
    /** On the way from one pose to the next it passes halfway out of the old one and halfway into the new one. */
    private fun frame(g: Guest): Int {
        val age = now - g.turnedAt
        return if (age < STEP) (if (g.was == 0) 1 else g.was * 2) else if (age < 2 * STEP) (if (g.pose == 0) 1 else g.pose * 2) else if (g.pose == 0) (if ((now + g.id * 37) % 3100 < 120) 0 else 1) else g.pose * 2 + 1
    }

    private fun carry(p: Pixels, x: Float) {
        val y = carryLine() + (5 * sin(now / 170.0)).roundToInt()
        if (show == Show.DUCK) {
            val hop = ((now - quackAt) / 500f).let { if (it in 0f..1f) (34 * sin(it * PI)).roundToInt() else 0 }
            turned(p, Frame(0, 0, duck.w, duck.h, duck.px), x.roundToInt(), y - 42 - hop, .12 * sin(now / 260.0) * (if (hop > 0) 3 else 1), showWay < 0)
            if (now - quackAt in 0..900) for ((dx, dy, c) in listOf(Triple(-2, 0, Pixels.INK), Triple(2, 0, Pixels.INK), Triple(0, -2, Pixels.INK), Triple(0, 3, Pixels.INK), Triple(0, 0, -1))) p.centred("QUACK!", x.roundToInt() + dx, y - 148 - hop + dy, c, 3)
        } else turned(p, people[showWho][if (now / 420 % 2 == 0L) 2 * 14 + 1 else 2 * 4 + 1], x.roundToInt(), y - 10, (if (showWay > 0) 1 else -1) * (PI / 2 + .06 * sin(now / 200.0)), false)
    }

    /** Works out how one of them stands at this moment. */
    private fun stand(g: Guest, carried: Float?, glide: Float) {
        val scratch = board.mixer.decks.firstOrNull { it.held && it.track != null }
        val roll = board.mixer.decks.firstOrNull { it.pad.on && it.playing && it.pad.effect == Effect.MINI_LOOP }?.pad
        val together = party.lead?.loop != null
        val beat = party.beat - if (together || roll != null) 0.0 else g.id % 5 * .03
        val part = beat - floor(beat)
        val count = Math.floorMod(floor(beat).toLong(), 64L).toInt()
        val lift = sin(min(1.0, part * 1.25) * PI) // off the floor and back on it within the beat
        var up = 0.0
        var shake = 0
        var step = 0
        // where it wants to be
        var tx = 0f
        var ty = 0f
        val caller = fingers.values.firstOrNull { it.calls }
        var near = false
        val open = ring
        val star = open?.star === g
        if (open != null) {
            val k = min(1f, min(now - open.at, RING - (now - open.at)) / 700f)
            if (star) { tx = open.x - g.home; ty = open.foot - g.stand } else {
                val dx = g.home - open.x
                val dy = (g.stand - open.foot) * 2.6f
                val d = max(1f, hypot(dx, dy))
                if (d < 250) { val to = 132 + d * .47f; tx = dx / d * (to - d) * k; ty = dy / d * (to - d) / 2.6f * k; near = true }
                // whoever would stand in front of the one dancing steps aside
                if (dy > 0 && dy < 420 && abs(dx) < 120) { tx = ((if (dx < 0) -1 else 1) * (112 + abs(dx) * .4f) - dx) * k; near = true }
            }
        } else if (caller != null) {
            val dx = g.home - caller.x
            val dy = (g.stand - 74 - caller.y) * 2
            val d = max(1f, hypot(dx, dy))
            if (d < 330) { val to = 44 + d * .3f; tx = dx / d * (to - d); ty = dy / d * (to - d) / 2; near = true }
        }
        if (!g.flying) { g.ox += (tx - g.ox) * glide; g.oy += (ty - g.oy) * glide }
        val walking = abs(tx - g.ox) + abs(ty - g.oy) > 14
        val age = now - g.reactAt
        val wave = waves.maxOfOrNull { w -> if (now < w.at) 0f else 1 - min(1f, abs(g.x - (w.from + w.way * (now - w.at) * .54f)) / 70) } ?: 0f
        when {
            g.flying -> step = 14
            age in 0..1100 -> when (g.react) {
                0 -> { step = 5; up = 32 * abs(sin(age / 1100.0 * 2 * PI)) }
                1 -> { step = intArrayOf(0, 9, 11, M + 9)[(age / 110 % 4).toInt()]; up = 14 * sin(age / 1100.0 * PI) }
                2 -> { step = if (age / 260 % 2 == 0L) 6 else 13; up = 5 * abs(sin(age / 260.0 * PI)) }
                3 -> { step = if (age / 220 % 2 == 0L) 15 else M + 15; up = 8 * abs(sin(age / 220.0 * PI)) }
                4 -> if (age < 420) { step = 5; up = 16 * sin(age / 420.0 * PI) } else step = 4
                5 -> step = 4   // hands up, ready to catch
                else -> { step = if (age < 180) 1 else 13; up = if (age < 180) -5.0 else 12 * abs(sin((age - 180) / 460.0 * PI)) } // landed
            }
            wave > 0 -> { step = 4; up = 24.0 * wave }
            walking -> { step = if (now / 130 % 2 == 0L) 15 else M + 15; up = 4 * abs(sin(now / 130.0 * PI)) }
            star -> {
                val eighth = Math.floorMod(floor(party.beat * 2).toLong(), SOLO.size.toLong()).toInt()
                val on = party.beat * 2 - floor(party.beat * 2)
                step = SOLO[eighth]; up = (if (step % M == 5 || step % M == 14) 30 else 6) * sin(on * PI)
            }
            near && caller != null -> { step = intArrayOf(8, 4, 8, 13)[count % 4]; up = 7 * lift }
            near -> { step = if (count % 2 == 0) 8 else 1; up = 5 * lift }
            party.lead == null -> step = when (now / 1100 % 11) { (g.id % 11).toLong() -> 2; (g.id % 7).toLong() -> 12; (g.id % 5 + 5).toLong() -> if (g.id % 3 == 0) 11 else 0; else -> 0 }
            scratch != null && abs(scratch.speed) > .4 -> { step = if (g.id % 3 == 0) 10 else if (g.id % 3 == 1) 16 else 4; shake = (4 * sin(now / 28.0 + g.id)).roundToInt(); up = 4.0 * (g.id % 3) }
            roll != null -> { val t = beat / roll.step.second; step = if (Math.floorMod(floor(t).toLong(), 2L) == 0L) 5 else 1; up = (6 + 12 * roll.y) * sin((t - floor(t)) * PI) }
            show == Show.PHONES -> { step = 4; shake = (6 * sin(party.beat * PI / 4)).roundToInt() }
            carried != null && g.row in 0..2 && abs(g.home - carried) < 110 -> { step = 4; up = 3 + 3 * sin(now / 90.0 + g.id) }
            now - party.droppedAt < 5000 || party.hype > .7 -> { step = if (part < .6) (if (g.id % 4 == 0) 4 else 5) else 1; up = (18 + g.id % 9) * lift }
            party.dreamy -> step = if (count / 2 % 2 == 0) 2 else 3 // everyone sways one way, like a slow song
            together -> { step = intArrayOf(6, 1, M + 6, 1)[count % 4]; up = 6 * lift } // a loop: one dance for all
            else -> {
                // everyone has a few dances of their own, and the wilder ones wait for a stronger song
                val known = if (party.strength > .5 || party.hype > .35) DANCES.size else if (party.strength > .28) 12 else 6
                val dance = DANCES[Math.floorMod(g.id * 7 + count / 16 * (1 + g.id % 3), known)]
                step = dance[(count + g.id % 2) % dance.size]
                up = (3 + 9 * party.strength) * lift
                if (g.id % 6 == 0) shake = (11 * sin(beat * PI / 2)).roundToInt() // some wander from side to side
            }
        }
        val pose = step % M
        val mirror = (step >= M) != (g.id % 2 == 1)
        if (pose != g.pose || mirror != g.mirror) { g.was = g.pose; g.wasMirror = g.mirror; g.turnedAt = now; g.pose = pose; g.mirror = mirror }
        g.x = (g.home + g.ox).roundToInt() + shake
        g.foot = (g.stand + g.oy).roundToInt()
        g.up = up.roundToInt()
    }

    private fun spotlight(p: Pixels, r: Ring) {
        val k = min(1f, min(now - r.at, RING - (now - r.at)) / 900f).coerceAtLeast(0f)
        p.beam(p.w / 2f, (r.x - p.w / 2) / (r.foot - 20), .22f, 0xFFFFF3C0.toInt(), .32f * k, r.foot.toInt(), 20)
        for (y in -42..42) {
            val half = (128 * sqrt(1 - (y / 42.0).pow(2))).toInt()
            val row = r.foot.toInt() + y - 4
            if (row in 0 until p.h) for (x in max(0, r.x.toInt() - half)..min(p.w - 1, r.x.toInt() + half)) p.lay(row * p.w + x, 0xFFFFE9A8.toInt(), ((if (abs(x - r.x) > half - 3) 190 else 90) * k).toInt())
        }
    }

    /** A line of them dances by along the front. */
    private fun conga(p: Pixels) {
        val n = 9
        val t = since.toFloat() / Show.CONGA.millis
        val head = -60 + (p.w + n * 70 + 120) * t
        for (i in n - 1 downTo 0) {
            val x = (head - i * 70).roundToInt().let { if (showWay > 0) it else p.w - it }
            val beat = party.beat + i * .04
            val at = Math.floorMod(floor(beat).toLong(), 4L).toInt()
            val part = beat - floor(beat)
            val pose = intArrayOf(2, 3, 2, 7)[at]
            blit(p, (showWho + i * 5) % KINDS, pose * 2 + if (part < .12) 0 else 1, showWay < 0, x, p.h + 10 - (13 * abs(sin(beat * PI))).roundToInt(), 0)
        }
    }

    private fun phones(p: Pixels) {
        val k = ease(1500)
        p.tint(NIGHT, (110 * k).toInt())
        for (g in guests) if (g.id % 4 != 0 && !g.flying) {
            val x = g.x + if (g.mirror) -27 else 27
            val y = g.foot - g.up - 102
            if ((now / 130 + g.id) % 9 == 0L || k < (g.id % 10) / 11f) continue
            for (r in 9 downTo 1) { val half = 10 - r; if (y - r >= 0 && y + r < p.h) for (dx in -half..half) if (x + dx in 0 until p.w) { p.lay((y - r) * p.w + x + dx, 0xFFD8CCFF.toInt(), 44); p.lay((y + r) * p.w + x + dx, 0xFFD8CCFF.toInt(), 44) } }
            p.fill(x - 7, y, 15, 1, 0xFFD8CCFF.toInt()); p.fill(x, y - 7, 1, 15, 0xFFD8CCFF.toInt()); p.fill(x - 2, y - 2, 5, 5, -1)
        }
    }

    private fun lasers(p: Pixels) {
        val k = ease(500)
        for (side in 0..1) for (i in 0..5) {
            val x0 = if (side == 0) SPEAKER / 2 else p.w - SPEAKER / 2
            val a = .2 + i * .17 + .22 * sin(party.beat * PI / 4 + i * .5)
            val long = p.w * .9f * k
            val way = if (side == 0) 1 else -1
            val c = LASERS[(i + side + (party.beat / 2).toInt()) % LASERS.size]
            val n = long.toInt()
            for (t in 0 until n) { // thin and bright, with a soft edge
                val x = x0 + (way * cos(a) * t).toInt(); val y = 40 + (sin(a) * t).toInt()
                if (x !in 0 until p.w || y !in 1 until p.h - 1) continue
                p.lay(y * p.w + x, c, 235); p.lay((y - 1) * p.w + x, c, 90); p.lay((y + 1) * p.w + x, c, 90)
            }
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
            val r = s.r + (20 * age).toInt()
            val cx = s.x.toInt(); val cy = s.y.toInt()
            val thick = (100 * (1 - age / 2.6f)).toInt()
            for (y in -r..r) if (cy + y in 0 until p.h) {
                val half = sqrt((r * r - y * y).toFloat()).toInt()
                for (x in max(0, cx - half)..min(p.w - 1, cx + half)) p.lay((cy + y) * p.w + x, 0xFFE8DCFF.toInt(), if (abs(x - cx) * 3 > half * 2) thick / 2 else thick)
            }
        }
        balloons.removeAll { it.y < -50 }
        for (b in balloons) {
            b.x += (b.vx + 14 * sin(now / 500f + b.r * 2)) * dt; b.y += b.vy * dt
            val x = b.x.toInt(); val y = b.y.toInt()
            for (i in 0 until 26) p.fill(x + (3 * sin(now / 200.0 + i * .3) * i / 26).roundToInt(), y + b.r + 4 + i, 1, 1, 0xFFE8DCFF.toInt())
            p.disc(x, y, b.r + 1, Pixels.INK); p.disc(x, y + 1, b.r, b.colour)
            for (dy in -b.r..b.r) for (dx in 0..b.r) if (dx * dx + dy * dy <= b.r * b.r && (dx + 4) * (dx + 4) + (dy + 4) * (dy + 4) > b.r * b.r) { val i = (y + dy) * p.w + x + dx; if (y + dy in 0 until p.h && x + dx in 0 until p.w) p.lay(i, 0xFF4A2F9A.toInt(), 80) }
            p.fill(x - 3, y + b.r, 6, 2, Pixels.INK); p.fill(x - 2, y + b.r + 1, 4, 3, b.colour)
            p.fill(x - b.r / 2, y - b.r / 2 - 2, 4, 3, -1); p.fill(x - b.r / 2 - 1, y - b.r / 2, 2, 4, -1)
        }
        beach?.let { b ->
            b.vy += 225 * dt; b.x += b.vx * dt; b.y += b.vy * dt
            val hands = guests.first { it.row == 1 }.stand - 140f
            if (b.y > hands && b.vy > 0 && since < Show.BEACH_BALL.millis - 1600) {
                b.y = hands; b.vy = -177f - random.nextInt(50); b.vx = (b.vx + random.nextInt(-60, 61)).coerceIn(-135f, 135f)
                for (g in guests) if (g.row in 1..2 && abs(g.x - b.x) < 46) react(g, 4, now)
            }
            if (b.x < 40 && b.vx < 0 || b.x > p.w - 40 && b.vx > 0) b.vx = -b.vx
            val turn = b.x / 36.0
            val cx = b.x.toInt(); val cy = b.y.toInt()
            p.disc(cx, cy, b.r + 1, Pixels.INK)
            for (y in -b.r..b.r) for (x in -b.r..b.r) if (x * x + y * y <= b.r * b.r) {
                val a = (atan2(y.toDouble() + 5, x.toDouble() + 4) + turn) / (PI / 3)
                val c = if ((x + 4) * (x + 4) + (y + 5) * (y + 5) < 20 || Math.floorMod(floor(a).toInt(), 2) == 0) -1 else BALLOONS[Math.floorMod(floor(a).toInt(), 6)]
                p.dot(cx + x, cy + y, if ((x + 5) * (x + 5) + (y + 5) * (y + 5) > b.r * b.r) Pixels.mix(c, 0xFF4A2F9A.toInt(), .3f) else c)
            }
        }
    }

    // ---- drawing people

    /** One of them in picture [n], standing at ([x], [foot]), sunk into the dark by [far] of 256. The edge the screen lights takes its colour. */
    private fun blit(p: Pixels, who: Int, n: Int, mirror: Boolean, x: Int, foot: Int, far: Int) {
        val f = people[who][n]
        val left = if (mirror) x + WIDE / 2 - f.x - f.w else x - WIDE / 2 + f.x
        val top = foot - FEET + f.y
        val from = max(0, -left)
        val to = min(f.w, p.w - left)
        for (y in max(0, -top) until min(f.h, p.h - top)) {
            val at = (top + y) * p.w + left
            var s = y * f.w + if (mirror) f.w - 1 - from else from
            val way = if (mirror) -1 else 1
            for (i in from until to) {
                val c = f.px[s]
                s += way
                if (c >= 0) continue
                p.px[at + i] = c or -0x1000000
                if (c ushr 24 < 255) p.lay(at + i, rimColour, rim)
                if (far > 0) p.lay(at + i, 0xFF3A1F90.toInt(), far)
            }
        }
    }
    private var rim = 0
    private var rimColour = -1

    private fun shadow(p: Pixels, x: Int, y: Int, half: Int) {
        for (dy in -5..5) if (y + dy in 0 until p.h) {
            val w = (half * sqrt(1 - dy * dy / 30f)).toInt()
            for (i in max(0, x - w)..min(p.w - 1, x + w)) p.lay((y + dy) * p.w + i, 0xFF150C38.toInt(), 120)
        }
    }

    private fun turned(p: Pixels, s: Frame, x: Int, y: Int, a: Double, mirror: Boolean) {
        val c = cos(a).toFloat(); val n = sin(a).toFloat()
        val r = hypot(s.w.toFloat(), s.h.toFloat()).toInt() / 2 + 1
        for (dy in -r..r) if (y + dy in 0 until p.h) for (dx in -r..r) {
            val u = floor(c * dx + n * dy + s.w / 2f).toInt(); val v = floor(c * dy - n * dx + s.h / 2f).toInt()
            if (u in 0 until s.w && v in 0 until s.h) s.px[v * s.w + if (mirror) s.w - 1 - u else u].let { if (it < 0) p.dot(x + dx, y + dy, it or -0x1000000) }
        }
    }

    private fun outlined(p: Pixels, s: Pixels, x: Int, y: Int, c: Int) {
        for (row in 0 until s.h) for (col in 0 until s.w) if (s.px[row * s.w + col] < 0) p.fill(x + col - 2, y + row - 2, 5, 5, Pixels.INK)
        for (row in 0 until s.h) for (col in 0 until s.w) if (s.px[row * s.w + col] < 0) p.dot(x + col, y + row, c)
    }

    // ---- the stage

    /** How much of a deck can be heard, 0..1. */
    private fun heard(d: Int): Float {
        val deck = board.mixer.decks[d]
        if (!deck.playing || deck.track == null) return 0f
        val side = board.mixer.crossfader * PI / 2
        return min(1f, (deck.volume * deck.volume * (if (d == 0) cos(side) else sin(side)) * 2).toFloat())
    }

    /** The big screen: both names, and both songs going by as on the decks, the left one on top. What can't be heard is dim. */
    private fun screen(p: Pixels) {
        val left = WALL
        val wide = p.w - 2 * left
        val top = HEAD + 30
        val tall = floor - 12 - top
        val middle = top + tall * 9 / 20
        val columns = wide / 4
        val needle = left + columns / 2 * 4
        for (d in 0..1) {
            val deck = board.mixer.decks[d]
            val track = deck.track ?: continue
            val loud = heard(d)
            val perColumn = track.rate * deck.pitch / 26.0
            val loop = deck.loop
            val most = if (d == 0) middle - top - 2 else top + tall - middle - 3
            fun lit(c: Int) = Pixels.mix(DIM, c, .22f + .78f * loud)
            val deep = lit(DEEP[d]); val deeper = Pixels.mix(deep, NIGHT, .35f)
            val bright = lit(if (party.fever) Fire.PINK[3 + d] else BRIGHT[d]); val white = lit(-1); val looped = lit(0xFF8F86FF.toInt())
            var before = Math.floor(deck.beat() + (-columns / 2 - 1) * perColumn / track.beatFrames)
            for (i in 0 until columns) {
                val frame = deck.needle + (i - columns / 2) * perColumn
                var bar = Math.floor(frame / track.framesPerBar).toInt()
                if (track.loops) bar = Math.floorMod(bar, track.full.size)
                val beat = Math.floor((frame - track.firstBeat) / track.beatFrames)
                val onBeat = beat != before
                before = beat
                if (bar !in track.full.indices) continue
                val last = min(track.full.size - 1, bar + 3)
                var low = 0f; var full = 0f
                for (b in bar..last) { low = max(low, track.low[b]); full = max(full, track.full[b]) }
                val inLoop = loop != null && frame >= loop.start && frame < loop.end
                // little lamps in columns: dark ones all the way, lit ones as high as the song is loud there
                val a = (full * .82f * most).toInt(); val b = (low * low * .97f * most).toInt()
                var h = 0
                while (h < most - 2) {
                    val c = if (h < b) (if (onBeat || h > b - 7) white else bright) else if (h <= a) (if (inLoop) looped else if (h > a - 7) deep else deeper) else OFF
                    p.fill(left + i * 4, if (d == 0) middle - h - 3 else middle + 2 + h, 3, 3, c)
                    h += 4
                }
            }
        }
        for (g in glows) { // painted by a finger
            val r = (13 * (1 - (now - g.at) / 1100f)).toInt()
            for (y in -r..r step 4) for (x in -r..r step 4) if (x * x + y * y <= r * r) {
                val gx = left + (g.x.toInt() + x - left) / 4 * 4; val gy = top + (g.y.toInt() + y - top) / 4 * 4
                if (gx in left until left + wide && gy in top until top + tall) p.fill(gx, gy, 3, 3, if (r > 9) -1 else g.colour)
            }
        }
        p.fill(needle, top, 2, tall, -1)
        for (i in 0..3) { p.fill(needle - 4 + i, top + i, 10 - 2 * i, 1, -1); p.fill(needle - 4 + i, top + tall - 1 - i, 10 - 2 * i, 1, -1) }
        showFaces(p, left, top, wide, tall)
        for (d in 0..1) title(p, d, left, wide)
    }

    /** Faces from the crowd across the big screen, like the panels of a comic. */
    private fun showFaces(p: Pixels, left: Int, top: Int, wide: Int, tall: Int) {
        val age = now - facesAt
        if (age !in 0..1000 || faces.isEmpty()) return
        val open = min(1f, min(age / 90f, (1000 - age) / 120f))
        val half = (tall / 2 * open).toInt()
        val mid = top + tall / 2
        val n = faces.size
        for (y in mid - half until mid + half) for (i in 0 until n) {
            val slant = (mid - y) / 2
            val from = max(left, left + wide * i / n + if (i == 0) -200 else slant + 2)
            val to = min(left + wide, left + wide * (i + 1) / n + if (i == n - 1) 200 else slant - 2)
            val (high, low) = PANELS[(i + n) % PANELS.size]
            p.fill(from, y, to - from, 1, if ((y - top) * 2 > tall + (y * 7 % 5) * 3) low else high)
            val line = (y * 37 + i * 11) % 9 // the world rushing by
            if (line < 2) { val long = 50 + y * 53 % 120; val x = from + (wide - ((now * (3 + y % 3) / 2 + y * 211) % wide)).toInt(); p.fill(x, y, min(long, to - x), 1, if (line == 0) -1 else 0xFFFFD0E8.toInt()) }
            val face = faces[i]
            val cx = left + wide * (2 * i + 1) / (2 * n) + (-240 * exp(-age / 60f) + age / 40f).roundToInt() + slant / 3
            val row = y - mid + face.h / 2
            if (row in 0 until face.h) for (x in max(from, cx - face.w / 2) until min(to, cx + face.w / 2)) { val c = face.px[row * face.w + x - cx + face.w / 2]; if (c < 0) p.px[y * p.w + x] = c }
            if (i > 0) p.fill(from - 4, y, 4, 1, -1)
        }
        p.fill(left, mid - half, wide, 2, -1); p.fill(left, mid + half - 2, wide, 2, -1)
    }

    /** The name of each song over its half of the screen, lit as far as it can be heard, with a little meter. */
    private fun title(p: Pixels, d: Int, left: Int, wide: Int) {
        val deck = board.mixer.decks[d]
        val name = deck.track?.title ?: return
        if (titles.size > 40) titles.clear()
        val s = titles.getOrPut(name) { write(name).grown(3) }
        val loud = heard(d)
        val c = Pixels.mix(0xFF6A5FC9.toInt(), if (party.pulse > .6 && loud > .3f) -1 else BRIGHT[d], .25f + .75f * loud)
        for (i in 0..4) { // the meter, on the outside
            val lit = deck.level * loud > i * .17f + .03f
            val x = if (d == 0) left + 4 + i * 7 else left + wide - 9 - i * 7
            p.fill(x, HEAD + 22 - i * 4, 5, 4 + i * 4, if (lit) (if (i == 4) -1 else BRIGHT[d]) else 0xFF2D2466.toInt())
        }
        val room = wide / 2 - 44 - 48
        val from = if (d == 0) left + 44 else p.w / 2 + 48
        val x = if (s.w <= room) (if (d == 0) from else from + room - s.w) else from + room - ((now / 12) % (s.w + room)).toInt()
        val y = HEAD + 4
        val glow = if (d == 0) 0xFFFF2F9A.toInt() else 0xFF2F7FFF.toInt()
        if (loud > .05f) for (row in 0 until s.h) for (col in 0 until s.w) if (s.px[row * s.w + col] < 0 && x + col in from until from + room)
            for ((dx, dy) in AROUND) { val i = (y + row + dy) * p.w + x + col + dx; if (p.px[i] != c) p.lay(i, glow, (50 * loud).toInt()) }
        for (row in 0 until s.h) for (col in 0 until s.w) if (s.px[row * s.w + col] < 0 && x + col in from until from + room) p.px[(y + row) * p.w + x + col] = c
    }

    /** A tower of speakers. The cones jump with the bass, and for a finger. */
    private fun speaker(p: Pixels, side: Int) {
        val x = if (side == 0) 8 else p.w - SPEAKER
        val w = SPEAKER - 8
        val kick = max((party.pulse * party.strength).toFloat(), 1 - (now - thump[side]) / 350f).coerceIn(0f, 1f)
        for (i in 0..1) {
            val h = (floor - 30) / 2
            val y = 42 + i * (h + 2)
            val cx = x + w / 2; val cy = y + h / 2 + if (i == 0) 8 else 0
            val r = (if (i == 0) h / 2 - 15 else h / 2 - 7) + (3 * kick).roundToInt()
            p.disc(cx, cy, r + 2, Pixels.INK)
            p.disc(cx, cy, r + 1, if (kick > .5f) BRIGHT[side] else DEEP[side])
            p.disc(cx, cy, r - 2, 0xFF1D143F.toInt())
            for (g in 1..2) { p.disc(cx, cy, r - 1 - g * 5, 0xFF3A2F78.toInt()); p.disc(cx, cy, r - 2 - g * 5, if (g == 1) 0xFF241A4D.toInt() else 0xFF2D2263.toInt()) }
            val cap = 6 + (3 * kick).roundToInt()
            p.disc(cx, cy, cap, if (kick > .5f) -1 else BRIGHT[side]); p.disc(cx + 1, cy + 1, cap - 2, DEEP[side]); p.fill(cx - 3, cy - 4, 3, 2, -1)
        }
    }

    /** The moving heads under the roof, and what they throw over the crowd. */
    private fun lights(p: Pixels) {
        val on = party.lead != null
        rim = if (on) (50 + 130 * party.pulse * (.4 + .6 * party.strength)).toInt() else 40
        rimColour = if (party.fever) 0xFFFFB05A.toInt() else if (heard(0) >= heard(1)) 0xFFFF9FE0.toInt() else 0xFF9FE8FF.toInt()
        for (i in 0 until 6) {
            val x = p.w * (.07f + .172f * i)
            val lean = if (on) sin(party.beat * PI / 8 + i * 1.9 + spin * .5).toFloat() * .7f else 0f
            val c = Flair.LIGHTS[(i + (party.beat / 4).toInt()) % 4]
            val a = atan2(lean, 1f)
            val ex = (x + sin(a) * 15).toInt(); val ey = (14 + cos(a) * 15).toInt()
            if (on) p.beam(ex.toFloat(), lean, .085f, c, (.1 + .1 * party.strength + .12 * party.pulse * party.strength).toFloat(), p.h, ey)
            p.fill(x.toInt() - 4, 8, 9, 6, Pixels.INK)
            p.line(x.toInt(), 15, ex, ey, Pixels.INK, 13); p.line(x.toInt(), 15, ex, ey, 0xFF4A3FA8.toInt(), 11); p.line(x.toInt() - 2, 15, ex - 2, ey, 0xFF7A6FD9.toInt(), 3)
            p.disc(ex, ey, 6, Pixels.INK); p.disc(ex, ey, 5, if (on) c else 0xFF6A5FC9.toInt()); if (on) p.disc(ex, ey, 3, -1)
        }
    }

    /** Draws once what never moves: the roof, the wall, the frame of the screen, the boxes of the speakers, and which tile is where. */
    private fun build(w: Int, h: Int) {
        back = Pixels(w, h)
        tile = ByteArray(w * h)
        val b = back
        val night = intArrayOf(0xFF140D36.toInt(), 0xFF1D1348.toInt(), 0xFF2A1B5E.toInt(), 0xFF3F2580.toInt(), 0xFF6A2F9E.toInt())
        for (y in 0 until floor) {
            val at = y.toFloat() / floor * (night.size - 1)
            val i = at.toInt()
            for (x in 0 until w) b.px[y * w + x] = Pixels.mix(night[if (at - i > DITHER[y % 4 * 4 + x % 4] / 16f) i + 1 else i], Pixels.INK, if (x % 26 < 3) .5f else if (x % 26 < 8) .18f else 0f) // folds of a curtain
        }
        // the girder under the roof
        b.fill(0, 2, w, 11, Pixels.INK)
        for (x in 0 until w) for (y in 3..11) { val u = x % 18; if (y < 5 || y > 9) b.dot(x, y, if (y == 3 || y == 10) 0xFF8F86FF.toInt() else 0xFF5A4FB8.toInt()) else if (abs(u - (y - 5) * 2 - 1) < 2 || abs(u - 17 + (y - 5) * 2) < 2) b.dot(x, y, 0xFF5A4FB8.toInt()) }
        // the big screen in its frame, every lamp of it off
        val left = WALL
        val wide = w - 2 * left
        b.panel(Box(left - 7, HEAD - 5, wide + 14, floor - 4 - HEAD + 2), 0xFF4A3FA8.toInt())
        b.fill(left - 6, HEAD - 4, wide + 12, 1, 0xFF8F86FF.toInt())
        b.fill(left - 3, HEAD - 1, wide + 6, floor - 8 - HEAD, Pixels.INK)
        b.fill(left - 2, HEAD, wide + 4, 27, 0xFF160F3A.toInt())
        val top = HEAD + 30
        b.fill(left - 2, top - 2, wide + 4, floor - 9 - top, 0xFF120B30.toInt())
        for (y in top until floor - 15 step 4) for (x in left until left + wide - 3 step 4) b.fill(x, y, 3, 3, OFF)
        for (x in left until left + wide step 46) b.fill(x, floor - 6, 2, 3, 0xFF8F86FF.toInt()) // screws
        // the speakers' boxes, standing on the floor
        for (side in 0..1) for (i in 0..1) {
            val x = if (side == 0) 8 else w - SPEAKER
            val sw = SPEAKER - 8
            val sh = (floor - 30) / 2
            val y = 42 + i * (sh + 2)
            b.panel(Box(x, y, sw, sh + 1), 0xFF35339F.toInt())
            b.fill(x + 1, y + 1, sw - 2, 2, 0xFF7A6FD9.toInt()); b.fill(x + 1, y + 3, 2, sh - 4, 0xFF4F48BC.toInt()); b.fill(x + sw - 4, y + 3, 3, sh - 3, 0xFF2A2880.toInt()); b.fill(x + 1, y + sh - 3, sw - 2, 3, 0xFF2A2880.toInt())
            for ((cx, cy) in listOf(5 to 6, sw - 8 to 6, 5 to sh - 8, sw - 8 to sh - 8)) { b.fill(x + cx, y + cy, 3, 3, Pixels.INK); b.dot(x + cx + 1, y + cy + 1, 0xFF8F86FF.toInt()) }
            if (i == 0) { b.panel(Box(x + sw / 2 - 15, y + 6, 30, 9), 0xFF1D143F.toInt()); for (k in 0..6) b.fill(x + sw / 2 - 12 + k * 4, y + 8, 2, 5, 0xFF6A5FC9.toInt()) }
        }
        // the floor: tiles that shrink towards the back, with a lit edge and a dark one
        for (y in floor until h) {
            val near = (y - floor + 100f) / 100f
            val deep = 13 * (1 - 1 / near)
            val row = deep.toInt()
            val size = near * 24f
            val across = (deep - row) * size
            for (x in 0 until w) {
                val fx = (x - w / 2) / size + 100
                val u = (fx - fx.toInt()) * size
                tile[y * w + x] = when { u < 1.6f || across < 1.2f -> 12; u < 3.4f || across < 2.6f -> (6 + (row * 7 + fx.toInt() % 50 * 3) % 6).toByte(); else -> ((row * 7 + fx.toInt() % 50 * 3) % 6).toByte() }
            }
        }
    }

    private fun floorLights(p: Pixels) {
        val step = if (party.lead == null) 0 else Math.floorMod(floor(party.beat).toLong(), 600L).toInt()
        val light = (.25 + .5 * party.strength * (.4 + .6 * party.pulse)).toFloat()
        val glow = (if (party.lead == null) .1 else .16 + .2 * party.pulse * party.strength).toFloat()
        val bands = 8
        // twelve tile colours and the gap, for eight depths: the back of the floor mirrors the big screen
        for (n in 0 until bands) {
            val mirror = glow * (1 - n / 5f).coerceAtLeast(0f)
            for (i in 0 until 6) {
                val c = Pixels.mix(Pixels.mix(0xFF2A1B6E.toInt(), FLOOR[(i + step) % FLOOR.size], if ((i + step) % 2 == 0) light else light * .4f), 0xFFE8A8FF.toInt(), mirror)
                shades[n * 13 + i] = c
                shades[n * 13 + 6 + i] = Pixels.mix(c, -1, .18f)
            }
            shades[n * 13 + 12] = Pixels.mix(0xFF170E3E.toInt(), 0xFFE8A8FF.toInt(), mirror * .5f)
        }
        for (y in floor until p.h) {
            val band = min(bands - 1, (y - floor) / 12) * 13
            for (i in y * p.w until (y + 1) * p.w) p.px[i] = shades[band + tile[i]]
        }
        p.fill(0, floor - 3, p.w, 3, Pixels.mix(0xFF8A3CB0.toInt(), -1, glow)); p.fill(0, floor, p.w, 1, Pixels.INK)
    }
    private val shades = IntArray(8 * 13)

    private fun ball(p: Pixels) {
        val cx = p.w / 2
        val cy = BALL
        val r = 31
        p.fill(cx - 1, 0, 3, cy - r, 0xFFB9A2FF.toInt()); p.fill(cx - 5, cy - r - 4, 11, 5, Pixels.INK); p.fill(cx - 4, cy - r - 3, 9, 3, 0xFF8F86FF.toInt())
        if (party.lead != null || abs(spinning) > 1) { // the spots it throws around the room; the faster, the more
            val many = 26 + min(50, (abs(spinning) * 5).toInt())
            for (i in 0 until many) {
                val a = spin * .6 + i * 2.4
                val far = 70 + (i * 61) % 420
                val x = cx + (cos(a) * far * 1.3).toInt(); val y = cy + (sin(a) * far * .6).toInt()
                val c = if (i % 3 == 0) 0xFFB9A2FF.toInt() else if (i % 3 == 1) 0xFFFF9FE0.toInt() else 0xFF9FE8FF.toInt()
                for (dy in -2..2) if (y + dy in 0 until p.h) for (dx in -4 + abs(dy)..4 - abs(dy)) if (x + dx in 0 until p.w) p.lay((y + dy) * p.w + x + dx, c, 120)
            }
        }
        if (abs(spinning) > 3) for (i in 0 until 10) { // thrown rays when somebody gives it a good spin
            val a = spin * .8 + i * 2 * PI / 10
            val c = Flair.LIGHTS[i % 4]
            val strong = min(90, (abs(spinning) * 7).toInt())
            for (t in r + 4 until 520) { val x = cx + (cos(a) * t).toInt(); val y = cy + (sin(a) * t).toInt(); if (x in 0 until p.w - 3 && y in 0 until p.h) for (dx in 0..2) p.lay(y * p.w + x + dx, c, strong * (560 - t) / 560) }
        }
        p.disc(cx, cy, r + 1, Pixels.INK)
        for (dy in -r..r) {
            val half = sqrt((r * r - dy * dy).toDouble())
            val row = Math.floorDiv(dy + r, 7)
            for (dx in -half.toInt()..half.toInt()) {
                val a = asin((dx / (half + .5)).coerceIn(-1.0, 1.0)) - spin
                val u = a / .3
                val col = floor(u).toInt()
                val shine = Math.floorMod(col * 31 + row * 17, 9)
                val c = when { (dy + r) % 7 == 0 || (u - col) * .3 * half < 1.2 -> 0xFF4A3FA8.toInt(); shine == 0 -> -1; shine < 3 -> 0xFF8BEBFF.toInt(); shine < 6 -> 0xFFFFB0DC.toInt(); else -> 0xFFB9A2FF.toInt() }
                // round: light from above on the left, dark below on the right
                val side = (dx + dy).toFloat() / r
                p.dot(cx + dx, cy + dy, if (side > .5f) Pixels.mix(c, 0xFF4A2F9A.toInt(), min(.55f, side - .4f)) else if (side < -.7f) Pixels.mix(c, -1, .35f) else c)
            }
        }
        val glint = (party.beat * 2 - floor(party.beat * 2)).let { if (party.lead != null && it < .5) 7 - (it * 10).toInt() else 0 }
        if (glint > 0) { p.fill(cx - 13 - glint, cy - 12, 2 * glint + 1, 1, -1); p.fill(cx - 13, cy - 12 - glint, 1, 2 * glint + 1, -1); p.fill(cx - 14, cy - 13, 3, 3, -1) }
    }

    private companion object {
        /** How many people there are to draw, and the size of one of their pictures. */
        const val KINDS = 24
        const val WIDE = 96
        const val TALL = 156
        /** How much taller than the rest each of them is. */
        val TALLER = intArrayOf(-4, 6, 0, -5, 2, -8, 5, 8, -7, 2, -2, 8, -4, -3, 4, 0, 4, 1, 5, -5, 3, -10, 6, -9)
        /** The row their feet stand on. */
        const val FEET = 148
        const val SPEAKER = 84
        const val WALL = SPEAKER + 16
        /** Top of the big screen, and the middle of the ball. */
        const val HEAD = 47
        const val BALL = 56
        /** How long half a change of pose takes. */
        const val STEP = 34L
        const val RING = 13000L
        const val FALL = 900f
        const val NIGHT = 0xFF0E0828.toInt()
        const val DIM = 0xFF3A2F78.toInt()
        const val OFF = 0xFF1E1546.toInt()
        /** Added to a pose to have it the other way round. */
        const val M = 100
        val BRIGHT = intArrayOf(0xFFFF8FCB.toInt(), 0xFF7CE4FF.toInt())
        val DEEP = intArrayOf(0xFFD63A92.toInt(), 0xFF2A7FE0.toInt())
        val PANELS = listOf(0xFFFF4FA8.toInt() to 0xFFC2276F.toInt(), 0xFF8A5CF0.toInt() to 0xFF5A2EC8.toInt(), 0xFF2F9CF5.toInt() to 0xFF2F5FD0.toInt())
        val BALLOONS = intArrayOf(0xFFFF5FB4.toInt(), 0xFF35C9F5.toInt(), 0xFFFFE36E.toInt(), 0xFFB9A2FF.toInt(), 0xFF6FE0B0.toInt(), 0xFFFF7A5C.toInt())
        val LASERS = intArrayOf(0xFF7CFFB8.toInt(), 0xFFFF7CC6.toInt(), 0xFF8BEBFF.toInt())
        val FLOOR = intArrayOf(0xFFFF4FA8.toInt(), 0xFF2FA4F5.toInt(), 0xFF8A5CF0.toInt(), 0xFF35C9F5.toInt(), 0xFFFF7CC6.toInt(), 0xFF5A4BE0.toInt())
        val AROUND = listOf(-2 to 0, 2 to 0, 0 to -2, 0 to 2)
        /** A beat to a step. Six easy ones, six for a song that gets going, and the rest for a strong one. */
        val DANCES = listOf(
            intArrayOf(1, 0, 1, 0), intArrayOf(2, 0, 3, 0), intArrayOf(12, 0, M + 12, 0), intArrayOf(0, 8, 1, 8), intArrayOf(2, 2, 3, 3), intArrayOf(8, 2, 8, 3),
            intArrayOf(6, 0, M + 6, 0), intArrayOf(7, 1, M + 7, 1), intArrayOf(0, 9, 11, M + 9), intArrayOf(15, 0, M + 15, 0), intArrayOf(16, 1, M + 16, 1), intArrayOf(12, 6, M + 12, M + 6),
            intArrayOf(4, 1, 4, 1), intArrayOf(5, 1, 5, 1), intArrayOf(10, 0, 10, 0), intArrayOf(9, 1, M + 9, 1), intArrayOf(6, 7, M + 6, M + 7), intArrayOf(8, 4, 8, 5), intArrayOf(15, M + 15, 15, M + 15), intArrayOf(16, 10, 16, 5),
        )
        /** Half a beat to a step, for the one in the circle. */
        val SOLO = intArrayOf(9, 11, M + 9, 0, 6, 1, M + 6, 1, 15, M + 15, 15, M + 15, 14, 1, 14, 1, 16, 10, M + 16, 10, 7, M + 7, 13, 13)
        val EMOTES = listOf(
            listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."),
            listOf("...#...", "...#...", "#######", ".#####.", ".##.##.", "##...##"),
            listOf("..#####", "..#...#", "..#...#", "..#...#", "###.###", "###.###"),
            listOf("..###..", "..###..", "..###..", "...#...", ".......", "...#..."),
        ).map { rows -> Pixels(7, rows.size, IntArray(7 * rows.size) { if (rows[it / 7][it % 7] == '#') -1 else 0 }) }
        val SMALL = EMOTES.map { it.grown(2) }
        val LARGE = EMOTES.map { it.grown(3) }
        val EMOTE_INKS = intArrayOf(0xFFFF5FB4.toInt(), 0xFFFFE36E.toInt(), 0xFF8BEBFF.toInt(), -1)
        val DITHER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    }
}
