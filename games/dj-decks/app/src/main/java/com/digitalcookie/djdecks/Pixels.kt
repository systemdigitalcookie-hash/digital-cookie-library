package com.digitalcookie.djdecks

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A small picture of ARGB pixels that can be drawn on. Pixels are either there or not: no blending. */
class Pixels(val w: Int, val h: Int, val px: IntArray = IntArray(w * h)) {
    fun dot(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }

    fun fill(x: Int, y: Int, width: Int, height: Int, c: Int) {
        val from = max(x, 0)
        val to = min(x + width, w)
        if (from < to) for (row in max(y, 0) until min(y + height, h)) px.fill(c, row * w + from, row * w + to)
    }

    fun fill(b: Box, c: Int) = fill(b.x, b.y, b.w, b.h, c)

    /** A box with clipped corners, an ink line round it and a flat [c] inside. */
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

    fun panel(b: Box, c: Int, ink: Int = INK) {
        fill(b.x + 1, b.y, b.w - 2, b.h, ink)
        fill(b.x, b.y + 1, b.w, b.h - 2, ink)
        fill(b.x + 1, b.y + 1, b.w - 2, b.h - 2, c)
    }

    fun disc(cx: Int, cy: Int, r: Int, c: Int) {
        for (dy in -r..r) {
            val half = sqrt((r + .5f) * (r + .5f) - dy * dy).toInt()
            fill(cx - half, cy + dy, 2 * half + 1, 1, c)
        }
    }

    fun line(x0: Int, y0: Int, x1: Int, y1: Int, c: Int, thick: Int = 1) {
        val steps = max(abs(x1 - x0), abs(y1 - y0)).coerceAtLeast(1)
        for (i in 0..steps) fill(x0 + (x1 - x0) * i / steps - thick / 2, y0 + (y1 - y0) * i / steps - thick / 2, thick, thick, c)
    }

    /** Draws [s] with its corner at ([x], [y]), only inside [clip], with the colour [swap] changed to [with]. */
    fun draw(s: Pixels, x: Int, y: Int, clip: Box = Box(0, 0, w, h), swap: Int = 0, with: Int = 0) {
        for (row in max(y, max(0, clip.y)) until min(y + s.h, min(h, clip.bottom))) drawRow(s, row - y, x, row, max(0, clip.x), min(w, clip.right), swap, with)
    }

    /** Draws [s] with every row moved sideways by [bend], with the colour [swap] changed to [with]. */
    inline fun drawBent(s: Pixels, x: Int, y: Int, swap: Int = 0, with: Int = 0, bend: (Int) -> Int) {
        for (row in max(y, 0) until min(y + s.h, h)) drawRow(s, row - y, x + bend(row - y), row, 0, w, swap, with)
    }

    fun drawRow(s: Pixels, from: Int, x: Int, row: Int, left: Int, right: Int, swap: Int, with: Int) {
        for (col in max(x, left) until min(x + s.w, right)) {
            val c = s.px[from * s.w + col - x]
            if (c < 0) px[row * w + col] = if (c == swap) with else c // a set top bit means the pixel is there
        }
    }

    /** Draws [s] turned by [angle] about its middle, which lands on ([cx], [cy]). */
    fun drawTurned(s: Pixels, cx: Int, cy: Int, angle: Double) {
        val c = cos(angle).toFloat()
        val n = sin(angle).toFloat()
        val r = s.w / 2
        for (dy in -r..r) for (dx in -r..r) {
            val u = (c * dx + n * dy + s.w / 2f).toInt()
            val v = (c * dy - n * dx + s.h / 2f).toInt()
            if (u in 0 until s.w && v in 0 until s.h) s.px[v * s.w + u].let { if (it ushr 24 > 127) dot(cx + dx, cy + dy, it) }
        }
    }

    fun part(x: Int, y: Int, width: Int, height: Int): Pixels {
        val out = Pixels(width, height)
        for (row in 0 until height) px.copyInto(out.px, row * width, (y + row) * w + x, (y + row) * w + x + width)
        return out
    }

    fun text(s: String, x: Int, y: Int, c: Int, size: Int = 1) {
        var at = x
        for (ch in s.uppercase()) {
            val glyph = (if (ch in ' '..'Z') ch - ' ' else 31) * 5
            for (col in 0 until 5) for (row in 0 until 7) {
                if (FONT[glyph + col].code shr row and 1 == 1) fill(at + col * size, y + row * size, size, size, c)
            }
            at += 6 * size
        }
    }

    fun centred(s: String, cx: Int, y: Int, c: Int, size: Int = 1) = text(s, cx - (s.length * 6 - 1) * size / 2, y, c, size)

    companion object {
        const val INK = 0xFF2A1B5E.toInt()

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
