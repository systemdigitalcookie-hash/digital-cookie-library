package com.digitalcookie.djdecks

import kotlin.math.hypot
import kotlin.math.min

class Box(val x: Int, val y: Int, val w: Int, val h: Int) {
    val right get() = x + w
    val bottom get() = y + h
    val cx get() = x + w / 2
    val cy get() = y + h / 2
    fun grown(by: Int) = Box(x - by, y - by, w + 2 * by, h + 2 * by)
    operator fun contains(p: Pair<Float, Float>) = p.first >= x && p.first < right && p.second >= y && p.second < bottom
}

enum class Kind {
    PLATTER, PITCH, VOLUME, BASS, CROSSFADER,
    PLAY, CUE, SYNC, SONGS,
    /** The whole song in small, and the song passing the needle: both can be slid. */
    STRIP, WAVE,
    PAD, EFFECT, LOOP, SHORTER, LONGER,
    SLOWER, AUTO, FASTER, RECORD, MIC, REPLAY, CLUB, DROP,
    /** Two little recordings to play over the music; the deck number tells them apart. */
    CLIP, LIGHTS,
}

class Control(val kind: Kind, val deck: Int, val box: Box) {
    /** Platters are round; the thin song strip is easier to hit than it looks. */
    fun hit(x: Float, y: Float): Boolean = when (kind) {
        Kind.PLATTER -> hypot(x - box.cx, y - box.cy) <= box.w / 2f
        Kind.STRIP -> (x to y) in Box(box.x - 3, box.y - 7, box.w + 6, box.h + 11)
        else -> (x to y) in box.grown(1)
    }
}

/**
 * Where everything goes, in art pixels. Show (sky, DJ, waves) on top, decks below.
 * Half folded, the crease from [creaseTop] to [creaseBottom] divides the two and is left empty.
 */
class Layout(val w: Int, val h: Int, creaseTop: Int = -1, creaseBottom: Int = -1) {
    private val folded = creaseTop > 0
    /** Whether there is room for BASS and VOL above the knobs and faders. */
    val words get() = !folded
    val show: Box
    val desk: Box
    val waves: List<Box>
    val info: List<Box>
    val bodies: List<Box>
    val mixer: Box
    val controls = mutableListOf<Control>()

