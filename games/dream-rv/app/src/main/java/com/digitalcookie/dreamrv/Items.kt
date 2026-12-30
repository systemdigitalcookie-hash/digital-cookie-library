package com.digitalcookie.dreamrv

import kotlin.math.cos
import kotlin.math.sin

enum class Shelf(val label: String) { LIVING("Living"), KITCHEN("Kitchen"), COSY("Cosy"), OUTSIDE("Outside") }

/**
 * Something to decorate with. Its model stands on y = 0 around x = z = 0 and faces +z.
 * [touch] is the sound it makes when touched.
 * [top] is the height of a surface that small things can stand on; [flat] things, like rugs, go under others.
 */
class Item(
    val id: String, val touch: Sound, val name: String, val shelf: Shelf,
    val wide: Float, val deep: Float, val high: Float,
    val top: Float? = null, val small: Boolean = false, val flat: Boolean = false,
    build: MeshBuilder.() -> Unit,
) {
    val mesh by lazy { mesh(build) }
}

object Items {
    private const val WOOD = 0xd99b5f
    private const val PALE = 0xf3dcb8
    private const val DARK = 0x3a3f55
    private const val METAL = 0xc9d2dc
    private const val WHITE = 0xfffaf0
    private const val RED = 0xf0625d
    private const val PINK = 0xffb3bf
    private const val YELLOW = 0xffcf4d
    private const val TEAL = 0x4fb3a9
    private const val BLUE = 0x6fa8dc
    private const val GREEN = 0x5cb85c
    private const val LEAF = 0x3f9a5a
    private const val GLOW = 0xfff0a0

    fun find(id: String) = all.firstOrNull { it.id == id }

