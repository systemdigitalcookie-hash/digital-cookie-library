package com.digitalcookie.dreamrv

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Which of the player's paint colours a surface takes. NONE keeps its own colour. */
enum class Slot { NONE, BODY, TOP, STRIPE, WALL, FLOOR }

/**
 * A model as triangles. Each vertex is [FLOATS] numbers: position, normal, outline direction, colour, paint slot.
 * The outline direction is shared by every face that meets at a corner, so the ink line has no gaps there.
 */
class Mesh(val vertices: FloatArray, val indices: IntArray) {
    val low: V3
    val high: V3

    init {
        val lo = FloatArray(3) { Float.MAX_VALUE }
        val hi = FloatArray(3) { -Float.MAX_VALUE }
        for (i in vertices.indices step FLOATS) for (a in 0..2) {
            lo[a] = min(lo[a], vertices[i + a]); hi[a] = max(hi[a], vertices[i + a])
        }
        low = V3(lo[0], lo[1], lo[2]); high = V3(hi[0], hi[1], hi[2])
    }

    /** The nearest triangle along [ray], or null. Plain numbers only, because a tap checks every triangle in reach. */
    fun hit(ray: Ray): Hit? {
        if (boxHit(ray, low, high) == null) return null
        val (ox, oy, oz) = ray.from
        val (dx, dy, dz) = ray.dir
        var best = Float.MAX_VALUE
        var corner = 0
        for (i in indices.indices step 3) {
            val a = indices[i] * FLOATS; val b = indices[i + 1] * FLOATS; val c = indices[i + 2] * FLOATS
            val ax = vertices[a]; val ay = vertices[a + 1]; val az = vertices[a + 2]
            val ux = vertices[b] - ax; val uy = vertices[b + 1] - ay; val uz = vertices[b + 2] - az
            val vx = vertices[c] - ax; val vy = vertices[c + 1] - ay; val vz = vertices[c + 2] - az
            val px = dy * vz - dz * vy; val py = dz * vx - dx * vz; val pz = dx * vy - dy * vx
            val det = ux * px + uy * py + uz * pz
            if (abs(det) < 1e-12f) continue
            val sx = ox - ax; val sy = oy - ay; val sz = oz - az
            val u = (sx * px + sy * py + sz * pz) / det
            if (u < -EDGE || u > 1 + EDGE) continue
            val qx = sy * uz - sz * uy; val qy = sz * ux - sx * uz; val qz = sx * uy - sy * ux
            val v = (dx * qx + dy * qy + dz * qz) / det
            if (v < -EDGE || u + v > 1 + EDGE) continue
            val t = (vx * qx + vy * qy + vz * qz) / det
            if (t > 0 && t < best) { best = t; corner = a }
        }
        if (best == Float.MAX_VALUE) return null
        fun channel(i: Int) = (vertices[corner + 9 + i] * 255).roundToInt()
        return Hit(best, channel(0) * 65536 + channel(1) * 256 + channel(2), Slot.entries[vertices[corner + 12].roundToInt()])
    }

    /** How far away a ray landed, and what colour and paint it landed on. */
    class Hit(val distance: Float, val colour: Int, val slot: Slot)

    companion object {
        const val FLOATS = 13
        /** A little overlap, so no ray slips through between two triangles. */
        private const val EDGE = 1e-4f
    }
}

/** Where [ray] is inside the box, as entry and exit distance, or null if it misses. */
fun boxHit(ray: Ray, low: V3, high: V3): Pair<Float, Float>? {
    var enter = 0f; var exit = Float.MAX_VALUE
    fun axis(from: Float, dir: Float, lo: Float, hi: Float): Boolean {
        if (abs(dir) < 1e-9f) return from in lo..hi
        val a = (lo - from) / dir; val b = (hi - from) / dir
        enter = max(enter, min(a, b)); exit = min(exit, max(a, b))
        return enter <= exit
    }
    val hits = axis(ray.from.x, ray.dir.x, low.x, high.x) &&
        axis(ray.from.y, ray.dir.y, low.y, high.y) && axis(ray.from.z, ray.dir.z, low.z, high.z)
    return if (hits) enter to exit else null
}

fun mesh(build: MeshBuilder.() -> Unit) = MeshBuilder().apply(build).done()

/** Draws rounded toy-like shapes. Sizes are metres of the real RV; x points to the front, y up, z to the open side. */
class MeshBuilder {
    private class Vertex(val p: V3, val n: V3)

    private var floats = FloatArray(4096)
    private var filled = 0
    private var indices = IntArray(4096)
    private var indexed = 0
    private var place = Mat.identity()
    private var line = 1f

