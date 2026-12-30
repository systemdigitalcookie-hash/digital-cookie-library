package com.digitalcookie.dreamrv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GameTest {
    private fun item(id: String) = Items.find(id)!!

    /** A finger pointing at [target] by an eye above the open side of the RV. */
    private fun finger(target: V3, eye: V3 = V3(-0.5f, 7f, 7f)) = Ray(eye, (target - eye).unit())

    private fun Game.dragIn(id: String, target: V3, eye: V3 = V3(-0.5f, 7f, 7f)) { take(item(id)); drag(finger(target, eye)); drop(false) }

    @Test fun `dragging furniture opens the RV and lands on the floor`() {
        val game = Game()
        game.dragIn("table", V3(0.2f, 0.8f, 0.1f))
        val table = game.rv.things.single()
        assertEquals(Zone.FLOOR, table.zone)
        assertEquals(0.2f, table.x, 0.01f)
        assertTrue(Part.ROOF in game.rv.open && Part.SIDE in game.rv.open)
    }

    @Test fun `pointing at the far wall puts it against that wall`() {
        val game = Game()
        game.dragIn("sofa", V3(0f, 1.6f, -1.1f))
        val sofa = game.rv.things.single()
        assertEquals(Zone.FLOOR, sofa.zone)
        assertEquals(-1.05f + item("sofa").deep / 2, sofa.z, 0.01f)
    }

    @Test fun `each surface can be reached`() {
        val game = Game()
        game.dragIn("bed", V3(-2f, 1.42f, 0f))
        game.dragIn("bear", V3(1.7f, 2.08f, 0f))
        game.dragIn("campchair", V3(-0.6f, 0.82f, 2.2f))
        game.dragIn("tent", V3(3.4f, 0f, 3.2f))
        game.toggle(Part.TRUNK)
        game.dragIn("crate", V3(-2.2f, 0.56f, 0.2f), eye = V3(-9f, 3f, 1f))
        assertEquals(listOf(Zone.BED_DECK, Zone.LOFT, Zone.DECK, Zone.GROUND, Zone.TRUNK), game.rv.things.map { it.zone })
        assertEquals("the bed only fits across", 90, game.rv.things[0].turn)
    }

    @Test fun `small things stand on furniture and go with it`() {
        val game = Game()
        game.dragIn("table", V3(0f, 0.8f, 0f))
        game.dragIn("fruit", V3(0.1f, 0.8f + 0.62f, 0f))
        val (table, fruit) = game.rv.things
        assertEquals(table.key, fruit.on)
        assertEquals(1.42f, game.rv.pose(fruit)[13], 0.001f)
        game.grab(table.key, finger(V3(0f, 0.8f, 0f)))
        game.drag(finger(V3(0.4f, 0.8f, 0.3f)))
        game.drop(false)
        assertEquals(0.5f, game.rv.pose(game.rv.find(fruit.key)!!)[12], 0.02f)
        game.tap(listOf(finger(V3(0.4f, 1.42f, 0.5f))))
        game.removePicked()
        assertTrue(game.rv.things.isEmpty())
    }

    @Test fun `things never overlap`() {
        val game = Game()
        repeat(12) { game.add(item(listOf("sofa", "table", "stove", "sink")[it % 4])) }
        assertTrue(game.rv.things.size >= 5)
        for (p in game.rv.things) assertEquals(p, game.rv.settle(p))
    }

    @Test fun `nothing on the ground stands inside the RV`() {
        val rv = Rv()
        val tree = rv.settle(Placed(1, item("tree"), Zone.GROUND, null, 0.3f, 0.4f, 0))!!
        assertTrue(tree.z >= 1.22f + 0.44f)
    }

    @Test fun `nothing on the ground hides under the deck`() {
        fun clear(p: Placed) = p.z - p.item.deep / 2 > 2.95f || p.x + p.item.wide / 2 < -1.4f || p.x - p.item.wide / 2 > 0.1f
        val game = Game()
        game.toggle(Part.SIDE)
        game.dragIn("campfire", V3(-0.5f, 0f, 3.1f))
        assertEquals(Zone.GROUND, game.rv.things[0].zone)
        assertTrue("${game.rv.things[0]}", clear(game.rv.things[0]))

        val shut = Game()
        shut.dragIn("campfire", V3(-0.5f, 0f, 2.2f))
        shut.toggle(Part.SIDE)
        assertTrue("moved out of the way: ${shut.rv.things[0]}", clear(shut.rv.things[0]))
    }

    @Test fun `tall things don't go in the trunk`() {
        assertNull(Rv().settle(Placed(1, item("surfboard"), Zone.TRUNK, null, -2f, 0f, 0)))
        assertNotNull(Rv().settle(Placed(1, item("cooler"), Zone.TRUNK, null, -2f, 0f, 0)))
    }

    @Test fun `tapping a part opens and closes it`() {
        val game = Game()
        val roof = finger(V3(-1f, 2.9f, 0f))
        game.tap(listOf(roof))
        assertTrue(Part.ROOF in game.rv.open)
        game.step(1f)
        game.tap(listOf(finger(V3(-1f, 4f, -1.4f))))
        assertFalse("tapping the raised roof closes it", Part.ROOF in game.rv.open)
        game.step(1f)
        game.tap(listOf(finger(V3(-0.6f, 1.2f, 1.16f), V3(-0.6f, 2f, 9f))))
        assertTrue(Part.SIDE in game.rv.open)
        game.step(1f)
        game.tap(listOf(finger(V3(-0.6f, 0.82f, 2.2f))))
        assertFalse(Part.SIDE in game.rv.open)
    }

    @Test fun `a full deck stays down`() {
        val game = Game()
        game.toggle(Part.SIDE)
        game.dragIn("campchair", V3(-0.6f, 0.82f, 2.2f))
        game.toggle(Part.SIDE)
        assertTrue(Part.SIDE in game.rv.open)
        assertNotNull(game.hint)
    }

    @Test fun `dragging back to the tray removes a thing, and undo brings it back`() {
        val game = Game()
        game.add(item("sofa"))
        val before = game.rv
        game.grab(before.things[0].key, finger(V3(0f, 0.8f, 0f)))
        game.drop(true)
        assertTrue(game.rv.things.isEmpty())
        game.undo()
        assertEquals(before, game.rv)
    }

    @Test fun `undo leaves the doors alone, but brings the deck back for what stood on it`() {
        val game = Game()
        game.toggle(Part.SIDE)
        game.dragIn("campchair", V3(-0.6f, 0.82f, 2.2f))
        game.tap(listOf(finger(V3(-0.6f, 1.2f, 2.2f))))
        game.removePicked()
        game.toggle(Part.SIDE); game.toggle(Part.TRUNK)
        game.undo()
        assertEquals(1, game.rv.things.size)
        assertEquals(setOf(Part.SIDE, Part.TRUNK), game.rv.open)
    }

    @Test fun `every item can be added by a tap and turned`() {
        for (it in Items.all) {
            val game = Game()
            game.add(it)
            assertEquals(it.name, 1, game.rv.things.size)
            game.turnPicked()
        }
    }

    @Test fun `a saved RV comes back the same`() {
        val game = Game()
        listOf("bed", "table", "fruit", "rug", "tree").forEach { game.add(item(it)) }
        game.paint(Slot.BODY, 0xf49ac1)
        assertEquals(game.rv, Rv.load(game.rv.save()))
        assertEquals("a spoilt file still opens", Rv(), Rv.load("thing nonsense\npaint zz"))
    }

    @Test fun `every model fits the size its rules use`() {
        for (it in Items.all) {
            val m = it.mesh
            assertTrue("${it.id} ${m.low} ${m.high}", m.low.y > -0.03f && m.high.y < it.high + 0.03f)
            assertTrue("${it.id} ${m.low} ${m.high}", m.low.x > -it.wide / 2 - 0.03f && m.high.x < it.wide / 2 + 0.03f)
            assertTrue("${it.id} ${m.low} ${m.high}", m.low.z > -it.deep / 2 - 0.03f && m.high.z < it.deep / 2 + 0.03f)
        }
    }
}