    val all = listOf(
        // ---- Living
        Item("bed", Sound.SOFT, "Bed", Shelf.LIVING, 1.86f, 0.90f, 0.62f) {
            box(-0.92f, 0.06f, -0.44f, 0.92f, 0.24f, 0.44f, WOOD, 0.04f)
            for (x in listOf(-0.84f, 0.84f)) for (z in listOf(-0.36f, 0.36f)) box(x - 0.05f, 0f, z - 0.05f, x + 0.05f, 0.1f, z + 0.05f, WOOD, 0.02f)
            box(-0.93f, 0.06f, -0.45f, -0.84f, 0.62f, 0.45f, WOOD, 0.04f)
            box(-0.85f, 0.20f, -0.41f, 0.90f, 0.40f, 0.41f, WHITE, 0.08f)
            box(-0.30f, 0.24f, -0.44f, 0.92f, 0.45f, 0.44f, BLUE, 0.09f)
            box(-0.40f, 0.38f, -0.43f, -0.14f, 0.47f, 0.43f, WHITE, 0.04f)
            box(-0.80f, 0.37f, -0.32f, -0.46f, 0.53f, 0.32f, PINK, 0.08f)
        },
        Item("bunk", Sound.WOOD, "Bunk bed", Shelf.LIVING, 1.86f, 0.84f, 1.62f) {
            for (x in listOf(-0.89f, 0.89f)) for (z in listOf(-0.38f, 0.38f)) box(x - 0.04f, 0f, z - 0.04f, x + 0.04f, 1.62f, z + 0.04f, WOOD, 0.02f)
            for ((y, c) in listOf(0.18f to RED, 1.05f to YELLOW)) {
                box(-0.90f, y, -0.40f, 0.90f, y + 0.12f, 0.40f, WOOD, 0.03f)
                box(-0.84f, y + 0.09f, -0.37f, 0.84f, y + 0.24f, 0.37f, WHITE, 0.06f)
                box(-0.25f, y + 0.12f, -0.39f, 0.85f, y + 0.28f, 0.39f, c, 0.07f)
                box(-0.80f, y + 0.20f, -0.28f, -0.50f, y + 0.34f, 0.28f, WHITE, 0.06f)
            }
            box(-0.85f, 1.42f, 0.36f, 0.35f, 1.50f, 0.41f, WOOD, 0.02f)
            for (x in listOf(0.50f, 0.82f)) box(x - 0.025f, 0f, 0.38f, x + 0.025f, 1.52f, 0.42f, PALE, 0.012f)
            for (i in 0..4) box(0.50f, 0.22f + i * 0.26f, 0.385f, 0.82f, 0.26f + i * 0.26f, 0.415f, PALE, 0.012f)
        },
        Item("sofa", Sound.SOFT, "Sofa", Shelf.LIVING, 1.36f, 0.66f, 0.76f) {
            for (x in listOf(-0.56f, 0.56f)) for (z in listOf(-0.24f, 0.24f)) rod(V3(x, 0f, z), V3(x, 0.12f, z), 0.03f, WOOD, sides = 8)
            box(-0.66f, 0.10f, -0.32f, 0.66f, 0.34f, 0.32f, TEAL, 0.07f)
            box(-0.66f, 0.20f, -0.33f, 0.66f, 0.76f, -0.12f, TEAL, 0.09f)
            for (s in listOf(-1f, 1f)) {
                box(0.52f * s, 0.12f, -0.32f, 0.68f * s, 0.54f, 0.33f, TEAL, 0.075f)
                box(0.015f * s, 0.32f, -0.14f, 0.52f * s, 0.46f, 0.31f, 0x6fcabf, 0.06f)
            }
            at(-0.36f, 0.45f, -0.03f, tiltX = -18f, turnY = 12f) { box(-0.14f, 0f, -0.05f, 0.14f, 0.27f, 0.05f, YELLOW, 0.05f) }
        },
        Item("armchair", Sound.SOFT, "Armchair", Shelf.LIVING, 0.72f, 0.68f, 0.80f) {
            for (x in listOf(-0.26f, 0.26f)) for (z in listOf(-0.24f, 0.24f)) rod(V3(x, 0f, z), V3(x, 0.12f, z), 0.028f, WOOD, sides = 8)
            box(-0.33f, 0.10f, -0.32f, 0.33f, 0.34f, 0.32f, 0xf2a65a, 0.08f)
            box(-0.33f, 0.20f, -0.33f, 0.33f, 0.80f, -0.12f, 0xf2a65a, 0.10f)
            for (s in listOf(-1f, 1f)) box(0.21f * s, 0.12f, -0.30f, 0.36f * s, 0.54f, 0.33f, 0xf2a65a, 0.07f)
            box(-0.21f, 0.32f, -0.14f, 0.21f, 0.46f, 0.31f, 0xffc98a, 0.06f)
        },
        Item("table", Sound.WOOD, "Table", Shelf.LIVING, 0.84f, 0.58f, 0.62f, top = 0.62f) {
            box(-0.42f, 0.56f, -0.29f, 0.42f, 0.62f, 0.29f, PALE, 0.028f)
            rod(V3(0f, 0.04f, 0f), V3(0f, 0.57f, 0f), 0.05f, WOOD)
            box(-0.26f, 0f, -0.18f, 0.26f, 0.05f, 0.18f, WOOD, 0.024f)
        },
        Item("bench", Sound.SOFT, "Bench", Shelf.LIVING, 0.86f, 0.44f, 0.46f) {
            box(-0.42f, 0f, -0.21f, 0.42f, 0.34f, 0.21f, PALE, 0.02f)
            box(-0.43f, 0.32f, -0.22f, 0.43f, 0.46f, 0.22f, RED, 0.055f)
            for (x in listOf(-0.21f, 0.21f)) box(x - 0.17f, 0.06f, 0.19f, x + 0.17f, 0.28f, 0.222f, WHITE, 0.012f)
        },
        Item("stool", Sound.WOOD, "Stool", Shelf.LIVING, 0.36f, 0.36f, 0.46f, top = 0.46f) {
            for (i in 0..2) (rad(90f + i * 120)).let { rod(V3(cos(it) * 0.16f, 0f, sin(it) * 0.16f), V3(cos(it) * 0.09f, 0.42f, sin(it) * 0.09f), 0.022f, WOOD, sides = 8) }
            rod(V3(0f, 0.40f, 0f), V3(0f, 0.46f, 0f), 0.18f, YELLOW, sides = 20)
        },
        Item("wardrobe", Sound.WOOD, "Wardrobe", Shelf.LIVING, 0.74f, 0.48f, 1.72f) {
            box(-0.37f, 0.03f, -0.24f, 0.37f, 1.72f, 0.21f, WOOD, 0.03f)
            for (s in listOf(-1f, 1f)) {
                box(0.012f * s, 0.10f, 0.19f, 0.34f * s, 1.66f, 0.235f, PALE, 0.02f)
                rod(V3(0.05f * s, 0.80f, 0.255f), V3(0.05f * s, 0.98f, 0.255f), 0.013f, DARK, sides = 8)
                ink(0.4f) { for (i in 0..3) box(0.08f * s, 1.26f + i * 0.08f, 0.23f, 0.28f * s, 1.29f + i * 0.08f, 0.243f, WOOD, 0.006f) }
            }
        },
        Item("bookcase", Sound.PAPER, "Bookcase", Shelf.LIVING, 0.72f, 0.32f, 1.16f, top = 1.16f) {
            box(-0.36f, 0f, -0.16f, 0.36f, 1.16f, -0.12f, WOOD, 0.01f)
            for (s in listOf(-1f, 1f)) box(0.36f * s, 0f, -0.16f, 0.31f * s, 1.16f, 0.16f, WOOD, 0.015f)
            for (i in 0..3) box(-0.35f, i * 0.37f, -0.15f, 0.35f, 0.05f + i * 0.37f, 0.155f, WOOD, 0.015f)
            val colours = listOf(RED, BLUE, YELLOW, WHITE, TEAL, PINK, 0x8f7bd1, GREEN)
            for (row in 0..2) for (i in 0..6) {
                if (row == 1 && i > 3) continue
                val x = -0.29f + i * 0.08f
                box(x, 0.05f + row * 0.37f, -0.11f, x + 0.066f, 0.05f + row * 0.37f + 0.20f + (i * 7 + row * 3) % 4 * 0.022f, 0.09f, colours[(i * 3 + row * 5) % 8], 0.012f)
            }
            ball(V3(0.16f, 0.50f, 0f), 0.08f, 0.08f, 0.08f, PINK)
        },
        Item("shower", Sound.WATER, "Shower", Shelf.LIVING, 0.78f, 0.78f, 1.80f) {
            box(-0.39f, 0f, -0.39f, 0.39f, 0.12f, 0.39f, WHITE, 0.04f)
            box(-0.39f, 0.10f, -0.39f, 0.39f, 1.80f, -0.34f, 0xd7eef5, 0.02f)
            box(-0.39f, 0.10f, -0.39f, -0.34f, 1.80f, 0.39f, 0xd7eef5, 0.02f)
            ink(0.4f) { for (i in 0..5) box(-0.34f, 0.30f + i * 0.26f, -0.345f, 0.38f, 0.32f + i * 0.26f, -0.332f, BLUE, 0.005f) }
            rod(V3(0.05f, 0.9f, -0.31f), V3(0.05f, 1.62f, -0.31f), 0.016f, METAL, sides = 8)
            rod(V3(0.05f, 1.62f, -0.31f), V3(0.05f, 1.62f, -0.10f), 0.016f, METAL, sides = 8)
            rod(V3(0.05f, 1.62f, -0.10f), V3(0.05f, 1.55f, -0.10f), 0.03f, METAL, r1 = 0.09f)
            rod(V3(-0.36f, 1.74f, 0.36f), V3(0.38f, 1.74f, 0.36f), 0.014f, METAL, sides = 8)
            rod(V3(0.36f, 1.74f, -0.36f), V3(0.36f, 1.74f, 0.37f), 0.014f, METAL, sides = 8)
            for (i in 0..3) box(0.10f + i * 0.07f, 0.16f, 0.335f, 0.18f + i * 0.07f, 1.75f, 0.385f, PINK, 0.024f)
        },
        // ---- Kitchen
        Item("sink", Sound.WATER, "Sink unit", Shelf.KITCHEN, 0.92f, 0.54f, 1.02f, top = 0.80f) {
            cupboard(0.92f)
            box(0.02f, 0.795f, -0.16f, 0.38f, 0.812f, 0.17f, METAL, 0.008f)
            box(0.06f, 0.80f, -0.12f, 0.34f, 0.816f, 0.13f, 0x8fa0b3, 0.007f)
            rod(V3(0.20f, 0.79f, -0.21f), V3(0.20f, 1.0f, -0.21f), 0.018f, METAL, sides = 8)
            rod(V3(0.20f, 1.0f, -0.22f), V3(0.20f, 0.97f, -0.06f), 0.018f, METAL, sides = 8)
        },
        Item("stove", Sound.METAL, "Stove", Shelf.KITCHEN, 0.64f, 0.58f, 1.01f) {
            box(-0.31f, 0.03f, -0.26f, 0.31f, 0.78f, 0.24f, WHITE, 0.03f)
            box(-0.32f, 0.74f, -0.27f, 0.32f, 0.80f, 0.27f, DARK, 0.02f)
            box(-0.24f, 0.14f, 0.22f, 0.24f, 0.54f, 0.258f, DARK, 0.03f)
            box(-0.18f, 0.22f, 0.24f, 0.18f, 0.44f, 0.264f, 0xffb36b, 0.02f)
            rod(V3(-0.20f, 0.585f, 0.285f), V3(0.20f, 0.585f, 0.285f), 0.014f, METAL, sides = 8)
            for (x in listOf(-0.2f, -0.07f, 0.07f, 0.2f)) rod(V3(x, 0.67f, 0.23f), V3(x, 0.67f, 0.27f), 0.028f, RED, sides = 10)
            for (x in listOf(-0.15f, 0.15f)) rod(V3(x, 0.79f, 0f), V3(x, 0.815f, 0f), 0.10f, METAL, sides = 16)
            rod(V3(-0.15f, 0.815f, 0f), V3(-0.15f, 0.95f, 0f), 0.11f, RED, sides = 18)
            rod(V3(-0.15f, 0.95f, 0f), V3(-0.15f, 0.97f, 0f), 0.115f, WHITE, sides = 18)
            ball(V3(-0.15f, 0.985f, 0f), 0.022f, 0.022f, 0.022f, DARK, 6, 8)
        },
        Item("fridge", Sound.PANEL, "Fridge", Shelf.KITCHEN, 0.58f, 0.56f, 1.42f, top = 1.42f) {
            box(-0.29f, 0.04f, -0.27f, 0.29f, 1.42f, 0.20f, 0x9fdccf, 0.09f)
            box(-0.285f, 0.07f, 0.16f, 0.285f, 0.90f, 0.265f, 0x9fdccf, 0.05f)
            box(-0.285f, 0.92f, 0.16f, 0.285f, 1.40f, 0.265f, 0x9fdccf, 0.05f)
            for ((lo, hi) in listOf(0.60f to 0.82f, 0.99f to 1.14f)) box(-0.23f, lo, 0.26f, -0.195f, hi, 0.30f, METAL, 0.016f)
            for ((x, y, c) in listOf(Triple(0.05f, 1.25f, RED), Triple(0.15f, 1.17f, YELLOW), Triple(0.02f, 0.72f, PINK))) rod(V3(x, y, 0.25f), V3(x, y, 0.28f), 0.028f, c, sides = 10)
        },
        Item("counter", Sound.WOOD, "Counter", Shelf.KITCHEN, 0.64f, 0.54f, 0.80f, top = 0.80f) { cupboard(0.64f) },
        Item("coffee", Sound.SWITCH, "Coffee maker", Shelf.KITCHEN, 0.24f, 0.24f, 0.32f, small = true) {
            box(-0.11f, 0f, -0.11f, 0.11f, 0.04f, 0.11f, DARK, 0.015f)
            box(-0.11f, 0f, -0.11f, 0.11f, 0.32f, -0.02f, RED, 0.03f)
            box(-0.11f, 0.22f, -0.11f, 0.11f, 0.32f, 0.10f, RED, 0.03f)
            rod(V3(0f, 0.04f, 0.035f), V3(0f, 0.13f, 0.035f), 0.055f, WHITE, sides = 12)
        },
        Item("kettle", Sound.METAL, "Kettle", Shelf.KITCHEN, 0.24f, 0.20f, 0.26f, small = true) {
            rod(V3(0f, 0f, 0f), V3(0f, 0.14f, 0f), 0.09f, YELLOW, r1 = 0.06f, sides = 16)
            ball(V3(0f, 0.145f, 0f), 0.062f, 0.03f, 0.062f, YELLOW)
            ball(V3(0f, 0.18f, 0f), 0.015f, 0.015f, 0.015f, DARK, 6, 8)
            rod(V3(0.06f, 0.06f, 0f), V3(0.125f, 0.13f, 0f), 0.02f, YELLOW, sides = 8)
            ring(V3(0f, 0.14f, 0f), 0.085f, 0.012f, DARK, 20f, 160f)
        },
        Item("fruit", Sound.POT, "Fruit bowl", Shelf.KITCHEN, 0.26f, 0.26f, 0.18f, small = true) {
            rod(V3(0f, 0f, 0f), V3(0f, 0.08f, 0f), 0.06f, BLUE, r1 = 0.125f, sides = 16)
            for ((i, c) in listOf(RED, YELLOW, 0xff9a3d, GREEN).withIndex()) rad(i * 90f + 20).let { ball(V3(cos(it) * 0.055f, 0.10f, sin(it) * 0.055f), 0.048f, 0.048f, 0.048f, c) }
            ball(V3(0f, 0.15f, 0f), 0.045f, 0.045f, 0.045f, RED)
        },
        // ---- Cosy
        Item("rug", Sound.SOFT, "Rug", Shelf.COSY, 1.20f, 0.80f, 0.02f, flat = true) {
            box(-0.60f, 0f, -0.40f, 0.60f, 0.014f, 0.40f, RED, 0.006f)
            ink(0.3f) {
                box(-0.53f, 0f, -0.33f, 0.53f, 0.018f, 0.33f, WHITE, 0.004f)
                box(-0.47f, 0f, -0.27f, 0.47f, 0.021f, 0.27f, 0x4a7fb5, 0.004f)
                for (x in listOf(-0.28f, 0f, 0.28f)) at(x, 0f, 0f, turnY = 45f) { box(-0.09f, 0f, -0.09f, 0.09f, 0.025f, 0.09f, YELLOW, 0.004f) }
            }
        },
        Item("roundrug", Sound.SOFT, "Round rug", Shelf.COSY, 0.90f, 0.90f, 0.02f, flat = true) {
            for ((r, y, c) in listOf(Triple(0.45f, 0.014f, 0x8f7bd1), Triple(0.36f, 0.018f, WHITE), Triple(0.27f, 0.021f, PINK), Triple(0.15f, 0.025f, WHITE)))
                ink(if (r > 0.4f) 1f else 0.3f) { rod(V3(0f, 0f, 0f), V3(0f, y, 0f), r, c, sides = 32) }
        },
        Item("lamp", Sound.SWITCH, "Floor lamp", Shelf.COSY, 0.36f, 0.36f, 1.46f) {
            rod(V3(0f, 0f, 0f), V3(0f, 0.04f, 0f), 0.14f, DARK, sides = 18)
            rod(V3(0f, 0.03f, 0f), V3(0f, 1.20f, 0f), 0.018f, DARK, sides = 8)
            rod(V3(0f, 1.14f, 0f), V3(0f, 1.44f, 0f), 0.18f, GLOW, r1 = 0.11f, sides = 18)
        },
        Item("smalllamp", Sound.SWITCH, "Table lamp", Shelf.COSY, 0.24f, 0.24f, 0.36f, small = true) {
            ball(V3(0f, 0.09f, 0f), 0.08f, 0.09f, 0.08f, TEAL)
            rod(V3(0f, 0.15f, 0f), V3(0f, 0.36f, 0f), 0.12f, GLOW, r1 = 0.075f, sides = 16)
        },
        Item("monstera", Sound.LEAF, "Big plant", Shelf.COSY, 0.68f, 0.62f, 0.95f) {
            rod(V3(0f, 0f, 0f), V3(0f, 0.24f, 0f), 0.12f, WHITE, r1 = 0.16f, sides = 16)
            rod(V3(0f, 0.22f, 0f), V3(0f, 0.245f, 0f), 0.14f, 0x6b4a35, sides = 16)
            for (i in 0..7) {
                val a = rad(i * 137.5f); val h = 0.52f + i * 0.05f; val out = 0.24f - i * 0.018f
                val tip = V3(cos(a) * out, h, sin(a) * out)
                rod(V3(0f, 0.24f, 0f), tip, 0.010f, LEAF, sides = 6)
                at(tip.x * 0.92f, tip.y, tip.z * 0.92f, turnY = -i * 137.5f, tiltZ = -28f) {
                    ball(V3(0f, 0f, 0f), 0.14f, 0.022f, 0.105f, if (i % 2 == 0) GREEN else 0x7cc96b, 6, 12)
                }
            }
        },
        Item("cactus", Sound.POT, "Cactus", Shelf.COSY, 0.20f, 0.20f, 0.30f, small = true) {
            rod(V3(0f, 0f, 0f), V3(0f, 0.09f, 0f), 0.055f, 0xe08a5a, r1 = 0.075f, sides = 14)
            ball(V3(0f, 0.175f, 0f), 0.055f, 0.11f, 0.055f, GREEN)
            ball(V3(0.07f, 0.17f, 0f), 0.03f, 0.05f, 0.03f, GREEN)
            ball(V3(0f, 0.285f, 0f), 0.028f, 0.02f, 0.028f, PINK, 6, 8)
        },
        Item("books", Sound.PAPER, "Books", Shelf.COSY, 0.28f, 0.22f, 0.16f, small = true) {
            box(-0.13f, 0f, -0.10f, 0.13f, 0.045f, 0.10f, RED, 0.01f)
            at(0f, 0.045f, 0f, turnY = 12f) { box(-0.12f, 0f, -0.09f, 0.12f, 0.045f, 0.09f, BLUE, 0.01f) }
            at(0f, 0.09f, 0f, turnY = -8f) { box(-0.11f, 0f, -0.08f, 0.11f, 0.04f, 0.08f, YELLOW, 0.01f) }
        },
        Item("tv", Sound.TV, "Little TV", Shelf.COSY, 0.42f, 0.28f, 0.48f, small = true) {
            box(-0.20f, 0.03f, -0.13f, 0.20f, 0.33f, 0.12f, 0xf2a65a, 0.04f)
            box(-0.17f, 0.06f, 0.10f, 0.08f, 0.30f, 0.135f, DARK, 0.03f)
            box(-0.15f, 0.08f, 0.12f, 0.06f, 0.28f, 0.142f, 0x9fdcf2, 0.02f)
            for (y in listOf(0.23f, 0.15f)) rod(V3(0.14f, y, 0.11f), V3(0.14f, y, 0.14f), 0.022f, DARK, sides = 10)
            for (s in listOf(-1f, 1f)) {
                rod(V3(0f, 0.32f, 0f), V3(0.11f * s, 0.48f, 0f), 0.009f, METAL, sides = 6)
                rod(V3(0.12f * s, 0f, 0f), V3(0.10f * s, 0.05f, 0f), 0.018f, DARK, sides = 8)
            }
        },
        Item("guitar", Sound.GUITAR, "Guitar", Shelf.COSY, 0.38f, 0.26f, 0.98f) {
            at(0f, 0.02f, 0.08f, tiltX = -12f) {
                ball(V3(0f, 0.18f, 0f), 0.18f, 0.18f, 0.05f, WOOD, 8, 18)
                ball(V3(0f, 0.41f, 0f), 0.13f, 0.13f, 0.05f, WOOD, 8, 18)
                rod(V3(0f, 0.31f, 0.03f), V3(0f, 0.31f, 0.056f), 0.05f, DARK, sides = 14)
                box(-0.025f, 0.42f, 0.02f, 0.025f, 0.86f, 0.06f, 0x8a5a3a, 0.01f)
                box(-0.045f, 0.84f, 0.01f, 0.045f, 0.97f, 0.05f, DARK, 0.015f)
                box(-0.06f, 0.15f, 0.04f, 0.06f, 0.18f, 0.065f, DARK, 0.008f)
            }
            for (s in listOf(-1f, 1f)) rod(V3(0.10f * s, 0f, 0.12f), V3(0.05f * s, 0.34f, -0.09f), 0.012f, DARK, sides = 6)
        },
        Item("bear", Sound.SQUEAK, "Teddy", Shelf.COSY, 0.26f, 0.24f, 0.34f, small = true) {
            val fur = 0xc98d5a
            ball(V3(0f, 0.11f, 0f), 0.09f, 0.11f, 0.08f, fur)
            ball(V3(0f, 0.10f, 0.035f), 0.055f, 0.07f, 0.05f, PALE)
            ball(V3(0f, 0.25f, 0.01f), 0.085f, 0.08f, 0.08f, fur)
            ball(V3(0f, 0.235f, 0.075f), 0.04f, 0.03f, 0.025f, PALE, 6, 10)
            ball(V3(0f, 0.248f, 0.10f), 0.012f, 0.010f, 0.008f, DARK, 6, 8)
            for (s in listOf(-1f, 1f)) {
                ball(V3(0.065f * s, 0.315f, 0f), 0.032f, 0.032f, 0.02f, fur, 6, 10)
                ball(V3(0.035f * s, 0.27f, 0.08f), 0.010f, 0.013f, 0.008f, DARK, 6, 8)
                ball(V3(0.095f * s, 0.14f, 0.03f), 0.03f, 0.06f, 0.035f, fur, 6, 10)
                ball(V3(0.06f * s, 0.035f, 0.085f), 0.038f, 0.036f, 0.055f, fur, 6, 10)
            }
        },
        // ---- Outside
        Item("campchair", Sound.SOFT, "Camp chair", Shelf.OUTSIDE, 0.62f, 0.58f, 0.86f) {
            for (s in listOf(-1f, 1f)) {
                rod(V3(0.27f * s, 0f, 0.24f), V3(0.25f * s, 0.44f, -0.20f), 0.016f, METAL, sides = 8)
                rod(V3(0.27f * s, 0f, -0.24f), V3(0.27f * s, 0.58f, 0.22f), 0.016f, METAL, sides = 8)
                rod(V3(0.25f * s, 0.40f, -0.17f), V3(0.25f * s, 0.86f, -0.28f), 0.016f, METAL, sides = 8)
                box(0.23f * s, 0.57f, -0.18f, 0.31f * s, 0.60f, 0.26f, WOOD, 0.014f)
            }
            at(0f, 0.38f, 0.0f, tiltX = 6f) { box(-0.25f, 0f, -0.22f, 0.25f, 0.045f, 0.24f, RED, 0.02f) }
            at(0f, 0.44f, -0.19f, tiltX = -13f) { box(-0.25f, 0f, -0.02f, 0.25f, 0.42f, 0.025f, RED, 0.02f) }
        },
        Item("camptable", Sound.WOOD, "Camp table", Shelf.OUTSIDE, 0.80f, 0.54f, 0.54f, top = 0.54f) {
            for (i in 0..4) box(-0.40f + i * 0.16f, 0.50f, -0.27f, -0.25f + i * 0.16f, 0.54f, 0.27f, PALE, 0.012f)
            for (s in listOf(-1f, 1f)) {
                rod(V3(0.34f * s, 0f, 0.22f), V3(0.34f * s, 0.50f, -0.22f), 0.016f, DARK, sides = 8)
                rod(V3(0.34f * s, 0f, -0.22f), V3(0.34f * s, 0.50f, 0.22f), 0.016f, DARK, sides = 8)
            }
        },
        Item("campfire", Sound.FIRE, "Campfire", Shelf.OUTSIDE, 0.70f, 0.70f, 0.55f) {
            for (i in 0..8) rad(i * 40f).let { ball(V3(cos(it) * 0.29f, 0.05f, sin(it) * 0.29f), 0.085f, 0.07f, 0.075f, if (i % 2 == 0) 0xa6adbb else 0x8c94a6, 6, 9) }
            for (i in 0..2) at(0f, 0.08f, 0f, turnY = i * 60f + 10) { rod(V3(-0.20f, 0f, 0f), V3(0.20f, 0.05f, 0f), 0.04f, 0x9a623c, sides = 9) }
            rod(V3(0f, 0.08f, 0f), V3(0.02f, 0.55f, 0f), 0.14f, 0xff7a2f, r1 = 0f, sides = 9)
            rod(V3(-0.08f, 0.08f, 0.05f), V3(-0.12f, 0.38f, 0.06f), 0.09f, 0xff7a2f, r1 = 0f, sides = 8)
            rod(V3(0.09f, 0.08f, 0.05f), V3(0.13f, 0.34f, 0.05f), 0.08f, 0xff7a2f, r1 = 0f, sides = 8)
            ink(0.3f) { rod(V3(0.01f, 0.08f, 0.09f), V3(0.01f, 0.36f, 0.05f), 0.08f, 0xffd84d, r1 = 0f, sides = 8) }
        },
        Item("grill", Sound.METAL, "Grill", Shelf.OUTSIDE, 0.56f, 0.56f, 0.86f) {
            for (i in 0..2) rad(90f + i * 120).let { rod(V3(cos(it) * 0.24f, 0f, sin(it) * 0.24f), V3(cos(it) * 0.12f, 0.46f, sin(it) * 0.12f), 0.016f, DARK, sides = 8) }
            ball(V3(0f, 0.56f, 0f), 0.26f, 0.17f, 0.26f, RED, 10, 20)
            rod(V3(0f, 0.55f, 0f), V3(0f, 0.575f, 0f), 0.27f, DARK, sides = 22)
            rod(V3(-0.06f, 0.76f, 0f), V3(0.06f, 0.76f, 0f), 0.018f, WOOD, sides = 8)
            rod(V3(0f, 0.71f, 0f), V3(0f, 0.76f, 0f), 0.014f, METAL, sides = 8)
        },
        Item("cooler", Sound.PANEL, "Cool box", Shelf.OUTSIDE, 0.54f, 0.36f, 0.38f, top = 0.38f) {
            box(-0.26f, 0f, -0.17f, 0.26f, 0.29f, 0.17f, BLUE, 0.04f)
            box(-0.27f, 0.28f, -0.18f, 0.27f, 0.38f, 0.18f, WHITE, 0.035f)
            box(-0.05f, 0.22f, 0.16f, 0.05f, 0.33f, 0.195f, METAL, 0.012f)
        },
        Item("crate", Sound.WOOD, "Storage box", Shelf.OUTSIDE, 0.52f, 0.40f, 0.34f, top = 0.34f) {
            box(-0.26f, 0f, -0.20f, 0.26f, 0.34f, 0.20f, WOOD, 0.02f)
            for (s in listOf(-1f, 1f)) for (y in listOf(0.03f, 0.13f, 0.23f)) box(-0.24f, y, 0.19f * s, 0.24f, y + 0.08f, 0.212f * s, PALE, 0.008f)
            for (x in listOf(-0.25f, 0.18f)) box(x, 0.01f, -0.216f, x + 0.07f, 0.33f, 0.216f, 0xb9793f, 0.01f)
        },
        Item("bag", Sound.SOFT, "Travel bag", Shelf.OUTSIDE, 0.50f, 0.26f, 0.42f) {
            box(-0.25f, 0.02f, -0.12f, 0.25f, 0.34f, 0.12f, 0xf2a65a, 0.05f)
            for (x in listOf(-0.15f, 0.15f)) box(x - 0.025f, 0.01f, -0.128f, x + 0.025f, 0.35f, 0.128f, 0x8a5a3a, 0.012f)
            ring(V3(0f, 0.33f, 0f), 0.07f, 0.014f, 0x8a5a3a, 0f, 180f)
        },
        Item("lantern", Sound.GLASS, "Lantern", Shelf.OUTSIDE, 0.18f, 0.18f, 0.32f, small = true) {
            rod(V3(0f, 0f, 0f), V3(0f, 0.05f, 0f), 0.075f, DARK, sides = 12)
            rod(V3(0f, 0.05f, 0f), V3(0f, 0.18f, 0f), 0.055f, GLOW, sides = 12)
            rod(V3(0f, 0.18f, 0f), V3(0f, 0.24f, 0f), 0.075f, DARK, r1 = 0.03f, sides = 12)
            ring(V3(0f, 0.24f, 0f), 0.05f, 0.008f, DARK, 0f, 180f)
        },
        Item("bike", Sound.BELL, "Bike", Shelf.OUTSIDE, 1.36f, 0.40f, 0.94f) {
            for (x in listOf(-0.42f, 0.42f)) {
                ring(V3(x, 0.27f, 0f), 0.24f, 0.028f, DARK)
                rod(V3(x, 0.27f, -0.03f), V3(x, 0.27f, 0.03f), 0.03f, METAL, sides = 10)
                ink(0.2f) { for (i in 0..3) rad(i * 45f + 10).let { rod(V3(x - cos(it) * 0.22f, 0.27f - sin(it) * 0.22f, 0f), V3(x + cos(it) * 0.22f, 0.27f + sin(it) * 0.22f, 0f), 0.005f, METAL, sides = 5) } }
            }
            val joints = listOf(V3(-0.42f, 0.27f, 0f), V3(-0.04f, 0.25f, 0f), V3(-0.14f, 0.62f, 0f), V3(0.27f, 0.66f, 0f), V3(0.42f, 0.27f, 0f), V3(0.24f, 0.86f, 0f), V3(-0.17f, 0.74f, 0f))
            for ((a, b) in listOf(0 to 1, 0 to 2, 1 to 2, 1 to 3, 2 to 3, 3 to 4, 3 to 5, 2 to 6)) rod(joints[a], joints[b], 0.022f, TEAL, sides = 9)
            box(-0.29f, 0.73f, -0.055f, -0.07f, 0.79f, 0.055f, 0x8a5a3a, 0.028f)
            rod(V3(0.22f, 0.88f, -0.20f), V3(0.22f, 0.88f, 0.20f), 0.018f, DARK, sides = 8)
            box(0.30f, 0.62f, -0.13f, 0.52f, 0.80f, 0.13f, PALE, 0.03f)
            rod(V3(-0.04f, 0.25f, -0.03f), V3(-0.04f, 0.25f, 0.03f), 0.065f, METAL, sides = 12)
        },
        Item("surfboard", Sound.PANEL, "Surfboard", Shelf.OUTSIDE, 0.46f, 0.30f, 1.64f) {
            at(0f, 0f, 0.08f, tiltX = -7f) {
                ball(V3(0f, 0.82f, 0f), 0.22f, 0.82f, 0.04f, YELLOW, 14, 18)
                ink(0.2f) {
                    ball(V3(0f, 0.82f, 0.004f), 0.05f, 0.77f, 0.041f, WHITE, 12, 10)
                    ball(V3(0f, 1.18f, 0.006f), 0.12f, 0.12f, 0.038f, RED, 8, 14)
                }
            }
        },
        Item("tent", Sound.SOFT, "Tent", Shelf.OUTSIDE, 1.60f, 1.40f, 1.06f) {
            slab(listOf(-0.80f to 0f, 0.80f to 0f, 0.06f to 1.06f, -0.06f to 1.06f), -0.68f, 0.68f, 0xffa24d)
            slab(listOf(-0.36f to 0.01f, 0.36f to 0.01f, 0f to 0.86f), 0.60f, 0.695f, 0x7a4a2a)
            for (s in listOf(-1f, 1f)) slab(listOf(0.36f * s to 0.01f, 0.52f * s to 0.01f, 0.03f * s to 0.90f, 0f to 0.86f), 0.62f, 0.72f, WHITE)
        },
        Item("tree", Sound.LEAF, "Pine tree", Shelf.OUTSIDE, 1.04f, 1.04f, 2.30f) {
            rod(V3(0f, 0f, 0f), V3(0f, 0.60f, 0f), 0.10f, 0x9a623c, r1 = 0.08f, sides = 10)
            for ((i, y) in listOf(0.42f, 0.95f, 1.45f).withIndex())
                rod(V3(0f, y, 0f), V3(0f, y + 0.85f, 0f), 0.52f - i * 0.12f, listOf(LEAF, 0x4caf6a, 0x63c178)[i], r1 = 0f, sides = 12)
        },
    )

    private fun MeshBuilder.cupboard(wide: Float) {
        val h = wide / 2
        box(-h + 0.01f, 0.03f, -0.26f, h - 0.01f, 0.76f, 0.23f, 0xf7e3c4, 0.02f)
        box(-h, 0.75f, -0.27f, h, 0.80f, 0.27f, WOOD, 0.02f)
        for (s in listOf(-1f, 1f)) {
            box(0.012f * s, 0.10f, 0.21f, (h - 0.03f) * s, 0.70f, 0.252f, TEAL, 0.022f)
            ball(V3(0.06f * s, 0.62f, 0.262f), 0.018f, 0.018f, 0.018f, METAL, 6, 8)
        }
    }
}
