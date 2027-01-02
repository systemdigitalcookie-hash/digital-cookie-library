package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where the words and buttons of the [School] stand. They take the place of the row that no lesson uses. */
class SchoolLayout(private val l: Layout) {
    private val row = l.box(Kind.CLUB)
    private val wide = l.info[0].w
    val bubble = Box(4, row.y, wide, row.h)
    val side = Box(l.w - 4 - wide, row.y, wide, row.h)
    private val half = (wide - 3) / 2
    val skip = Box(side.x, side.y + 12, half, side.h - 12)
    val exit = Box(side.right - half, side.y + 12, half, side.h - 12)

    private val w = min(236, l.w - 16)
    private fun middle(h: Int) = Box((l.w - w) / 2, l.desk.y + (l.desk.h - h) / 2, w, h)
    val offer = middle(84)
    val yes = Box(offer.x + 10, offer.y + 46, (w - 24) * 3 / 5, 30)
    val no = Box(yes.right + 4, offer.y + 46, offer.right - 10 - yes.right - 4, 30)
    val menu = middle(24 + 5 * 25)
    val close = Box(menu.right - 24, menu.y + 2, 22, 18)
    val lessons = List(5) { Box(menu.x + 6, menu.y + 21 + it * 25, w - 12, 23) }
}

/** Draws the lesson: the teacher's words in a bubble, the glow round what to touch, and the crowd at the end. */
class SchoolView(private val school: School, private val load: (String) -> Pixels) {
    private var madeFor: Layout? = null
    private lateinit var at: SchoolLayout
    private val crowd = ArrayList<List<Pixels>>()

    fun places(l: Layout): SchoolLayout { if (madeFor !== l) { madeFor = l; at = SchoolLayout(l) }; return at }

    /** A finger came down. True if it was meant for the school. */
    fun tap(l: Layout, x: Float, y: Float, now: Long): Boolean {
        val s = places(l)
        val p = x to y
        when (school.state) {
            School.State.OFF -> return false
            School.State.OFFER -> if (p in s.yes) school.start(0, now) else if (p in s.no) school.close()
            School.State.MENU -> s.lessons.indexOfFirst { p in it }.let { if (it >= 0) school.start(it, now) else if (p in s.close.grown(4) || p !in s.menu) school.close() }
            School.State.LESSON, School.State.END -> if (p in s.skip) school.skipStep(now) else if (p in s.exit) school.close() else return p in s.bubble
        }
        return true
    }

    fun draw(p: Pixels, l: Layout, millis: Long, pulse: Double) {
        val s = places(l)
        when (school.state) {
            School.State.OFF -> return
            School.State.OFFER -> {
                sheet(p, s.offer)
                p.centred("WANT TO LEARN TO DJ?", s.offer.cx, s.offer.y + 12, WHITE)
                p.centred("5 SHORT LESSONS, ON THESE DECKS", s.offer.cx, s.offer.y + 27, LILAC)
                button(p, s.yes, "START", PINK, WHITE); button(p, s.no, "SKIP", BLUE, WHITE)
            }
            School.State.MENU -> {
                sheet(p, s.menu)
                p.text("PICK A LESSON", s.menu.x + 9, s.menu.y + 8, WHITE)
                p.text("X", s.close.cx - 2, s.menu.y + 8, LILAC)
                for ((i, b) in s.lessons.withIndex()) {
                    val done = school.learned shr i and 1 == 1
                    button(p, b, "", if (done) 0xFF473A86.toInt() else if (i % 2 == 0) PINK else 0xFF2FA4F5.toInt(), WHITE)
                    p.text("${i + 1}", b.x + 9, b.y + 7, YELLOW)
                    p.text(School.TITLES[i], b.x + 24, b.y + 7, WHITE)
                    if (done) tick(p, b.right - 17, b.y + 7)
                }
            }
            else -> lesson(p, l, s, millis, pulse)
        }
    }

