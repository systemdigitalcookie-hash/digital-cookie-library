package com.digitalcookie.twoscreens

enum class Side { INSIDE, OUTSIDE;
    val other get() = if (this == INSIDE) OUTSIDE else INSIDE
}

/** Rank 2 to 14, where 14 is the ace. */
data class Card(val rank: Int, val suit: Char) {
    val label get() = when (rank) { 14 -> "A"; 13 -> "K"; 12 -> "Q"; 11 -> "J"; else -> "$rank" }
    val red get() = suit == '♥' || suit == '♦'
}

/** Highest card wins. Each side plays one card face down; when both are down they turn over. */
data class Game(
    val hands: Map<Side, List<Card>>,
    val table: Map<Side, Card> = emptyMap(),
    val score: Map<Side, Int> = mapOf(Side.INSIDE to 0, Side.OUTSIDE to 0),
) {
    val turnedOver get() = table.size == 2
    val over get() = turnedOver && hands.values.all { it.isEmpty() }

    /** Who won the cards on the table; null for a tie or while they are face down. */
    val roundWinner: Side? get() {
        if (!turnedOver) return null
        val diff = table.getValue(Side.INSIDE).rank - table.getValue(Side.OUTSIDE).rank
        return if (diff > 0) Side.INSIDE else if (diff < 0) Side.OUTSIDE else null
    }

    /** The game after this play, or the same game when the play isn't allowed. */
    fun play(side: Side, card: Card): Game {
        val before = if (turnedOver) emptyMap() else table
        if (side in before || card !in hands.getValue(side)) return this
        val next = copy(hands = hands + (side to hands.getValue(side) - card), table = before + (side to card))
        val winner = next.roundWinner ?: return next
        return next.copy(score = score + (winner to score.getValue(winner) + 1))
    }

    companion object {
        fun deal(): Game {
            val deck = "♠♥♣♦".flatMap { suit -> (2..14).map { Card(it, suit) } }.shuffled()
            return Game(mapOf(Side.INSIDE to deck.take(5), Side.OUTSIDE to deck.drop(5).take(5)))
        }
    }
}
