package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** What makes the person at the decks feel cool: stage lights, sparks under the fingers, bursts and words. Looks only. */
class Flair(private val board: Board, private val party: Party) {
    private val sparks = Sparks(260)
    private val fire = Fire(120, 16)
    private var last = -1L
    private var seenMoment = Long.MIN_VALUE
    private var seenDrop = Long.MIN_VALUE / 2
    private var seenShout = 0L
    private var ringAt = Long.MIN_VALUE / 2
    private var ringDeck = -1
    private var seenSlam = Long.MIN_VALUE / 2
    private var slamRing = Long.MIN_VALUE / 2
    private class Trail { val x = FloatArray(14); val y = FloatArray(14); var n = 0 }
    private val trails = List(2) { Trail() }

    /** Stage lights behind the DJ. */
    fun under(stage: Pixels, millis: Long) {
        if (party.heat > .02f) {
            stage.tint(0xFFFF5A3C.toInt(), (70 * party.heat).toInt())
            fire.burn(millis, party.heat * (.7f + .3f * party.pulse.toFloat()))
            fire.standing(stage, board.layout.waves[0].y * Art.FINE - 2, 4, Fire.PINK)
        }
        if (party.lamp > 0) stage.tint(party.lampColour, (80 * party.lamp).toInt())
        if (party.lead == null) return
        val lights = if (party.hype > .4 || board.mixer.decks.all { it.playing }) 4 else 2
        val strength = (.1 + .1 * party.strength + .13 * party.pulse * party.strength + .08 * party.hype).toFloat()
        for (i in 0 until lights) {
            val x = stage.w * (if (lights == 2) .22f + .56f * i else .08f + .28f * i)
            val swing = sin(party.beat * PI / 8 + i * 1.7).toFloat() * .5f + (if (x < stage.w / 2) .25f else -.25f)
            stage.beam(x, swing, .11f, LIGHTS[(i + (party.beat / 8).toInt()) % LIGHTS.size], strength, min(stage.h, 420))
        }
    }

    /** Everything over the decks. */
    fun over(p: Pixels, l: Layout, millis: Long) {
        val dt = if (last < 0) 0f else ((millis - last) / 1000f).coerceIn(0f, .1f)
        last = millis
        suspense(p, l, millis)
        rims(p, l)
        fingers(p, l)
        moments(l, millis)

        // a ring of light that runs out from a record
        val age = (millis - ringAt) / 420f
        if (age in 0f..1f && ringDeck >= 0) l.box(Kind.PLATTER, ringDeck).let { b ->
            circle(p, b.cx, b.cy, (b.w / 2 + 30 * age).roundToInt(), if (age < .5f) -1 else GLOW[ringDeck], if (age < .35f) 3 else 1)
        }
        sparks.draw(p, dt, millis)
        words(p, l, millis)
    }

    /** DROP: the room darkens while it is held and everything is drawn to the button; one flash when it lets go. */
    private fun suspense(p: Pixels, l: Layout, millis: Long) {
        val dark = if (party.hush) 185 else (130 * party.climb).toInt()
        if (dark > 0) p.tint(NIGHT, dark)
        val after = millis - party.slammedAt
        if (after in 0..260) p.tint(FLASH, (100 * (1 - after / 260f)).toInt())
        val b = l.box(Kind.DROP)
        if (party.climb > 0) repeat(1 + (5 * party.climb).toInt()) {
            val a = sparks.chance() * 6.283f
            val far = 90f + 90 * sparks.chance()
            val x = cos(a) * far
            val y = sin(a) * far
            sparks.throwOne(b.cx + x, b.cy + y, -x * 2.2f, -y * 2.2f, .42f, LIGHTS[(sparks.chance() * 4).toInt()], 2, 0f)
        }
        if (party.slammedAt != seenSlam) {
            seenSlam = party.slammedAt
            if (after < 1000) { sparks.burst(b.cx.toFloat(), b.cy.toFloat(), 70, 320f, LIGHTS, 3, 60f, 1.1f); slamRing = millis }
        }
        for (i in 0..2) {
            val age = (millis - slamRing - i * 90) / 600f
            if (age in 0f..1f) circle(p, b.cx, b.cy, (20 + 260 * age).roundToInt(), LIGHTS[i], if (age < .4f) 4 else 2)
        }
    }