    private fun lesson(p: Pixels, l: Layout, s: SchoolLayout, millis: Long, pulse: Double) {
        for ((kind, deck, way) in school.pointers) point(p, l.box(kind, deck), kind == Kind.PLATTER, way, millis)
        // what she says, in a bubble with its tail towards her
        val stray = millis - school.strayAt
        val shake = if (stray in 0..300) (3 * sin(stray / 22.0)).roundToInt() else 0
        val right = millis - school.praisedAt in 0..1100
        val b = s.bubble.let { Box(it.x + shake, it.y, it.w, it.h) }
        val lines = wrap(school.words, (b.w - 9) / 6)
        val tall = maxOf(b.h, lines.size * 9 + 5)
        val face = Box(b.x, b.y, b.w, tall)
        p.panel(face, if (right) 0xFFFFF3B0.toInt() else WHITE)
        for (i in 0..7) { p.fill(face.right - 1 + i, face.y + 12 + i / 2, 1, 9 - i, Pixels.INK); if (i < 7) p.fill(face.right - 2 + i, face.y + 13 + i / 2, 1, 7 - i, if (right) 0xFFFFF3B0.toInt() else WHITE) }
        // it writes itself, quickly
        var left = ((millis - school.saidAt) / 14).toInt()
        for ((i, line) in lines.withIndex()) { if (left <= 0) break; p.text(line.take(left), face.x + 5, face.y + (tall - lines.size * 9) / 2 + 1 + i * 9, Pixels.INK); left -= line.length }

        // where we are, and the ways out
        p.panel(Box(s.side.x, s.side.y, s.side.w, 11), 0xFF35339F.toInt())
        p.text("LESSON ${school.lesson + 1}", s.side.x + 4, s.side.y + 2, WHITE)
        for (i in 0 until school.steps) p.fill(s.side.right - 6 - (school.steps - 1 - i) * 7, s.side.y + 3, 5, 5, if (i < school.step || school.state == School.State.END) YELLOW else if (i == school.step && millis / 350 % 2 == 0L) WHITE else 0xFF6A5FC9.toInt())
        val end = school.state == School.State.END
        button(p, s.skip, if (end) (if (school.lesson < 4) "NEXT" else "DONE") else "SKIP", if (end) PINK else BLUE, WHITE)
        if (end) outline(p, s.skip, millis)
        button(p, s.exit, "EXIT", BLUE, WHITE)
        cheer(p, millis, pulse)
    }

    /** A glow round the control, and a sign of which way to go. It stays beside it, never on it. */
    private fun point(p: Pixels, b: Box, round: Boolean, way: Char, millis: Long) {
        if (round) {
            val r = b.w / 2 + 3 + (millis / 200 % 2).toInt()
            val n = r * 7
            for (i in 0 until n) { val a = i * 2 * PI / n; p.fill(b.cx + (cos(a) * r).roundToInt() - 1, b.cy + (sin(a) * r).roundToInt() - 1, 3, 3, if ((i * 12 / n + millis / 120) % 3 == 0L) WHITE else YELLOW) }
        } else outline(p, b, millis)
        // three little signs, of which the lit one runs the way to go
        val lit = (millis / 160 % 3).toInt()
        when (way) {
            'R', 'L' -> for (i in 0..2) sign(p, b.cx + (i - 1) * 12 - 2, b.y - 11, way, if (way == 'R') i == lit else 2 - i == lit)
            'U', 'D' -> { val x = if (b.x > 14) b.x - 13 else b.right + 5; for (i in 0..2) sign(p, x, b.cy + (i - 1) * 12 - 2, way, if (way == 'D') i == lit else 2 - i == lit) }
            else -> if (b.w < 200) sign(p, b.cx - 4, b.y - 14 + abs(4 - (millis / 70 % 8).toInt()), 'D', true)
        }
    }

    private fun sign(p: Pixels, x: Int, y: Int, way: Char, lit: Boolean) {
        for (ink in listOf(true, false)) for (k in 0..4) {
            val c = if (ink) Pixels.INK else if (lit) YELLOW else 0xFFB89A4A.toInt()
            val o = if (ink) 1 else 0
            val n = if (way == 'R' || way == 'D') k else 4 - k
            if (way == 'R' || way == 'L') p.fill(x + k - o, y + n - o, 1 + 2 * o, 9 - 2 * n + 2 * o, c) else p.fill(x + n - o, y + k - o, 9 - 2 * n + 2 * o, 1 + 2 * o, c)
        }
    }

