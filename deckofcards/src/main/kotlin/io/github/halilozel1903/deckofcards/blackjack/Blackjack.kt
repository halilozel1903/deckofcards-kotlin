package io.github.halilozel1903.deckofcards.blackjack

import io.github.halilozel1903.deckofcards.model.Card

/** How a round ended, from the player's side. */
public enum class BlackjackOutcome(
    /** A short message such as "You win". */
    public val message: String,
    /** The player's result: 1 won, 0 push, -1 lost. Use it with a payout. */
    public val sign: Int,
) {
    /** The player has a natural and the dealer does not. Usually pays 3 to 2. */
    PlayerBlackjack("Blackjack! You win", 1),

    /** The player's total is higher. */
    PlayerWins("You win", 1),

    /** The dealer went over 21. */
    DealerBust("Dealer busts, you win", 1),

    /** Same total, or both have a natural. */
    Push("Push", 0),

    /** The dealer's total is higher, or the dealer has a natural. */
    DealerWins("Dealer wins", -1),

    /** The player went over 21; this loses even if the dealer busts too. */
    PlayerBust("Bust, dealer wins", -1),
    ;

    public val playerWon: Boolean get() = sign > 0
}

/** Rules of a standard blackjack round. */
public object Blackjack {

    /** The total a dealer stands on. */
    public const val DEALER_STANDS_ON: Int = 17

    /**
     * Whether the dealer must draw another card: below 17, and on a soft 17 too when [hitSoft17] (the "H17" rule many
     * casinos use; "S17" tables stand).
     */
    public fun dealerShouldHit(dealer: BlackjackHand, hitSoft17: Boolean = false): Boolean =
        dealer.total < DEALER_STANDS_ON || (hitSoft17 && dealer.total == DEALER_STANDS_ON && dealer.isSoft)

    /** The outcome of a finished round. */
    public fun outcome(player: BlackjackHand, dealer: BlackjackHand): BlackjackOutcome = when {
        player.isBust -> BlackjackOutcome.PlayerBust
        player.isBlackjack && dealer.isBlackjack -> BlackjackOutcome.Push
        player.isBlackjack -> BlackjackOutcome.PlayerBlackjack
        dealer.isBlackjack -> BlackjackOutcome.DealerWins
        dealer.isBust -> BlackjackOutcome.DealerBust
        player.total > dealer.total -> BlackjackOutcome.PlayerWins
        player.total < dealer.total -> BlackjackOutcome.DealerWins
        else -> BlackjackOutcome.Push
    }

    /** The outcome of a finished round from the cards of both hands. */
    public fun outcome(player: List<Card>, dealer: List<Card>): BlackjackOutcome =
        outcome(BlackjackHand(player), BlackjackHand(dealer))
}
