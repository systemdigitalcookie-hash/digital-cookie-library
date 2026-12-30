package com.digitalcookie.dreamrv

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/** What a tap or drag landed on. */
sealed interface Tag
data class PartTag(val part: Part) : Tag
data class ThingTag(val key: Int) : Tag

/** Where the model stands on the table or floor, and how big: [scale] 1 is a real RV. */
data class Stand(val scale: Float = TABLE, val turn: Float = -28f, val x: Float = 0f, val z: Float = 0f) {
    fun matrix() = Mat.mul(Mat.move(x, 0f, z), Mat.rotY(turn), Mat.scale(scale, scale, scale))

    companion object {
        const val TABLE = 1 / 14f
        const val ROOM = 1 / 5f
        const val SMALLEST = 1 / 45f
        const val LENGTH = 5.4f
        private val SIZES = listOf(TABLE, ROOM, 1f)

        /** The next of the three set sizes: table, room, real. */
        fun sizeAfter(scale: Float) = SIZES.firstOrNull { it > scale * 1.05f } ?: SIZES[0]
    }
}

/** What the buttons need to know. */
data class Status(val picked: String?, val canUndo: Boolean, val paint: List<Int>, val scale: Float, val empty: Boolean)

/**
 * The rules of the game. Touches come in as rays in the RV's own space, so nothing here knows about cameras or phones.
 * Everything runs on one thread, the drawing one.
 */
class Game(saved: Rv = Rv(), var stand: Stand = Stand()) {
    var rv = saved
        private set
    var picked: Int? = null
        private set

    /** A message for the player, taken once by the screen. */
    var hint: String? = null

    private class Held(val item: Item, val key: Int, val from: Placed?, var turn: Int, val grabX: Float, val grabZ: Float) {
        var now: Placed? = null
        var fits = false
    }

    private var held: Held? = null
    private var growTo: Float? = null
    private val pieces = RvModel.pieces()
    private val openness = Part.entries.associateWith { if (it in rv.open) 1f else 0f }.toMutableMap()
    private val pops = HashMap<Int, Float>()
    private val undo = ArrayDeque<Rv>()

    val holding get() = held != null
    val holdingNew get() = held?.let { it.from == null } ?: false
    val status get() = Status(picked?.let(rv::find)?.item?.name, undo.isNotEmpty(), rv.paint, stand.scale, rv.things.isEmpty())

    private fun change(next: Rv) {
        if (next == rv) return
        undo.addLast(rv)
        if (undo.size > 60) undo.removeFirst()
        rv = next
        if (picked?.let(rv::find) == null) picked = null
    }

    /** Takes back the last change to what is in the RV or its paint. Doors stay as they are, unless the deck is needed. */
    fun undo() {
        val old = undo.removeLastOrNull() ?: return
        val deck = if (old.things.any { it.zone == Zone.DECK }) setOf(Part.SIDE) else emptySet()
        rv = old.copy(open = rv.open + deck)
        picked = null
    }

    fun startOver() = change(Rv(open = rv.open - Part.SIDE, paint = rv.paint))
    fun paint(slot: Slot, colour: Int) = change(rv.copy(paint = rv.paint.toMutableList().also { it[slot.ordinal - 1] = colour }))

    /** Grows or shrinks to the next set size: table, room, real. */
    fun nextSize() {
        growTo = Stand.sizeAfter(growTo ?: stand.scale)
        if (growTo == 1f) hint = "Real size: 5.4 m long. Step back, or walk inside"
    }

    fun resize(by: Float) {
        growTo = null
        stand = stand.copy(scale = (stand.scale * by).coerceIn(Stand.SMALLEST, 1f))
    }

    // ---- Tapping

