package io.github.halilozel1903.deckofcards

import io.github.halilozel1903.deckofcards.model.Rank
import io.github.halilozel1903.deckofcards.model.Suit
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeckTest {

    @Test
    fun newShuffledDeck() = runTest {
        mockApi("new/shuffle/?deck_count=1" to ok("new-shuffle.json")).use { api ->
            val deck = api.client.newDeck()
            assertEquals(DECK, deck.deckId)
            assertEquals(52, deck.remaining)
            assertEquals(true, deck.shuffled)
            assertEquals(listOf("new/shuffle/?deck_count=1"), api.paths)
        }
    }

    @Test
    fun sixDeckShoe() = runTest {
        mockApi("new/shuffle/?deck_count=6" to ok("new-shuffle-6.json")).use { api ->
            assertEquals(312, api.client.newDeck(deckCount = 6).remaining)
        }
    }

    @Test
    fun unshuffledDeckWithJokers() = runTest {
        mockApi("new/?deck_count=1&jokers_enabled=true" to ok("new-jokers.json")).use { api ->
            val deck = api.client.newDeck(shuffled = false, jokersEnabled = true)
            assertEquals(54, deck.remaining)
            assertEquals(false, deck.shuffled)
        }
    }

    @Test
    fun partialDeckUpperCasesCodes() = runTest {
        mockApi("new/shuffle/?cards=AS,AD,AC,AH,KS,0H" to ok("new-partial.json")).use { api ->
            val deck = api.client.newPartialDeck(listOf("as", "AD", "AC", "AH", "KS", "0h"))
            assertEquals("kxozasf3edqu", deck.deckId)
            assertEquals(6, deck.remaining)
        }
    }

    @Test
    fun partialDeckFromRanksAndSuits() = runTest {
        val codes = CardCodes.of(ranks = listOf(Rank.ACE), suits = Suit.standard) + CardCodes.of(Rank.KING, Suit.SPADES) + "0H"
        mockApi("new/shuffle/?cards=AS,AD,AC,AH,KS,0H" to ok("new-partial.json")).use { api ->
            assertEquals(6, api.client.newPartialDeck(codes).remaining)
        }
    }

    @Test
    fun partialDeckWithJokersAndSeveralDecks() = runTest {
        mockApi("new/?cards=X1,X2,AS&deck_count=2&jokers_enabled=true" to ok("new-partial.json")).use { api ->
            api.client.newPartialDeck(listOf("X1", "X2", "AS"), shuffled = false, deckCount = 2, jokersEnabled = true)
            assertEquals(1, api.requests.size)
        }
    }

    @Test
    fun invalidArgumentsFailBeforeAnyRequest() = runTest {
        mockApi().use { api ->
            assertFailsWith<IllegalArgumentException> { api.client.newDeck(deckCount = 0) }
            assertFailsWith<IllegalArgumentException> { api.client.newDeck(deckCount = 21) }
            assertFailsWith<IllegalArgumentException> { api.client.newPartialDeck(emptyList()) }
            assertFailsWith<IllegalArgumentException> { api.client.newPartialDeck(listOf("1S")) }
            assertFailsWith<IllegalArgumentException> { api.client.newPartialDeck(listOf("10H")) }
            assertFailsWith<IllegalArgumentException> { api.client.draw(DECK, count = 0) }
            assertFailsWith<IllegalArgumentException> { api.client.draw("../new") }
            assertFailsWith<IllegalArgumentException> { api.client.addToPile(DECK, "my pile", listOf("AS")) }
            assertTrue(api.requests.isEmpty())
        }
    }

    @Test
    fun deckInfo() = runTest {
        mockApi("$DECK/" to ok("deck-info.json")).use { api ->
            assertEquals(50, api.client.deck(DECK).remaining)
        }
    }

    @Test
    fun shuffleRemainingOnly() = runTest {
        mockApi("$DECK/shuffle/?remaining=true" to ok("shuffle-remaining.json")).use { api ->
            val deck = api.client.shuffle(DECK, remainingOnly = true)
            assertEquals(48, deck.remaining)
            assertEquals(true, deck.shuffled)
        }
    }

    @Test
    fun reshuffleWholeDeck() = runTest {
        mockApi("$DECK/shuffle/" to ok("new-shuffle.json")).use { api ->
            assertEquals(52, api.client.shuffle(DECK).remaining)
        }
    }

    @Test
    fun returnCards() = runTest {
        mockApi(
            "$DECK/return/" to ok("return.json"),
            "$DECK/return/?cards=KH,0C" to ok("return.json"),
        ).use { api ->
            val all = api.client.returnToDeck(DECK)
            assertEquals(50, all.remaining)
            assertNull(all.shuffled)
            api.client.returnToDeck(DECK, listOf("kh", "0C"))
            assertEquals(listOf("$DECK/return/", "$DECK/return/?cards=KH,0C"), api.paths)
        }
    }

    @Test
    fun sendsUserAgent() = runTest {
        mockApi("$DECK/" to ok("deck-info.json")).use { api ->
            api.client.deck(DECK)
            assertTrue(api.requests.single().headers[HttpHeaders.UserAgent]!!.startsWith("deckofcards-kotlin/"))
        }
    }

    @Test
    fun customBaseUrl() = runTest {
        val api = mockApi()
        val client = DeckOfCardsClient {
            baseUrl = "https://cards.example.com/api/deck"
            engine = api.engine
        }
        assertEquals("https://cards.example.com/api/deck/", client.baseUrl)
        client.close()
        api.close()
    }
}
