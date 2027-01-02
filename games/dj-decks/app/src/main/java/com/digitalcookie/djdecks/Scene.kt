package com.digitalcookie.djdecks

import com.digitalcookie.djdecks.Art.Companion.FINE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** The drawn pictures, loaded by name. The scene behind the decks is [FINE] times as fine as the rest. */
class Art(load: (String) -> Pixels) {
    val sky = load("sky")
    val clouds = load("clouds")
    val city = load("city")
    val back = load("dj-back")
    val body = load("dj-body")
    val face = load("dj-face")
    val eyes = rows(load("dj-eyes"), Eyes.entries.size)
    val mouths = rows(load("dj-mouths"), Mouth.entries.size)
    val hair = load("dj-hair")
    val antenna = load("dj-antenna")
    val blush = load("dj-blush")
    val armEar = load("dj-arm-ear")
    val signs = load("signs").let { s -> List(s.w / s.h) { s.part(it * s.h, 0, s.h, s.h) } }
    val labels = load("labels").let { s -> List(s.w / s.h) { s.part(it * s.h, 0, s.h, s.h) } }

    private fun rows(s: Pixels, n: Int) = List(n) { s.part(0, it * s.h / n, s.w, s.h / n) }

    companion object { const val FINE = 2 }
}

/**
 * Draws the board into two small pictures: [stage], the fine one with the DJ, and over it the decks
 * and panels, see-through where the stage shows. What never moves is drawn once per layout.
 */
class Scene(private val board: Board, private val art: Art, private val write: (String) -> Pixels) {
    var stage = Pixels(1, 1)
        private set
    private var backdrop = Pixels(1, 1)
    private var cloudsAt = -1L
    private var still: Pixels? = null
    private var drawnFor: Layout? = null
    val party = Party(board)
    private val dj = Dj(board, party, art)
    private val flair = Flair(board, party)
    private val fires = List(2) { Fire(72, 12) }
    private val titles = HashMap<String, Pixels>()

    fun draw(out: Pixels, millis: Long) {
        val l = board.layout
        if (drawnFor !== l) {
            still = Pixels(l.w, l.h).also { drawStill(it, l) }
            stage = Pixels(l.show.w * FINE, l.show.h * FINE)
            backdrop = Pixels(stage.w, stage.h)
            cloudsAt = -1
            drawnFor = l
        }
        if (titles.size > 200) titles.clear()
        party.update(millis)
        dj.move(millis)
        drawStage(l, millis)
        still!!.px.copyInto(out.px)
        for (d in 0..1) {
            drawInfo(out, l, d, millis)
            drawWave(out, l.waves[d], d)
            if (board.list == d) drawList(out, l, d) else drawDeck(out, l, d, millis)
        }
        val top = l.waves[0].y
        out.fill(l.w / 2 - 1, top - 3, 2, l.waves[1].bottom - top + 6, WHITE)
        out.fill(l.w / 2 - 3, top - 5, 6, 2, WHITE)
        out.fill(l.w / 2 - 2, top - 3, 4, 1, WHITE)
        drawMixer(out, l, millis)
        flair.over(out, l, millis)
        drawDrop(out, l, millis)
        flair.lamps(out)
    }

    /** Sky, drifting clouds, city, the DJ, and the notes that rise while a song plays. */
    private fun drawStage(l: Layout, millis: Long) {
        val s = stage
        val drift = millis / 260
        if (drift != cloudsAt) {
            cloudsAt = drift
            val x = (s.w - art.sky.w) / 2
            backdrop.px.fill(art.sky.px[0])
            backdrop.draw(art.sky, x, s.h - art.sky.h)
            val shift = (drift % art.clouds.w).toInt()
            val cloudY = s.h - art.sky.h
            backdrop.draw(art.clouds, x - shift, cloudY)
            backdrop.draw(art.clouds, x - shift + art.clouds.w, cloudY)
            backdrop.draw(art.city, x, s.h - art.city.h)
        }
        backdrop.px.copyInto(s.px)

        flair.under(s, millis)
        val x = (s.w - art.body.w) / 2
        val y = max(-2, l.waves[0].y * FINE - art.body.h + 8)
        // the whole stage jolts when the drop lands
        val jolt = (millis - party.slammedAt).let { if (it in 0..300) (5 * (1 - it / 300f) * sin(it / 18f)).roundToInt() else 0 }
        dj.show(s, x + jolt, y)
        flair.dim(s)
        cutIn(s, l, millis)
        val beat = party.beat
        val part = party.part
        if (party.lead != null) for (back in 0..3) {
            val n = Math.floor(beat).toLong() - back
            val age = (back + part) / 4
            val side = if (Math.floorMod(n, 2L) == 0L) -1 else 1
            val nx = s.w / 2 + side * (136 + 30 * age + 6 * sin(age * 9 + n)).roundToInt()
            note(s, nx, y + 130 - (110 * age).roundToInt(), NOTES[Math.floorMod(n, 3L).toInt()], Math.floorMod(n, 4L) < 2)
        }
    }

