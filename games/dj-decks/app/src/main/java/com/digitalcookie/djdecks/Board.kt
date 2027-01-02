package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

/** What the fingers do to the decks. Every finger holds the one control it came down on until it lifts. */
class Board(val mixer: Mixer, val songs: Songs) {
    interface Songs {
        /** The person's own songs first, then ours. */
        val all: List<Song>
        /** Reads a song and puts it on a deck, in its own time. */
        fun load(deck: Int, song: Song)
        /** Lets the person choose files to bring in. */
        fun import(deck: Int)
        fun remove(song: Song)
        /** The songs that play by themselves after this one. */
        val queue: Queue
        /** Whether the night club on the phone's front screen is switched on. */
        val club: Boolean
        fun toggleClub()
        /** Pauses the music and records the person's voice into clip [i] until [stopClip]. */
        fun startClip(i: Int)
        fun stopClip()
        fun clearClip(i: Int)
        /** The clip being filled, or -1. */
        val clip: Int
        /** How full it is, 0..1, or negative while the mic is still opening. */
        val clipPart: Float
        /** How loud the voice is just now. */
        val voice: Float
    }

    lateinit var layout: Layout
    var school: School? = null
    /** Takes a finger that is meant for the school's own words and buttons. */
    var schoolTap: (Float, Float, Long) -> Boolean = { _, _, _ -> false }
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

    /** Something that just happened, for the DJ to react to. */
    enum class Moment { PLAY, STOP, CUE, SPOT, LOOP, LOAD, MATCH }
    var moment = Moment.LOAD
        private set
    var momentAt = Long.MIN_VALUE / 2
        private set
    /** The deck it happened on, or -1. */
    var momentDeck = -1
        private set

    fun happened(what: Moment, at: Long, deck: Int = -1) { moment = what; momentAt = at; momentDeck = deck }

    /** A small answer for the fingertip: a tick while turning, a click for a button, a thud for the big ones. */
    enum class Touch { TICK, CLICK, THUD }
    var feel: (Touch) -> Unit = {}

    private class Hold(val control: Control, var x: Float, var y: Float, var angle: Double, val at: Long, val hadSpot: Boolean) {
        /** How far the record was turned since the last tick under the finger. */
        var unfelt = 0.0
        val onClip = control.kind == Kind.CLIP
    }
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
    /** Where a finger is moving a knob or slider, as parts of the width and height, for the DJ to watch. */
    val gaze get() = holds.values.firstOrNull { it.control.kind in SLIDERS }?.let { it.x / layout.w.toDouble() to it.y / layout.h.toDouble() }
    class Finger(val kind: Kind, val deck: Int, val x: Float, val y: Float)
    val fingers get() = holds.values.map { Finger(it.control.kind, it.control.deck, it.x, it.y) }
    val touched get() = holds.isNotEmpty() || swipe != null

