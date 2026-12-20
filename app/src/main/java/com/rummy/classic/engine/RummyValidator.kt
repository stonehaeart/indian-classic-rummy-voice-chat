package com.rummy.classic.engine

import com.rummy.classic.model.Card
import com.rummy.classic.model.HandValidation
import com.rummy.classic.model.MeldResult
import com.rummy.classic.model.Rank
import com.rummy.classic.model.Suit

/**
 * Validator and scorer for 13-card Indian Classic Rummy.
 *
 * Rules enforced:
 * - Hand must contain exactly 13 cards when declaring.
 * - Minimum 2 sequences required, at least 1 MUST be a pure sequence (no jokers/wilds).
 * - Remaining cards must form valid sequences (3+ consecutive, same suit) or sets
 *   (3–4 cards of the same rank, all distinct suits).
 * - Ace can be used low (A-2-3) or high (Q-K-A), never wrap-around (K-A-2).
 * - Penalty points are capped at 80.
 */
object RummyValidator {

    const val MAX_PENALTY = 80
    const val FIRST_DROP_POINTS = 20
    const val MIDDLE_DROP_POINTS = 40

    fun evaluateMeld(cards: List<Card>, wildRank: Rank?): MeldResult {
        if (cards.size < 3) {
            return MeldResult(false, false, false, false)
        }

        val pureSeq = isPureSequence(cards)
        val impureSeq = !pureSeq && isImpureSequence(cards, wildRank)
        val validSet = isSet(cards, wildRank)

        return MeldResult(
            isPureSequence = pureSeq,
            isImpureSequence = impureSeq,
            isSet = validSet,
            isValid = pureSeq || impureSeq || validSet
        )
    }

    fun isPureSequence(cards: List<Card>): Boolean {
        if (cards.size < 3) return false
        if (cards.any { it.isPrintedJoker }) return false

        val firstSuit = cards.first().suit
        if (cards.any { it.suit != firstSuit }) return false

        val values = cards.map { it.rank.value }.distinct().sorted()
        if (values.size != cards.size) return false

        // Standard consecutive run (supports A-2-3)
        if (isConsecutive(values)) return true

        // High-Ace run (supports Q-K-A and J-Q-K-A)
        if (values.contains(1)) {
            val highAce = values.map { if (it == 1) 14 else it }.sorted()
            return isConsecutive(highAce)
        }

        return false
    }

    fun isImpureSequence(cards: List<Card>, wildRank: Rank?): Boolean {
        if (cards.size < 3) return false

        val nonJokers = cards.filterNot { it.isWildJoker(wildRank) }
        val jokerCount = cards.size - nonJokers.size

        if (nonJokers.isEmpty()) return true // Rare all-joker group allowed as impure sequence

        val suit = nonJokers.first().suit
        if (nonJokers.any { it.suit != suit }) return false

        val values = nonJokers.map { it.rank.value }
        if (values.distinct().size != values.size) return false

        return canFormRunWithJokers(values, jokerCount) ||
            (values.contains(1) && canFormRunWithJokers(values.map { if (it == 1) 14 else it }, jokerCount))
    }

    fun isSet(cards: List<Card>, wildRank: Rank?): Boolean {
        if (cards.size !in 3..4) return false

        val nonJokers = cards.filterNot { it.isWildJoker(wildRank) }
        if (nonJokers.isEmpty()) return true

        val targetRank = nonJokers.first().rank
        if (nonJokers.any { it.rank != targetRank }) return false

        val suits = nonJokers.map { it.suit }
        return suits.distinct().size == suits.size
    }

    fun validateDeclaration(groups: List<List<Card>>, wildRank: Rank?): HandValidation {
        val allCards = groups.flatten()
        if (allCards.size != 13) {
            return HandValidation(
                isWinningHand = false,
                pureSequenceCount = 0,
                totalSequenceCount = 0,
                penaltyPoints = MAX_PENALTY,
                reason = "Hand must contain exactly 13 cards (found ${allCards.size})."
            )
        }

        var pureCount = 0
        var seqCount = 0
        var invalidPoints = 0
        var allGroupsValid = true

        for (group in groups) {
            val result = evaluateMeld(group, wildRank)
            when {
                result.isPureSequence -> {
                    pureCount++
                    seqCount++
                }
                result.isImpureSequence -> {
                    seqCount++
                }
                result.isSet -> {
                    // Valid set
                }
                else -> {
                    allGroupsValid = false
                    invalidPoints += group.sumOf { it.pointValue(wildRank) }
                }
            }
        }

        if (pureCount < 1) {
            return HandValidation(
                isWinningHand = false,
                pureSequenceCount = pureCount,
                totalSequenceCount = seqCount,
                penaltyPoints = allCards.sumOf { it.pointValue(wildRank) }.coerceAtMost(MAX_PENALTY),
                reason = "Need at least 1 pure sequence (no jokers)."
            )
        }

        if (seqCount < 2) {
            val nonSequencePoints = groups
                .filterNot {
                    val r = evaluateMeld(it, wildRank)
                    r.isPureSequence || r.isImpureSequence
                }
                .flatten()
                .sumOf { it.pointValue(wildRank) }
                .coerceAtMost(MAX_PENALTY)

            return HandValidation(
                isWinningHand = false,
                pureSequenceCount = pureCount,
                totalSequenceCount = seqCount,
                penaltyPoints = nonSequencePoints,
                reason = "Need at least 2 sequences (at least 1 pure)."
            )
        }

        if (!allGroupsValid) {
            return HandValidation(
                isWinningHand = false,
                pureSequenceCount = pureCount,
                totalSequenceCount = seqCount,
                penaltyPoints = invalidPoints.coerceAtMost(MAX_PENALTY),
                reason = "One or more groups are invalid."
            )
        }

        return HandValidation(
            isWinningHand = true,
            pureSequenceCount = pureCount,
            totalSequenceCount = seqCount,
            penaltyPoints = 0,
            reason = "Valid declaration!"
        )
    }

    private fun isConsecutive(sortedValues: List<Int>): Boolean {
        for (i in 1 until sortedValues.size) {
            if (sortedValues[i] - sortedValues[i - 1] != 1) return false
        }
        return true
    }

    private fun canFormRunWithJokers(values: List<Int>, jokerCount: Int): Boolean {
        val sorted = values.sorted()
        var gapsNeeded = 0
        for (i in 1 until sorted.size) {
            val diff = sorted[i] - sorted[i - 1]
            if (diff == 0) return false
            gapsNeeded += diff - 1
        }
        return gapsNeeded <= jokerCount
    }

    fun sortCards(cards: List<Card>): List<Card> {
        return cards.sortedWith(
            compareBy<Card> { it.suit.ordinal }.thenBy { it.rank.value }
        )
    }
}