    private val closeUps = HashMap<Eyes, Pixels>()

    /** A strip of manga across the stage: her eyes, close, with the world rushing by. Behind every button. */
    private fun cutIn(s: Pixels, l: Layout, millis: Long) {
        val age = millis - party.cutAt
        if (age !in 0..CUT) return
        val face = closeUps.getOrPut(party.cutEyes) {
            val whole = Pixels(art.face.w, art.face.h)
            for (p in listOf(art.back, art.face)) whole.draw(p, 0, 0)
            whole.draw(art.eyes[party.cutEyes.ordinal], 68, 92)
            whole.draw(art.hair, 0, 0)
            Pixels(176 * 2, 52 * 2).also { big -> for (y in 0 until big.h) for (x in 0 until big.w) big.px[y * big.w + x] = whole.px[(y / 2 + 99) * whole.w + x / 2 + 40] }
        }
        val bottom = l.waves[0].y * FINE - 4
        val top = max(l.info[0].bottom * FINE - 2, bottom - face.h)
        val open = min(1f, min(age / 80f, (CUT - age) / 110f))
        val half = ((bottom - top) / 2 * open).toInt()
        val mid = (top + bottom) / 2
        if (half < 2) return
        for (y in mid - half until mid + half) for (x in 0 until s.w) {
            val at = (y - top).toFloat() / (bottom - top)
            s.px[y * s.w + x] = if (at + (x * 7 + y * 13) % 5 * .04f > .55f) 0xFF7A1FA8.toInt() else 0xFFC22E9A.toInt()
        }
        for (i in 0 until 26) { // speed lines
            val y = mid - half + 3 + (i * 37) % max(1, 2 * half - 6)
            val long = 60 + (i * 53) % 140
            val x = s.w - ((millis * (3 + i % 4) / 2 + i * 211) % (s.w + long)).toInt()
            s.fill(x, y, long, 1 + i % 2, if (i % 3 == 0) WHITE else if (i % 3 == 1) 0xFFFFB0DC.toInt() else 0xFF8BEBFF.toInt())
        }
        // she comes in fast, then hardly moves
        val slide = (-260 * exp(-age / 55f) + age / 45f).roundToInt()
        s.draw(face, (s.w - face.w) / 2 + slide, mid - face.h / 2, Box(0, mid - half, s.w, 2 * half))
        for ((y, c, h) in listOf(Triple(mid - half - 4, Pixels.INK, 4), Triple(mid + half, Pixels.INK, 4), Triple(mid - half, WHITE, 2), Triple(mid + half - 2, WHITE, 2))) s.fill(0, y, s.w, h, c)
    }

    private fun note(s: Pixels, x: Int, y: Int, c: Int, pair: Boolean) {
        for ((grow, colour) in listOf(1 to Pixels.INK, 0 to c)) {
            fun part(px: Int, py: Int, w: Int, h: Int) = s.fill(x + px - grow, y + py - grow, w + 2 * grow, h + 2 * grow, colour)
            part(0, 12, 6, 4); part(1, 11, 4, 6); part(4, 0, 2, 14)
            if (pair) { part(10, 10, 6, 4); part(11, 9, 4, 6); part(14, -2, 2, 14); part(4, -2, 12, 3) } else { part(6, 1, 3, 3); part(8, 3, 2, 4) }
        }
    }

    private fun drawStill(p: Pixels, l: Layout) {
        p.fill(0, l.show.bottom, l.w, l.h - l.show.bottom, Pixels.INK)
        for (d in 0..1) {
            val body = l.bodies[d]
            p.panel(body, BODY[d])
            p.fill(body.x + 1, body.y + 1, body.w - 2, 2, SHINE[d])
            p.fill(body.x + 1, body.bottom - 3, body.w - 2, 2, SHADE[d])
            // two glossy stripes across the corner
            for (i in 0 until 46) {
                p.fill(body.right - 62 + i, body.y + 48 - i, 9, 1, SHINE[d])
                p.fill(body.right - 46 + i, body.y + 48 - i, 3, 1, SHINE[d])
            }
            drawPlatter(p, l.box(Kind.PLATTER, d), d)
            slot(p, l.box(Kind.PITCH, d), d)
        }
        val m = l.mixer
        p.panel(m, 0xFF4A3FC4.toInt())
        p.fill(m.x + 1, m.y + 1, m.w - 2, 2, 0xFF8F86FF.toInt())
        for (d in 0..1) {
            val knob = l.box(Kind.BASS, d)
            if (l.words) p.centred("BASS", knob.cx, knob.y - 10, WHITE)
            for (i in -4..4) {
                val a = i * .58
                p.fill(knob.cx + (sin(a) * (knob.w / 2 + 2)).roundToInt(), knob.cy - (cos(a) * (knob.w / 2 + 2)).roundToInt(), 2, 2, LIGHT[d])
            }
            val fader = l.box(Kind.VOLUME, d)
            if (l.words) p.centred("VOL", fader.cx, fader.y - 9, WHITE)
            p.fill(fader.cx - 2, fader.y + 4, 4, fader.h - 8, Pixels.INK)
            for (i in 0..4) p.fill(fader.cx - 9, fader.y + 6 + i * (fader.h - 13) / 4, 5, 1, LIGHT[d])
        }
        if (!l.words) "BASS".forEachIndexed { i, c -> p.centred(c.toString(), m.cx, l.box(Kind.BASS).y - 1 + i * 8, WHITE) }
        val x = l.box(Kind.CROSSFADER)
        p.panel(x, 0xFF35339F.toInt())
        p.fill(x.x + 5, x.cy - 1, x.w - 10, 3, Pixels.INK)
        for (i in 0..4) p.fill(x.x + 7 + i * (x.w - 15) / 4, x.y + 4, 1, 3, if (i < 2) LIGHT[0] else if (i > 2) LIGHT[1] else WHITE)
    }