    fun down(finger: Int, x: Float, y: Float, at: Long) {
        if (schoolTap(x, y, at)) { feel(Touch.CLICK); return }
        if (list >= 0 && (x to y) in layout.bodies[list]) {
            if (swipe == null) swipe = Swipe(finger, x, y, y)
            return
        }
        val control = layout.controls.firstOrNull { it.hit(x, y) } ?: return
        school?.let { if (it.running && !it.allows(control)) { it.stray(at); feel(Touch.TICK); return } }
        val deck = mixer.decks[control.deck]
        holds[finger] = Hold(control, x, y, angle(control, x, y), at, if (control.kind == Kind.CLIP) mixer.clips[control.deck] != null else deck.spot >= 0)
        val twice = lastTap === control && at - lastTapAt < 300
        lastTap = control
        feel(when (control.kind) { Kind.PLAY, Kind.CUE, Kind.LOOP -> Touch.THUD; Kind.PITCH, Kind.VOLUME, Kind.BASS, Kind.CROSSFADER -> Touch.TICK; else -> Touch.CLICK })
        lastTapAt = at
        when (control.kind) {
            Kind.PLATTER, Kind.WAVE -> deck.grab()
            Kind.PLAY -> if (deck.track != null) {
                if (deck.playing) deck.playing = false else mixer.start(deck)
                happened(if (deck.playing) Moment.PLAY else Moment.STOP, at, control.deck)
            }
            Kind.CUE -> if (deck.track != null) {
                happened(if (deck.spot < 0) Moment.SPOT else Moment.CUE, at, control.deck)
                deck.cue()
            }
            Kind.SYNC -> if (deck.follows != null) deck.follows = null else { deck.follow(mixer.decks[1 - control.deck]); happened(Moment.MATCH, at) }
            Kind.SONGS -> openList(control.deck)
            Kind.STRIP -> slide(control, deck, x)
            Kind.PAD -> { touchPad(control, deck, x, y); deck.pad.on = true }
            Kind.EFFECT -> deck.pad.effect = Effect.entries[(deck.pad.effect.ordinal + 1) % Effect.entries.size]
            Kind.LOOP -> { deck.toggleLoop(); if (deck.loop != null) happened(Moment.LOOP, at, control.deck) }
            Kind.SHORTER -> deck.resizeLoop(longer = false)
            Kind.LONGER -> deck.resizeLoop(longer = true)
            Kind.SLOWER -> mixer.stepBpm(up = false)
            Kind.FASTER -> mixer.stepBpm(up = true)
            Kind.AUTO -> {
                mixer.auto = !mixer.auto
                if (!mixer.auto) mixer.decks.forEach { it.follows = null }
                else if (mixer.decks.all { it.playing }) { mixer.leader.let { lead -> mixer.decks.first { it !== lead }.follow(lead) }; happened(Moment.MATCH, at) }
            }
            Kind.CLUB -> songs.toggleClub()
            Kind.LEARN -> { list = -1; school?.openMenu() }
            Kind.CLIP -> if (mixer.clips[control.deck] != null) mixer.clips.play(control.deck) else if (songs.clip < 0) songs.startClip(control.deck)
            Kind.PITCH -> if (twice) { deck.follows = null; deck.pitch = 1.0 }
            Kind.BASS -> if (twice) deck.bass = .5f
            Kind.VOLUME, Kind.CROSSFADER -> {}
        }
    }

