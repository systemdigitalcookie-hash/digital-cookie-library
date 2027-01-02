package com.digitalcookie.djdecks

import kotlin.math.abs

/**
 * The songs lined up to play. The first of them is read early and put on a deck that is free, where it waits
 * in silence: it starts by itself when the music runs out, or sooner when somebody mixes into it.
 * It never takes a deck that is playing or in somebody's hands. Runs on the screen's thread;
 * the handover itself is up to the [Mixer], so that there is no gap.
 */
class Queue(
    private val mixer: Mixer,
    /** Reads a song away from the screen, telling how far it is in percent, and hands it over, or null if it can't be read. */
    private val read: (Song, progress: (Int) -> Unit, done: (Track?) -> Unit) -> Unit,
    /** Told which deck a song of the queue has started on. */
    private val began: (deck: Int) -> Unit = {},
) {
    private val list = ArrayList<Song>()
    val songs: List<Song> get() = list
    /** Decks that a song picked by hand is being read for. */
    val taken = BooleanArray(2)

    // The song being got ready: the first of the list.
    private var first: Song? = null
    private var reading = false
    private var track: Track? = null
    private var offer: Mixer.Next? = null
    /** The deck the next song waits on, if it has one. */
    var deck: Deck? = null
        private set
    /** How far the next song has been read, in percent, or -1. */
    @Volatile var progress = -1
        private set
    /** Queued into silence: then the first song needn't wait for anything. */
    private var eager = false

    private val needles = DoubleArray(2)
    private val restless = LongArray(2)

    /** Where [song] stands in the line, from 1, or 0. */
    fun place(song: Song) = list.indexOf(song) + 1

    /** Lines [song] up, or takes it out again. */
    fun toggle(song: Song, now: Long) {
        if (!list.remove(song)) {
            if (list.isEmpty() && quiet() && taken.none { it } && free(now) != null) eager = true
            list += song
        }
        tick(now)
    }

    fun remove(song: Song, now: Long) { if (list.remove(song)) tick(now) }
    fun clear(now: Long) { list.clear(); tick(now) }

    private fun quiet() = mixer.decks.none { it.running }

    /** Keeps its hands off the decks, as while a lesson is on. */
    var paused = false
        set(value) { field = value; eager = false; forget() }

    /** To be called often. */
    fun tick(now: Long) {
        if (paused) return
        for ((i, d) in mixer.decks.withIndex()) if (d.running || d.held || abs(d.needle - needles[i]) > 1) { needles[i] = d.needle; restless[i] = now }
        if (list.isEmpty() || !quiet()) eager = false

        val ready = track
        if (ready != null) {
            val begun = mixer.begun?.takeIf { it === offer }
            val on = if (begun != null) mixer.begunOn else deck?.takeIf { it.playing && it.wanted === ready }
            if (on != null) { // it is playing: on to the one after it
                list.remove(first)
                forget()
                began(mixer.decks.indexOf(on))
            } else if (deck != null && deck?.wanted !== ready) deck = null // another song was put there by hand
        }
        if (first !== list.firstOrNull()) { forget(); first = list.firstOrNull() }
        val song = first ?: return

        val free = free(now)
        if (track == null && !reading && (free != null || quiet() || mixer.decks.any { it.playing && it.left < EARLY })) {
            reading = true
            progress = 0
            read(song, { if (first === song) progress = it }) { got ->
                if (first === song && !paused) {
                    reading = false
                    progress = -1
                    if (got == null) list.remove(song) else track = got
                    tick(now)
                }
            }
            if (track == null) return
        }
        val next = track ?: return
        if (deck == null && free != null && !taken[mixer.decks.indexOf(free)]) { free.load(next, still = true); deck = free }
        if (offer?.deck !== deck || offer?.track !== next) offer = Mixer.Next(next, deck).also { mixer.next = it }
        if (quiet() && (eager || mixer.ranOut)) { eager = false; mixer.startNext() }
    }

    private fun forget() {
        first = null
        track = null
        deck = null
        offer = null
        reading = false
        progress = -1
        mixer.next = null
    }

    /** A deck nobody will miss: at the very start or end of its song, or left alone for a while with no cue spot kept on it. */
    private fun free(now: Long): Deck? = mixer.decks.filterIndexed { i, d ->
        val t = d.wanted
        !d.running && !d.held && !taken[i] && (t == null || d.track !== t || abs(d.needle - t.firstBeat) < t.rate / 10 || d.left < .1 || d.spot < 0 && now - restless[i] > IDLE)
    }.minByOrNull { if (it === deck) 0 else if ((mixer.crossfader <= .5f) == (it === mixer.decks[0])) 1 else 2 }

    private companion object {
        /** With both decks in use the next song is read this many seconds before one of them runs out. */
        const val EARLY = 90.0
        const val IDLE = 20_000L
    }
}