    private fun slot(p: Pixels, b: Box, d: Int) {
        p.panel(b, SHADE[d])
        if (b.h > b.w) {
            p.fill(b.cx - 1, b.y + 5, 3, b.h - 10, Pixels.INK)
            for (i in 0..8) p.fill(b.x + 3, b.y + 7 + i * (b.h - 14) / 8, if (i == 4) 5 else 3, 1, WHITE)
        } else {
            p.fill(b.x + 5, b.cy - 1, b.w - 10, 3, Pixels.INK)
            for (i in 0..8) p.fill(b.x + 7 + i * (b.w - 14) / 8, b.y + 3, 1, if (i == 4) 5 else 3, WHITE)
        }
    }

    private fun drawPlatter(p: Pixels, b: Box, d: Int) {
        val r = b.w / 2
        p.disc(b.cx + 2, b.cy + 3, r, SHADE[d])
        p.disc(b.cx, b.cy, r, Pixels.INK)
        p.disc(b.cx, b.cy, r - 1, 0xFFC9C4FA.toInt())
        p.disc(b.cx, b.cy, r - 5, Pixels.INK)
        val edge = r - 6
        for (dy in -edge..edge) for (dx in -edge..edge) {
            val at = sqrt((dx * dx + dy * dy).toFloat())
            if (at > edge) continue
            // flat light in two opposite wedges, the way cel-drawn vinyl shines
            val side = (dx * .83f + dy * .55f) / max(at, 1f)
            val lit = abs(side) > .955f
            val groove = at.toInt() % 6 == 0
            p.dot(b.cx + dx, b.cy + dy, when {
                lit -> if (groove) 0xFF6A5FC9.toInt() else 0xFF8B80EA.toInt()
                abs(side) > .88f -> if (groove) 0xFF2D2263.toInt() else 0xFF453A8C.toInt()
                else -> if (groove) 0xFF3A2F78.toInt() else 0xFF241A4D.toInt()
            })
        }
    }

    private fun drawInfo(p: Pixels, l: Layout, d: Int, millis: Long) {
        val deck = board.mixer.decks[d]
        val b = l.info[d]
        p.panel(b, 0xFF35339F.toInt())
        p.fill(b.x + 1, b.y + 1, b.w - 2, 2, LIGHT[d])
        val track = deck.track
        val title = board.busy[d] ?: track?.title ?: "NO SONG"
        val clip = Box(b.x + 4, b.y + 3, b.w - 8, 14)
        val words = titles.getOrPut(title) { write(title) }
        // a title too long for its place walks along and back, resting at both ends
        val over = max(0, words.w - clip.w)
        val walk = (millis / 60 % (2 * over + 80)).toInt()
        val shift = if (walk < 40 + over) (walk - 40).coerceIn(0, over) else (2 * over + 80 - walk).coerceIn(0, over)
        p.draw(words, clip.x - shift, b.y + 6, clip)
        val box = l.box(Kind.STRIP, d)
        if (track == null) return
        p.text("%.1f BPM".format(java.util.Locale.ROOT, track.bpm * deck.pitch), b.x + 4, b.y + 18, LIGHT[d])
        val percent = "%+.1f%%".format(java.util.Locale.ROOT, (deck.pitch - 1) * 100)
        if (b.w > 120) p.text(percent, b.right - 4 - percent.length * 6, b.y + 18, WHITE)
        p.fill(box, Pixels.INK)
        val done = (deck.needle / track.frames).coerceIn(0.0, 1.0)
        fun place(frame: Double) = box.x + (frame / track.frames * (box.w - 1)).roundToInt().coerceIn(0, box.w - 1)
        deck.loop?.let { p.fill(place(it.start), box.y, max(2, place(it.end) - place(it.start)), box.h, WAVE[d]) }
        for (x in 0 until box.w) {
            val i = (x.toLong() * track.full.size / box.w).toInt()
            val tall = (track.low[i] * box.h).roundToInt().coerceIn(1, box.h)
            p.fill(box.x + x, box.bottom - tall, 1, tall, if (x < done * box.w) LIGHT[d] else 0xFF6A5FC9.toInt())
        }
        if (deck.spot >= 0) p.fill(place(deck.spot) - 1, box.y - 2, 3, 4, SPOT)
        p.fill(place(deck.needle.coerceIn(0.0, track.frames.toDouble())), box.y - 1, 2, box.h + 2, WHITE)
    }

