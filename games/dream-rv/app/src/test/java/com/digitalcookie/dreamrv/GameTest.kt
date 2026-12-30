package com.digitalcookie.dreamrv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
        hands.move(listOf(Hands.Finger(350f, 900f), Hands.Finger(550f, 900f)))
        hands.oneLess(); hands.up()
        assertEquals(size * 2, game.stand.scale, 0.001f)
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
