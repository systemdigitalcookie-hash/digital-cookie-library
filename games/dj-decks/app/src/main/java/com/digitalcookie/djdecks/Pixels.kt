package com.digitalcookie.djdecks

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A small picture of ARGB pixels that can be drawn on. Pixels are either there or not: no blending.
 * It can be [k] times finer than its measures: everything is still placed in whole units, but round things come out rounder.
 */
class Pixels(val w: Int, val h: Int, px: IntArray? = null, val k: Int = 1) {
    val px = px ?: IntArray(w * k * h * k)
    private val wide = w * k
    private val tall = h * k

    fun dot(x: Int, y: Int, c: Int) { if (k > 1) fill(x, y, 1, 1, c) else if (x in 0 until w && y in 0 until h) px[y * w + x] = c }

    fun fill(x: Int, y: Int, width: Int, height: Int, c: Int) = fine(x * k, y * k, width * k, height * k, c)

    /** A box measured in the finest pixels. */
    fun fine(x: Int, y: Int, width: Int, height: Int, c: Int) {
        val from = max(x, 0)
        val to = min(x + width, wide)
        if (from < to) for (row in max(y, 0) until min(y + height, tall)) px.fill(c, row * wide + from, row * wide + to)
    }

    fun fill(b: Box, c: Int) = fill(b.x, b.y, b.w, b.h, c)

    /** Mixes [c] into every pixel that is there, [part] of 256. */
    fun tint(c: Int, part: Int) {
        val rb = (c and 0xFF00FF) * part
        val g = (c and 0xFF00) * part
        val keep = 256 - part
        for (i in px.indices) {
            val p = px[i]
            if (p != 0) px[i] = 0xFF000000.toInt() or (((p and 0xFF00FF) * keep + rb ushr 8) and 0xFF00FF) or (((p and 0xFF00) * keep + g ushr 8) and 0xFF00)
        }
    }

    /** A box with clipped corners, an ink line round it and a flat [c] inside. */
    fun panel(b: Box, c: Int, ink: Int = INK) {
        val x = b.x * k; val y = b.y * k; val w = b.w * k; val h = b.h * k
        for (i in 0 until k) { // one step to the corner, or two when finer
            fine(x + k - i, y + i, w - 2 * (k - i), h - 2 * i, ink)
            fine(x + i, y + k - i, w - 2 * i, h - 2 * (k - i), ink)
        }
        if (k == 1) return fine(x + 1, y + 1, w - 2, h - 2, c)
        fine(x + 2, y + 1, w - 4, h - 2, c)
        fine(x + 1, y + 2, w - 2, h - 4, c)
    }

    fun disc(cx: Int, cy: Int, r: Int, c: Int) {
        if (k == 1) for (dy in -r..r) {
            val half = sqrt((r + .5f) * (r + .5f) - dy * dy).toInt()
            fine(cx - half, cy + dy, 2 * half + 1, 1, c)
        } else {
            val far = (r + .5f) * k
            val x = (cx + .5f) * k
            val y = (cy + .5f) * k
            for (row in (y - far).toInt()..(y + far).toInt()) {
                val off = row + .5f - y
                val half = sqrt(max(0f, far * far - off * off))
                val from = (x - half).roundToInt()
                fine(from, row, (x + half).roundToInt() - from, 1, c)
            }
        }
    }

    fun line(x0: Int, y0: Int, x1: Int, y1: Int, c: Int, thick: Int = 1) {
        val t = thick * k
        val steps = max(abs(x1 - x0), abs(y1 - y0)).coerceAtLeast(1) * k
        for (i in 0..steps) fine(x0 * k + (x1 - x0) * k * i / steps - t / 2, y0 * k + (y1 - y0) * k * i / steps - t / 2, t, t, c)
    }

    /** This picture [n] times as large, with its steps smoothed into slopes instead of blown up into blocks. */
    fun grown(n: Int): Pixels = if (n % 2 == 0) twice().grown(n / 2) else if (n % 3 == 0) thrice().grown(n / 3) else this
    private val twice by lazy { twice() }

    private fun blown(n: Int) = Pixels(w * n, h * n).also { for (i in it.px.indices) it.px[i] = px[i / it.w / n * w + i % it.w / n] }

