package com.digitalcookie.dreamrv

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Plain maths with no Android in it, so the game rules and the models can be checked on a computer. */
data class V3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Float) = V3(x * k, y * k, z * k)
    fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun length() = sqrt(dot(this))
    fun unit() = length().let { if (it < 1e-9f) this else this * (1 / it) }
}

data class Ray(val from: V3, val dir: V3) {
    fun at(t: Float) = from + dir * t
}

fun rad(degrees: Float) = degrees * Math.PI.toFloat() / 180f

/** Column-major 4x4 matrices, the layout OpenGL and ARCore use. */
object Mat {
    fun identity() = FloatArray(16).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }
    fun move(x: Float, y: Float, z: Float) = identity().also { it[12] = x; it[13] = y; it[14] = z }
    fun scale(x: Float, y: Float, z: Float) = identity().also { it[0] = x; it[5] = y; it[10] = z }

    fun rotX(deg: Float) = identity().also {
        val c = cos(rad(deg)); val s = sin(rad(deg))
        it[5] = c; it[6] = s; it[9] = -s; it[10] = c
    }

    fun rotY(deg: Float) = identity().also {
        val c = cos(rad(deg)); val s = sin(rad(deg))
        it[0] = c; it[2] = -s; it[8] = s; it[10] = c
    }

    fun rotZ(deg: Float) = identity().also {
        val c = cos(rad(deg)); val s = sin(rad(deg))
        it[0] = c; it[1] = s; it[4] = -s; it[5] = c
    }

    fun mul(vararg ms: FloatArray): FloatArray = ms.reduce { a, b ->
        FloatArray(16) { i ->
            val c = i / 4; val r = i % 4
            a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]
        }
    }

    fun point(m: FloatArray, p: V3) = V3(
        m[0] * p.x + m[4] * p.y + m[8] * p.z + m[12],
        m[1] * p.x + m[5] * p.y + m[9] * p.z + m[13],
        m[2] * p.x + m[6] * p.y + m[10] * p.z + m[14],
    )

    fun dir(m: FloatArray, d: V3) = V3(
        m[0] * d.x + m[4] * d.y + m[8] * d.z,
        m[1] * d.x + m[5] * d.y + m[9] * d.z,
        m[2] * d.x + m[6] * d.y + m[10] * d.z,
    )

    fun ray(m: FloatArray, r: Ray) = Ray(point(m, r.from), dir(m, r.dir))

    /** Inverse of a matrix that only moves, turns and scales. */
    fun inverse(m: FloatArray): FloatArray {
        val a = V3(m[0], m[1], m[2]); val b = V3(m[4], m[5], m[6]); val c = V3(m[8], m[9], m[10])
        val det = a.dot(b.cross(c))
        val r0 = b.cross(c) * (1 / det); val r1 = c.cross(a) * (1 / det); val r2 = a.cross(b) * (1 / det)
        val t = V3(m[12], m[13], m[14])
        return floatArrayOf(
            r0.x, r1.x, r2.x, 0f, r0.y, r1.y, r2.y, 0f, r0.z, r1.z, r2.z, 0f,
            -r0.dot(t), -r1.dot(t), -r2.dot(t), 1f,
        )
    }

    fun perspective(fovY: Float, aspect: Float, near: Float, far: Float) = FloatArray(16).also {
        val f = 1 / tan(rad(fovY) / 2)
        it[0] = f / aspect; it[5] = f
        it[10] = (far + near) / (near - far); it[11] = -1f; it[14] = 2 * far * near / (near - far)
    }

    fun ortho(half: Float, near: Float, far: Float) = identity().also {
        it[0] = 1 / half; it[5] = 1 / half
        it[10] = -2 / (far - near); it[14] = -(far + near) / (far - near)
    }

    fun lookAt(eye: V3, target: V3, up: V3 = V3(0f, 1f, 0f)): FloatArray {
        val f = (target - eye).unit(); val s = f.cross(up).unit(); val u = s.cross(f)
        return floatArrayOf(
            s.x, u.x, -f.x, 0f, s.y, u.y, -f.y, 0f, s.z, u.z, -f.z, 0f,
            -s.dot(eye), -u.dot(eye), f.dot(eye), 1f,
        )
    }
}
