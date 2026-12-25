package io.github.halilozel1903.deckofcards.blackjack

import io.github.halilozel1903.deckofcards.model.Card
import io.github.halilozel1903.deckofcards.model.Rank

/**
 * The blackjack value of a hand. Number cards count their number, faces count 10, and aces count 11 while that does
 * not bust the hand and 1 otherwise (a "soft" hand counts one ace as 11). Jokers count 0.
 *
 * ```kotlin
 * val hand = BlackjackHand(cards)      // A♠ 6♥
 * hand.total                           // 17
 * hand.isSoft                          // true
 * (hand + tenOfClubs).total            // 17, now hard: the ace counts 1
 * ```
 */
public class BlackjackHand(public val cards: List<Card>) {

    /** Every ace counted as 1. */
    public val hardTotal: Int = cards.sumOf { it.value.blackjackValue }

    /** Whether one ace counts as 11 in [total]. */
    public val isSoft: Boolean = cards.any { it.value == Rank.ACE } && hardTotal + 10 <= 21

    /** The best total: [hardTotal], plus 10 when the hand [isSoft]. */
    public val total: Int = if (isSoft) hardTotal + 10 else hardTotal

    /** Over 21. */
    public val isBust: Boolean get() = total > 21

    /** A natural: 21 with the first two cards. */
    public val isBlackjack: Boolean get() = cards.size == 2 && total == 21

    /** "17", "soft 17", "Blackjack" or "Bust (24)". */
    public val description: String
        get() = when {
            isBlackjack -> "Blackjack"
            isBust -> "Bust ($total)"
            isSoft -> "Soft $total"
            else -> total.toString()
        }

    /** This hand with [card] added. */
    public operator fun plus(card: Card): BlackjackHand = BlackjackHand(cards + card)

    /** This hand with [more] added. */
    public operator fun plus(more: List<Card>): BlackjackHand = BlackjackHand(cards + more)

    override fun equals(other: Any?): Boolean = other is BlackjackHand && other.cards == cards

    override fun hashCode(): Int = cards.hashCode()

    override fun toString(): String = "BlackjackHand(${cards.joinToString(" ") { it.label }}: $description)"
}

/** The blackjack value of these cards; see [BlackjackHand]. */
public val List<Card>.blackjackTotal: Int get() = BlackjackHand(this).total