    /** The song passing the needle. The two waves grow from the line between them, so beats can be seen to meet. */
    private fun drawWave(p: Pixels, b: Box, d: Int) {
        p.fill(b.x - 1, b.y - 1, b.w + 2, b.h + 2, Pixels.INK)
        val deck = board.mixer.decks[d]
        val track = deck.track ?: return
        val perPixel = track.rate * deck.pitch / Board.WAVE_SPEED
        val needle = deck.needle
        val bars = track.full.size
        fun column(x: Int, tall: Int, c: Int) = p.fill(x, if (d == 0) b.bottom - tall else b.y, 1, tall, c)
        val loop = deck.loop
        var before = Math.floor(deck.beat() + (-b.w / 2 - 1) * perPixel / track.beatFrames)
        for (i in 0 until b.w) {
            val x = b.x + i
            val frame = needle + (i - b.w / 2) * perPixel
            var bar = Math.floor(frame / track.framesPerBar).toInt()
            if (track.loops) bar = Math.floorMod(bar, bars)
            val inLoop = loop != null && frame >= loop.start && frame < loop.end
            if (inLoop) column(x, b.h, LOOPED[d])
            val beat = Math.floor((frame - track.firstBeat) / track.beatFrames)
            if (beat != before) {
                column(x, b.h, if (Math.floorMod(beat.toLong(), 4L) == 0L) 0xFF8F86FF.toInt() else 0xFF473A86.toInt())
                before = beat
            }
            if (bar !in 0 until bars) continue
            val next = if (bar + 1 < bars) bar + 1 else bar
            column(x, (max(track.full[bar], track.full[next]) * b.h * .7f).toInt(), WAVE[d])
            column(x, (max(track.low[bar], track.low[next]).let { it * it } * b.h * .95f).toInt(), if (inLoop) WHITE else LIGHT[d])
            if (loop != null && (abs(frame - loop.start) <= perPixel || abs(frame - loop.end) <= perPixel)) column(x, b.h, WHITE)
            if (deck.spot >= 0 && abs(frame - deck.spot) <= perPixel) column(x, b.h, SPOT)
        }
    }

    private fun drawDeck(p: Pixels, l: Layout, d: Int, millis: Long) {
        val deck = board.mixer.decks[d]
        val track = deck.track
        val b = l.box(Kind.PLATTER, d)
        val r = b.w / 2
        val angle = if (track == null) 0.0 else deck.needle / track.rate / Board.SECONDS_PER_TURN * 2 * PI
        fun at(a: Double, far: Double) = (b.cx + cos(a) * far).roundToInt() to (b.cy + sin(a) * far).roundToInt()
        for (i in 0 until 24) at(angle + i * PI / 12, r - 2.5).let { (x, y) -> p.fill(x - 1, y - 1, 2, 2, BODY[d]) }
        if (track != null && party.heat > .02f && deck.playing) {
            fires[d].burn(millis, party.heat * (.75f + .25f * party.pulse.toFloat()))
            fires[d].round(p, b.cx, b.cy, 21, r - 6, angle, if (d == 0) Fire.PINK else Fire.BLUE)
        }
        if (track != null) {
            // a sticker on the record, to see and to hold
            val (x0, y0) = at(angle - PI / 2, 24.0)
            val (x1, y1) = at(angle - PI / 2, r - 9.0)
            p.line(x0, y0, x1, y1, LIGHT[d], 3)
            p.drawTurned(art.labels[track.label], b.cx, b.cy, angle)
        }
        // the arm: in towards the middle as the song goes by, parked when there is none
        val px = b.right - 5
        val py = b.y + 7
        val (hx, hy) = if (track == null) px to py + r else
            at(.5, r * (.9 - .42 * (deck.needle / track.frames).coerceIn(0.0, 1.0)))
        p.disc(px, py, 7, Pixels.INK); p.disc(px, py, 6, SHINE[d]); p.disc(px, py, 3, Pixels.INK)
        p.line(px, py, hx, hy, Pixels.INK, 4); p.line(px, py, hx, hy, WHITE, 2)
        p.fill(hx - 4, hy - 4, 8, 9, Pixels.INK); p.fill(hx - 3, hy - 3, 6, 7, WAVE[d]); p.fill(hx - 3, hy - 3, 2, 4, LIGHT[d])

        val slot = l.box(Kind.PITCH, d)
        val part = ((deck.pitch - 1) / (2 * Board.PITCH_RANGE) + .5).coerceIn(0.0, 1.0)
        if (slot.h > slot.w) cap(p, Box(slot.x + 1, slot.y + 1 + ((slot.h - Board.CAP - 2) * part).roundToInt(), slot.w - 2, Board.CAP), d, true)
        else cap(p, Box(slot.x + 1 + ((slot.w - Board.CAP - 2) * part).roundToInt(), slot.y + 1, Board.CAP, slot.h - 2), d, false)

        fun key(kind: Kind, lit: Boolean, text: String?, under: String? = null) {
            val c = l.controls.first { it.kind == kind && it.deck == d }
            button(p, c.box, d, lit, board.pressed(c), text, under, deck.playing)
        }
        key(Kind.PLAY, deck.playing, null)
        key(Kind.CUE, deck.spot >= 0, "CUE")
        key(Kind.SYNC, deck.follows != null, "SYNC")
        key(Kind.SONGS, track == null && millis / 400 % 2 == 0L, "SONGS")
        key(Kind.SHORTER, false, "-")
        key(Kind.LONGER, false, "+")
        val wide = l.box(Kind.LOOP, d).w > 44
        key(Kind.LOOP, deck.loop != null, if (wide) "LOOP ${deck.loopBeats}" else "LOOP", if (wide) null else "${deck.loopBeats}")
        key(Kind.EFFECT, deck.pad.on, deck.pad.effect.title)
        drawPad(p, l.box(Kind.PAD, d), deck.pad, d, deck, millis)
    }

