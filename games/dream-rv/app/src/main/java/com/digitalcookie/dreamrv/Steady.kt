package com.digitalcookie.dreamrv

import kotlin.math.abs
import kotlin.math.exp

/** A place in the room: where, and which way round, in metres and degrees. */
data class Spot(val at: V3, val turn: Float) {
    fun matrix() = Mat.mul(Mat.move(at.x, at.y, at.z), Mat.rotY(turn))
}

/**
 * Keeps the parked RV still while ARCore keeps correcting its idea of the room.
 *
 * Two kinds of correction arrive the same way, as an anchor that has moved:
 * - ARCore measured the spot better. The view hasn't moved, so jumping there would be seen as a shake. The RV glides over instead.
 * - ARCore shifted its whole map, the camera with it. Staying behind would be seen as a jump, so the RV goes along at once.
 * Which one it is shows in the picture: the right choice is the one that keeps the RV where the eye expects it.
 * The camera itself is never smoothed, because the RV would then swim behind the room when the phone moves.
 */
class Steady {
    private var shown: Spot? = null
    private var anchor: Spot? = null
    private var lift = 0f
    private var before: List<V3>? = null
    private var earlier: List<V3>? = null

    fun reset() { shown = null; anchor = null; lift = 0f; before = null; earlier = null }

    /**
     * Call once for each new camera picture, [seconds] after the last one.
     * [surface] is the height of the table or floor, if ARCore still sees it: early guesses are often a centimetre off.
     */
    fun follow(next: Spot, surface: Float?, view: FloatArray, seconds: Float): Spot {
        var now = shown ?: next
        val last = anchor
        if (last != null && last != next) {
            val shift = Mat.mul(next.matrix(), Mat.inverse(last.matrix()))
            val along = Spot(Mat.point(shift, now.at), now.turn + next.turn - last.turn)
            if (surprise(along, view) < surprise(now, view)) now = along
        }
        anchor = next

        if (surface != null) {
            val off = surface - next.at.y
            // Further off than this, it is another surface.
            if (abs(off) < 0.08f && abs(off - lift) > 0.004f) lift += (off - lift) * share(seconds, 1.2f)
        }
        val goal = Spot(next.at + V3(0f, lift, 0f), next.turn)
        val away = (goal.at - now.at).length(); val twist = angle(goal.turn - now.turn)
        now = when {
            away > 0.3f || abs(twist) > 20f -> goal
            away > 0.002f || abs(twist) > 0.4f -> share(seconds, 0.6f).let { Spot(now.at + (goal.at - now.at) * it, now.turn + twist * it) }
            else -> now
        }
        shown = now
        earlier = before
        before = seen(now, view)
        return now
    }

    /** The middle of the RV and two points beside it, as the eye sees them. */
    private fun seen(spot: Spot, view: FloatArray) = Mat.mul(view, spot.matrix()).let { m ->
        listOf(V3(0f, 0f, 0f), V3(0.2f, 0f, 0f), V3(0f, 0f, 0.2f)).map { Mat.point(m, it) }
    }

    /** How far the RV would land from where the eye's own movement leads it to expect. */
    private fun surprise(spot: Spot, view: FloatArray): Float {
        val last = before ?: return 0f
        val older = earlier ?: last
        return seen(spot, view).indices.map { i -> (seen(spot, view)[i] - (last[i] * 2f - older[i])).length() }.sum()
    }

    private fun share(seconds: Float, slowness: Float) = 1 - exp(-seconds / slowness)
    private fun angle(degrees: Float) = ((degrees % 360) + 540) % 360 - 180
}