    /** Room lights: a frame of light round the whole screen, in the margin where there are no controls. */
    fun lamps(p: Pixels) {
        val k = party.lamp
        if (k < .05f) return
        for (i in 0 until 4) {
            val c = if (i == 0) Pixels.mix(party.lampColour, -1, .5f) else party.lampColour
            if (k * 1.5f < i / 4f) break
            p.fill(i, i, p.w - 2 * i, 1, c); p.fill(i, p.h - 1 - i, p.w - 2 * i, 1, c)
            p.fill(i, i, 1, p.h - 2 * i, c); p.fill(p.w - 1 - i, i, 1, p.h - 2 * i, c)
        }
    }

    /** The dark over the scene behind, to go with the decks. */
    fun dim(stage: Pixels) {
        val dark = if (party.hush) 185 else (130 * party.climb).toInt()
        if (dark > 0) stage.tint(NIGHT, dark)
    }

    /** The platters' edges light up on the beat, more the better it is going. */
    private fun rims(p: Pixels, l: Layout) {
        for (d in 0..1) {
            val deck = board.mixer.decks[d]
            if (!deck.playing || deck.track == null || board.list == d) continue
            val b = l.box(Kind.PLATTER, d)
            val beat = deck.beat()
            val glow = (1 - (beat - Math.floor(beat)) * 2.2).coerceAtLeast(0.0)
            if (glow > .1) circle(p, b.cx, b.cy, b.w / 2 + 1, if (glow > .6) -1 else GLOW[d], if (party.hype > .4) 2 else 1)
            if (party.hype > .7) for (i in 0..2) { // a little comet runs round the edge when she is on fire
                val a = beat * PI / 2 - i * .12
                p.fill(b.cx + (cos(a) * (b.w / 2 + 3)).roundToInt() - 1, b.cy + (sin(a) * (b.w / 2 + 3)).roundToInt() - 1, 4 - i, 4 - i, if (i == 0) -1 else GLOW[d])
            }
        }
    }

    private fun fingers(p: Pixels, l: Layout) {
        val seen = BooleanArray(2)
        for (f in board.fingers) when (f.kind) {
            Kind.PLATTER -> {
                val t = trails[f.deck]
                seen[f.deck] = true
                val moved = if (t.n == 0) 0f else abs(f.x - t.x[0]) + abs(f.y - t.y[0])
                for (i in t.x.lastIndex downTo 1) { t.x[i] = t.x[i - 1]; t.y[i] = t.y[i - 1] }
                t.x[0] = f.x; t.y[0] = f.y; t.n = min(t.n + 1, t.x.size)
                // the trail of light, thick at the finger, joined up so that fast turns stay a curve
                for (i in 0 until t.n - 1) {
                    val w = (t.x.size - i) / 2
                    if (w > 0) p.line(t.x[i].toInt(), t.y[i].toInt(), t.x[i + 1].toInt(), t.y[i + 1].toInt(), if (i < 3) -1 else GLOW[f.deck], w)
                }
                if (moved > 2) repeat(min(6, 2 + (moved / 4).toInt())) {
                    val dx = f.x - t.x[1]; val dy = f.y - t.y[1]
                    sparks.throwOne(f.x, f.y, -dx * 5 + (sparks.chance() - .5f) * 70, -dy * 5 + (sparks.chance() - .5f) * 70, .45f + .4f * sparks.chance(), SPARK[f.deck][(sparks.chance() * 3).toInt()], 3, 120f)
                }
            }
            Kind.CROSSFADER -> l.box(Kind.CROSSFADER).let { b ->
                val x = b.x + Board.CAP / 2f + (b.w - Board.CAP) * board.mixer.crossfader
                if (sparks.chance() < .5f) sparks.throwOne(x, b.y + 2f, (sparks.chance() - .5f) * 50, -40 * sparks.chance(), .4f, SPARK[if (board.mixer.crossfader < .5f) 0 else 1][1], 2, 60f)
            }
            Kind.PAD -> if (board.mixer.decks[f.deck].playing && sparks.chance() < .25f + board.mixer.decks[f.deck].pad.y * .5f)
                sparks.throwOne(f.x, f.y, (sparks.chance() - .5f) * 90, -30 - 60 * sparks.chance(), .5f, SPARK[f.deck][(sparks.chance() * 3).toInt()], 2, 90f)
            else -> {}
        }
        for (d in 0..1) if (!seen[d]) trails[d].n = 0
    }