    init {
        val deckW = (w - (w / 5).coerceIn(78, 100)) / 2
        val inner = deckW - 10
        val rows = if (!folded && h > w) 2 else 1
        // Flat: record, then pad and loop, then buttons. Half folded there is less height, so the pad goes beside the record.
        val under = if (folded) GAP + 24 + 3 + BUTTON + 5 else GAP + PAD + GAP + rows * (BUTTON + 2) + 3
        val room = if (folded) h - creaseBottom - 6 else h * (if (h > w) 61 else 59) / 100
        val platter = min(if (folded) inner - 56 - GAP else inner - PITCH - GAP, room - 5 - under)
        val deskTop = if (folded) creaseBottom + 6 else h - (5 + platter + under)

        show = Box(0, 0, w, if (folded) creaseTop - 6 else deskTop - 2)
        desk = Box(0, deskTop, w, h - deskTop)
        mixer = Box(deckW, deskTop, w - 2 * deckW, desk.h)
        bodies = listOf(Box(0, deskTop, deckW, desk.h), Box(w - deckW, deskTop, deckW, desk.h))
        val waveH = (show.h / 8).coerceIn(18, 34)
        waves = List(2) { Box(4, show.bottom - 4 - (2 - it) * (waveH + 2), w - 8, waveH) }
        val infoW = min((w - 104) / 2, 150)
        info = List(2) { Box(if (it == 0) 4 else w - 4 - infoW, 6, infoW, 46) }

        val dropH = if (folded) 24 else 30
        for (d in 0..1) {
            val left = bodies[d].x + 5
            val right = bodies[d].right - 5
            val top = deskTop + 5
            fun add(kind: Kind, x: Int, y: Int, w: Int, h: Int) { controls += Control(kind, d, Box(x, y, w, h)) }
            /** The same place seen from the outer edge, so the right deck mirrors the left one. */
            fun outer(kind: Kind, from: Int, y: Int, w: Int, h: Int) = add(kind, if (d == 0) left + from else right - from - w, y, w, h)

            val next = top + platter + GAP
            if (folded) {
                val side = inner - platter - GAP
                outer(Kind.PLATTER, side + GAP, top, platter, platter)
                val pad = min(side, platter - 48)
                outer(Kind.PAD, 0, top, side, pad)
                outer(Kind.EFFECT, 0, top + pad + 3, side, 22)
                outer(Kind.PITCH, 0, top + platter - 20, side, 20)
                loopRow(d, left, next, inner, 24)
            } else {
                outer(Kind.PITCH, 0, top + 1, PITCH, platter - 2)
                outer(Kind.PLATTER, PITCH + GAP + (inner - PITCH - GAP - platter) / 2, top, platter, platter)
                outer(Kind.PAD, 0, next, PAD, PAD)
                val column = inner - PAD - GAP
                outer(Kind.EFFECT, PAD + GAP, next, column, PAD / 2 - 2)
                loopRow(d, if (d == 0) left + PAD + GAP else left, next + PAD / 2 + 1, column, PAD / 2 - 1)
            }
            val buttons = listOf(Kind.PLAY, Kind.CUE, Kind.SYNC, Kind.SONGS)
            val perRow = 4 / rows
            val bw = (inner + 2) / perRow
            buttons.forEachIndexed { i, kind ->
                add(kind, left + i % perRow * bw, bodies[d].bottom - 3 - (rows - i / perRow) * (BUTTON + 2), bw - 2, BUTTON)
            }

            val half = mixer.w / 2
            val x = mixer.x + d * half
            val knob = min(half - 10, if (folded) 27 else 31)
            // half folded there is no height for the words above the knobs and faders
            val knobTop = mixer.y + if (folded) 34 else 43
            add(Kind.BASS, x + (half - knob) / 2, knobTop, knob, knob)
            val faderTop = knobTop + knob + if (folded) 4 else 13
            add(Kind.VOLUME, x + (half - 24) / 2 + if (d == 0) -4 else 4, faderTop, 24, mixer.bottom - 40 - dropH - 3 - faderTop)
            add(Kind.STRIP, info[d].x + 4, info[d].y + 29, info[d].w - 8, 13)
            controls += Control(Kind.WAVE, d, waves[d])
        }
        val third = if (mixer.w < 84) 16 else 18
        val row = Box(mixer.x + 4, mixer.y + 4, mixer.w - 8, 27)
        controls += Control(Kind.SLOWER, 0, Box(row.x, row.y, third, row.h))
        controls += Control(Kind.AUTO, 0, Box(row.x + third + 1, row.y, row.w - 2 * third - 2, row.h))
        controls += Control(Kind.FASTER, 0, Box(row.right - third, row.y, third, row.h))
        controls += Control(Kind.CROSSFADER, 0, Box(mixer.x + 5, mixer.bottom - 32, mixer.w - 10, 26))
        controls += Control(Kind.DROP, 0, Box(mixer.x + 4, mixer.bottom - 35 - dropH, mixer.w - 8, dropH))
        controls += Control(Kind.RECORD, 0, Box(4, info[0].bottom + 4, 58, 20))
        controls += Control(Kind.MIC, 0, Box(65, info[0].bottom + 4, 42, 20))
        controls += Control(Kind.CLUB, 0, Box(w - 109, info[1].bottom + 4, 44, 20))
        val second = info[0].bottom + 27
        val rowH = min(28, waves[0].y - 3 - second)
        for (i in 0..1) controls += Control(Kind.CLIP, i, Box(4 + i * 52, second, if (i == 0) 50 else 51, rowH))
        controls += Control(Kind.LIGHTS, 0, Box(w - 109, second, 105, min(rowH, 20)))
        controls += Control(Kind.REPLAY, 0, Box(w - 62, info[1].bottom + 4, 58, 20))
    }

    private fun loopRow(d: Int, x: Int, y: Int, w: Int, h: Int) {
        val end = if (w > 120) 34 else 19
        controls += Control(Kind.SHORTER, d, Box(x, y, end, h))
        controls += Control(Kind.LOOP, d, Box(x + end + 2, y, w - 2 * end - 4, h))
        controls += Control(Kind.LONGER, d, Box(x + w - end, y, end, h))
    }

    fun box(kind: Kind, deck: Int = 0) = controls.first { it.kind == kind && it.deck == deck }.box

    /** The song list covers one whole deck; its rows scroll in this part of it. */
    fun listArea(deck: Int) = bodies[deck].let { Box(it.x + 5, it.y + 19, it.w - 10, it.h - 23) }

    private companion object {
        const val GAP = 4
        const val PITCH = 20
        const val PAD = 58
        const val BUTTON = 28
    }
}