    /** The square pad: sideways a choice, upwards more of it. */
    private fun drawPad(p: Pixels, b: Box, pad: Pad, d: Int, deck: Deck, millis: Long) {
        p.panel(b, 0xFF241A4D.toInt())
        val steps = pad.effect.steps
        fun edge(i: Int) = b.x + 2 + i * (b.w - 4) / steps.size
        val pick = steps.indexOf(pad.step)
        if (pad.on) p.fill(edge(pick), b.y + 2, edge(pick + 1) - edge(pick), b.h - 4, 0xFF473A86.toInt())
        for (i in 1 until steps.size) p.fill(edge(i), b.y + 2, 1, b.h - 4, 0xFF473A86.toInt())
        for (i in 1..3) for (x in b.x + 3 until b.right - 2 step 3) p.dot(x, b.y + i * b.h / 4, 0xFF473A86.toInt())
        val inside = Box(b.x + 1, b.y + 1, b.w - 2, b.h - 2)
        val cx = b.x + 2 + (pad.x * (b.w - 5)).roundToInt()
        val cy = b.bottom - 3 - (pad.y * (b.h - 5)).roundToInt()
        if (pad.on) {
            // light fills up from below, and rings spread from the finger on the beat
            for (y in cy until b.bottom - 2) if ((y - cy) % 3 == 0) p.fill(edge(pick), y, edge(pick + 1) - edge(pick), 1, WAVE[d])
            val pace = if (pad.effect == Effect.MINI_LOOP) pad.step.second else .5
            val t = (deck.beat() / pace).let { it - Math.floor(it) }
            val r = (4 + (8 + 14 * pad.y) * t).roundToInt()
            for (i in 0 until 48) {
                val x = cx + (cos(i * PI / 24) * r).roundToInt()
                val y = cy + (sin(i * PI / 24) * r).roundToInt()
                if (x in inside.x until inside.right && y in inside.y until inside.bottom) p.dot(x, y, LIGHT[d])
            }
            p.fill(inside.x, cy, inside.w, 1, LIGHT[d])
            p.fill(cx, inside.y, 1, inside.h, LIGHT[d])
            p.fill(max(inside.x, cx - 2), max(inside.y, cy - 2), 5, 5, WHITE)
            val name = pad.step.first
            p.text(name, if (pad.x < .5f) b.right - 3 - name.length * 6 else b.x + 4, if (pad.y > .5f) b.bottom - 11 else b.y + 4, WHITE)
        } else {
            // a star that waits to be touched
            val glow = if (millis / 500 % 2 == 0L) LIGHT[d] else WAVE[d]
            p.fill(b.cx - 5, b.cy, 11, 1, glow); p.fill(b.cx, b.cy - 5, 1, 11, glow); p.fill(b.cx - 1, b.cy - 1, 3, 3, WHITE)
        }
    }

    /** With no [text], a play or pause sign. [under] is a second line. */
    private fun button(p: Pixels, b: Box, d: Int, lit: Boolean, down: Boolean, text: String?, under: String? = null, playing: Boolean = false) {
        val face = if (lit) WHITE else 0xFF35339F.toInt()
        val ink = if (lit) WAVE[d] else WHITE
        p.panel(b, if (lit) LIGHT[d] else Pixels.INK)
        val top = b.y + if (down) 3 else 0
        p.panel(Box(b.x, top, b.w, b.h - 3), face)
        p.fill(b.x + 2, top + 2, b.w - 4, 1, if (lit) LIGHT[d] else 0xFF6A5FC9.toInt())
        val cy = top + (b.h - 3) / 2
        when {
            text != null && under != null -> { p.centred(text, b.cx, cy - 8, ink); p.centred(under, b.cx, cy + 1, ink) }
            text != null -> p.centred(text, b.cx, cy - 3, ink)
            playing -> { p.fill(b.cx - 5, cy - 5, 4, 11, ink); p.fill(b.cx + 2, cy - 5, 4, 11, ink) }
            else -> for (i in 0..5) p.fill(b.cx - 4 + 2 * i, cy - 5 + i, 2, 11 - 2 * i, ink)
        }
    }

