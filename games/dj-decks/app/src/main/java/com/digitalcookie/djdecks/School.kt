package com.digitalcookie.djdecks

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Teaches mixing on the real decks, with our own songs: one small move at a time, and it waits until that
 * move has been made. Only what a step is about answers to the fingers, so nothing can go astray, and when
 * the lesson is left everything is put back as it was. Runs on the screen's thread.
 */
class School(private val board: Board, private val party: () -> Party?, private val host: Host) {
    interface Host {
        /** Hands over one of our own songs, by its number, or null if it can't be read. */
        fun ours(song: Int, done: (Track?) -> Unit)
        /** Holds the queue back while a lesson is on. */
        fun hold(on: Boolean)
        /** Lessons finished so far, one bit each, kept from day to day. */
        var learned: Int
        /** Whether the offer at the start has been answered. */
        var offered: Boolean
    }

    enum class State { OFF, OFFER, MENU, LESSON, END }
    var state = State.OFF
        private set
    val running get() = state == State.LESSON || state == State.END
    var lesson = 0
        private set
    var step = 0
        private set
    val steps get() = LESSONS[lesson].size
    val learned get() = host.learned
    /** What the teacher says just now, and since when. */
    var words = ""
        private set
    var saidAt = 0L
        private set
    /** When the last step was done right; she is glad about it for a moment. */
    var praisedAt = Long.MIN_VALUE / 2
        private set
    /** When a finger came down on something that is not part of this step. */
    var strayAt = Long.MIN_VALUE / 2
        private set
    var cheerAt = Long.MIN_VALUE / 2
        private set

    private val mixer = board.mixer
    private val a = mixer.decks[0]
    private val b = mixer.decks[1]
    private var ready = false
    private var ticket = 0
    private var nextAt = 0L
    private var sinceTrue = -1L
    private var beganAt = 0L
    private var now = 0L

    /** A step: what she says, the controls it takes, which way to move them, how to tell that it is done, and how to do it for somebody who skips it. */
    private class Step(
        val say: String, val use: List<Pair<Kind, Int>>, val way: (Box) -> Char = { ' ' }, val listen: Long = 1500,
        val begin: School.() -> Unit = {}, val done: School.() -> Boolean, val skip: School.() -> Unit,
    )

    /** What to point at, with the way to move it: U, D, L, R or a blank. */
    val pointers: List<Triple<Kind, Int, Char>> get() = if (state != State.LESSON || !ready || nextAt > 0) emptyList() else
        LESSONS[lesson][step].let { s -> s.use.map { (kind, deck) -> Triple(kind, deck, s.way(board.layout.box(kind, deck))) } }

    fun allows(c: Control) = state == State.LESSON && ready && LESSONS[lesson][step].use.any { it.first == c.kind && it.second == c.deck }
    fun stray(at: Long) { strayAt = at }

    // ---- coming and going

    fun offer() { if (!host.offered) state = State.OFFER }
    fun openMenu() { state = State.MENU }
    fun close() {
        if (state == State.OFFER) host.offered = true
        if (running) leave() else state = State.OFF
    }

    fun start(which: Int, at: Long) {
        host.offered = true
        if (!running) { kept = Kept(); host.hold(true) }
        board.upAll()
        lesson = which
        step = 0
        state = State.LESSON
        ready = false
        now = at
        say("ONE MOMENT...", at)
        val mine = ++ticket
        val (left, right) = SONGS[which]
        host.ours(left) { l -> host.ours(right) { r ->
            if (mine == ticket) {
                if (l == null || r == null) leave() else { set(l, r); ready = true; enter(0, now) }
            }
        } }
    }

    /** After the app has been away: the music was stopped, so from the top of this lesson. */
    fun again(at: Long) { if (state == State.LESSON) start(lesson, at) }

    private fun leave() {
        ticket++
        board.upAll()
        state = State.OFF
        ready = false
        kept?.restore()
        kept = null
        host.hold(false)
    }

