package com.digitalcookie.pixelcats

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val SPEED = 0.07f // metres per second
private const val TURN_SPEED = 4f // radians per second

/** One cat's stroll around its home spot: walk somewhere, rest, repeat. Offsets are in metres. */
class Wander {
    var x = 0f
        private set
    var z = 0f
        private set
    var heading = Random.nextFloat() * 2 * PI.toFloat()
        private set
    var walking = false
        private set
    private var targetX = 0f
    private var targetZ = 0f
    private var rest = 1f + Random.nextFloat() * 2

    fun update(seconds: Float, radius: Float) {
        if (!walking) {
            rest -= seconds
            if (rest > 0) return
            // A random point in the circle around home.
            val angle = Random.nextFloat() * 2 * PI.toFloat()
            val distance = sqrt(Random.nextFloat()) * radius
            targetX = cos(angle) * distance
            targetZ = sin(angle) * distance
            walking = true
        }
        val dx = targetX - x
        val dz = targetZ - z
        val left = hypot(dx, dz)
        if (left < 0.01f) {
            walking = false
            rest = 1.5f + Random.nextFloat() * 3.5f
            return
        }
        var turn = atan2(dx, dz) - heading
        turn = atan2(sin(turn), cos(turn)) // shortest way round
        heading += turn.coerceIn(-TURN_SPEED * seconds, TURN_SPEED * seconds)
        val step = minOf(SPEED * seconds, left)
        x += dx / left * step
        z += dz / left * step
    }
}
