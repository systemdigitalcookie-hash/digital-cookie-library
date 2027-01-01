package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** The drawn pictures, loaded by the app. */
class Art(val sky: Pixels, val dj: Pixels, val blink: Pixels, labels: Pixels) {
    val labels = List(labels.w / labels.h) { labels.part(it * labels.h, 0, labels.h, labels.h) }
}

/** Draws the whole board into one small picture. What never moves is drawn once per layout. */
class Scene(private val board: Board, private val art: Art, private val write: (String) -> Pixels) {
    private var still: Pixels? = null
    private var drawnFor: Layout? = null
    private val titles = HashMap<String, Pixels>()

    fun draw(out: Pixels, millis: Long) {
        val l = board.layout
        if (drawnFor !== l) {
            still = Pixels(l.w, l.h).also { drawStill(it, l) }
            drawnFor = l
        }
        still!!.px.copyInto(out.px)
        drawDj(out, l, millis)
        for (d in 0..1) {
            drawInfo(out, l, d)
            drawWave(out, l.waves[d], d)
            if (board.list == d) drawList(out, l, d) else drawDeck(out, l, d, millis)
        }
        val top = l.waves[0].y
        out.fill(l.w / 2 - 1, top - 3, 2, l.waves[1].bottom - top + 6, WHITE)
        drawMixer(out, l)
    }