class HandsTest {
    private fun setup(): Pair<Game, Hands> {
        val game = Game(stand = Stand(turn = 0f))
        val hands = Hands(game, 1f)
        look(game, hands)
        return game to hands
    }

    private fun look(game: Game, hands: Hands) {
        val eye = V3(0f, 0.55f, 0.6f)
        hands.eye = View3(Mat.lookAt(eye, V3(0f, 0.08f, 0f)), Mat.perspective(60f, 0.5f, 0.05f, 50f), game.stand.matrix(), 900, 1800)
    }

    private fun on(hands: Hands, p: V3): Hands.Finger {
        val e = hands.eye!!
        val m = Mat.mul(e.projection, e.view, e.scene)
        val w = m[3] * p.x + m[7] * p.y + m[11] * p.z + m[15]
        val c = Mat.point(m, p)
        return Hands.Finger((c.x / w + 1) / 2 * e.width, (1 - c.y / w) / 2 * e.height)
    }

    @Test fun `a finger's ray goes through the point it covers`() {
        val (_, hands) = setup()
        val p = V3(1.2f, 0.8f, -0.4f)
        val ray = on(hands, p).let { hands.eye!!.ray(it.x, it.y) }
        assertTrue((p - ray.from).unit().cross(ray.dir).length() < 1e-3f)
    }