    private inner class KeptDeck(val d: Deck) {
        val track = d.wanted; val needle = d.needle; val playing = d.running; val pitch = d.pitch; val volume = d.volume; val bass = d.bass
        val effect = d.pad.effect; val spot = d.spot; val beats = d.loopBeats; val follows = d.follows
        fun restore() {
            d.volume = volume; d.bass = bass; d.pad.effect = effect; d.pad.on = false
            if (track != null) d.place(track, needle, playing, pitch, spot, beats, follows)
        }
    }
    private inner class Kept {
        val decks = mixer.decks.map { KeptDeck(it) }
        val fader = mixer.crossfader
        val auto = mixer.auto
        fun restore() { mixer.crossfader = fader; mixer.auto = auto; decks.forEach { it.restore() } }
    }
    private var kept: Kept? = null

    /** How the decks stand when a lesson begins. */
    private fun set(left: Track, right: Track) {
        for (d in mixer.decks) { d.volume = .8f; d.bass = .5f; d.pad.on = false; d.pad.effect = Effect.ECHO; d.pad.x = .5f; d.pad.y = .5f }
        mixer.auto = lesson != 1
        mixer.crossfader = if (lesson == 1) .5f else 0f
        // the later lessons start with music on
        a.place(left, left.firstBeat, lesson > 0, 1.0)
        b.place(right, right.firstBeat + if (lesson == 1) right.beatFrames * .45 else 0.0, lesson == 1, 1.0)
        if (lesson == 4) b.bass = 0f
    }

    private fun enter(which: Int, at: Long) {
        step = which
        nextAt = 0
        sinceTrue = -1
        beganAt = at
        val s = LESSONS[lesson][which]
        s.begin(this)
        say(s.say, at)
    }

    private fun say(text: String, at: Long) { words = text; saidAt = at }

    /** To be called for every picture. */
    fun tick(millis: Long) {
        now = millis
        if (state != State.LESSON || !ready) return
        if (nextAt > 0) {
            if (millis < nextAt) return
            if (step + 1 < steps) return enter(step + 1, millis)
            nextAt = 0
            host.learned = host.learned or (1 shl lesson)
            state = State.END
            say(ENDS[lesson], millis)
            return
        }
        val s = LESSONS[lesson][step]
        if (millis - beganAt < 250 || !s.done(this)) return
        praisedAt = millis
        nextAt = millis + s.listen
        board.feel(Board.Touch.THUD)
        if (lesson == LESSONS.lastIndex && step == steps - 1) { cheerAt = millis; party()?.celebrate(millis) }
    }

    fun skipStep(at: Long) {
        now = at
        if (state == State.END) { if (lesson < LESSONS.lastIndex) start(lesson + 1, at) else leave(); return }
        if (!ready) return
        board.upAll()
        if (nextAt > 0) { nextAt = at; return }
        LESSONS[lesson][step].skip(this)
        nextAt = at + 200
    }

    // ---- what the steps look at

    /** True once [what] has held for [millis] without a break. */
    private fun lasting(millis: Long, what: Boolean): Boolean {
        if (!what) { sinceTrue = -1; return false }
        if (sinceTrue < 0) sinceTrue = now
        return now - sinceTrue >= millis
    }
    /** How far apart the two beats are, in beats: 0 together, .5 worst. */
    private fun apart() = (a.beat() - b.beat()).let { it - it.roundToLong() }
    private fun happened(what: Board.Moment) = board.moment == what && board.momentAt >= beganAt

    private var turns = 0
    private var lastWay = 0
    private var steppedFrom: Any? = null
    private var stepped = false
    /** Counts how often the left record changes direction under the hand. */
    private fun rubbed(times: Int): Boolean {
        val now = if (!a.held) 0 else if (a.speed > .4) 1 else if (a.speed < -.4) -1 else 0
        if (now != 0 && now != lastWay) { lastWay = now; turns++ }
        return turns >= times && !a.held
    }

