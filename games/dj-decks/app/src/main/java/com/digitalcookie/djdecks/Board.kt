package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/** What the fingers do to the decks. Every finger holds the one control it came down on until it lifts. */
class Board(val mixer: Mixer, private val songs: Songs) {
    /** The songs on offer; [load] may take a while and calls back through [Deck.load]. */
    interface Songs {
        val names: List<String>
        fun load(deck: Int, song: Int)
        fun pickOwn(deck: Int)
    }

    lateinit var layout: Layout
    /** Deck whose song list is open, or -1. */
    var list = -1
    /** What to show in place of a deck's title while a song is being read. */
    val busy = arrayOfNulls<String>(2)

    private class Hold(val control: Control, var x: Float, var y: Float, var angle: Double)
    private val holds = HashMap<Int, Hold>()
    private var lastTap: Control? = null
    private var lastTapAt = 0L

    val rows get() = songs.names + "MY MUSIC..."

    fun pressed(c: Control) = holds.values.any { it.control === c }

    fun down(finger: Int, x: Float, y: Float, at: Long) {
        if (list >= 0 && (x to y) in layout.bodies[list]) return tapList(x, y)
        val control = layout.controls.firstOrNull { it.hit(x, y) } ?: return
        val deck = mixer.decks[control.deck]
        holds[finger] = Hold(control, x, y, angle(control, x, y))
        val twice = lastTap === control && at - lastTapAt < 300
        lastTap = control
        lastTapAt = at
        when (control.kind) {
            Kind.PLATTER -> deck.grab()
            Kind.PLAY -> if (deck.track != null) { if (deck.playing) deck.playing = false else deck.play() }
            Kind.CUE -> deck.cue()
            Kind.SYNC -> if (deck.follows != null) deck.follows = null else deck.follow(mixer.decks[1 - control.deck])
            Kind.SONGS -> list = control.deck
            Kind.STRIP -> deck.goTo(((x - control.box.x) / control.box.w).toDouble().coerceIn(0.0, .999))
            Kind.PITCH -> if (twice) { deck.follows = null; deck.pitch = 1.0 }
            Kind.BASS -> if (twice) deck.bass = .5f
            Kind.VOLUME, Kind.CROSSFADER -> {}
        }
    }

    fun move(finger: Int, x: Float, y: Float) {
        val hold = holds[finger] ?: return
        val box = hold.control.box
        val deck = mixer.decks[hold.control.deck]
        val dx = x - hold.x
        val dy = y - hold.y
        when (hold.control.kind) {
            Kind.PLATTER -> {
                val track = deck.track ?: return
                if (hypot(x - box.cx, y - box.cy) < 6) return // the angle means nothing at the very middle
                val angle = angle(hold.control, x, y)
                var turned = angle - hold.angle
                if (turned > PI) turned -= 2 * PI
                if (turned < -PI) turned += 2 * PI
                hold.angle = angle
                deck.turn(turned / (2 * PI) * SECONDS_PER_TURN * track.rate)
            }
            Kind.PITCH -> if (abs(dy) > 0) {
                deck.follows = null
                deck.pitch = (deck.pitch.coerceIn(1 - PITCH_RANGE, 1 + PITCH_RANGE) + dy / (box.h - CAP) * 2 * PITCH_RANGE)
                    .coerceIn(1 - PITCH_RANGE, 1 + PITCH_RANGE)
            }
            Kind.VOLUME -> deck.volume = (deck.volume - dy / (box.h - CAP)).coerceIn(0f, 1f)
            Kind.BASS -> deck.bass = (deck.bass - (dy - dx) / 70).coerceIn(0f, 1f)
            Kind.CROSSFADER -> mixer.crossfader = (mixer.crossfader + dx / (box.w - CAP)).coerceIn(0f, 1f)
            Kind.STRIP, Kind.PLAY, Kind.CUE, Kind.SYNC, Kind.SONGS -> {}
        }
        hold.x = x
        hold.y = y
    }

    fun up(finger: Int) {
        val hold = holds.remove(finger) ?: return
        if (hold.control.kind == Kind.PLATTER && holds.values.none { it.control === hold.control }) mixer.decks[hold.control.deck].letGo()
    }

    fun upAll() = holds.keys.toList().forEach(::up)

    private fun tapList(x: Float, y: Float) {
        val deck = list
        val row = layout.listRows(deck, rows.size).indexOfFirst { (x to y) in it }
        list = -1
        when (row) {
            -1 -> {}
            songs.names.size -> songs.pickOwn(deck)
            else -> songs.load(deck, row)
        }
    }

    private fun angle(c: Control, x: Float, y: Float) = atan2((y - c.box.cy).toDouble(), (x - c.box.cx).toDouble())

    companion object {
        /** A record at 33 1/3 turns a minute. */
        const val SECONDS_PER_TURN = 1.8
        const val PITCH_RANGE = .16
        /** Size of a fader's cap along its travel. */
        const val CAP = 13
    }
}