    @Test fun `tap opens the roof, drag spins, pinch resizes`() {
        val (game, hands) = setup()
        val roof = on(hands, V3(-0.8f, 2.9f, 0f))
        hands.down(roof); hands.up()
        assertTrue(Part.ROOF in game.rv.open)
        hands.down(roof); hands.move(listOf(Hands.Finger(roof.x + 200, roof.y))); hands.up()
        assertTrue("dragging right turns the near side right", game.stand.turn > 20f)
        assertTrue("a drag is not a tap", Part.ROOF in game.rv.open)
        val size = game.stand.scale
        hands.down(Hands.Finger(400f, 900f))
        hands.secondFinger(Hands.Finger(400f, 900f), Hands.Finger(500f, 900f))
        val turn = game.stand.turn
        for (out in 1..100) hands.move(listOf(Hands.Finger(400f - out / 2f, 900f), Hands.Finger(500f + out / 2f, 900f)))
        hands.oneLess(); hands.up()
        assertEquals("the first few percent only start it", size * 2 / 1.08f, game.stand.scale, 0.002f)
        assertEquals("a pinch doesn't turn it", turn, game.stand.turn, 0.01f)
    }

    @Test fun `two shaky fingers sliding the RV don't resize or turn it`() {
        val (game, hands) = setup()
        val before = game.stand
        val shaky = java.util.Random(1)
        fun f(x: Float) = Hands.Finger(x + shaky.nextInt(7) - 3, 900f + shaky.nextInt(7) - 3)
        hands.down(f(400f)); hands.secondFinger(f(400f), f(560f))
        for (i in 1..60) hands.move(listOf(f(400f + i * 3), f(560f + i * 3)))
        assertEquals(before.scale, game.stand.scale, 0f)
        assertEquals(before.turn, game.stand.turn, 0f)
        assertTrue(game.stand.x > 0.02f)
    }