    fun done() = Mesh(floats.copyOf(filled), indices.copyOf(indexed))

    fun at(x: Float, y: Float, z: Float, turnY: Float = 0f, tiltX: Float = 0f, tiltZ: Float = 0f, build: MeshBuilder.() -> Unit) {
        val before = place
        place = Mat.mul(before, Mat.move(x, y, z), Mat.rotY(turnY), Mat.rotX(tiltX), Mat.rotZ(tiltZ))
        build()
        place = before
    }

    /** Shapes drawn inside [build] get a thinner ink line, or none at 0. */
    fun ink(share: Float, build: MeshBuilder.() -> Unit) {
        val before = line
        line = share
        build()
        line = before
    }

    /** A box between two corners, with rounded edges. */
    fun box(
        x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float,
        color: Int, r: Float = 0.03f, slot: Slot = Slot.NONE,
    ) {
        val mid = V3((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)
        val h = floatArrayOf(abs(x1 - x0) / 2, abs(y1 - y0) / 2, abs(z1 - z0) / 2)
        val round = min(r, h.min() * 0.98f)
        val steps = if (round < 0.03f) 1 else if (round < 0.09f) 2 else 4
        val along = h.map { half ->
            val near = (0..steps).map { -half + round * it / steps }
            (near + near.reversed().map { -it }).toFloatArray()
        }
        val verts = ArrayList<Vertex>(); val quads = ArrayList<IntArray>()
        for (axis in 0..2) for (side in intArrayOf(-1, 1)) {
            val ua = along[(axis + 1) % 3]; val va = along[(axis + 2) % 3]
            val first = verts.size
            for (u in ua) for (v in va) {
                val p = FloatArray(3)
                p[axis] = side * h[axis]; p[(axis + 1) % 3] = u; p[(axis + 2) % 3] = v
                val core = FloatArray(3) { p[it].coerceIn(-(h[it] - round), h[it] - round) }
                val n = V3(p[0] - core[0], p[1] - core[1], p[2] - core[2]).unit()
                verts.add(Vertex(mid + V3(core[0], core[1], core[2]) + n * round, n))
            }
            grid(quads, first, ua.size, va.size)
        }
        emit(verts, quads, color, slot)
    }

    /** A round bar from [a] to [b]; [r1] at the end makes it a cone. */
    fun rod(a: V3, b: V3, r0: Float, color: Int, r1: Float = r0, sides: Int = 14, slot: Slot = Slot.NONE) {
        val dir = (b - a).unit()
        val side = dir.cross(if (abs(dir.y) > 0.9f) V3(1f, 0f, 0f) else V3(0f, 1f, 0f)).unit()
        val up = side.cross(dir)
        val slope = (r0 - r1) / (b - a).length()
        val verts = ArrayList<Vertex>(); val quads = ArrayList<IntArray>()
        for (i in 0..sides) {
            val t = 2 * PI.toFloat() * i / sides
            val out = side * cos(t) + up * sin(t)
            val n = (out + dir * slope).unit()
            verts.add(Vertex(a + out * r0, n)); verts.add(Vertex(b + out * r1, n))
        }
        for (i in 0 until sides) quads.add(intArrayOf(2 * i, 2 * i + 1, 2 * i + 3, 2 * i + 2))
        for ((center, r, n) in listOf(Triple(a, r0, dir * -1f), Triple(b, r1, dir))) {
            if (r < 1e-4f) continue
            val hub = verts.size
            verts.add(Vertex(center, n))
            for (i in 0..sides) {
                val t = 2 * PI.toFloat() * i / sides
                verts.add(Vertex(center + (side * cos(t) + up * sin(t)) * r, n))
            }
            for (i in 1..sides) quads.add(intArrayOf(hub, hub + i, hub + i + 1, hub))
        }
        emit(verts, quads, color, slot)
    }

    fun ball(c: V3, rx: Float, ry: Float, rz: Float, color: Int, rows: Int = 8, cols: Int = 12, slot: Slot = Slot.NONE) {
        val verts = ArrayList<Vertex>(); val quads = ArrayList<IntArray>()
        for (i in 0..rows) for (j in 0..cols) {
            val a = PI.toFloat() * i / rows; val b = 2 * PI.toFloat() * j / cols
            val d = V3(sin(a) * cos(b), cos(a), sin(a) * sin(b))
            verts.add(Vertex(c + V3(d.x * rx, d.y * ry, d.z * rz), V3(d.x / rx, d.y / ry, d.z / rz).unit()))
        }
        grid(quads, 0, rows + 1, cols + 1)
        emit(verts, quads, color, slot)
    }

    /** A ring around the z axis, or the part of it between two angles. */
    fun ring(c: V3, radius: Float, thick: Float, color: Int, from: Float = 0f, to: Float = 360f, deep: Float = thick, slot: Slot = Slot.NONE) {
        val verts = ArrayList<Vertex>(); val quads = ArrayList<IntArray>()
        val around = max(4, ((to - from) / 18).roundToInt()); val sides = 8
        for (i in 0..around) for (j in 0..sides) {
            val a = rad(from + (to - from) * i / around); val b = 2 * PI.toFloat() * j / sides
            val out = V3(cos(a), sin(a), 0f)
            val p = c + out * (radius + thick * cos(b)) + V3(0f, 0f, deep * sin(b))
            verts.add(Vertex(p, (out * (cos(b) / thick) + V3(0f, 0f, sin(b) / deep)).unit()))
        }
        grid(quads, 0, around + 1, sides + 1)
        emit(verts, quads, color, slot)
    }

    /** A flat convex outline in x and y, given in order, pulled out from z0 to z1. */
    fun slab(outline: List<Pair<Float, Float>>, z0: Float, z1: Float, color: Int, slot: Slot = Slot.NONE) {
        val verts = ArrayList<Vertex>(); val quads = ArrayList<IntArray>()
        for ((z, n) in listOf(z0 to V3(0f, 0f, -1f), z1 to V3(0f, 0f, 1f))) {
            val first = verts.size
            outline.forEach { (x, y) -> verts.add(Vertex(V3(x, y, z), n)) }
            for (i in 1 until outline.size - 1) quads.add(intArrayOf(first, first + i, first + i + 1, first))
        }
        val mx = outline.map { it.first }.average().toFloat(); val my = outline.map { it.second }.average().toFloat()
        for (i in outline.indices) {
            val (ax, ay) = outline[i]; val (bx, by) = outline[(i + 1) % outline.size]
            var n = V3(by - ay, ax - bx, 0f).unit()
            if (n.dot(V3((ax + bx) / 2 - mx, (ay + by) / 2 - my, 0f)) < 0) n = n * -1f
            val first = verts.size
            verts.add(Vertex(V3(ax, ay, z0), n)); verts.add(Vertex(V3(bx, by, z0), n))
            verts.add(Vertex(V3(bx, by, z1), n)); verts.add(Vertex(V3(ax, ay, z1), n))
            quads.add(intArrayOf(first, first + 1, first + 2, first + 3))
        }
        emit(verts, quads, color, slot)
    }

    private fun grid(quads: MutableList<IntArray>, first: Int, rows: Int, cols: Int) {
        for (i in 0 until rows - 1) for (j in 0 until cols - 1) {
            val a = first + i * cols + j
            quads.add(intArrayOf(a, a + 1, a + cols + 1, a + cols))
        }
    }

    private fun emit(verts: List<Vertex>, quads: List<IntArray>, color: Int, slot: Slot) {
        val base = filled / Mesh.FLOATS
        fun key(p: V3) = Triple((p.x * 5000).roundToInt(), (p.y * 5000).roundToInt(), (p.z * 5000).roundToInt())
        val shared = verts.groupBy { key(it.p) }.mapValues { (_, same) ->
            val distinct = same.map { it.n }.distinctBy { key(it) }
            distinct.fold(V3(0f, 0f, 0f)) { sum, n -> sum + n }.unit()
        }
        for (v in verts) {
            val p = Mat.point(place, v.p); val n = Mat.dir(place, v.n); val o = Mat.dir(place, shared.getValue(key(v.p))) * line
            add(p); add(n); add(o)
            add(V3((color shr 16 and 255) / 255f, (color shr 8 and 255) / 255f, (color and 255) / 255f))
            floats[filled++] = slot.ordinal.toFloat()
        }
        for (q in quads) for (t in listOf(intArrayOf(q[0], q[1], q[2]), intArrayOf(q[0], q[2], q[3]))) {
            val (a, b, c) = t.map { verts[it] }
            val face = (b.p - a.p).cross(c.p - a.p)
            if (face.length() < 1e-10f) continue
            val outward = face.dot(a.n + b.n + c.n) > 0
            if (indexed + 3 > indices.size) indices = indices.copyOf(indices.size * 2)
            indices[indexed++] = base + t[0]
            indices[indexed++] = base + if (outward) t[1] else t[2]
            indices[indexed++] = base + if (outward) t[2] else t[1]
        }
    }

    private fun add(v: V3) {
        if (filled + Mesh.FLOATS > floats.size) floats = floats.copyOf(floats.size * 2)
        floats[filled++] = v.x; floats[filled++] = v.y; floats[filled++] = v.z
    }
}
