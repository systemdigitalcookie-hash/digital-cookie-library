package com.digitalcookie.djdecks

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class Box(val x: Int, val y: Int, val w: Int, val h: Int) {
    val right get() = x + w
    val bottom get() = y + h
    val cx get() = x + w / 2
    val cy get() = y + h / 2
    fun grown(by: Int) = Box(x - by, y - by, w + 2 * by, h + 2 * by)
    operator fun contains(p: Pair<Float, Float>) = p.first >= x && p.first < right && p.second >= y && p.second < bottom
}

enum class Kind { PLATTER, PITCH, VOLUME, BASS, PLAY, CUE, SYNC, SONGS, STRIP, CROSSFADER }

class Control(val kind: Kind, val deck: Int, val box: Box) {
    /** Platters are round. */
    fun hit(x: Float, y: Float): Boolean =
        if (kind == Kind.PLATTER) hypot(x - box.cx, y - box.cy) <= box.w / 2f else (x to y) in box.grown(2)
}

/**
 * Where everything goes, in art pixels. Show (sky, DJ, waves) on top, decks below.
 * Half folded, the crease from [creaseTop] to [creaseBottom] divides the two and is left empty.
 */
class Layout(val w: Int, val h: Int, creaseTop: Int = -1, creaseBottom: Int = -1) {
    val show: Box
    val desk: Box
    val waves: List<Box>
    val info: List<Box>
    val bodies: List<Box>
    val mixer: Box
    val controls: List<Control>

    init {
        val mixW = (w * .25f).toInt().coerceIn(76, 104)
        val deckW = (w - mixW) / 2
        val folded = creaseTop > 0
        val pitchW = 20
        val widest = deckW - pitchW - 14
        // Two rows of big buttons where there is height for them, one row otherwise.
        val wanted = widest + 2 * 32 + 16
        val deskTop = if (folded) creaseBottom + 6 else h - min(wanted, h * 6 / 10)
        show = Box(0, 0, w, if (folded) creaseTop - 6 else deskTop - 2)
        desk = Box(0, deskTop, w, h - deskTop)
        val rows = if (desk.h >= wanted - 8) 2 else 1
        val buttonH = min(30, desk.h / 5)
        val platter = min(widest, desk.h - rows * (buttonH + 2) - 12)

        mixer = Box(deckW, deskTop, w - 2 * deckW, desk.h)
        bodies = listOf(Box(0, deskTop, deckW, desk.h), Box(w - deckW, deskTop, deckW, desk.h))
        val waveH = (show.h / 6).coerceIn(18, 34)
        waves = List(2) { Box(4, show.bottom - 4 - (2 - it) * (waveH + 2), w - 8, waveH) }
        val infoW = min((w - 104) / 2, 150)
        info = List(2) { Box(if (it == 0) 4 else w - 4 - infoW, 6, infoW, 44) }

        controls = buildList {
            for (d in 0..1) {
                val body = bodies[d]
                val outer = if (d == 0) body.x + 5 else body.right - 5 - pitchW
                val areaX = if (d == 0) outer + pitchW else body.x
                val areaW = deckW - pitchW - 5
                val buttonsH = rows * (buttonH + 2)
                val top = body.y + 5
                val spare = desk.h - 5 - platter - buttonsH - 4
                add(Control(Kind.PLATTER, d, Box(areaX + (areaW - platter) / 2, top + max(0, spare / 2), platter, platter)))
                add(Control(Kind.PITCH, d, Box(outer, top + 2, pitchW, desk.h - buttonsH - 14)))
                val kinds = listOf(Kind.PLAY, Kind.CUE, Kind.SYNC, Kind.SONGS)
                val perRow = 4 / rows
                val bw = (deckW - 8) / perRow
                kinds.forEachIndexed { i, kind ->
                    add(Control(kind, d, Box(body.x + 5 + i % perRow * bw, body.bottom - 3 - buttonsH + i / perRow * (buttonH + 2), bw - 2, buttonH)))
                }
                val half = mixer.w / 2
                val x = mixer.x + d * half
                val knob = min(half - 10, 34)
                add(Control(Kind.BASS, d, Box(x + (half - knob) / 2, mixer.y + 16, knob, knob)))
                val crossTop = mixer.bottom - 34
                val faderTop = mixer.y + 16 + knob + 14
                add(Control(Kind.VOLUME, d, Box(x + (half - 24) / 2 + if (d == 0) -4 else 4, faderTop, 24, crossTop - 6 - faderTop)))
                add(Control(Kind.STRIP, d, Box(info[d].x + 4, info[d].y + 29, info[d].w - 8, 11)))
            }
            add(Control(Kind.CROSSFADER, 0, Box(mixer.x + 5, mixer.bottom - 32, mixer.w - 10, 26)))
        }
    }

    fun box(kind: Kind, deck: Int = 0) = controls.first { it.kind == kind && it.deck == deck }.box

    /** The song list covers one whole deck. */
    fun listRows(deck: Int, count: Int): List<Box> {
        val body = bodies[deck]
        val rowH = min(34, (body.h - 22) / count)
        return List(count) { Box(body.x + 6, body.y + 18 + it * rowH, body.w - 12, rowH - 3) }
    }
}