    @Test fun `sliding two fingers keeps the RV under them`() {
        val (game, hands) = setup()
        val a = on(hands, V3(-0.5f, 0f, 0f)); val b = on(hands, V3(0.5f, 0f, 0f))
        hands.down(a); hands.secondFinger(a, b)
        val goal = on(hands, V3(1f, 0f, 1f)); val mid = on(hands, V3(0f, 0f, 0f))
        hands.move(listOf(a, b).map { Hands.Finger(it.x + goal.x - mid.x, it.y + goal.y - mid.y) })
        assertEquals(1f * Stand.TABLE, game.stand.x, 0.004f)
        assertEquals(1f * Stand.TABLE, game.stand.z, 0.004f)
    }

    @Test fun `an item dragged from the tray lands above the finger, and one dropped on the tray is gone`() {
        val (game, hands) = setup()
        hands.trayTop = 1500f
        hands.take(Items.find("stool")!!, Hands.Finger(450f, 1700f))
        val target = on(hands, V3(0f, 0.8f, 0f))
        hands.move(listOf(Hands.Finger(target.x, target.y + 44))); hands.up()
        val stool = game.rv.things.single()
        assertEquals(0f, stool.x, 0.05f); assertEquals(0f, stool.z, 0.05f)
        game.step(1f)
        val at = on(hands, V3(0f, 1.2f, 0f))
        hands.down(at); hands.move(listOf(Hands.Finger(at.x, at.y + 60))); hands.move(listOf(Hands.Finger(at.x, 1600f))); hands.up()
        assertTrue(game.rv.things.isEmpty())
    }
}

class SteadyTest {
    private val random = java.util.Random(7)
    private fun wobble(size: Float) = (random.nextFloat() - 0.5f) * 2 * size

    /** A hand walking round the table: where the phone really is at time [t]. */
    private fun camera(t: Float) = V3(0.5f * kotlin.math.sin(t * 0.9f), 0.45f + 0.05f * kotlin.math.sin(t * 2.1f), 0.6f + 0.1f * kotlin.math.cos(t * 1.3f))
    private fun view(eye: V3) = Mat.lookAt(eye, eye + V3(-eye.x, -0.45f, -0.6f))

    /** Plays ten seconds at 30 pictures a second. Returns the largest jump between two pictures and the largest distance from the true spot, in millimetres. */
    private fun play(anchorAt: (Int) -> V3, mapShift: (Int) -> V3, follow: (Spot, FloatArray) -> Spot): Pair<Float, Float> {
        var jump = 0f; var off = 0f; var last: V3? = null
        for (i in 0 until 300) {
            val shift = mapShift(i)
            // The camera and the anchor both live in ARCore's map; a shifted map moves both.
            val view = view(camera(i / 30f)).let { Mat.mul(it, Mat.move(-shift.x, -shift.y, -shift.z)) }
            val shown = follow(Spot(anchorAt(i) + shift, 0f), view).at - shift
            last?.let { jump = maxOf(jump, (shown - it).length() * 1000) }
            if (i > 60) off = maxOf(off, shown.length() * 1000)
            last = shown
        }
        return jump to off
    }

    @Test fun `corrections to the spot don't shake the RV`() {
        // What 0.1 did: the anchor jumps up to a centimetre each time the surface is redrawn, and the RV with it.
        val places = List(60) { V3(wobble(0.007f), wobble(0.007f), wobble(0.007f)) }
        val anchor = { i: Int -> places[i / 5] }
        val (jumpBefore, _) = play(anchor, { V3(0f, 0f, 0f) }) { spot, _ -> spot }
        val steady = Steady()
        val (jumpAfter, offAfter) = play(anchor, { V3(0f, 0f, 0f) }) { spot, view -> steady.follow(spot, null, view, 1 / 30f) }
        println("largest jump between pictures: before %.1f mm, after %.2f mm; largest error %.1f mm".format(jumpBefore, jumpAfter, offAfter))
        assertTrue(jumpBefore > 8f)
        assertTrue("$jumpAfter", jumpAfter < 1.2f)
        assertTrue("$offAfter", offAfter < 8f)
    }

