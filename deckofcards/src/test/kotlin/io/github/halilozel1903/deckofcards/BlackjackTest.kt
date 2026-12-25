package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.blackjack.Blackjack
import io.github.halilozel1903.deckofcards.blackjack.BlackjackHand
import io.github.halilozel1903.deckofcards.blackjack.BlackjackOutcome
import io.github.halilozel1903.deckofcards.blackjack.blackjackTotal
import io.github.halilozel1903.deckofcards.model.Card
import io.github.halilozel1903.deckofcards.model.CardImages
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A card from its code, with the image urls the API would send. */
private fun card(code: String): Card {
    val (rank, suit) = requireNotNull(CardCodes.parse(code))
    val url = "https://deckofcardsapi.com/static/img/$code"
    return Card(code, rank, suit, "$url.png", CardImages("$url.svg", "$url.png"))
}

private fun hand(vararg codes: String) = BlackjackHand(codes.map(::card))

class BlackjackTest {

    @Test
    fun numberAndFaceCards() {
        assertEquals(20, hand("KS", "QH").total)
        assertEquals(15, hand("0D", "5C").total)
        assertFalse(hand("0D", "5C").isSoft)
    }

    @Test
    fun softAce() {
        val softSeventeen = hand("AS", "6H")
        assertEquals(17, softSeventeen.total)
        assertEquals(7, softSeventeen.hardTotal)
        assertTrue(softSeventeen.isSoft)
        assertEquals("Soft 17", softSeventeen.description)

        // A ten makes the ace count 1: hard 17.
        val hard = softSeventeen + card("0C")
        assertEquals(17, hard.total)
        assertFalse(hard.isSoft)
    }

    @Test
    fun severalAcesCountOnlyOneAsEleven() {
        assertEquals(12, hand("AS", "AD").total)
        assertEquals(13, hand("AS", "AD", "AC").total)
        assertEquals(21, hand("AS", "AD", "9C").total)
        assertEquals(14, hand("AS", "AD", "AC", "AH", "0S").total)
    }

    @Test
    fun blackjackAndBust() {
        assertTrue(hand("AS", "KD").isBlackjack)
        assertEquals("Blackjack", hand("AS", "KD").description)
        assertFalse(hand("7S", "7D", "7C").isBlackjack)
        assertEquals(21, hand("7S", "7D", "7C").total)
        assertTrue(hand("KS", "QD", "2C").isBust)
        assertEquals("Bust (22)", hand("KS", "QD", "2C").description)
    }

    @Test
    fun jokersCountZero() {
        assertEquals(10, hand("X1", "0H").total)
        assertEquals(15, listOf(card("5S"), card("JH")).blackjackTotal)
    }

    @Test
    fun dealerRule() {
        assertTrue(Blackjack.dealerShouldHit(hand("0S", "6H")))
        assertFalse(Blackjack.dealerShouldHit(hand("0S", "7H")))
        assertFalse(Blackjack.dealerShouldHit(hand("AS", "6H")))
        assertTrue(Blackjack.dealerShouldHit(hand("AS", "6H"), hitSoft17 = true))
        assertFalse(Blackjack.dealerShouldHit(hand("0S", "7H"), hitSoft17 = true))
    }

    @Test
    fun outcomes() {
        assertEquals(BlackjackOutcome.PlayerBust, Blackjack.outcome(hand("KS", "QD", "5C"), hand("KD", "6S", "9H")))
        assertEquals(BlackjackOutcome.PlayerBlackjack, Blackjack.outcome(hand("AS", "KD"), hand("0S", "QH")))
        assertEquals(BlackjackOutcome.Push, Blackjack.outcome(hand("AS", "KD"), hand("AH", "JC")))
        assertEquals(BlackjackOutcome.DealerWins, Blackjack.outcome(hand("7S", "7D", "7C"), hand("AH", "JC")))
        assertEquals(BlackjackOutcome.DealerBust, Blackjack.outcome(hand("0S", "2D"), hand("KD", "6S", "9H")))
        assertEquals(BlackjackOutcome.PlayerWins, Blackjack.outcome(hand("0S", "9D"), hand("0D", "8S")))
        assertEquals(BlackjackOutcome.DealerWins, Blackjack.outcome(hand("0S", "7D"), hand("0D", "8S")))
        assertEquals(BlackjackOutcome.Push, Blackjack.outcome(listOf(card("0S"), card("8D")), listOf(card("JD"), card("8S"))))
        assertEquals(1, BlackjackOutcome.DealerBust.sign)
        assertTrue(BlackjackOutcome.PlayerBlackjack.playerWon)
    }
}