    companion object {
        val TITLES = listOf("PLAY AND BLEND", "MATCH THE BEAT", "CUE AND LOOP", "SCRATCH AND EFFECTS", "YOUR FIRST FULL MIX")
        private val ENDS = listOf(
            "THAT WAS A MIX: ONE SONG IN, ONE SONG OUT, NO SILENCE.",
            "NOW YOU KNOW WHY TWO SONGS SOUND LIKE ONE.",
            "GOOD EARS! A LOOP BUYS YOU TIME BEFORE THE NEXT SONG.",
            "USE THESE A LITTLE AT A TIME AND THEY SOUND BEST.",
            "A FULL MIX, AND THEY LOVED IT. THE DECKS ARE YOURS!",
        )
        /** Which of our songs go on the left and on the right. */
        private val SONGS = listOf(0 to 1, 0 to 1, 2 to 3, 2 to 3, 2 to 0)

        private fun on(vararg c: Pair<Kind, Int>) = c.toList()
        private val right: (Box) -> Char = { 'R' }
        private val down: (Box) -> Char = { 'D' }
        private val up: (Box) -> Char = { 'U' }

        private val LESSONS: List<List<Step>> = listOf(
            listOf(
                Step("PRESS PLAY ON THE LEFT. HEAR THE THUMP? THAT'S THE BEAT.", on(Kind.PLAY to 0), listen = 3500,
                    done = { a.playing }, skip = { mixer.start(a) }),
                Step("PRESS PLAY ON THE RIGHT TOO. YOU WON'T HEAR IT YET.", on(Kind.PLAY to 1), listen = 2000,
                    done = { b.playing }, skip = { mixer.start(b) }),
                Step("SLIDE THIS FADER SLOWLY RIGHT AND HEAR THE NEW SONG COME IN.", on(Kind.CROSSFADER to 0), right, 2000,
                    done = { mixer.crossfader > .95f }, skip = { mixer.crossfader = 1f }),
                Step("THE OLD SONG IS SILENT NOW, SO PAUSE THE LEFT DECK.", on(Kind.PLAY to 0),
                    done = { !a.playing }, skip = { a.playing = false }),
            ),
            listOf(
                Step("HEAR THEM CLASH? SLIDE THE RIGHT SPEED UNTIL ITS BPM SAYS 120.", on(Kind.PITCH to 1), { if (it.h > it.w) 'D' else 'R' }, 1500,
                    done = { lasting(350, abs(b.bpm - 120) < 1.0) }, skip = { b.setBpm(120.0) }),
                Step("SAME SPEED NOW. TURN THE RIGHT RECORD UNTIL THE THUMPS LAND TOGETHER.", on(Kind.PLATTER to 1, Kind.WAVE to 1), listen = 3500,
                    begin = { b.setBpm(120.0); if (abs(apart()) < .25) b.nudge(.4 * (b.track?.beatFrames ?: 0.0)) },
                    done = { lasting(450, !b.held && abs(apart()) < .1 && abs(b.speed - b.pitch) < .02).also { if (it) b.nudge(apart() * b.track!!.beatFrames) } },
                    skip = { b.nudge(apart() * (b.track?.beatFrames ?: 0.0)) }),
                Step("OH NO, THEY SLIPPED. SYNC FIXES IT IN ONE PRESS.", on(Kind.SYNC to 1), listen = 3500,
                    begin = { b.pitch = 1.0; b.nudge(.45 * (b.track?.beatFrames ?: 0.0)) },
                    done = { b.follows === a }, skip = { b.follow(a) }),
                Step("PRESS AUTO AND EVERY SONG YOU START WILL SYNC BY ITSELF.", on(Kind.AUTO to 0),
                    done = { mixer.auto }, skip = { mixer.auto = true }),
            ),
            listOf(
                Step("PRESS CUE WHEN YOU HEAR A GOOD SPOT, AND THE DECK REMEMBERS IT.", on(Kind.CUE to 0), listen = 3500,
                    begin = { a.forgetSpot() }, done = { a.spot >= 0 }, skip = { a.cue() }),
                Step("PRESS CUE AGAIN AND THE SONG JUMPS BACK TO THAT SPOT.", on(Kind.CUE to 0), listen = 2500,
                    done = { happened(Board.Moment.CUE) }, skip = { a.cue() }),
                Step("PRESS LOOP, AND THE SAME FOUR BEATS GO ROUND AND ROUND.", on(Kind.LOOP to 0), listen = 4500,
                    done = { a.loop != null }, skip = { if (a.loop == null) a.toggleLoop() }),
                Step("PRESS - TWICE. A SHORTER LOOP MAKES PEOPLE WAIT FOR MORE.", on(Kind.SHORTER to 0), listen = 3000,
                    done = { a.loopBeats <= 1 }, skip = { while (a.loopBeats > 1) a.resizeLoop(false) }),
                Step("PRESS LOOP AGAIN TO LET THE SONG GO ON.", on(Kind.LOOP to 0), listen = 2500,
                    done = { a.loop == null }, skip = { if (a.loop != null) a.toggleLoop() }),
            ),
            listOf(
                Step("RUB THE LEFT RECORD BACK AND FORTH, THEN LET GO.", on(Kind.PLATTER to 0), listen = 1800,
                    begin = { turns = 0; lastWay = 0 }, done = { rubbed(4) }, skip = {}),
                Step("HOLD THIS SQUARE AND SLIDE UP. THE ECHO GETS STRONGER.", on(Kind.PAD to 0), up, 2500,
                    done = { lasting(600, a.pad.on && a.pad.y > .7f) }, skip = {}),
                Step("PRESS ECHO ONCE TO SWITCH THE SQUARE TO MINI LOOP.", on(Kind.EFFECT to 0),
                    done = { a.pad.effect == Effect.MINI_LOOP }, skip = { a.pad.effect = Effect.MINI_LOOP }),
                Step("HOLD THE SQUARE AND SLIDE SIDEWAYS TO MAKE IT STUTTER.", on(Kind.PAD to 0), right, 1800,
                    begin = { steppedFrom = null; stepped = false },
                    done = {
                        if (!a.pad.on) steppedFrom = null else if (steppedFrom == null) steppedFrom = a.pad.step else if (steppedFrom != a.pad.step) stepped = true
                        stepped && !a.pad.on
                    }, skip = {}),
                Step("DRAG THE LEFT BASS KNOB DOWN AND HEAR THE THUMP GO AWAY.", on(Kind.BASS to 0), down, 2500,
                    done = { a.bass < .12f }, skip = { a.bass = 0f }),
            ),
            listOf(
                Step("A REAL MIX NOW. START THE RIGHT DECK: ITS BASS IS OFF.", on(Kind.PLAY to 1), listen = 2000,
                    done = { b.playing }, skip = { mixer.start(b) }),
                Step("SLIDE THE FADER TO THE MIDDLE AND HEAR BOTH SONGS TOGETHER.", on(Kind.CROSSFADER to 0), right, 3500,
                    done = { lasting(350, mixer.crossfader in .36f..1f) }, skip = { mixer.crossfader = .5f }),
                Step("DRAG THE LEFT BASS DOWN, TO MAKE ROOM FOR THE NEW SONG.", on(Kind.BASS to 0), down, 1500,
                    done = { a.bass < .12f }, skip = { a.bass = 0f }),
                Step("NOW DRAG THE RIGHT BASS UP. HEAR THE NEW SONG TAKE OVER?", on(Kind.BASS to 1), up, 3000,
                    done = { b.bass > .42f }, skip = { b.bass = .5f }),
                Step("HOLD THE LEFT SQUARE, SO THE OLD SONG LEAVES IN AN ECHO.", on(Kind.PAD to 0), up, 400,
                    done = { lasting(700, a.pad.on && a.pad.y > .4f) }, skip = {}),
                Step("SLIDE THE FADER ALL THE WAY RIGHT, AND WATCH THE CROWD JUMP!", on(Kind.CROSSFADER to 0), right, 5500,
                    begin = { if (mixer.crossfader > .9f) mixer.crossfader = .6f },
                    done = { mixer.crossfader > .95f }, skip = { mixer.crossfader = 1f }),
            ),
        )
    }
}