    private fun cap(p: Pixels, b: Box, d: Int, flat: Boolean) {
        p.panel(b, WHITE)
        if (flat) {
            p.fill(b.x + 1, b.bottom - 4, b.w - 2, 3, 0xFFC9C4FA.toInt())
            p.fill(b.x + 1, b.cy - 1, b.w - 2, 2, WAVE[d])
        } else {
            p.fill(b.right - 4, b.y + 1, 3, b.h - 2, 0xFFC9C4FA.toInt())
            p.fill(b.cx - 1, b.y + 1, 2, b.h - 2, Pixels.INK)
        }
    }

    private fun drawMixer(p: Pixels, l: Layout, millis: Long) {
        val mixer = board.mixer
        fun down(kind: Kind) = board.pressed(l.controls.first { it.kind == kind })
        button(p, l.box(Kind.SLOWER), 0, false, down(Kind.SLOWER), "-")
        button(p, l.box(Kind.FASTER), 1, false, down(Kind.FASTER), "+")
        val b = l.box(Kind.AUTO)
        p.panel(b, if (mixer.auto) 0xFF5A2EC8.toInt() else Pixels.INK)
        val bpm = mixer.leader.bpm
        // the number jumps a little on every beat
        val beat = mixer.leader.takeIf { it.playing }?.beat()
        val hop = if (beat != null && beat - Math.floor(beat) < .2) 1 else 0
        val number = if (bpm > 0) bpm.roundToInt().toString() else "---"
        val size = if (number.length * 12 <= b.w) 2 else 1
        p.centred(number, b.cx, b.y + (if (size == 2) 3 else 6) - hop, WHITE, size)
        p.centred("AUTO", b.cx, b.bottom - 9, if (mixer.auto) 0xFFFFE36E.toInt() else 0xFF6A5FC9.toInt())

        val seconds = board.songs.recorded
        fun clock(t: Int) = "%d:%02d".format(java.util.Locale.ROOT, t / 60, t % 60)
        l.box(Kind.RECORD).let { r ->
            button(p, r, 0, seconds >= 0, down(Kind.RECORD), "")
            val cy = r.y + 8 + if (down(Kind.RECORD)) 3 else 0
            if (seconds < 0 || millis / 400 % 2 == 0L) p.disc(r.x + 11, cy, 4, 0xFFFF3B6B.toInt())
            p.text(if (seconds < 0) "REC" else clock(seconds), r.x + 21, cy - 3, if (seconds < 0) WHITE else WAVE[0])
        }
        l.box(Kind.MIC).let { r ->
            val on = board.songs.micOn
            button(p, r, 1, on, down(Kind.MIC), "")
            val cy = r.y + 8 + if (down(Kind.MIC)) 3 else 0
            val ink = if (on) WAVE[1] else 0xFF8F86FF.toInt()
            p.fill(r.x + 7, cy - 5, 4, 7, ink); p.fill(r.x + 5, cy - 1, 1, 3, ink); p.fill(r.x + 12, cy - 1, 1, 3, ink); p.fill(r.x + 6, cy + 2, 6, 1, ink); p.fill(r.x + 8, cy + 3, 2, 2, ink)
            if (!on) p.line(r.x + 4, cy + 4, r.x + 13, cy - 5, 0xFFFF3B6B.toInt(), 2)
            p.text("MIC", r.x + 18, cy - 3, ink)
            // fills as it hears you
            if (on && seconds >= 0) p.fill(r.x + 2, r.bottom - 5, ((r.w - 4) * min(1f, board.songs.voice * 3)).toInt(), 2, 0xFFFF3B6B.toInt())
        }
        l.box(Kind.CLUB).let { r ->
            val on = board.songs.club
            button(p, r, 0, on, down(Kind.CLUB), "CLUB")
            if (on && party.pulse > .5) p.fill(r.x + 3, r.y + 3 + if (down(Kind.CLUB)) 3 else 0, 3, 3, 0xFFFFE36E.toInt())
        }
        for (i in 0..1) drawClip(p, l.box(Kind.CLIP, i), i, board.pressed(l.controls.first { it.kind == Kind.CLIP && it.deck == i }), millis)
        button(p, l.box(Kind.LIGHTS), 1, board.songs.lights, down(Kind.LIGHTS), "LIGHTS")
        if (board.songs.hasRecording) l.box(Kind.REPLAY).let { r ->
            val on = mixer.replay.playing
            button(p, r, 1, on, down(Kind.REPLAY), "")
            val cy = r.y + 8 + if (down(Kind.REPLAY)) 3 else 0
            if (on) p.fill(r.x + 8, cy - 3, 7, 7, WAVE[1]) else for (i in 0..3) p.fill(r.x + 8 + 2 * i, cy - 3 + i, 2, 7 - 2 * i, WHITE)
            val t = mixer.replay.track
            p.text(if (on && t != null) clock((mixer.replay.needle / t.rate).toInt()) else "MIX", r.x + 21, cy - 3, if (on) WAVE[1] else WHITE)
        }
        for (d in 0..1) {
            val deck = board.mixer.decks[d]
            val k = l.box(Kind.BASS, d)
            val r = k.w / 2 - 1
            p.disc(k.cx, k.cy + 1, r, Pixels.INK)
            p.disc(k.cx, k.cy, r - 1, WAVE[d])
            p.disc(k.cx - 1, k.cy - 1, r - 4, LIGHT[d])
            p.disc(k.cx, k.cy, r - 5, BODY[d])
            val a = (deck.bass - .5) * 4.64
            p.line(k.cx, k.cy, k.cx + (sin(a) * (r - 2)).roundToInt(), k.cy - (cos(a) * (r - 2)).roundToInt(), WHITE, 3)

            val f = l.box(Kind.VOLUME, d)
            cap(p, Box(f.x, f.y + ((f.h - Board.CAP) * (1 - deck.volume)).roundToInt(), f.w, Board.CAP), d, true)

            val x = l.mixer.cx + if (d == 0) -6 else 2
            val lamps = (f.h - 4) / 5
            val on = (sqrt(deck.level) * lamps).roundToInt()
            for (i in 0 until lamps) {
                val c = if (i >= on) 0xFF2F2A85.toInt() else if (i > lamps * .8) WHITE else LIGHT[d]
                p.fill(x, f.bottom - 5 - i * 5, 4, 4, c)
            }
        }
        val c = l.box(Kind.CROSSFADER)
        cap(p, Box(c.x + ((c.w - Board.CAP) * board.mixer.crossfader).roundToInt(), c.y + 2, Board.CAP, c.h - 4), 0, false)
    }