    private fun moments(l: Layout, millis: Long) {
        if (board.momentAt != seenMoment) {
            seenMoment = board.momentAt
            val d = board.momentDeck
            if (d >= 0) when (board.moment) {
                Board.Moment.PLAY, Board.Moment.CUE -> { ringAt = millis; ringDeck = d; l.box(Kind.PLATTER, d).let { sparks.burst(it.cx.toFloat(), it.cy.toFloat(), 26, 130f, SPARK[d]) } }
                Board.Moment.LOOP, Board.Moment.SPOT -> l.box(if (board.moment == Board.Moment.LOOP) Kind.LOOP else Kind.CUE, d).let { sparks.burst(it.cx.toFloat(), it.cy.toFloat(), 18, 90f, SPARK[d]) }
                else -> {}
            }
            if (board.moment == Board.Moment.KEPT) sparks.confetti(l.w, 60, LIGHTS, 110f)
        }
        if (party.droppedAt != seenDrop) {
            seenDrop = party.droppedAt
            sparks.confetti(l.w, 90, LIGHTS, 120f)
            for (d in 0..1) if (board.mixer.decks[d].playing) l.box(Kind.PLATTER, d).let { sparks.burst(it.cx.toFloat(), it.cy.toFloat(), 30, 170f, SPARK[d]) }
        }
        val shout = party.shout
        if (shout != null && shout.at != seenShout) {
            seenShout = shout.at
            if (shout.deck < 0 && shout.text == "LEGEND!") sparks.confetti(l.w, 120, LIGHTS, 130f)
        }
    }

    /** Big letters that pop in, over the record they are about or across the waves. */
    private fun words(p: Pixels, l: Layout, millis: Long) {
        val shout = party.shout ?: return
        val age = millis - shout.at
        if (age !in 0..1100) return
        val size = if (age < 70) 4 else 3
        val b = if (shout.deck >= 0) l.box(Kind.PLATTER, shout.deck) else Box(0, l.waves[0].y, l.w, l.waves[1].bottom - l.waves[0].y)
        val fit = min(size, (if (shout.deck >= 0) l.bodies[shout.deck].w else l.w) / (shout.text.length * 6)).coerceAtLeast(1)
        val x = b.cx
        val y = b.cy - 7 * fit / 2 - if (age > 800) ((age - 800) / 25).toInt() else 0
        for (dx in -2..2) for (dy in -2..3) if (abs(dx) == 2 || dy == -2 || dy >= 2) p.centred(shout.text, x + dx, y + dy, Pixels.INK, fit)
        p.centred(shout.text, x, y + 1, 0xFFFF4FA8.toInt(), fit)
        p.centred(shout.text, x, y, if (age < 90 || age / 130 % 2 == 0L) -1 else 0xFFFFE36E.toInt(), fit)
    }

    private fun circle(p: Pixels, cx: Int, cy: Int, r: Int, c: Int, thick: Int) {
        val n = (r * 6.3f).toInt()
        for (i in 0 until n) { val a = i * 2 * PI / n; p.fill(cx + (cos(a) * r).roundToInt() - thick / 2, cy + (sin(a) * r).roundToInt() - thick / 2, thick, thick, c) }
    }

    companion object {
        const val FLASH = 0xFFE0C8FF.toInt()
        private const val NIGHT = 0xFF0E0828.toInt()
        val LIGHTS = intArrayOf(0xFFFF7CC6.toInt(), 0xFF8BEBFF.toInt(), 0xFFB9A2FF.toInt(), 0xFFFFE36E.toInt())
        private val GLOW = intArrayOf(0xFFFFB0DC.toInt(), 0xFF8BEBFF.toInt())
        private val SPARK = listOf(intArrayOf(0xFFFF4FA8.toInt(), 0xFFFFB0DC.toInt(), 0xFFFFE36E.toInt()), intArrayOf(0xFF2FA4F5.toInt(), 0xFF8BEBFF.toInt(), 0xFFFFE36E.toInt()))
    }
}