    /** The first of [rays] that lands on a thing or a part that moves; the first ray is the finger's middle. */
    fun touched(rays: List<Ray>): Tag? {
        val first = nearest(rays[0])
        if (first?.tag is ThingTag) return first.tag
        // Small things are hard to hit, so look a little around the finger, but not behind what it is on.
        for (ray in rays.drop(1)) nearest(ray)?.tag?.let { if (it is ThingTag) return it }
        return first?.tag
    }

    private fun nearest(ray: Ray): Draw? = draws().mapNotNull { d ->
        // Undoes the size of a squashed awning or a popping thing too, so the distance stays comparable.
        d.mesh.hit(Mat.ray(Mat.inverse(d.local), ray))?.let { d to it }
    }.minByOrNull { it.second }?.first

    fun tap(rays: List<Ray>) {
        when (val tag = touched(rays)) {
            is ThingTag -> picked = if (picked == tag.key) null else tag.key
            is PartTag -> if (picked != null) picked = null else toggle(tag.part)
            null -> picked = null
        }
    }

    fun toggle(part: Part) {
        if (part == Part.SIDE && Part.SIDE in rv.open && rv.things.any { it.zone == Zone.DECK }) {
            hint = "Clear the deck first, then fold it up"
            return
        }
        rv = rv.copy(open = if (part in rv.open) rv.open - part else rv.open + part)
    }

    fun turnPicked() {
        val p = picked?.let(rv::find) ?: return
        for (step in 1..7) {
            val turn = (p.turn + 45 * step) % 360
            val q = rv.settle(p.copy(turn = turn)) ?: continue
            if (q.turn != turn) continue
            change(rv.with(q))
            return
        }
        hint = "No room to turn it here"
    }

    fun removePicked() = picked?.let { change(rv.without(it)) }

    // ---- Moving things

    /** Starts dragging something that is already in the RV. */
    fun grab(key: Int, ray: Ray) {
        val p = rv.find(key) ?: return
        val at = Mat.point(rv.pose(p), V3(0f, 0f, 0f))
        val t = if (ray.dir.y < -1e-4f) (at.y - ray.from.y) / ray.dir.y else 0f
        val finger = ray.at(t)
        held = Held(p.item, key, p, p.turn, (at.x - finger.x).coerceIn(-0.5f, 0.5f), (at.z - finger.z).coerceIn(-0.5f, 0.5f)).also { it.now = p; it.fits = true }
        picked = null
    }

    /** Starts dragging a new item in from the tray. The RV opens up for anything that belongs inside. */
    fun take(item: Item) {
        if (item.shelf != Shelf.OUTSIDE) openUp()
        held = Held(item, rv.nextKey(), null, 0, 0f, 0f)
        picked = null
    }

    private fun openUp() { rv = rv.copy(open = rv.open + Part.ROOF + Part.SIDE) }

    fun drag(ray: Ray) {
        val h = held ?: return
        val spot = aim(Ray(ray.from + V3(h.grabX, 0f, h.grabZ), ray.dir), h) ?: return
        val fit = rv.settle(spot)
        h.fits = fit != null
        h.now = fit ?: spot
    }

    /** Lets go. Over the tray ([away]) a thing is put back; where it doesn't fit it returns to where it was. */
    fun drop(away: Boolean) {
        val h = held ?: return
        held = null
        val now = h.now
        when {
            away -> if (h.from != null) change(rv.without(h.key))
            now != null && h.fits -> { change(rv.with(now)); pops[h.key] = 0f }
            h.from == null -> hint = "It doesn't fit there"
        }
    }

    fun cancel() { held = null }

    /** Puts a new item in the first free place. */
    fun add(item: Item) {
        val spot = rv.roomFor(item)
        if (spot == null) { hint = "No room left. Move or remove something first"; return }
        if (item.shelf != Shelf.OUTSIDE) openUp()
        change(rv.with(spot))
        pops[spot.key] = 0f
        picked = spot.key
    }

