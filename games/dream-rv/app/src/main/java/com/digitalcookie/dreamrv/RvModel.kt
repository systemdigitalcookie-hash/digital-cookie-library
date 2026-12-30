package com.digitalcookie.dreamrv

/** The parts of the RV that open and close when tapped. */
enum class Part { ROOF, SIDE, DOOR, CAB_NEAR, CAB_FAR, TRUNK, AWNING }

/** One drawable lump of the RV. [pose] puts it in place, given how far its part is open, from 0 to 1. */
class Piece(val part: Part?, val mesh: Mesh, val hiddenShut: Boolean = false, val pose: (Float) -> FloatArray)

/** An original camper: boxy, two-tone, with a face. All sizes are real metres; the ground is y = 0. */
object RvModel {
    const val BACK = -2.6f
    const val CAB = 1.2f
    const val NOSE = 2.6f
    const val HALF = 1.15f
    const val FLOOR = 0.80f
    const val DECK = 0.825f
    const val BED_DECK = 1.42f
    const val BED_DECK_FRONT = -1.55f
    const val LOFT = 2.08f
    const val TRUNK_FLOOR = 0.56f
    const val TOP = 2.75f
    const val SIDE_BACK = -1.5f
    const val SIDE_FRONT = 0.2f

    private const val DARK = 0x3a3f55
    private const val METAL = 0xc9d2dc
    private const val GLASS = 0x9fdcf2
    private const val SHINE = 0xe9fbff
    private const val WHITE = 0xffffff
    private const val RUBBER = 0x41414f
    private const val LAMP = 0xffd84d
    private const val WOOD = 0xd9a066
    private const val HEADLIGHT = 0xfff6c9
    private const val BLINKER = 0xffa63d
    private const val TAIL_LIGHT = 0xff5b5b
    private const val WHEEL_WELL = 0x2c2f40

    fun pieces(): List<Piece> = listOf(
        Piece(null, shell()) { Mat.identity() },
        Piece(Part.ROOF, roof()) { Mat.mul(Mat.move(0f, TOP + 0.01f, -HALF + 0.05f), Mat.rotX(-104f * it)) },
        Piece(Part.SIDE, sidePanel()) { Mat.mul(Mat.move(0f, DECK - 0.08f, HALF), Mat.rotX(90f * it)) },
        Piece(Part.DOOR, entryDoor()) { Mat.mul(Mat.move(0.98f, 0f, HALF - 0.02f), Mat.rotY(105f * it)) },
        Piece(Part.CAB_NEAR, cabDoor(1f)) { Mat.mul(Mat.move(2.06f, 0f, HALF - 0.02f), Mat.rotY(65f * it)) },
        Piece(Part.CAB_FAR, cabDoor(-1f)) { Mat.mul(Mat.move(2.06f, 0f, -HALF + 0.02f), Mat.rotY(-65f * it)) },
        Piece(Part.TRUNK, trunkLid()) { Mat.mul(Mat.move(BACK, 1.38f, 0f), Mat.rotZ(-105f * it)) },
        Piece(Part.AWNING, awningCase()) { Mat.move(0f, 2.62f, HALF + 0.05f) },
        Piece(Part.AWNING, awningCloth(), hiddenShut = true) { awningPose(it) },
        Piece(Part.AWNING, awningPoles(), hiddenShut = true) {
            val edge = Mat.point(awningPose(it), V3(0f, 0f, AWNING_REACH))
            Mat.mul(Mat.move(0f, edge.y, edge.z), Mat.scale(1f, edge.y * smooth((it - 0.3f) / 0.7f).coerceAtLeast(0.01f), 1f))
        },
    )

    private const val AWNING_REACH = 1.9f

    private fun awningPose(t: Float) =
        Mat.mul(Mat.move(0f, 2.62f, HALF + 0.06f), Mat.rotX(11f), Mat.scale(1f, 1f, t.coerceAtLeast(0.01f)))

    /** What a touch on the part of the RV that never moves sounds like. */
    fun sound(hit: Mesh.Hit, x: Float) = when {
        hit.colour == GLASS || hit.colour == SHINE -> Sound.GLASS
        hit.colour == LAMP || hit.colour == HEADLIGHT || hit.colour == BLINKER || hit.colour == TAIL_LIGHT -> Sound.CHIME
        hit.colour == RUBBER || hit.colour == WHEEL_WELL -> Sound.RUBBER
        hit.colour == DARK && x > NOSE - 0.1f -> Sound.HORN
        hit.colour == METAL -> Sound.METAL
        hit.slot == Slot.FLOOR || hit.slot == Slot.WALL || hit.colour == WOOD -> Sound.WOOD
        else -> Sound.PANEL
    }

