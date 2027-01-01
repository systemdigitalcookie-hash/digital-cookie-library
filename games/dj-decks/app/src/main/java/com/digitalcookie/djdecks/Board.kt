package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

/** What the fingers do to the decks. Every finger holds the one control it came down on until it lifts. */
class Board(val mixer: Mixer, private val songs: Songs) {
    interface Songs {
        /** The person's own songs first, then ours. */
        val all: List<Song>
        /** Reads a song and puts it on a deck, in its own time. */
        fun load(deck: Int, song: Song)
        /** Lets the person choose files to bring in. */
        fun import(deck: Int)
        fun remove(song: Song)
    }

    lateinit var layout: Layout
    /** Deck whose song list is open, or -1. */
    var list = -1
        private set
    /** How far the list is scrolled, in art pixels. */
    var scroll = 0f
        private set
    /** An own song whose X was tapped once; a second tap removes it. */
    var removing: Song? = null
        private set
    /** What to show in place of a deck's title while a song is being read. */
    val busy = arrayOfNulls<String>(2)

    private class Hold(val control: Control, var x: Float, var y: Float, var angle: Double)
    private val holds = HashMap<Int, Hold>()
    private var lastTap: Control? = null
    private var lastTapAt = 0L

    private class Swipe(val finger: Int, val x: Float, val y: Float, var lastY: Float, var moved: Boolean = false)
    private var swipe: Swipe? = null

    val songList get() = songs.all

    fun openList(deck: Int) {
        list = deck
        scroll = 0f
        removing = null
    }

    fun pressed(c: Control) = holds.values.any { it.control === c }

    fun down(finger: Int, x: Float, y: Float, at: Long) {
        if (list >= 0 && (x to y) in layout.bodies[list]) {
            if (swipe == null) swipe = Swipe(finger, x, y, y)
            return
        }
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
            Kind.SONGS -> openList(control.deck)
            Kind.STRIP -> deck.goTo(((x - control.box.x) / control.box.w).toDouble().coerceIn(0.0, .999))
            Kind.PITCH -> if (twice) { deck.follows = null; deck.pitch = 1.0 }
            Kind.BASS -> if (twice) deck.bass = .5f
            Kind.VOLUME, Kind.CROSSFADER -> {}
        }
    }

    fun move(finger: Int, x: Float, y: Float) {
        swipe?.takeIf { it.finger == finger }?.let {
            if (abs(y - it.y) > 4) it.moved = true
            if (it.moved && list >= 0) {
                val most = (songList.size + 1) * ROW - layout.listArea(list).h
                scroll = (scroll + it.lastY - y).coerceIn(0f, max(0, most).toFloat())
            }
            it.lastY = y
            return
        }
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
        swipe?.takeIf { it.finger == finger }?.let {
            swipe = null
            if (!it.moved && list >= 0) tapList(it.x, it.y)
            return
        }
        val hold = holds.remove(finger) ?: return
        if (hold.control.kind == Kind.PLATTER && holds.values.none { it.control === hold.control }) mixer.decks[hold.control.deck].letGo()
    }

    fun upAll() {
        swipe = null
        holds.keys.toList().forEach(::up)
    }

    private fun tapList(x: Float, y: Float) {
        val deck = list
        val area = layout.listArea(deck)
        val asking = removing
        removing = null
        if (y < area.y) { list = -1; return }
        val row = ((y - area.y + scroll) / ROW).toInt()
        if (row == 0) { list = -1; return songs.import(deck) }
        val song = songList.getOrNull(row - 1) ?: return
        if (song.file != null && x > area.right - if (asking === song) 54 else 26) {
            if (asking === song) songs.remove(song) else removing = song
        } else {
            list = -1
            songs.load(deck, song)
        }
    }

    private fun angle(c: Control, x: Float, y: Float) = atan2((y - c.box.cy).toDouble(), (x - c.box.cx).toDouble())

    companion object {
        /** A record at 33 1/3 turns a minute. */
        const val SECONDS_PER_TURN = 1.8
        /** Height of a row in the song list. */
        const val ROW = 29
        const val PITCH_RANGE = .16
        /** Size of a fader's cap along its travel. */
        const val CAP = 13
    }
}