    private fun at(x: Int, y: Int) = px[y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)]

    private fun twice(): Pixels {
        val out = Pixels(w * 2, h * 2)
        for (y in 0 until h) for (x in 0 until w) {
            val e = at(x, y); val up = at(x, y - 1); val down = at(x, y + 1); val left = at(x - 1, y); val right = at(x + 1, y)
            val bend = up != down && left != right
            val i = y * 2 * out.w + x * 2
            out.px[i] = if (bend && left == up) left else e
            out.px[i + 1] = if (bend && up == right) right else e
            out.px[i + out.w] = if (bend && left == down) left else e
            out.px[i + out.w + 1] = if (bend && down == right) right else e
        }
        return out
    }

    private fun thrice(): Pixels {
        val out = Pixels(w * 3, h * 3)
        for (y in 0 until h) for (x in 0 until w) {
            val a = at(x - 1, y - 1); val b = at(x, y - 1); val c = at(x + 1, y - 1)
            val d = at(x - 1, y); val e = at(x, y); val f = at(x + 1, y)
            val g = at(x - 1, y + 1); val hh = at(x, y + 1); val i = at(x + 1, y + 1)
            val bend = b != hh && d != f
            val to = y * 3 * out.w + x * 3
            val r = intArrayOf(
                if (bend && d == b) d else e, if (bend && (d == b && e != c || b == f && e != a)) b else e, if (bend && b == f) f else e,
                if (bend && (d == b && e != g || d == hh && e != a)) d else e, e, if (bend && (b == f && e != i || hh == f && e != c)) f else e,
                if (bend && d == hh) d else e, if (bend && (d == hh && e != i || hh == f && e != g)) hh else e, if (bend && hh == f) f else e)
            for (n in 0..8) out.px[to + n / 3 * out.w + n % 3] = r[n]
        }
        return out
    }

    /** Draws [s] with its corner at ([x], [y]), only inside [clip], with the colour [swap] changed to [with]. */
    fun draw(s: Pixels, x: Int, y: Int, clip: Box = Box(0, 0, w, h), swap: Int = 0, with: Int = 0) {
        val from = if (s.k == k) s else s.twice
        val top = y * k
        for (row in max(top, max(0, clip.y * k)) until min(top + from.h * from.k, min(tall, clip.bottom * k))) drawRow(from, row - top, x * k, row, max(0, clip.x * k), min(wide, clip.right * k), swap, with)
    }

    /** Draws [s] with every row moved sideways by [bend], with the colour [swap] changed to [with]. */
    inline fun drawBent(s: Pixels, x: Int, y: Int, swap: Int = 0, with: Int = 0, bend: (Int) -> Int) {
        for (row in max(y, 0) until min(y + s.h, h)) drawRow(s, row - y, x + bend(row - y), row, 0, w, swap, with)
    }

    fun drawRow(s: Pixels, from: Int, x: Int, row: Int, left: Int, right: Int, swap: Int, with: Int) {
        for (col in max(x, left) until min(x + s.w * s.k, right)) {
            val c = s.px[from * s.w * s.k + col - x]
            if (c < 0) px[row * w * k + col] = if (c == swap) with else c // a set top bit means the pixel is there
        }
    }

    /** Draws [s] turned by [angle] about its middle, which lands on ([cx], [cy]). */
    fun drawTurned(s: Pixels, cx: Int, cy: Int, angle: Double) {
        val from = if (k == 1) s else s.twice
        val c = cos(angle).toFloat()
        val n = sin(angle).toFloat()
        val r = from.w / 2
        for (dy in -r..r) for (dx in -r..r) {
            val u = (c * dx + n * dy + from.w / 2f).toInt()
            val v = (c * dy - n * dx + from.h / 2f).toInt()
            if (u in 0 until from.w && v in 0 until from.h) from.px[v * from.w + u].let { if (it ushr 24 > 127) fine(cx * k + dx, cy * k + dy, 1, 1, it) }
        }
    }

    fun part(x: Int, y: Int, width: Int, height: Int): Pixels {
        val out = Pixels(width, height)
        for (row in 0 until height) px.copyInto(out.px, row * width, (y + row) * w + x, (y + row) * w + x + width)
        return out
    }

    fun text(s: String, x: Int, y: Int, c: Int, size: Int = 1) {
        var at = x
        val n = size * k
        for (ch in s.uppercase()) {
            val code = if (ch in ' '..'Z') ch - ' ' else 31
            val glyph = GLYPHS.getOrPut(code * 64 + n) {
                Pixels(5, 7).also { g -> for (col in 0 until 5) for (row in 0 until 7) if (FONT[code * 5 + col].code shr row and 1 == 1) g.px[row * 5 + col] = -1 }.let { g -> if (n > 3 && n % 2 == 0) g.twice().blown(n / 2) else g.grown(n) } // big letters keep their blocks
            }
            for (row in 0 until glyph.h) {
                var from = 0
                while (from < glyph.w) {
                    if (glyph.px[row * glyph.w + from] == 0) { from++; continue }
                    var to = from + 1
                    while (to < glyph.w && glyph.px[row * glyph.w + to] != 0) to++
                    fine(at * k + from, y * k + row, to - from, 1, c)
                    from = to
                }
            }
            at += 6 * size
        }
    }

    fun centred(s: String, cx: Int, y: Int, c: Int, size: Int = 1) = text(s, cx - (s.length * 6 - 1) * size / 2, y, c, size)

    companion object {
        const val INK = 0xFF2A1B5E.toInt()
        private val GLYPHS = java.util.concurrent.ConcurrentHashMap<Int, Pixels>()

        fun mix(a: Int, b: Int, t: Float): Int {
            fun at(shift: Int) = ((a shr shift and 255) * (1 - t) + (b shr shift and 255) * t).roundToInt() shl shift
            return 0xFF000000.toInt() or at(16) or at(8) or at(0)
        }

        /** The common 5x7 letters, space to Z, five columns each with the top row in the lowest bit. */
        private val FONT = ("0000000000" + "00005F0000" + "0007000700" + "147F147F14" + "242A7F2A12" + "2313086462" + "3649552250" +
            "0005030000" + "001C224100" + "0041221C00" + "14083E0814" + "08083E0808" + "0050300000" + "0808080808" + "0060600000" + "2010080402" +
            "3E5149453E" + "00427F4000" + "4261514946" + "2141454B31" + "1814127F10" + "2745454539" + "3C4A494930" + "0171090503" +
            "3649494936" + "064949291E" + "0036360000" + "0056360000" + "0814224100" + "1414141414" + "0041221408" + "0201510906" +
            "324979413E" + "7E1111117E" + "7F49494936" + "3E41414122" + "7F4141221C" + "7F49494941" + "7F09090901" + "3E4149497A" +
            "7F0808087F" + "00417F4100" + "2040413F01" + "7F08142241" + "7F40404040" + "7F020C027F" + "7F0408107F" + "3E4141413E" +
            "7F09090906" + "3E4151215E" + "7F09192946" + "4649494931" + "01017F0101" + "3F4040403F" + "1F2040201F" + "3F4038403F" +
            "6314081463" + "0708700807" + "6151494543").chunked(2).map { it.toInt(16).toChar() }.joinToString("")
    }
}