    fun smooth(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

    /** A piece of side wall with the paint bands that run round the whole RV. [s] is the side it is on: 1 near, -1 far. */
    private fun MeshBuilder.sideWall(x0: Float, x1: Float, y0: Float, y1: Float, s: Float) {
        val out = HALF * s; val inn = (HALF - 0.07f) * s
        box(x0, y0, inn, x1, y1, out, WHITE, 0.025f, Slot.TOP)
        bands(y0, y1) { b0, b1, slot, r -> ink(0.8f) { box(x0, b0, out - 0.03f * s, x1, b1, out + 0.018f * s, WHITE, r, slot) } }
        if (y1 > FLOOR + 0.1f) ink(0f) { box(x0, maxOf(y0, FLOOR), inn - 0.012f * s, x1, y1, inn + 0.02f * s, WHITE, 0.008f, Slot.WALL) }
    }

    private fun bands(y0: Float, y1: Float, draw: (Float, Float, Slot, Float) -> Unit) {
        for ((lo, hi, slot) in listOf(Triple(0.74f, 1.42f, Slot.BODY), Triple(1.48f, 1.62f, Slot.STRIPE), Triple(1.67f, 1.71f, Slot.BODY))) {
            val b0 = maxOf(lo, y0); val b1 = minOf(hi, y1)
            if (b1 - b0 > 0.02f) draw(b0, b1, slot, 0.012f)
        }
    }

    /** A window seen from both faces of a side wall. */
    private fun MeshBuilder.sideWindow(x0: Float, x1: Float, y0: Float, y1: Float, s: Float, curtains: Boolean = false) {
        val out = HALF * s; val inn = (HALF - 0.085f) * s
        box(x0, y0, inn - 0.012f * s, x1, y1, out + 0.03f * s, DARK, 0.06f)
        box(x0 + 0.05f, y0 + 0.05f, inn - 0.022f * s, x1 - 0.05f, y1 - 0.05f, out + 0.04f * s, GLASS, 0.03f)
        val w = x1 - x0; val h = y1 - y0
        for ((at, wide) in listOf(0.22f to 0.10f, 0.40f to 0.04f)) for (z in listOf(out + 0.042f * s, inn - 0.024f * s)) {
            val x = x0 + w * at + 0.05f
            ink(0f) { slab(listOf(x to y0 + 0.08f, x + w * wide to y0 + 0.08f, x + w * wide + h * 0.35f to y1 - 0.08f, x + h * 0.35f to y1 - 0.08f), z - 0.003f, z + 0.003f, SHINE) }
        }
        if (curtains) {
            rod(V3(x0 - 0.08f, y1 + 0.05f, inn - 0.05f * s), V3(x1 + 0.08f, y1 + 0.05f, inn - 0.05f * s), 0.015f, WOOD)
            for (x in listOf(x0 - 0.05f, x1 - 0.11f)) for (i in 0..1)
                box(x + i * 0.08f, y0 - 0.08f, inn - 0.075f * s, x + 0.09f + i * 0.08f, y1 + 0.06f, inn - 0.025f * s, 0xffc2c7, 0.025f)
        }
    }

    private fun shell() = mesh {
        // Chassis, skirts and bumpers
        box(BACK + 0.05f, 0.36f, -1.0f, NOSE - 0.15f, 0.56f, 1.0f, DARK, 0.04f)
        for (s in listOf(-1f, 1f)) {
            box(BACK, 0.42f, (HALF - 0.1f) * s, 1.62f, 0.75f, HALF * s, WHITE, 0.03f, Slot.BODY)
            wheel(-1.75f, s); wheel(2.0f, s)
        }
        box(BACK - 0.1f, 0.38f, -1.1f, BACK + 0.1f, 0.54f, 1.1f, METAL, 0.05f)
        for (s in listOf(-1f, 1f)) {
            box(BACK - 0.03f, 0.62f, 0.98f * s, BACK + 0.05f, 0.86f, 1.12f * s, TAIL_LIGHT, 0.03f)
            box(BACK - 0.03f, 0.90f, 0.98f * s, BACK + 0.05f, 1.02f, 1.12f * s, LAMP, 0.03f)
        }

        // Main floor in planks, then the raised bed deck with the trunk under it
        box(BED_DECK_FRONT, 0.70f, -1.08f, CAB, FLOOR - 0.02f, 1.08f, 0x8d8078, 0.01f, Slot.FLOOR)
        for (i in 0 until 7) {
            val z = -1.08f + i * 2.16f / 7
            box(BED_DECK_FRONT, FLOOR - 0.04f, z + 0.006f, CAB, FLOOR, z + 2.16f / 7 - 0.006f, if (i % 2 == 0) 0xffffff else 0xf0ece8, 0.012f, Slot.FLOOR)
        }
        box(BACK + 0.04f, 0.50f, -1.08f, BED_DECK_FRONT, TRUNK_FLOOR, 1.08f, 0x6d7285, 0.01f)
        box(BED_DECK_FRONT - 0.06f, TRUNK_FLOOR, -1.08f, BED_DECK_FRONT, BED_DECK - 0.03f, 1.08f, WHITE, 0.01f, Slot.WALL)
        for (z in listOf(-0.72f, 0f, 0.72f)) {
            box(BED_DECK_FRONT - 0.02f, 0.88f, z - 0.31f, BED_DECK_FRONT + 0.02f, 1.32f, z + 0.31f, 0xf3dcc0, 0.02f)
            ball(V3(BED_DECK_FRONT + 0.035f, 1.24f, z), 0.025f, 0.025f, 0.025f, DARK, 6, 8)
        }
        for (i in 0 until 3) {
            val x = BACK + 0.06f + i * 0.33f
            box(x + 0.005f, BED_DECK - 0.05f, -1.08f, x + 0.325f, BED_DECK, 1.08f, if (i % 2 == 0) 0xffffff else 0xf0ece8, 0.012f, Slot.FLOOR)
        }

        // Far wall, near wall round the openings, back wall
        sideWall(BACK, CAB, 0.74f, TOP, -1f)
        sideWindow(-1.15f, -0.2f, 1.72f, 2.42f, -1f, curtains = true)
        sideWindow(0.25f, 0.85f, 1.80f, 2.36f, -1f)
        sideWindow(-2.4f, -1.75f, 1.90f, 2.40f, -1f, curtains = true)
        sideWall(BACK, SIDE_BACK, 0.74f, TOP, 1f)
        sideWindow(-2.38f, -1.72f, 1.90f, 2.40f, 1f)
        sideWall(SIDE_BACK, SIDE_FRONT, 2.62f, TOP, 1f)
        sideWall(SIDE_FRONT, 0.3f, 0.74f, TOP, 1f)
        sideWall(0.3f, 0.98f, 2.48f, TOP, 1f)
        sideWall(0.98f, CAB, 0.74f, TOP, 1f)
        box(BACK, 1.38f, -HALF, BACK + 0.08f, TOP, HALF, WHITE, 0.03f, Slot.TOP)
        box(BACK - 0.018f, 1.48f, -HALF + 0.02f, BACK + 0.03f, 1.62f, HALF - 0.02f, WHITE, 0.012f, Slot.STRIPE)
        box(BACK + 0.06f, BED_DECK, -1.07f, BACK + 0.092f, TOP, 1.07f, WHITE, 0.008f, Slot.WALL)
        box(BACK - 0.03f, 1.82f, -0.6f, BACK + 0.10f, 2.42f, 0.6f, DARK, 0.06f)
        box(BACK - 0.04f, 1.87f, -0.55f, BACK + 0.11f, 2.37f, 0.55f, GLASS, 0.03f)
        for (z in listOf(-0.3f, -0.12f)) at(BACK - 0.043f, 0f, z, turnY = 90f) {
            ink(0f) { slab(listOf(0f to 1.9f, 0.08f to 1.9f, 0.28f to 2.34f, 0.2f to 2.34f), -0.003f, 0.003f, SHINE) }
        }
        for (s in listOf(-1f, 1f)) box(BACK, 0.50f, 1.08f * s, BACK + 0.12f, 1.38f, HALF * s, WHITE, 0.02f, Slot.BODY)

        // Entry step
        box(0.36f, 0.30f, 1.0f, 0.92f, 0.37f, 1.45f, METAL, 0.03f)
        box(0.40f, 0.52f, 1.0f, 0.88f, 0.58f, 1.28f, METAL, 0.03f)

        cab()
    }

    private fun MeshBuilder.wheel(x: Float, s: Float) {
        rod(V3(x, 0.40f, 0.80f * s), V3(x, 0.40f, (HALF + 0.01f) * s), 0.50f, WHEEL_WELL, sides = 24)
        ring(V3(x, 0.40f, (HALF + 0.01f) * s), 0.50f, 0.045f, WHITE, 0f, 180f, 0.05f, Slot.STRIPE)
        rod(V3(x, 0.38f, 0.88f * s), V3(x, 0.38f, (HALF + 0.07f) * s), 0.38f, RUBBER, sides = 24)
        rod(V3(x, 0.38f, HALF * s), V3(x, 0.38f, (HALF + 0.085f) * s), 0.235f, METAL, sides = 20)
        rod(V3(x, 0.38f, HALF * s), V3(x, 0.38f, (HALF + 0.115f) * s), 0.10f, WHITE, sides = 14, slot = Slot.STRIPE)
    }

    private fun MeshBuilder.cab() {
        // Wall between cab and living space, floor, seats
        box(CAB - 0.05f, 0.56f, -HALF + 0.04f, CAB + 0.03f, 2.02f, HALF - 0.04f, WHITE, 0.02f, Slot.WALL)
        box(CAB, 0.70f, -1.05f, 2.2f, 0.82f, 1.05f, 0x6d7285, 0.02f)
        for (s in listOf(-1f, 1f)) {
            box(1.38f, 0.82f, 0.25f * s, 1.86f, 1.08f, 0.88f * s, 0xe9b27a, 0.07f)
            box(1.28f, 1.02f, 0.25f * s, 1.46f, 1.66f, 0.88f * s, 0xe9b27a, 0.07f)
            box(1.29f, 1.66f, 0.40f * s, 1.42f, 1.86f, 0.73f * s, 0xe9b27a, 0.05f)
            // Pillars round the cab doors
            box(CAB, 0.72f, (HALF - 0.08f) * s, 1.32f, 2.04f, HALF * s, WHITE, 0.02f, Slot.TOP)
            bands(0.74f, 2.04f) { b0, b1, slot, r -> ink(0.8f) { box(CAB, b0, (HALF - 0.03f) * s, 1.32f, b1, (HALF + 0.018f) * s, WHITE, r, slot) } }
            rod(V3(2.42f, 1.32f, 1.06f * s), V3(2.17f, 2.04f, 1.06f * s), 0.05f, WHITE, slot = Slot.TOP)
            // The small fixed window ahead of the door
            slab(listOf(2.07f to 1.38f, 2.38f to 1.38f, 2.15f to 2.0f, 2.07f to 2.0f), 1.05f * s, 1.09f * s, DARK)
            ink(0f) { slab(listOf(2.11f to 1.42f, 2.29f to 1.42f, 2.13f to 1.86f, 2.11f to 1.86f), 1.045f * s, 1.097f * s, GLASS) }
            // Mirrors
            rod(V3(2.32f, 1.5f, 1.08f * s), V3(2.36f, 1.56f, 1.34f * s), 0.02f, DARK)
            box(2.31f, 1.48f, 1.27f * s, 2.40f, 1.82f, 1.45f * s, WHITE, 0.05f, Slot.STRIPE)
        }
        ring3(V3(2.06f, 1.40f, 0.56f))

        // Nose with its face: round eyes, a smile of a grille, blinkers for cheeks
        box(2.08f, 0.50f, -HALF, NOSE, 1.36f, HALF, WHITE, 0.17f, Slot.BODY)
        box(2.02f, 1.28f, -1.08f, 2.40f, 1.40f, 1.08f, DARK, 0.05f)
        box(NOSE - 0.12f, 1.02f, -1.02f, NOSE + 0.012f, 1.10f, 1.02f, WHITE, 0.03f, Slot.STRIPE)
        box(NOSE - 0.06f, 0.36f, -1.12f, NOSE + 0.09f, 0.54f, 1.12f, METAL, 0.07f)
        for (s in listOf(-1f, 1f)) {
            rod(V3(NOSE - 0.05f, 0.82f, 0.72f * s), V3(NOSE + 0.03f, 0.82f, 0.72f * s), 0.205f, METAL, sides = 24)
            rod(V3(NOSE - 0.05f, 0.82f, 0.72f * s), V3(NOSE + 0.05f, 0.82f, 0.72f * s), 0.16f, HEADLIGHT, sides = 24)
            ball(V3(NOSE + 0.045f, 0.88f, 0.67f * s), 0.015f, 0.05f, 0.05f, WHITE)
            box(NOSE - 0.03f, 0.60f, 0.88f * s, NOSE + 0.02f, 0.68f, 1.03f * s, BLINKER, 0.03f)
        }
        at(NOSE + 0.015f, 0.98f, 0f, turnY = 90f) {
            ring(V3(0f, 0f, 0f), 0.32f, 0.035f, DARK, 215f, 325f, 0.025f)
            ring(V3(0f, 0.02f, 0f), 0.24f, 0.02f, DARK, 220f, 320f, 0.02f)
        }

        // Windscreen
        at(2.30f, 1.36f, 0f, tiltZ = 19f) {
            box(-0.03f, 0f, -1.04f, 0.03f, 0.74f, 1.04f, DARK, 0.03f)
            box(-0.04f, 0.05f, -0.98f, 0.045f, 0.69f, 0.98f, GLASS, 0.03f)
            for ((z, w) in listOf(0.55f to 0.16f, 0.30f to 0.06f)) at(0.047f, 0f, z, turnY = 90f) {
                ink(0f) { slab(listOf(0f to 0.08f, w to 0.08f, w + 0.22f to 0.66f, 0.22f to 0.66f), -0.003f, 0.003f, SHINE) }
            }
            rod(V3(0.06f, 0.03f, -0.2f), V3(0.06f, 0.42f, -0.62f), 0.012f, DARK)
            rod(V3(0.06f, 0.03f, 0.55f), V3(0.06f, 0.42f, 0.13f), 0.012f, DARK)
        }

        // Loft over the cab, with one wide window
        box(CAB, 1.98f, -HALF, 2.36f, LOFT, HALF, WHITE, 0.03f, Slot.TOP)
        box(CAB, LOFT - 0.03f, -1.07f, 2.2f, LOFT + 0.004f, 1.07f, WHITE, 0.01f, Slot.FLOOR)
        for (s in listOf(-1f, 1f)) {
            box(CAB, 2.02f, (HALF - 0.08f) * s, 2.32f, TOP, HALF * s, WHITE, 0.03f, Slot.TOP)
            box(CAB, LOFT, (HALF - 0.095f) * s, 2.22f, TOP, (HALF - 0.06f) * s, WHITE, 0.008f, Slot.WALL)
            at(1.05f, 0f, 0f) { loftWindow(s) }
        }
        box(2.20f, 1.98f, -HALF, 2.40f, TOP, HALF, WHITE, 0.09f, Slot.TOP)
        box(2.19f, LOFT, -1.07f, 2.215f, TOP, 1.07f, WHITE, 0.008f, Slot.WALL)
        box(2.185f, 2.24f, -0.72f, 2.425f, 2.62f, 0.72f, DARK, 0.06f)
        box(2.175f, 2.29f, -0.67f, 2.435f, 2.57f, 0.67f, GLASS, 0.03f)
        for (z in listOf(0.38f, 0.22f)) at(2.438f, 0f, z, turnY = 90f) {
            ink(0f) { slab(listOf(0f to 2.31f, 0.07f to 2.31f, 0.2f to 2.55f, 0.13f to 2.55f), -0.003f, 0.003f, SHINE) }
        }
        for (z in listOf(-0.8f, -0.4f, 0f, 0.4f, 0.8f)) box(2.30f, TOP - 0.02f, z - 0.05f, 2.40f, TOP + 0.05f, z + 0.05f, LAMP, 0.03f)
    }

    private fun MeshBuilder.loftWindow(s: Float) {
        val out = HALF * s
        box(0.45f, 2.24f, out - 0.105f * s, 0.95f, 2.62f, out + 0.03f * s, DARK, 0.06f)
        box(0.50f, 2.29f, out - 0.115f * s, 0.90f, 2.57f, out + 0.04f * s, GLASS, 0.03f)
    }

    /** Steering wheel. */
    private fun MeshBuilder.ring3(c: V3) = at(c.x, c.y, c.z, turnY = 90f, tiltX = -25f) {
        ring(V3(0f, 0f, 0f), 0.19f, 0.022f, DARK)
        rod(V3(-0.17f, 0f, 0f), V3(0.17f, 0f, 0f), 0.018f, DARK)
        rod(V3(0f, 0f, 0f), V3(0f, -0.05f, 0.25f), 0.02f, DARK)
    }

    private fun roof() = mesh {
        val w = 2 * HALF - 0.1f
        box(BACK - 0.05f, 0f, -0.08f, 2.36f, 0.13f, w + 0.08f, WHITE, 0.06f, Slot.TOP)
        ink(0f) { box(BACK + 0.12f, -0.02f, 0.08f, 2.14f, 0.02f, w - 0.08f, WHITE, 0.01f, Slot.WALL) }
        // Solar panels, skylight, air vent, rack
        for (x in listOf(-2.35f, -1.35f)) {
            box(x, 0.13f, 0.35f, x + 0.9f, 0.18f, 1.85f, 0x2f4a7d, 0.02f)
            for (i in 0..1) for (j in 0..2) box(x + 0.05f + i * 0.41f, 0.17f, 0.40f + j * 0.48f, x + 0.43f + i * 0.41f, 0.19f, 0.84f + j * 0.48f, 0x4f7fc4, 0.008f)
        }
        box(-0.2f, 0.11f, 0.65f, 0.6f, 0.21f, 1.55f, METAL, 0.05f)
        box(-0.17f, -0.03f, 0.68f, 0.57f, 0.0f, 1.52f, DARK, 0.02f)
        box(-0.12f, -0.04f, 0.73f, 0.52f, 0.23f, 1.47f, GLASS, 0.03f)
        box(1.0f, 0.12f, 0.75f, 1.6f, 0.34f, 1.45f, WHITE, 0.08f)
        for (i in 0..3) box(1.08f, 0.33f, 0.83f + i * 0.15f, 1.52f, 0.352f, 0.89f + i * 0.15f, DARK, 0.01f)
        // Lights strung along the inside of the lid
        for (i in 0..10) {
            val x = -2.3f + i * 0.42f
            ball(V3(x, -0.07f, 0.16f), 0.045f, 0.055f, 0.045f, if (i % 2 == 0) LAMP else 0xffa9b8, 6, 10)
        }
    }

    private fun sidePanel() = mesh {
        val h = 2.62f - DECK + 0.08f; val x0 = SIDE_BACK + 0.012f; val x1 = SIDE_FRONT - 0.012f
        box(x0, 0f, -0.06f, x1, h - 0.012f, 0f, WHITE, 0.025f, Slot.TOP)
        at(0f, -(DECK - 0.08f), 0f) {
            bands(DECK - 0.07f, 2.6f) { b0, b1, slot, r -> ink(0.8f) { box(x0, b0, -0.03f, x1, b1, 0.018f, WHITE, r, slot) } }
            // A sunset over hills painted on the outside
            val cx = (x0 + x1) / 2
            rod(V3(cx + 0.18f, 2.06f, -0.01f), V3(cx + 0.18f, 2.06f, 0.012f), 0.27f, WHITE, sides = 28, slot = Slot.STRIPE)
            slab(listOf(cx - 0.62f to 1.80f, cx + 0.22f to 1.80f, cx - 0.16f to 2.26f), -0.01f, 0.022f, WHITE, Slot.BODY)
            slab(listOf(cx - 0.05f to 1.80f, cx + 0.62f to 1.80f, cx + 0.30f to 2.10f), -0.01f, 0.030f, 0xc8d8e0, Slot.BODY)
        }
        // The inside is wood, because it becomes the deck
        for (i in 0 until 6) {
            val y = 0.02f + i * (h - 0.05f) / 6
            box(x0 + 0.02f, y, -0.085f, x1 - 0.02f, y + (h - 0.05f) / 6 - 0.012f, -0.04f, if (i % 2 == 0) WOOD else 0xe3ae76, 0.012f)
        }
        for (x in listOf(x0 + 0.1f, x1 - 0.1f)) box(x - 0.04f, h - 0.16f, 0f, x + 0.04f, h - 0.08f, 0.10f, DARK, 0.02f)
    }

    private fun entryDoor() = mesh {
        val w = 0.98f - 0.3f - 0.02f
        at(-0.98f, 0f, -HALF + 0.02f) {
            val x0 = 0.98f - w; val x1 = 0.97f
            box(x0, 0.80f, HALF - 0.05f, x1, 2.47f, HALF + 0.012f, WHITE, 0.035f, Slot.TOP)
            bands(0.82f, 2.4f) { b0, b1, slot, r -> ink(0.8f) { box(x0 + 0.015f, b0, HALF - 0.02f, x1 - 0.015f, b1, HALF + 0.03f, WHITE, r, slot) } }
            box(x0 + 0.12f, 1.80f, HALF - 0.07f, x1 - 0.12f, 2.32f, HALF + 0.04f, DARK, 0.06f)
            box(x0 + 0.17f, 1.85f, HALF - 0.08f, x1 - 0.17f, 2.27f, HALF + 0.05f, GLASS, 0.03f)
            box(x0 + 0.06f, 1.22f, HALF, x0 + 0.11f, 1.44f, HALF + 0.075f, METAL, 0.02f)
        }
    }

    private fun cabDoor(s: Float) = mesh {
        at(-2.06f, 0f, (-HALF + 0.02f) * s) {
            val out = HALF * s
            box(1.33f, 0.86f, out - 0.07f * s, 2.05f, 1.50f, out, WHITE, 0.03f, Slot.TOP)
            bands(0.88f, 1.48f) { b0, b1, slot, r -> ink(0.8f) { box(1.34f, b0, out - 0.03f * s, 2.04f, b1, out + 0.018f * s, WHITE, r, slot) } }
            box(1.33f, 1.46f, out - 0.05f * s, 2.05f, 1.98f, out - 0.01f * s, DARK, 0.04f)
            box(1.39f, 1.51f, out - 0.06f * s, 1.99f, 1.93f, out, GLASS, 0.03f)
            ink(0f) { slab(listOf(1.5f to 1.53f, 1.58f to 1.53f, 1.76f to 1.91f, 1.68f to 1.91f), out - 0.001f, out + 0.004f * s, SHINE) }
            box(1.40f, 1.24f, out, 1.56f, 1.30f, out + 0.05f * s, METAL, 0.02f)
        }
    }

    private fun trunkLid() = mesh {
        at(-BACK, -1.38f, 0f) {
            box(BACK, 0.56f, -1.07f, BACK + 0.06f, 1.37f, 1.07f, WHITE, 0.03f, Slot.BODY)
            box(BACK + 0.04f, 0.62f, -1.0f, BACK + 0.075f, 1.32f, 1.0f, 0xe8ecf2, 0.02f)
            box(BACK - 0.05f, 0.66f, -0.16f, BACK + 0.02f, 0.73f, 0.16f, METAL, 0.03f)
            box(BACK - 0.012f, 0.84f, -0.30f, BACK + 0.02f, 1.02f, 0.30f, 0xfff7e0, 0.02f)
            // A little sun on the number plate, instead of a maker's badge
            rod(V3(BACK - 0.018f, 0.93f, 0f), V3(BACK, 0.93f, 0f), 0.05f, WHITE, slot = Slot.STRIPE)
        }
    }

    private fun awningCase() = mesh {
        rod(V3(-1.62f, 0f, 0f), V3(1.0f, 0f, 0f), 0.075f, WHITE, sides = 16, slot = Slot.STRIPE)
        for (x in listOf(-1.64f, 1.0f)) rod(V3(x, 0f, 0f), V3(x + 0.03f, 0f, 0f), 0.09f, METAL, sides = 16)
    }

    private fun awningCloth() = mesh {
        for (i in 0 until 8) {
            val x = -1.55f + i * 0.31f
            val slot = if (i % 2 == 0) Slot.STRIPE else Slot.NONE
            box(x, -0.012f, 0f, x + 0.31f, 0.012f, AWNING_REACH, if (i % 2 == 0) WHITE else 0xfffaf0, 0.004f, slot)
            box(x + 0.01f, -0.17f, AWNING_REACH - 0.015f, x + 0.30f, 0.01f, AWNING_REACH + 0.015f, if (i % 2 == 0) WHITE else 0xfffaf0, 0.01f, slot)
        }
        for (i in 0..7) ball(V3(-1.40f + i * 0.31f, -0.24f, AWNING_REACH - 0.01f), 0.05f, 0.06f, 0.05f, if (i % 2 == 0) LAMP else 0xffa9b8, 6, 10)
    }

    /** One metre tall, hanging down from the front edge; stretched to reach the ground. */
    private fun awningPoles() = mesh {
        for (x in listOf(-1.5f, 0.88f)) rod(V3(x, -1f, 0f), V3(x, 0f, 0f), 0.025f, METAL, sides = 10)
    }
}