    @Test fun `when the whole map shifts the RV stays on its real spot`() {
        val steps = List(10) { V3(wobble(0.05f), wobble(0.02f), wobble(0.05f)) }
        val steady = Steady()
        val (jump, off) = play({ V3(0f, 0f, 0f) }, { steps[it / 30] }) { spot, view -> steady.follow(spot, null, view, 1 / 30f) }
        println("map shifts of up to 5 cm: largest jump %.2f mm, largest error %.2f mm".format(jump, off))
        assertTrue("$jump", jump < 2f)
        assertTrue("$off", off < 2f)
    }

    @Test fun `a map that turns takes the RV with it`() {
        // The map turns three degrees about a point two metres away, for the camera and the anchor alike.
        val shift = Mat.mul(Mat.move(2f, 0f, 1f), Mat.rotY(3f), Mat.move(-2f, 0f, -1f))
        val steady = Steady()
        for (i in 0 until 90) {
            val moved = i >= 45
            val real = view(camera(i / 30f))
            val view = if (moved) Mat.mul(real, Mat.inverse(shift)) else real
            val anchor = if (moved) Spot(Mat.point(shift, V3(0f, 0f, 0f)), 3f) else Spot(V3(0f, 0f, 0f), 0f)
            val shown = steady.follow(anchor, null, view, 1 / 30f)
            // Seen by the eye, a corner of the RV must be where it would be had nothing shifted.
            val corner = V3(0.2f, 0f, 0.1f)
            val off = (Mat.point(Mat.mul(view, shown.matrix()), corner) - Mat.point(real, corner)).length()
            assertTrue("picture $i: $off", off < 0.001f)
        }
    }

    @Test fun `a wrong first height is corrected slowly`() {
        val steady = Steady()
        var y = 0f
        for (i in 0 until 200) y = steady.follow(Spot(V3(0f, 0f, 0f), 0f), 0.015f, view(camera(i / 30f)), 1 / 30f).at.y.also { assertTrue(it - y < 0.001f) }
        assertEquals(0.015f, y, 0.006f)
    }
}

class SoundTest {
    @Test fun `every sound has a file`() {
        val folder = listOf("src/main/assets", "../app/src/main/assets").map(::File).first { it.exists() }
        for (s in Sound.entries) assertTrue(s.file, File(folder, s.file).length() > 500)
        assertTrue(File(folder, "sound/music.ogg").length() > 100_000)
    }

    @Test fun `everything you can touch makes a sound`() {
        val heard = ArrayList<Sound>()
        val game = Game().also { it.play = { sound, _ -> heard += sound } }
        fun tap(target: V3, eye: V3): List<Sound> { heard.clear(); game.tap(listOf(Ray(eye, (target - eye).unit()))); game.step(1f); return heard.toList() }
        val front = V3(9f, 1.5f, 0f); val side = V3(0f, 1.6f, 9f)
        assertEquals(listOf(Sound.HORN), tap(V3(2.6f, 0.66f, 0f), front))
        assertEquals(listOf(Sound.CHIME), tap(V3(2.6f, 0.80f, 0.72f), front))
        assertEquals(listOf(Sound.GLASS), tap(V3(2.4f, 1.8f, 0.1f), front))
        assertEquals(listOf(Sound.RUBBER), tap(V3(-1.75f, 0.08f, 1.2f), side))
        assertEquals(listOf(Sound.PANEL), tap(V3(-2.1f, 1.1f, 1.15f), side))
        assertEquals(listOf(Sound.DOOR_OPEN), tap(V3(0.6f, 1.1f, 1.15f), side))
        for (part in Part.entries) for (opens in listOf(true, false)) Sound.of(part, opens)
        for (item in Items.all) {
            heard.clear()
            Game().also { it.play = { sound, _ -> heard += sound } }.add(item)
            assertTrue(item.name, item.touch in heard)
        }
    }
}
