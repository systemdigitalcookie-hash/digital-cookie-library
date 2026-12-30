package com.digitalcookie.dreamrv

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The places things can stand. Each is a box: its bottom is the surface, its height is the headroom. */
enum class Zone(val low: V3, val high: V3) {
    FLOOR(V3(RvModel.BED_DECK_FRONT + 0.02f, RvModel.FLOOR, -1.05f), V3(RvModel.CAB - 0.07f, 2.70f, 1.05f)),
    BED_DECK(V3(RvModel.BACK + 0.10f, RvModel.BED_DECK, -1.05f), V3(RvModel.BED_DECK_FRONT, 2.70f, 1.05f)),
    LOFT(V3(RvModel.CAB + 0.04f, RvModel.LOFT, -1.05f), V3(2.17f, 2.72f, 1.05f)),
    TRUNK(V3(RvModel.BACK + 0.07f, RvModel.TRUNK_FLOOR, -0.80f), V3(RvModel.BED_DECK_FRONT - 0.07f, 1.36f, 0.80f)),
    DECK(V3(RvModel.SIDE_BACK + 0.03f, RvModel.DECK, 1.20f), V3(RvModel.SIDE_FRONT - 0.03f, 2.60f, 2.98f)),
    GROUND(V3(-4.6f, 0f, -4.6f), V3(4.6f, 9f, 4.6f));

    fun reachable(open: Set<Part>) = when (this) {
        FLOOR, BED_DECK, LOFT -> Part.ROOF in open || Part.SIDE in open
        TRUNK -> Part.TRUNK in open
        DECK -> Part.SIDE in open
        GROUND -> true
    }
}

/**
 * A thing in the RV. It stands in [zone], or on top of the thing whose key is [on];
 * [x] and [z] are measured from the RV's middle, or from the middle of the thing it stands on.
 */
data class Placed(val key: Int, val item: Item, val zone: Zone, val on: Int?, val x: Float, val z: Float, val turn: Int)