    private fun outline(p: Pixels, b: Box, millis: Long) {
        val o = 2 + (millis / 200 % 2).toInt()
        val c = if (millis / 200 % 4 == 0L) WHITE else YELLOW
        p.fill(b.x - o, b.y - o - 1, b.w + 2 * o, 3, c); p.fill(b.x - o, b.bottom + o - 2, b.w + 2 * o, 3, c)
        p.fill(b.x - o - 1, b.y - o, 3, b.h + 2 * o, c); p.fill(b.right + o - 2, b.y - o, 3, b.h + 2 * o, c)
    }

    /** At the very end the crowd jumps up along the bottom of the screen for a few seconds. */
    private fun cheer(p: Pixels, millis: Long, pulse: Double) {
        if (school.lesson == 4 && crowd.size < GUESTS.size) { // one a picture, well before they are needed
            val sheet = load("dancers/${GUESTS[crowd.size]}")
            crowd += listOf(5, 4, 13, 6).map { sheet.part((it * 2 + 1) * 96, 0, 96, 156) }
        }
        val age = millis - school.cheerAt
        if (age !in 0..5200 || crowd.isEmpty()) return
        val k = p.k
        val wide = p.w * k
        val n = wide / 84 + 1
        for (i in 0 until n) {
            val rise = min(1f, min(age, 5200 - age) / 350f)
            val hop = (abs(sin(age / 190.0 + i * .9)) * 26).roundToInt()
            val frame = crowd[i % crowd.size][((age / 380 + i) % 4).toInt()]
            val x = i * 84 - 12
            val y = p.h * k - ((112 + hop) * rise).roundToInt()
            for (row in 0 until 156) if (y + row in 0 until p.h * k) for (col in 0 until 96) { val c = frame.px[row * 96 + col]; if (c < 0 && x + col in 0 until wide) p.px[(y + row) * wide + x + col] = c or -0x1000000 }
        }
    }

    private fun sheet(p: Pixels, b: Box) {
        p.panel(Box(b.x + 3, b.y + 4, b.w, b.h), 0xFF1D143F.toInt(), 0xFF1D143F.toInt())
        p.panel(b, 0xFF35339F.toInt())
        p.fill(b.x + 2, b.y + 2, b.w - 4, 1, 0xFF8F86FF.toInt())
    }

    private fun button(p: Pixels, b: Box, text: String, c: Int, ink: Int) {
        p.panel(b, Pixels.mix(c, Pixels.INK, .45f))
        p.panel(Box(b.x, b.y, b.w, b.h - 3), c)
        p.fill(b.x + 2, b.y + 2, b.w - 4, 1, Pixels.mix(c, WHITE, .45f))
        if (text.isNotEmpty()) p.centred(text, b.cx, b.y + (b.h - 3) / 2 - 3, ink)
    }

    private fun tick(p: Pixels, x: Int, y: Int) { for (i in 0..2) p.fill(x + i, y + 3 + i, 2, 3, YELLOW); for (i in 0..5) p.fill(x + 3 + i, y + 4 - i, 2, 3, YELLOW) }

    private fun wrap(s: String, most: Int): List<String> {
        val out = ArrayList<String>()
        var line = ""
        for (w in s.split(' ')) { if (line.isEmpty()) line = w else if (line.length + 1 + w.length <= most) line += " $w" else { out += line; line = w } }
        return out + line
    }

    private companion object {
        const val WHITE = -1
        const val YELLOW = 0xFFFFE36E.toInt()
        const val LILAC = 0xFFC9C4FA.toInt()
        const val PINK = 0xFFFF4FA8.toInt()
        const val BLUE = 0xFF5A4BC8.toInt()
        val GUESTS = intArrayOf(4, 8, 6, 10, 13, 1, 20, 9, 7)
    }
}
