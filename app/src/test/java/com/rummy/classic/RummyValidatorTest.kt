package com.rummy.classic

import com.rummy.classic.engine.RummyValidator
import com.rummy.classic.model.Card
import com.rummy.classic.model.Rank
import com.rummy.classic.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RummyValidatorTest {

    private fun c(id: String, suit: Suit, rank: Rank) = Card(id, suit, rank)

    @Test
    fun pureSequence_acceptsConsecutiveSameSuit() {
        val group = listOf(
            c("1", Suit.HEARTS, Rank.FOUR),
            c("2", Suit.HEARTS, Rank.FIVE),
            c("3", Suit.HEARTS, Rank.SIX)
        )
        assertTrue(RummyValidator.isPureSequence(group))
    }

    @Test
    fun pureSequence_acceptsHighAce() {
        val group = listOf(
            c("1", Suit.SPADES, Rank.QUEEN),
            c("2", Suit.SPADES, Rank.KING),
            c("3", Suit.SPADES, Rank.ACE)
        )
        assertTrue(RummyValidator.isPureSequence(group))
    }

    @Test
    fun impureSequence_usesWildJoker() {
        val group = listOf(
            c("1", Suit.CLUBS, Rank.TWO),
            c("2", Suit.DIAMONDS, Rank.SEVEN), // wild joker
            c("3", Suit.CLUBS, Rank.FOUR)
        )
        assertFalse(RummyValidator.isPureSequence(group))
        assertTrue(RummyValidator.isImpureSequence(group, wildRank = Rank.SEVEN))
    }

    @Test
    fun set_rejectsDuplicateSuit() {
        val invalidSet = listOf(
            c("1", Suit.HEARTS, Rank.NINE),
            c("2", Suit.HEARTS, Rank.NINE),
            c("3", Suit.SPADES, Rank.NINE)
        )
        assertFalse(RummyValidator.isSet(invalidSet, wildRank = null))
    }

    @Test
    fun validateDeclaration_valid13CardHandScoresZero() {
        val groups = listOf(
            listOf(c("1", Suit.HEARTS, Rank.TWO), c("2", Suit.HEARTS, Rank.THREE), c("3", Suit.HEARTS, Rank.FOUR)),
            listOf(c("4", Suit.SPADES, Rank.FIVE), c("5", Suit.SPADES, Rank.SIX), c("6", Suit.DIAMONDS, Rank.KING)), // wild
            listOf(c("7", Suit.CLUBS, Rank.NINE), c("8", Suit.HEARTS, Rank.NINE), c("9", Suit.SPADES, Rank.NINE)),
            listOf(
                c("10", Suit.DIAMONDS, Rank.TEN),
                c("11", Suit.CLUBS, Rank.TEN),
                c("12", Suit.HEARTS, Rank.TEN),
                c("13", Suit.SPADES, Rank.TEN)
            )
        )
        val result = RummyValidator.validateDeclaration(groups, wildRank = Rank.KING)
        assertTrue(result.isWinningHand)
        assertEquals(0, result.penaltyPoints)
    }
}
