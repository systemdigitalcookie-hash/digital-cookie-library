package com.digitalcookie.djdecks

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

/** Pixel fire: every cell takes the heat of the one below it, a little cooler and a little to the side. */
class Fire(private val wide: Int, private val tall: Int) {
    private val heat = IntArray(wide * tall)
    private val random = Random(wide)
    private var at = 0L

    /** Burns on to [millis] with flames up to [fuel] (0..1) of the height. */
    fun burn(millis: Long, fuel: Float) {
        if (millis - at < 40) return
        at = millis
        for (x in 0 until wide) heat[x] = if (fuel <= 0) 0 else (HOT * (.55f + .45f * random.nextFloat())).toInt()
        val cool = 2 * HOT / (tall * max(fuel, .12f))
        for (y in tall - 1 downTo 1) for (x in 0 until wide) {
            val from = Math.floorMod(x + random.nextInt(3) - 1, wide)
            heat[y * wide + x] = max(0, heat[(y - 1) * wide + from] - (random.nextFloat() * cool).toInt())
        }
    }

    /** 0 for nothing, else one of the colours of [flame], hottest last. */
    private fun colour(x: Int, y: Int, flame: IntArray): Int {
        val h = heat[y * wide + x]
        return if (h < HOT / 6) 0 else flame[((h - HOT / 6) * flame.size / (HOT - HOT / 6 + 1)).coerceIn(flame.indices)]
    }

    /** Flames that stand on the line [bottom], in blocks of [size]. */
    fun standing(p: Pixels, bottom: Int, size: Int, flame: IntArray) {
        for (y in 0 until tall) for (x in 0..p.w / size) colour(x % wide, y, flame).let { if (it != 0) p.fill(x * size, bottom - (y + 1) * size, size, size, it) }
    }

    /** Flames that lick outwards over a record, from [inner] to [outer], and turn with it. */
    fun round(p: Pixels, cx: Int, cy: Int, inner: Int, outer: Int, angle: Double, flame: IntArray) {
        for (dy in -outer..outer) for (dx in -outer..outer) {
            val r = sqrt((dx * dx + dy * dy).toFloat())
            if (r < inner || r >= outer) continue
            val turn = (atan2(dy.toDouble(), dx.toDouble()) - angle) / (2 * PI)
            colour(((turn - Math.floor(turn)) * wide).toInt() % wide, ((r - inner) * tall / (outer - inner)).toInt(), flame).let { if (it != 0) p.dot(cx + dx, cy + dy, it) }
        }
    }

    companion object {
        private const val HOT = 240
        val PINK = intArrayOf(0xFF6A1F8A.toInt(), 0xFFB02A9A.toInt(), 0xFFFF3B8F.toInt(), 0xFFFF7A5C.toInt(), 0xFFFFC04A.toInt(), 0xFFFFF3B0.toInt())
        val BLUE = intArrayOf(0xFF3A2FA8.toInt(), 0xFF2A5FE0.toInt(), 0xFF2FA4F5.toInt(), 0xFF5FD8FF.toInt(), 0xFFB8F4FF.toInt(), -1)
    }
}