    /** A clip button: a mic to hold while it is empty, and after that the sound itself, to press. */
    private fun drawClip(p: Pixels, b: Box, i: Int, down: Boolean, millis: Long) {
        val clip = board.mixer.clips[i]
        val recording = board.songs.clip == i
        button(p, b, i, clip != null, down, "")
        val top = b.y + if (down) 3 else 0
        val cy = top + (b.h - 3) / 2
        val red = 0xFFFF3B6B.toInt()
        if (recording) {
            val on = board.songs.listening
            p.fill(b.x + 1, top + 1, b.w - 2, b.h - 5, if (on) red else 0xFF6A5FC9.toInt())
            p.disc(b.x + 9, cy, if (on && millis / 300 % 2 == 0L) 4 else 3, WHITE)
            p.text(if (!on) "WAIT" else if (board.songs.micOn) "TALK" else "SONG", b.x + 18, cy - 3, WHITE)
            if (on) p.fill(b.x + 3, top + b.h - 7, ((b.w - 6) * min(1f, board.songs.voice * 3)).toInt(), 2, WHITE)
        } else if (clip == null) {
            p.fill(b.x + 7, cy - 5, 4, 7, WHITE); p.fill(b.x + 5, cy - 1, 1, 3, WHITE); p.fill(b.x + 12, cy - 1, 1, 3, WHITE); p.fill(b.x + 6, cy + 2, 6, 1, WHITE); p.fill(b.x + 8, cy + 3, 2, 2, WHITE)
            p.text("HOLD", b.x + 18, cy - 3, LIGHT[i])
        } else {
            val clear = board.clearing(i, millis)
            if (clear > 0) {
                p.fill(b.x + 1, top + 1, ((b.w - 2) * clear).toInt(), b.h - 5, red)
                p.centred("CLEAR", b.cx, cy - 3, Pixels.INK)
                return
            }
            val part = board.mixer.clips.part(i)
            for (s in 0 until Clip.SLICES) {
                val x = b.x + 1 + (b.w - 2 * Clip.SLICES) / 2 + s * 2
                val tall = max(1, (clip.shape[s] * (b.h - 9)).roundToInt())
                p.fill(x, cy - tall / 2, 1, tall, if (part >= 0 && s > part * Clip.SLICES) LIGHT[i] else WAVE[i])
            }
        }
    }

