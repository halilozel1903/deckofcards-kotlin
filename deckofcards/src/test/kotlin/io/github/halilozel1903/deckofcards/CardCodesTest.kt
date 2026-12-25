package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.model.Rank
import io.github.halilozel1903.deckofcards.model.Suit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CardCodesTest {

    @Test
    fun standardDeckMatchesTheApiOrder() {
        assertEquals(52, CardCodes.standard.size)
        assertEquals(52, CardCodes.standard.toSet().size)
        assertEquals(listOf("AS", "2S", "3S"), CardCodes.standard.take(3))
        assertEquals("0S", CardCodes.standard[9])
        assertEquals("AD", CardCodes.standard[13])
        assertEquals("KH", CardCodes.standard.last())
    }

    @Test
    fun codesOfRanksAndSuits() {
        assertEquals("0H", CardCodes.of(Rank.TEN, Suit.HEARTS))
        assertEquals(
            listOf("JS", "QS", "KS", "JH", "QH", "KH"),
            CardCodes.of(listOf(Rank.JACK, Rank.QUEEN, Rank.KING), listOf(Suit.SPADES, Suit.HEARTS)),
        )
        assertFailsWith<IllegalArgumentException> { CardCodes.of(Rank.JOKER, Suit.SPADES) }
        assertFailsWith<IllegalArgumentException> { CardCodes.of(Rank.ACE, Suit.RED) }
    }

    @Test
    fun parse() {
        assertEquals(Rank.TEN to Suit.CLUBS, CardCodes.parse("0c"))
        assertEquals(Rank.JOKER to Suit.RED, CardCodes.parse("X2"))
        assertNull(CardCodes.parse("10C"))
        assertNull(CardCodes.parse("XS"))
        assertNull(CardCodes.parse("A1"))
        assertTrue(CardCodes.isValid("ks"))
        assertFalse(CardCodes.isValid(""))
    }
}