/** Everything the player has built. It never changes in place, so undo is just an older copy. */
data class Rv(
    val things: List<Placed> = emptyList(),
    val open: Set<Part> = emptySet(),
    val paint: List<Int> = Paints.START,
) {
    fun find(key: Int) = things.firstOrNull { it.key == key }
    fun nextKey() = (things.maxOfOrNull { it.key } ?: 0) + 1

    /** Where a thing's own space sits in the RV's space. */
    fun pose(p: Placed): FloatArray {
        val under = p.on?.let(::find)
        val base = under?.let(::pose) ?: Mat.identity()
        val y = under?.item?.top ?: p.zone.low.y
        return Mat.mul(base, Mat.move(p.x, y, p.z), Mat.rotY(p.turn.toFloat()))
    }

    /** Puts [p] in, in place of any thing with the same key. */
    fun with(p: Placed) = copy(things = things.filter { it.key != p.key } + p)

    /** Opens and closes parts. What stands where the deck comes down moves out of its way. */
    fun withOpen(parts: Set<Part>): Rv {
        val next = copy(open = parts)
        if (Part.SIDE !in parts || Part.SIDE in open) return next
        return things.filter { it.zone == Zone.GROUND && it.on == null }.fold(next) { rv, p -> rv.settle(p)?.let(rv::with) ?: rv }
    }

    /** Takes a thing out, together with whatever stands on it. */
    fun without(key: Int) = copy(things = things.filter { it.key != key && it.on != key })

    /**
     * Finds where [p] really fits: kept inside its surface, turned if only that way fits, and pushed clear of its neighbours.
     * Null when there is no room.
     */
    fun settle(p: Placed): Placed? = fit(p, p.turn) ?: fit(p, (p.turn + 90) % 360)

    private fun fit(p: Placed, turn: Int): Placed? {
        val under = p.on?.let(::find)
        if (under == null && p.item.high > p.zone.high.y - p.zone.low.y) return null
        val halfX = if (under != null) under.item.wide / 2 else (p.zone.high.x - p.zone.low.x) / 2
        val halfZ = if (under != null) under.item.deep / 2 else (p.zone.high.z - p.zone.low.z) / 2
        val midX = if (under != null) 0f else (p.zone.high.x + p.zone.low.x) / 2
        val midZ = if (under != null) 0f else (p.zone.high.z + p.zone.low.z) / 2
        val c = abs(cos(rad(turn.toFloat()))); val s = abs(sin(rad(turn.toFloat())))
        val roomX = halfX - (c * p.item.wide + s * p.item.deep) / 2
        val roomZ = halfZ - (s * p.item.wide + c * p.item.deep) / 2
        if (roomX < -SLACK || roomZ < -SLACK) return null
        fun inside(q: Placed) = q.copy(
            x = q.x.coerceIn(midX - roomX.coerceAtLeast(0f), midX + roomX.coerceAtLeast(0f)),
            z = q.z.coerceIn(midZ - roomZ.coerceAtLeast(0f), midZ + roomZ.coerceAtLeast(0f)),
        )

        var q = inside(p.copy(turn = turn))
        if (p.item.flat && p.zone != Zone.GROUND) return q
        val others = things.filter { it.key != p.key && it.zone == p.zone && it.on == p.on && !it.item.flat && !p.item.flat }
            .map { Footprint(it.x, it.z, it.item.wide, it.item.deep, it.turn) }
        val solid = if (p.zone == Zone.GROUND && p.on == null) others + VAN + (if (Part.SIDE in open) listOf(DECK) else emptyList()) else others
        repeat(12) {
            val hit = solid.map { overlap(Footprint(q.x, q.z, q.item.wide, q.item.deep, q.turn), it) }
                .maxByOrNull { (dx, dz) -> dx * dx + dz * dz }
            if (hit == null || abs(hit.first) + abs(hit.second) < SLACK) return q
            q = inside(q.copy(x = q.x + hit.first, z = q.z + hit.second))
        }
        return null
    }

    /** A free place for a new item, for a player who taps instead of dragging. */
    fun roomFor(item: Item): Placed? {
        val key = nextKey()
        if (item.small) for (under in things) {
            if (under.item.top == null) continue
            for (x in listOf(0f, -0.25f, 0.25f)) {
                val p = Placed(key, item, under.zone, under.key, x * under.item.wide, 0f, 0)
                settle(p)?.let { return it }
            }
        }
        val zones = when {
            item.shelf == Shelf.OUTSIDE -> listOf(Zone.GROUND)
            item.id == "bed" -> listOf(Zone.BED_DECK, Zone.FLOOR)
            else -> listOf(Zone.FLOOR, Zone.BED_DECK, Zone.LOFT)
        }
        for (zone in zones) {
            // Along the far wall first, or outside on the open side
            val zs = if (zone == Zone.GROUND) listOf(2.2f, 3.2f, 4.2f, -2.2f, -3.4f) else listOf(-1.05f, 1.05f, 0f)
            for (z in zs) for (i in 0..12) {
                val x = zone.low.x + (zone.high.x - zone.low.x) * (if (zone == Zone.GROUND) 0.25f + i / 24f else i / 12f)
                settle(Placed(key, item, zone, null, x, z, 0))?.let { return it }
            }
        }
        return null
    }

    private class Footprint(val x: Float, val z: Float, val wide: Float, val deep: Float, turn: Int) {
        val c = cos(rad(turn.toFloat())); val s = sin(rad(turn.toFloat()))
        /** Half its size along the direction (ax, az). */
        fun reach(ax: Float, az: Float) = (abs(ax * c - az * s) * wide + abs(ax * s + az * c) * deep) / 2
    }

    /** The shortest push that moves [a] off [b], or no push if they don't touch. */
    private fun overlap(a: Footprint, b: Footprint): Pair<Float, Float> {
        var best = Float.MAX_VALUE; var push = 0f to 0f
        for ((ax, az) in listOf(a.c to -a.s, a.s to a.c, b.c to -b.s, b.s to b.c)) {
            val gap = (a.x - b.x) * ax + (a.z - b.z) * az
            val deep = a.reach(ax, az) + b.reach(ax, az) - abs(gap)
            if (deep <= SLACK) return 0f to 0f
            if (deep < best) { best = deep; push = (if (gap < 0) -deep else deep).let { ax * it to az * it } }
        }
        return push
    }

    fun save() = buildString {
        appendLine("paint " + paint.joinToString(" ") { "%06x".format(it) })
        appendLine("open " + open.joinToString(" "))
        for (t in things) appendLine("thing ${t.key} ${t.item.id} ${t.zone} ${t.on ?: "-"} ${t.x} ${t.z} ${t.turn}")
    }

    companion object {
        private const val SLACK = 0.004f
        private val VAN = Footprint(0f, 0f, 5.45f, 2.44f, 0)
        private val DECK = Footprint(-0.65f, 2.1f, 1.7f, 1.86f, 0)

        /** Reads a saved RV. Lines it doesn't know, for example from a newer version, are left out. */
        fun load(text: String): Rv = text.lines().fold(Rv()) { rv, line ->
            val w = line.trim().split(" ")
            runCatching {
                when (w[0]) {
                    "paint" -> rv.copy(paint = w.drop(1).map { it.toInt(16) }.also { check(it.size == Paints.START.size) })
                    "open" -> rv.copy(open = w.drop(1).filter { it.isNotEmpty() }.map(Part::valueOf).toSet())
                    "thing" -> rv.with(Placed(w[1].toInt(), Items.find(w[2])!!, Zone.valueOf(w[3]), w[4].toIntOrNull(), w[5].toFloat(), w[6].toFloat(), w[7].toInt()))
                    else -> rv
                }
            }.getOrDefault(rv)
        }.let { rv -> rv.copy(things = rv.things.filter { it.on == null || rv.find(it.on) != null }) }
    }
}

/** The colours on offer for each part of the RV. The first of each row is what it starts with. */
object Paints {
    class Row(val name: String, val slot: Slot, val colours: List<Int>)

    val rows = listOf(
        Row("Body", Slot.BODY, listOf(0x4fb3a9, 0x5b8bd9, 0xf0776a, 0xf5b942, 0x7fbf6a, 0x9a86d6, 0xf49ac1, 0x4a5064, 0xf4efe6)),
        Row("Top", Slot.TOP, listOf(0xfff3dc, 0xffffff, 0xd9eef7, 0xffdfe4, 0xe4f3d8, 0x5a6078)),
        Row("Stripe", Slot.STRIPE, listOf(0xff8a4c, 0xffcf4d, 0xf0625d, 0x3f6fb5, 0x3f9a6a, 0xfffaf0, 0x3a3f55)),
        Row("Walls", Slot.WALL, listOf(0xfbe6cf, 0xffffff, 0xcfe8e2, 0xffd9dc, 0xd8dcf5, 0xe6c79c)),
        Row("Floor", Slot.FLOOR, listOf(0xd8a878, 0xb07a50, 0xf0dcc0, 0xc8ccd8, 0x8fb8b0, 0xe8a0a0)),
    )
    val START = rows.map { it.colours[0] }
}