    /** Which surface the finger points at. */
    private fun aim(ray: Ray, h: Held): Placed? {
        fun placed(zone: Zone, at: V3, on: Placed? = null) = Placed(h.key, h.item, zone, on?.key, at.x, at.z, h.turn)
        if (ray.dir.y > -1e-4f && !Zone.FLOOR.reachable(rv.open)) return null

        var best = Float.MAX_VALUE; var spot: Placed? = null
        if (h.item.small) for (under in rv.things) {
            val top = under.item.top ?: continue
            if (under.key == h.key || !under.zone.reachable(rv.open)) continue
            val local = Mat.ray(Mat.inverse(rv.pose(under)), ray)
            val t = (top - local.from.y) / local.dir.y
            val at = local.at(t)
            if (t > 0 && t < best && at.x in -under.item.wide / 2..under.item.wide / 2 && at.z in -under.item.deep / 2..under.item.deep / 2) {
                best = t; spot = placed(under.zone, at, under)
            }
        }
        val zones = Zone.entries.filter { it != Zone.GROUND && it.reachable(rv.open) }.mapNotNull { zone ->
            val through = boxHit(ray, zone.low, zone.high) ?: return@mapNotNull null
            // The trunk is only reached through its own opening at the back.
            if (zone == Zone.TRUNK && (ray.dir.x <= 0 || ray.at(through.first).x > zone.low.x + 0.02f)) null else zone to through
        }
        for ((zone, _) in zones) {
            val t = (zone.low.y - ray.from.y) / ray.dir.y
            val at = ray.at(t)
            if (t > 0 && t < best && at.x in zone.low.x..zone.high.x && at.z in zone.low.z..zone.high.z) { best = t; spot = placed(zone, at) }
        }
        if (spot != null) return spot
        // Pointing at an inside wall means "against that wall".
        zones.filter { it.first != Zone.DECK }.maxByOrNull { it.second.second }?.let { (zone, through) -> return placed(zone, ray.at(through.second)) }
        val t = -ray.from.y / ray.dir.y
        return if (t > 0) placed(Zone.GROUND, ray.at(t)) else null
    }

    // ---- Time and drawing

    fun step(seconds: Float) {
        growTo?.let { goal ->
            val next = stand.scale * (goal / stand.scale).pow(minOf(1f, seconds * 7))
            stand = stand.copy(scale = if (abs(next / goal - 1) < 0.01f) goal.also { growTo = null } else next)
        }
        for (part in Part.entries) {
            val now = openness.getValue(part)
            val goal = if (part in rv.open) 1f else 0f
            openness[part] = if (goal > now) minOf(goal, now + seconds / 0.7f) else maxOf(goal, now - seconds / 0.7f)
        }
        pops.keys.toList().forEach { key -> (pops.getValue(key) + seconds / 0.35f).let { if (it >= 1) pops.remove(key) else pops[key] = it } }
    }

    fun draws(): List<Draw> {
        val list = ArrayList<Draw>()
        for (piece in pieces) {
            val t = piece.part?.let(openness::getValue) ?: 0f
            if (piece.hiddenShut && t < 0.02f) continue
            list += Draw(piece.mesh, piece.pose(RvModel.smooth(t)), tag = piece.part?.let(::PartTag))
        }
        val h = held
        val shown = if (h?.now != null) rv.with(h.now!!) else rv
        for (p in shown.things) {
            val lifted = h != null && (p.key == h.key || p.on == h.key)
            val tint = when {
                lifted && !h!!.fits -> Draw.BLOCKED
                lifted || p.key == picked -> Draw.PICKED
                else -> Draw.NO_TINT
            }
            val pop = pops[p.key]?.let { 1 + 0.22f * sin(it * 2 * Math.PI.toFloat()) * (1 - it) } ?: 1f
            list += Draw(p.item.mesh, Mat.mul(shown.pose(p), Mat.scale(1 / pop, pop, 1 / pop)), tint, ThingTag(p.key))
        }
        return list
    }
}
