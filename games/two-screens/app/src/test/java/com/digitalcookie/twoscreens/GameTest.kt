package com.digitalcookie.twoscreens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GameTest {
    private val king = Card(13, '♠')
    private val five = Card(5, '♥')
    private val nine = Card(9, '♣')
    private val two = Card(2, '♦')
    private val start = Game(mapOf(Side.INSIDE to listOf(king, two), Side.OUTSIDE to listOf(five, nine)))

    @Test fun `either side may go first and the cards turn over when both are down`() {
        val first = start.play(Side.OUTSIDE, five)
        assertFalse(first.turnedOver)
        val both = first.play(Side.INSIDE, king)
        assertTrue(both.turnedOver)
        assertEquals(mapOf(Side.INSIDE to 1, Side.OUTSIDE to 0), both.score)
    }

    @Test fun `a side can't play twice in a round or play a card it doesn't hold`() {
        val first = start.play(Side.INSIDE, king)
        assertSame(first, first.play(Side.INSIDE, two))
        assertSame(first, first.play(Side.OUTSIDE, two))
    }

    @Test fun `the next play clears the table and the last one ends the game`() {
        val second = start.play(Side.INSIDE, king).play(Side.OUTSIDE, five).play(Side.OUTSIDE, nine)
        assertEquals(mapOf(Side.OUTSIDE to nine), second.table)
        val end = second.play(Side.INSIDE, two)
        assertTrue(end.over)
        assertEquals(mapOf(Side.INSIDE to 1, Side.OUTSIDE to 1), end.score)
    }

    @Test fun `a deal gives ten different cards`() {
        assertEquals(10, Game.deal().hands.values.flatten().toSet().size)
    }
}