    private fun drawStill(p: Pixels, l: Layout) {
        p.fill(Box(0, 0, l.w, l.h), Pixels.INK)
        p.fill(l.show, art.sky.px[0])
        p.draw(art.sky, (l.w - art.sky.w) / 2, l.show.bottom - art.sky.h, l.show)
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
            p.centred("BASS", knob.cx, m.y + 5, WHITE)
            for (i in -4..4) {
                val a = i * .58
                p.fill(knob.cx + (sin(a) * (knob.w / 2 + 2)).roundToInt(), knob.cy - (cos(a) * (knob.w / 2 + 2)).roundToInt(), 2, 2, LIGHT[d])
            }
            val fader = l.box(Kind.VOLUME, d)
            p.centred("VOL", fader.cx, fader.y - 9, WHITE)
            p.fill(fader.cx - 2, fader.y + 4, 4, fader.h - 8, Pixels.INK)
            for (i in 0..4) p.fill(fader.cx - 9, fader.y + 6 + i * (fader.h - 13) / 4, 5, 1, LIGHT[d])
        }
        val x = l.box(Kind.CROSSFADER)
        p.panel(x, 0xFF35339F.toInt())
        p.fill(x.x + 5, x.cy - 1, x.w - 10, 3, Pixels.INK)
        for (i in 0..4) p.fill(x.x + 7 + i * (x.w - 15) / 4, x.y + 4, 1, 3, if (i < 2) LIGHT[0] else if (i > 2) LIGHT[1] else WHITE)
    }

    private fun slot(p: Pixels, b: Box, d: Int) {
        p.panel(b, SHADE[d])
        p.fill(b.cx - 1, b.y + 5, 3, b.h - 10, Pixels.INK)
        for (i in 0..8) p.fill(b.x + 3, b.y + 7 + i * (b.h - 14) / 8, if (i == 4) 5 else 3, 1, WHITE)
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

    private fun drawDj(p: Pixels, l: Layout, millis: Long) {
        val loud = board.mixer.decks.filter { it.playing && it.track != null }.maxByOrNull { it.level }
        val beat = loud?.beat() ?: 0.0
        val dip = if (loud != null && beat - Math.floor(beat) < .35) 2 else 0
        val y = max(-4, l.waves[0].y - 130) + dip
        p.draw(if (millis % 3700 < 130) art.blink else art.dj, (l.w - art.dj.w) / 2, y, l.show)
    }

    private fun drawInfo(p: Pixels, l: Layout, d: Int) {
        val deck = board.mixer.decks[d]
        val b = l.info[d]
        p.panel(b, 0xFF35339F.toInt())
        p.fill(b.x + 1, b.y + 1, b.w - 2, 2, LIGHT[d])
        val track = deck.track
        val title = board.busy[d] ?: track?.title ?: "NO SONG"
        val clip = Box(b.x + 4, b.y + 3, b.w - 8, 14)
        p.draw(titles.getOrPut(title) { write(title) }, b.x + 4, b.y + 6, clip)
        if (titles.size > 60) titles.clear()
        val box = l.box(Kind.STRIP, d)
        if (track == null) return
        p.text("%.1f BPM".format(java.util.Locale.ROOT, track.bpm * deck.pitch), b.x + 4, b.y + 18, LIGHT[d])
        val percent = "%+.1f%%".format(java.util.Locale.ROOT, (deck.pitch - 1) * 100)
        if (b.w > 120) p.text(percent, b.right - 4 - percent.length * 6, b.y + 18, WHITE)
        p.fill(box, Pixels.INK)
        val done = (deck.needle / track.frames).coerceIn(0.0, 1.0)
        for (x in 0 until box.w) {
            val i = (x.toLong() * track.full.size / box.w).toInt()
            val tall = (track.low[i] * box.h).roundToInt().coerceIn(1, box.h)
            p.fill(box.x + x, box.bottom - tall, 1, tall, if (x < done * box.w) LIGHT[d] else 0xFF6A5FC9.toInt())
        }
        p.fill(box.x + (done * (box.w - 1)).toInt(), box.y - 1, 2, box.h + 2, WHITE)
    }

    /** The song passing the needle. The two waves grow from the line between them, so beats can be seen to meet. */
    private fun drawWave(p: Pixels, b: Box, d: Int) {
        p.fill(b.x - 1, b.y - 1, b.w + 2, b.h + 2, Pixels.INK)
        val deck = board.mixer.decks[d]
        val track = deck.track ?: return
        val perPixel = track.rate * deck.pitch / WAVE_SPEED
        val needle = deck.needle
        val bars = track.full.size
        fun column(x: Int, tall: Int, c: Int) = p.fill(x, if (d == 0) b.bottom - tall else b.y, 1, tall, c)
        var before = Math.floor(deck.beat() + (-b.w / 2 - 1) * perPixel / track.beatFrames)
        for (i in 0 until b.w) {
            val x = b.x + i
            val frame = needle + (i - b.w / 2) * perPixel
            var bar = Math.floor(frame / track.framesPerBar).toInt()
            if (track.loops) bar = Math.floorMod(bar, bars)
            val beat = Math.floor((frame - track.firstBeat) / track.beatFrames)
            if (beat != before) {
                column(x, b.h, if (Math.floorMod(beat.toLong(), 4L) == 0L) 0xFF8F86FF.toInt() else 0xFF473A86.toInt())
                before = beat
            }
            if (bar !in 0 until bars) continue
            val next = if (bar + 1 < bars) bar + 1 else bar
            column(x, (max(track.full[bar], track.full[next]) * b.h * .7f).toInt(), WAVE[d])
            column(x, (max(track.low[bar], track.low[next]).let { it * it } * b.h * .95f).toInt(), LIGHT[d])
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
        cap(p, Box(slot.x + 1, slot.y + 1 + ((slot.h - Board.CAP - 2) * part).roundToInt(), slot.w - 2, Board.CAP), d, true)

        for (kind in listOf(Kind.PLAY, Kind.CUE, Kind.SYNC, Kind.SONGS)) {
            val c = l.controls.first { it.kind == kind && it.deck == d }
            val lit = when (kind) {
                Kind.PLAY -> deck.playing
                Kind.SYNC -> deck.follows != null
                Kind.SONGS -> track == null && millis / 400 % 2 == 0L
                else -> false
            }
            button(p, c, lit, board.pressed(c), if (kind == Kind.PLAY) null else kind.name, deck.playing)
        }
    }

    private fun button(p: Pixels, c: Control, lit: Boolean, down: Boolean, name: String?, playing: Boolean) {
        val b = c.box
        val face = if (lit) WHITE else 0xFF35339F.toInt()
        val ink = if (lit) WAVE[c.deck] else WHITE
        p.panel(b, if (lit) LIGHT[c.deck] else Pixels.INK)
        val top = b.y + if (down) 3 else 0
        p.panel(Box(b.x, top, b.w, b.h - 3), face)
        p.fill(b.x + 2, top + 2, b.w - 4, 1, if (lit) LIGHT[c.deck] else 0xFF6A5FC9.toInt())
        val cy = top + (b.h - 3) / 2
        when {
            name != null -> p.centred(name, b.cx, cy - 3, ink)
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

    private fun drawMixer(p: Pixels, l: Layout) {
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

    private fun drawList(p: Pixels, l: Layout, d: Int) {
        val body = l.bodies[d]
        p.panel(body, 0xFF35339F.toInt())
        p.fill(body.x + 1, body.y + 1, body.w - 2, 2, LIGHT[d])
        p.text("PICK A SONG", body.x + 7, body.y + 7, WHITE)
        p.text("X", body.right - 13, body.y + 7, LIGHT[d])
        val names = board.rows
        l.listRows(d, names.size).forEachIndexed { i, row ->
            val own = i == names.size - 1
            p.panel(row, if (own) WAVE[d] else Pixels.INK)
            if (!own) {
                p.disc(row.x + 11, row.cy, 7, LABEL[i])
                p.disc(row.x + 11, row.cy, 1, WHITE)
            }
            p.text(names[i], row.x + if (own) 8 else 23, row.cy - 3, WHITE)
        }
    }

    private companion object {
        const val WHITE = -1
        /** Waves move this many art pixels a second. */
        const val WAVE_SPEED = 50.0
        // left deck pink, right deck blue
        val BODY = intArrayOf(0xFFFF9FD6.toInt(), 0xFF7CC8FF.toInt())
        val SHINE = intArrayOf(0xFFFFC9E9.toInt(), 0xFFB4E6FF.toInt())
        val SHADE = intArrayOf(0xFFF071BA.toInt(), 0xFF4D9BF2.toInt())
        val LIGHT = intArrayOf(0xFFFFB0DC.toInt(), 0xFF8BEBFF.toInt())
        val WAVE = intArrayOf(0xFFFF4FA8.toInt(), 0xFF2FA4F5.toInt())
        val LABEL = intArrayOf(0xFFFF4FA8.toInt(), 0xFF35C9F5.toInt(), 0xFF6A4DF0.toInt(), 0xFF5B8DFF.toInt())
    }
}
