package com.digitalcookie.dreamrv

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.ln

/**
 * Turns fingers on the screen into play.
 * One finger: tap opens or picks, dragging a thing moves it, dragging anywhere else spins the RV.
 * Two fingers: pinch resizes, twist turns, sliding both moves the whole RV.
 */
class Hands(private val game: Game, private val dp: Float) {
    private enum class Mode { IDLE, PRESSED, SPIN, CARRY, TWO, DONE }
    class Finger(val x: Float, val y: Float)

    /** The latest view; null while the RV can't be seen. */
    var eye: View3? = null
    /** Letting go below this line puts a thing back in the tray. */
    var trayTop = Float.MAX_VALUE
    /** Told how far a spinning finger moved up or down. */
    var onTilt: (Float) -> Unit = {}

    private var mode = Mode.IDLE
    private var start = Finger(0f, 0f)
    private var last = Finger(0f, 0f)
    private var pair = Finger(0f, 0f) to Finger(0f, 0f)
    // Two fingers are never quite still, so resizing and turning each wait for a clear movement.
    private var began = pair
    private var pinching = false
    private var twisting = false
    private var sinceTick = 0f

    fun down(f: Finger) { mode = Mode.PRESSED; start = f; last = f }

    fun move(fingers: List<Finger>) {
        val eye = eye ?: return
        if (fingers.size >= 2) return twoFingers(eye, fingers[0], fingers[1])
        val f = fingers[0]
        if (mode == Mode.PRESSED && hypot(f.x - start.x, f.y - start.y) > 9 * dp) {
            val tag = game.touched(around(eye, start))
            if (tag is ThingTag) { game.grab(tag.key, eye.ray(start.x, start.y)); mode = Mode.CARRY } else mode = Mode.SPIN
        }
        if (mode == Mode.SPIN) {
            spin((f.x - last.x) / minOf(eye.width, eye.height) * 200f)
            onTilt((f.y - last.y) / eye.height)
        }
        last = f
        follow()
    }

    fun secondFinger(a: Finger, b: Finger) {
        if (mode == Mode.CARRY) game.cancel()
        mode = Mode.TWO
        pair = a to b
        began = pair
        pinching = false
        twisting = false
    }

    /** A finger left the screen, but another is still there. */
    fun oneLess() { if (mode == Mode.TWO) mode = Mode.DONE }

    fun up() {
        val eye = eye
        when (mode) {
            Mode.PRESSED -> if (eye != null) game.tap(around(eye, start))
            Mode.CARRY -> game.drop(away = last.y > trayTop)
            else -> {}
        }
        mode = Mode.IDLE
    }

    fun cancel() { game.cancel(); mode = Mode.IDLE }

    /** Starts dragging [item] out of the tray. */
    fun take(item: Item, f: Finger) { game.take(item); mode = Mode.CARRY; last = f; follow() }

    /** Keeps the held thing under the finger, also when only the phone moves. */
    fun follow() {
        val eye = eye ?: return
        // Held a little above the finger, so the hand doesn't hide it.
        if (mode == Mode.CARRY) game.drag(eye.ray(last.x, last.y - if (game.holdingNew) 44 * dp else 0f))
    }

    private fun twoFingers(eye: View3, a: Finger, b: Finger) {
        if (mode != Mode.TWO) return
        val (a0, b0) = pair
        val before = hypot(b0.x - a0.x, b0.y - a0.y); val now = hypot(b.x - a.x, b.y - a.y)
        if (pinching && before > 1 && now > 1) { game.resize(now / before); tick(ln(now / before) / 0.09f) }
        if (twisting) spin(-twist(a0, b0, a, b))
        val (a1, b1) = began
        if (abs(ln(now / hypot(b1.x - a1.x, b1.y - a1.y).coerceAtLeast(1f))) > 0.07f) pinching = true
        if (abs(twist(a1, b1, a, b)) > 8f) twisting = true
        val from = onGround(eye, (a0.x + b0.x) / 2, (a0.y + b0.y) / 2)
        val to = onGround(eye, (a.x + b.x) / 2, (a.y + b.y) / 2)
        val slide = if (from != null && to != null) to - from else V3(0f, 0f, 0f)
        game.stand = game.stand.let { it.copy(x = it.x + slide.x, z = it.z + slide.z) }
        pair = a to b
    }

    private fun twist(a0: Finger, b0: Finger, a: Finger, b: Finger): Float {
        val turned = Math.toDegrees((atan2(b.y - a.y, b.x - a.x) - atan2(b0.y - a0.y, b0.x - a0.x)).toDouble()).toFloat()
        return if (turned > 180) turned - 360 else if (turned < -180) turned + 360 else turned
    }

    private fun spin(degrees: Float) {
        game.stand = game.stand.copy(turn = game.stand.turn + degrees)
        tick(degrees / 12f)
    }

    /** Clicks like a dial, once for each whole step turned. */
    private fun tick(steps: Float) {
        sinceTick += steps
        if (abs(sinceTick) >= 1) { sinceTick %= 1; game.play(Sound.TICK, 1f) }
    }

    /** The spot on the table or floor under a point of the screen, measured from where the RV was parked. */
    private fun onGround(eye: View3, x: Float, y: Float): V3? {
        val ray = eye.ray(x, y)
        val t = -ray.from.y / ray.dir.y
        // Near the horizon a small movement would throw the RV far away.
        return if (t > 0 && ray.dir.y < -0.12f) Mat.point(game.stand.matrix(), ray.at(t)) else null
    }

    private fun around(eye: View3, f: Finger): List<Ray> =
        listOf(0 to 0, 1 to 0, -1 to 0, 0 to 1, 0 to -1).map { (x, y) -> eye.ray(f.x + x * 12 * dp, f.y + y * 12 * dp) }
}
