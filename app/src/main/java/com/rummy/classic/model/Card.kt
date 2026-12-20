package com.rummy.classic.model

enum class Suit(val symbol: String, val isRed: Boolean) {
    SPADES("♠", false),
    HEARTS("♥", true),
    DIAMONDS("♦", true),
    CLUBS("♣", false),
    JOKER("★", false)
}

enum class Rank(val label: String, val value: Int, val points: Int) {
    ACE("A", 1, 10),
    TWO("2", 2, 2),
    THREE("3", 3, 3),
    FOUR("4", 4, 4),
    FIVE("5", 5, 5),
    SIX("6", 6, 6),
    SEVEN("7", 7, 7),
    EIGHT("8", 8, 8),
    NINE("9", 9, 9),
    TEN("10", 10, 10),
    JACK("J", 11, 10),
    QUEEN("Q", 12, 10),
    KING("K", 13, 10),
    JOKER("JK", 0, 0)
}

data class Card(
    val id: String,
    val suit: Suit,
    val rank: Rank,
    val deckIndex: Int = 0
) {
    val isPrintedJoker: Boolean
        get() = suit == Suit.JOKER || rank == Rank.JOKER

    fun isWildJoker(wildRank: Rank?): Boolean {
        return isPrintedJoker || (wildRank != null && rank == wildRank)
    }

    fun pointValue(wildRank: Rank?): Int {
        return if (isWildJoker(wildRank)) 0 else rank.points
    }

    fun displayText(): String {
        return if (isPrintedJoker) "JOKER" else "${rank.label}${suit.symbol}"
    }
}
