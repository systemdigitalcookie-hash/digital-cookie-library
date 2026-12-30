package com.digitalcookie.pixelcats

import kotlin.math.abs

private const val POUR_TILT = 35f // degrees sideways
private const val POUR_MS = 1000L
private const val LIFT = 0.12f // metres

/** The phone as a tool: tilt it over a thirsty plant to pour, lift it from a ripe one to harvest. */
class WateringCan {
    enum class Action { WATER, HARVEST }

    private var target: Any? = null
    private var pourStart = -1L
    private var lowest = Float.MAX_VALUE
    private var done = false

    /** How much has been poured, from 0 to 1. */
    var poured = 0f
        private set

    /**
     * [over] is the plant the phone is close to, [tilt] its sideways tilt in degrees and
     * [height] how far it is above that plant in metres. Returns an action once, when earned.
     */
    fun update(over: Any?, ripe: Boolean, thirsty: Boolean, tilt: Float, height: Float, now: Long): Action? {
        if (over != target) {
            target = over
            pourStart = -1
            lowest = Float.MAX_VALUE
            done = false
        }
        poured = 0f
        if (over == null || done) return null
        if (ripe) {
            lowest = minOf(lowest, height)
            if (height - lowest < LIFT) return null
            done = true
            return Action.HARVEST
        }
        if (!thirsty || abs(tilt) < POUR_TILT) {
            pourStart = -1
            return null
        }
        if (pourStart < 0) pourStart = now
        poured = ((now - pourStart) / POUR_MS.toFloat()).coerceAtMost(1f)
        if (poured < 1f) return null
        done = true
        poured = 0f
        return Action.WATER
    }
}