    /** The big one. It fills up while it is held, and stays bright while the rest goes dark. */
    private fun drawDrop(p: Pixels, l: Layout, millis: Long) {
        val b = l.box(Kind.DROP)
        val climb = party.climb
        val down = climb > 0 || party.hush
        val shake = if (climb > .5f) (millis / 30 % 3 - 1).toInt() else 0
        val top = b.y + if (down) 3 else 0
        p.panel(b, if (party.hush) WHITE else 0xFFC2276F.toInt())
        p.panel(Box(b.x, top, b.w, b.h - 3), if (party.hush) WHITE else 0xFFFF4FA8.toInt())
        if (!party.hush) {
            p.fill(b.x + 2, top + 2, b.w - 4, 1, 0xFFFFB0DC.toInt())
            val full = ((b.w - 2) * climb).roundToInt()
            p.fill(b.x + 1, top + 1, full, b.h - 5, 0xFFFFC04A.toInt())
            p.fill(b.x + 1, top + 1, full, 3, 0xFFFFF3B0.toInt())
            if (full > 1) p.fill(b.x + full - 1, top + 1, 2, b.h - 5, WHITE)
            // it breathes with the beat, asking to be pressed
            if (climb == 0f && party.lead != null && party.pulse > .45) { p.fill(b.x + 1, top, b.w - 2, 1, WHITE); p.fill(b.x + 1, top + b.h - 4, b.w - 2, 1, WHITE); p.fill(b.x, top + 1, 1, b.h - 5, WHITE); p.fill(b.right - 1, top + 1, 1, b.h - 5, WHITE) }
        }
        val y = top + (b.h - 3) / 2 - 7
        val text = if (climb >= 1f) "NOW!" else "DROP"
        for ((dx, dy) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 2, 1 to 2)) p.centred(text, b.cx + dx + shake, y + dy, if (party.hush) 0xFFFFB0DC.toInt() else Pixels.INK, 2)
        p.centred(text, b.cx + shake, y, if (party.hush) 0xFFFF4FA8.toInt() else WHITE, 2)
    }

    private fun drawList(p: Pixels, l: Layout, d: Int) {
        val body = l.bodies[d]
        p.panel(body, 0xFF35339F.toInt())
        p.fill(body.x + 1, body.y + 1, body.w - 2, 2, LIGHT[d])
        p.text("PICK A SONG", body.x + 7, body.y + 7, WHITE)
        p.text("X", body.right - 13, body.y + 7, LIGHT[d])

        val area = l.listArea(d)
        val page = Pixels(area.w, area.h)
        val songs = board.songList
        val first = (board.scroll / Board.ROW).toInt()
        for (i in first..min(songs.size, first + area.h / Board.ROW + 1)) {
            val row = Box(0, i * Board.ROW - board.scroll.toInt(), area.w - 4, Board.ROW - 3)
            if (i == 0) {
                page.panel(row, WAVE[d])
                page.fill(1, row.y + 1, row.w - 2, 2, LIGHT[d])
                page.fill(9, row.cy - 1, 9, 3, WHITE)
                page.fill(12, row.cy - 4, 3, 9, WHITE)
                page.text("IMPORT SONGS", 25, row.cy - 3, WHITE)
                continue
            }
            val song = songs[i - 1]
            val own = song.file != null
            page.panel(row, Pixels.INK)
            page.disc(12, row.cy, 8, 0xFF473A86.toInt())
            page.disc(12, row.cy, 5, art.labels[song.label].let { it.px[it.w * 30 + 14] })
            page.disc(12, row.cy, 1, WHITE)
            val asking = own && board.removing === song
            val room = Box(25, max(0, row.y), row.w - 25 - if (own) 24 else 4, row.h)
            page.draw(titles.getOrPut(song.title) { write(song.title) }, room.x, row.cy - 3, room)
            if (asking) {
                page.panel(Box(row.right - 50, row.y + 3, 47, row.h - 6), 0xFFFF4FA8.toInt())
                page.text("REMOVE?", row.right - 47, row.cy - 3, WHITE)
            } else if (own) page.text("X", row.right - 15, row.cy - 3, 0xFF8F86FF.toInt())
        }
        val all = (songs.size + 1) * Board.ROW
        if (all > area.h) page.fill(area.w - 2, (board.scroll * area.h / all).toInt(), 2, area.h * area.h / all, LIGHT[d])
        p.draw(page, area.x, area.y)
    }

    private companion object {
        const val WHITE = -1
        /** How long a cut-in lasts. */
        const val CUT = 850
        /** The remembered spot. */
        const val SPOT = 0xFFFFE36E.toInt()
        val LOOPED = intArrayOf(0xFF8A2C78.toInt(), 0xFF2A57B5.toInt())
        val NOTES = intArrayOf(WHITE, 0xFFFF7CC6.toInt(), 0xFF8BEBFF.toInt())
        // left deck pink, right deck blue
        val BODY = intArrayOf(0xFFFF9FD6.toInt(), 0xFF7CC8FF.toInt())
        val SHINE = intArrayOf(0xFFFFC9E9.toInt(), 0xFFB4E6FF.toInt())
        val SHADE = intArrayOf(0xFFF071BA.toInt(), 0xFF4D9BF2.toInt())
        val LIGHT = intArrayOf(0xFFFFB0DC.toInt(), 0xFF8BEBFF.toInt())
        val WAVE = intArrayOf(0xFFFF4FA8.toInt(), 0xFF2FA4F5.toInt())
    }
}
