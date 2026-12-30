package com.digitalcookie.pixelcats

/** Turns "the finger is over this thing" into one action after holding still on it for a moment. */
class Dwell(private val holdMs: Long = 900) {
    private var target: Any? = null
    private var since = 0L
    private var done = false

    /** How full the progress circle is, from 0 to 1. */
    var progress = 0f
        private set

    /** Returns true once, when the finger has stayed on [over] long enough. */
    fun update(over: Any?, now: Long): Boolean {
        if (over != target) {
            target = over
            since = now
            done = false
        }
        if (over == null || done) {
            progress = 0f
            return false
        }
        progress = ((now - since) / holdMs.toFloat()).coerceAtMost(1f)
        if (progress < 1f) return false
        done = true
        progress = 0f
        return true
    }
}
