package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.model.Rank
import io.github.halilozel1903.deckofcards.model.Suit
import io.github.halilozel1903.deckofcards.transport.DeckOfCardsTransport
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DrawTest {

    @Test
    fun drawDecodesCards() = runTest {
        mockApi("$DECK/draw/?count=2" to ok("draw-2.json")).use { api ->
            val draw = api.client.draw(DECK, count = 2)
            assertEquals(50, draw.remaining)
            assertEquals(listOf("KH", "0C"), draw.cards.map { it.code })

            val king = draw.cards[0]
            assertEquals(Rank.KING, king.value)
            assertEquals(Suit.HEARTS, king.suit)
            assertTrue(king.isRed)
            assertEquals("K♥", king.label)
            assertEquals("King of Hearts", king.displayName)
            assertEquals("https://deckofcardsapi.com/static/img/KH.png", king.image)
            assertEquals("https://deckofcardsapi.com/static/img/KH.svg", king.images.svg)
            assertEquals("https://deckofcardsapi.com/static/img/KH.png", king.images.png)

            val ten = draw.cards[1]
            assertEquals(Rank.TEN, ten.rank)
            assertEquals("10♣", ten.label)
            assertFalse(ten.isRed)
        }
    }

    @Test
    fun drawFromNewDeckWithJokers() = runTest {
        mockApi("new/draw/?count=3&jokers_enabled=true" to ok("draw-new-3.json")).use { api ->
            val draw = api.client.drawFromNewDeck(count = 3, jokersEnabled = true)
            assertEquals(51, draw.remaining)
            val (ace, six, joker) = draw.cards
            // The ace of diamonds has its own image name on the server.
            assertEquals("https://deckofcardsapi.com/static/img/aceDiamonds.png", ace.images.png)
            assertEquals("Ace of Diamonds", ace.displayName)
            assertEquals(Rank.SIX, six.value)
            assertTrue(joker.isJoker)
            assertEquals(Suit.BLACK, joker.suit)
            assertEquals("Black Joker", joker.displayName)
            assertEquals("Joker", joker.label)
        }
    }

    @Test
    fun notEnoughCardsKeepsTheCardsThatWereDrawn() = runTest {
        // The API answers 200 with success false, and still hands out the last cards.
        mockApi("$DECK/draw/?count=4" to ok("draw-not-enough.json")).use { api ->
            val error = assertFailsWith<DeckOfCardsException.NotEnoughCards> { api.client.draw(DECK, count = 4) }
            assertEquals(listOf("9H"), error.cards.map { it.code })
            assertEquals(0, error.remaining)
            assertEquals("Not enough cards remaining to draw 4 additional", error.error)
        }
    }

    @Test
    fun unknownDeck() = runTest {
        mockApi("nosuchdeck00/draw/?count=1" to status(404, "deck-not-found.json")).use { api ->
            assertFailsWith<DeckOfCardsException.DeckNotFound> { api.client.draw("nosuchdeck00") }
        }
    }

    @Test
    fun apiErrorMessage() = runTest {
        // The client checks deckCount first; a server with another limit answers like this.
        mockApi("new/shuffle/?deck_count=20" to ok("max-decks.json")).use { api ->
            val error = assertFailsWith<DeckOfCardsException.Api> { api.client.newDeck(deckCount = 20) }
            assertEquals("The max number of Decks is 20.", error.error)
        }
    }

    @Test
    fun serverErrorWithoutJson() = runTest {
        mockApi("$DECK/draw/?count=1" to Route(500, "<h1>Server Error (500)</h1>", raw = true)).use { api ->
            val error = assertFailsWith<DeckOfCardsException.Http> { api.client.draw(DECK) }
            assertEquals(500, error.status)
        }
    }

    @Test
    fun malformedSuccessIsADecodingError() = runTest {
        mockApi("$DECK/draw/?count=1" to Route(200, "{\"success\": true, \"cards\": [{\"code\": 1}]", raw = true)).use { api ->
            assertFailsWith<DeckOfCardsException.Decoding> { api.client.draw(DECK) }
        }
    }

    @Test
    fun transportFailureIsANetworkError() = runTest {
        val client = DeckOfCardsClient { transport = DeckOfCardsTransport { error("offline") } }
        val error = assertFailsWith<DeckOfCardsException.Network> { client.draw(DECK) }
        assertEquals("https://deckofcardsapi.com/api/deck/$DECK/draw/?count=1", error.url)
    }
}