    /** How close a held clip is to being cleared, 0..1. */
    fun clearing(i: Int, millis: Long): Float {
        val hold = holds.values.firstOrNull { it.onClip && it.control.deck == i && it.hadSpot } ?: return 0f
        val part = ((millis - hold.at - 500) / 900f).coerceIn(0f, 1f)
        if (part >= 1f && mixer.clips[i] != null) { songs.clearClip(i); feel(Touch.THUD) }
        return if (mixer.clips[i] == null) 0f else part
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
                hold.unfelt += abs(turned)
                if (hold.unfelt > PI / 14) { hold.unfelt = 0.0; feel(Touch.TICK) }
                deck.turn(turned / (2 * PI) * SECONDS_PER_TURN * track.rate)
            }
            Kind.WAVE -> deck.track?.let { deck.turn(-dx * it.rate * deck.pitch / WAVE_SPEED) }
            Kind.STRIP -> if (abs(dx) > 0) slide(hold.control, deck, x)
            Kind.PAD -> { val was = deck.pad.step; touchPad(hold.control, deck, x, y); if (deck.pad.step !== was) feel(Touch.TICK) }
            Kind.PITCH -> if (abs(dy) + abs(dx) > 0) {
                deck.follows = null
                val moved = if (box.h > box.w) dy / (box.h - CAP) else dx / (box.w - CAP)
                deck.pitch = (deck.pitch.coerceIn(1 - PITCH_RANGE, 1 + PITCH_RANGE) + moved * 2 * PITCH_RANGE)
                    .coerceIn(1 - PITCH_RANGE, 1 + PITCH_RANGE)
            }
            Kind.VOLUME -> deck.volume = (deck.volume - dy / (box.h - CAP)).coerceIn(0f, 1f)
            Kind.BASS -> deck.bass = (deck.bass - (dy - dx) / 70).coerceIn(0f, 1f)
            Kind.CROSSFADER -> {
                val was = mixer.crossfader
                mixer.crossfader = (was + dx / (box.w - CAP)).coerceIn(0f, 1f)
                val now = mixer.crossfader
                // felt at both ends and in the middle
                if ((now == 0f || now == 1f) && now != was || (was < .5f) != (now < .5f)) feel(Touch.TICK)
            }
            else -> {}
        }
        hold.x = x
        hold.y = y
    }

    fun up(finger: Int, at: Long = 0) {
        swipe?.takeIf { it.finger == finger }?.let {
            swipe = null
            if (!it.moved && list >= 0) tapList(it.x, it.y, at)
            return
        }
        val hold = holds.remove(finger) ?: return
        val deck = mixer.decks[hold.control.deck]
        fun last(vararg kinds: Kind) = hold.control.kind in kinds && holds.values.none { it.control.deck == hold.control.deck && it.control.kind in kinds }
        if (last(Kind.PLATTER, Kind.WAVE)) deck.letGo()
        if (last(Kind.PAD)) deck.pad.on = false
        if (hold.control.kind == Kind.CLIP && songs.clip == hold.control.deck) songs.stopClip()
        // holding CUE lets go of the remembered spot
        if (hold.control.kind == Kind.CUE && hold.hadSpot && at - hold.at > 600) deck.forgetSpot()
    }

    fun upAll() {
        swipe = null
        holds.keys.toList().forEach { up(it) }
    }

    private fun slide(c: Control, deck: Deck, x: Float) = deck.goTo(((x - c.box.x) / c.box.w).toDouble().coerceIn(0.0, .999))

    private fun touchPad(c: Control, deck: Deck, x: Float, y: Float) {
        deck.pad.x = ((x - c.box.x) / c.box.w).coerceIn(0f, 1f)
        deck.pad.y = (1 - (y - c.box.y) / c.box.h).coerceIn(0f, 1f)
    }

    private fun tapList(x: Float, y: Float, at: Long) {
        val deck = list
        val area = layout.listArea(deck)
        val asking = removing
        removing = null
        if (y < area.y) {
            if (songs.queue.songs.isNotEmpty() && x > area.right - 60 && x < area.right - 18) { songs.queue.clear(at); feel(Touch.CLICK) } else list = -1
            return
        }
        val row = ((y - area.y + scroll) / ROW).toInt()
        if (row == 0) { list = -1; return songs.import(deck) }
        val song = songList.getOrNull(row - 1) ?: return
        if (asking !== song && x > area.right - 4 - QUEUE) {
            songs.queue.toggle(song, at)
            feel(Touch.CLICK)
        } else if (song.file != null && x > area.right - if (asking === song) 54 else 4 + QUEUE + CROSS) {
            if (asking === song) songs.remove(song) else removing = song
        } else {
            list = -1
            songs.load(deck, song)
        }
    }

    private fun angle(c: Control, x: Float, y: Float) = atan2((y - c.box.cy).toDouble(), (x - c.box.cx).toDouble())

    companion object {
        private val SLIDERS = setOf(Kind.PITCH, Kind.VOLUME, Kind.BASS, Kind.CROSSFADER, Kind.STRIP)
        /** A record at 33 1/3 turns a minute. */
        const val SECONDS_PER_TURN = 1.8
        /** Height of a row in the song list. */
        const val ROW = 29
        /** Width of the queue button and of the X in it. */
        const val QUEUE = 26
        const val CROSS = 18
        const val PITCH_RANGE = .16
        /** Waves move this many art pixels a second. */
        const val WAVE_SPEED = 50.0
        /** Size of a fader's cap along its travel. */
        const val CAP = 13
    }
}
